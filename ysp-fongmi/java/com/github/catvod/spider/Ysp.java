package com.github.catvod.spider;

import android.content.Context;
import com.github.catvod.crawler.Spider;
import com.ysp.svc.NetBridge;
import com.ysp.tv.ckey.CKey;
import org.json.JSONObject;
import java.net.URLEncoder;
import java.net.URLDecoder;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.InetAddress;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import com.ysp.tv.player.YspDrm;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Ysp extends Spider {
    private Context ctx;
    private static final int PREFERRED_PORT = 18089;
    private static final int PORT_TRIES = 20;
    private static volatile int proxyPort = 0;
    private static volatile ServerSocket proxyServer = null;
    private static final Map<String, String> PROXY_MAP = new ConcurrentHashMap<String, String>();
    private static volatile boolean proxyStarted = false;
    private static final String SO_VER = "20261130a";
    private static String soTag = null;
    private static volatile long serverOffsetSec = 0;
    private static volatile long lastServerOkMs = 0;
    private static volatile long lastServerTryMs = 0;
    private static final String[] ENC_CNLID = {"2027248701","2027248801","2027248901","2027249001","2027249401","2029810301"};

    // ===== 时移/回放（playbacktime + 滚动窗口） =====
    private static final int SEEK_LAG_SEC = 20;
    private static final int SEEK_WINDOW_SEGS = 40;
    private static final int SEEK_PLAYLIST_SEGS = 10;
    private static final long SEEK_REFETCH_MS = 1200;
    private static final long TIMESHIFT_WINDOW_MS = 24L * 3600L * 1000L;
    private static final Map<String, SeekState> SEEK_MAP = new ConcurrentHashMap<String, SeekState>();

    private static boolean isEncrypted(String cnlid) {
        for (int i = 0; i < ENC_CNLID.length; i++) if (ENC_CNLID[i].equals(cnlid)) return true;
        return false;
    }

    private static String readFile(File f) {
        java.io.FileInputStream in = null;
        try {
            in = new java.io.FileInputStream(f);
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            return new String(b.toByteArray(), "UTF-8");
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return null;
        } finally {
            if (in != null) { try { in.close(); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
        }
    }

    public static native void installCmdHook(String pkg);

    private static synchronized void ensureProxy() {
        if (proxyStarted) return;
        InetAddress loop = null;
        try { loop = InetAddress.getByName("127.0.0.1"); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
        ServerSocket srv = null;
        for (int i = 0; i < PORT_TRIES && srv == null; i++) {
            try { srv = new ServerSocket(PREFERRED_PORT + i, 8, loop); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
        }
        if (srv == null) {
            try { srv = new ServerSocket(0, 8, loop); }
            catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("PROXY_FAIL " + t); return; }
        }
        proxyServer = srv;
        proxyPort = srv.getLocalPort();
        proxyStarted = true;
        jlog("PROXY_START " + proxyPort);
        new Thread(new ProxyAccept(srv), "ysp-proxy").start();
    }

    private static class ProxyAccept implements Runnable {
        private final ServerSocket srv;
        ProxyAccept(ServerSocket s) { this.srv = s; }
        public void run() {
            while (!srv.isClosed()) {
                try {
                    Socket c = srv.accept();
                    Thread t = new Thread(new ClientHandler(c), "ysp-proxy-h");
                    t.setDaemon(true);
                    t.start();
                } catch (Throwable e) {
                    if (e instanceof VirtualMachineError || e instanceof ThreadDeath) throw (Error) e;
                    if (srv.isClosed()) return;
                    try { Thread.sleep(200L); } catch (InterruptedException ie) { return; }
                }
            }
        }
    }

    private static class ClientHandler implements Runnable {
        private final Socket c;
        ClientHandler(Socket sock) { this.c = sock; }
        public void run() { handleProxy(c); }
    }

    private static byte[] fetchUrlBytes(String u) {
        java.net.HttpURLConnection c = null;
        java.io.InputStream is = null;
        try {
            c = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
            c.setRequestProperty("User-Agent", "qqlive");
            c.setRequestProperty("Referer", "https://www.yangshipin.cn/");
            c.setConnectTimeout(8000); c.setReadTimeout(8000);
            int code = c.getResponseCode();
            if (code >= 400) { jlog("FETCH_HTTP " + code + " " + u.substring(u.lastIndexOf('/')+1)); return null; }
            is = c.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int r;
            while ((r = is.read(buf)) > 0) bos.write(buf, 0, r);
            return bos.toByteArray();
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            jlog("FETCH_ERR=" + t);
            return null;
        } finally {
            if (is != null) { try { is.close(); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
            if (c != null) { try { c.disconnect(); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
        }
    }

    private static void refreshServerTime() {
        try {
            long nowMs = System.currentTimeMillis();
            if (lastServerOkMs > 0 && nowMs - lastServerOkMs < 300000) return;
            if (nowMs - lastServerTryMs < 15000) return;
            lastServerTryMs = nowMs;
            long local = nowMs / 1000;
            String u = "https://playvv.ysp.cctv.cn/checktime?otype=ojson&guid=" + CKey.INSTANCE.getGUID()
                + "&randnum=" + String.format(java.util.Locale.US, "%.16f", Math.random());
            String resp = NetBridge.get(u);
            int bar = resp.indexOf('|');
            String body = bar >= 0 ? resp.substring(bar + 1) : resp;
            JSONObject jo = new JSONObject(body);
            long t = jo.optLong("t", 0);
            if (t > 0) { serverOffsetSec = t - local; lastServerOkMs = nowMs; jlog("CHECKTIME offset=" + serverOffsetSec + " t=" + t); }
        } catch (Throwable t) {
            if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            jlog("CHECKTIME_ERR " + t);
        }
    }

    private static String applyRevoi(String pu, JSONObject jo) {
        try {
            String chanll = jo.optString("chanll", "");
            if (chanll.isEmpty() || !pu.startsWith("http")) return pu;
            String code = new JSONObject(chanll).optString("code", "");
            if (code.isEmpty()) return pu;
            String rv = CKey.INSTANCE.revoi(code);
            if (rv == null || rv.length() < 32) { jlog("REVOI short len=" + (rv == null ? -1 : rv.length())); return pu; }
            String sep = pu.indexOf('?') >= 0 ? "&" : "?";
            String out = pu + sep + "revoi=" + rv + "&encrypt=0";
            jlog("REVOI ok len=" + rv.length() + " dlna=" + pu.contains("_dlna"));
            return out;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("REVOI_ERR " + t); return pu; }
    }

    private static String freshPlayurl(int idx) { return freshPlayurl(idx, 0L); }

    private static String freshPlayurl(int idx, long playbacktime) {
        try {
            if (idx < 0 || idx >= CHANNELS.length) return null;
            refreshServerTime();
            String[] ch = CHANNELS[idx];
            long tick = System.currentTimeMillis() / 1000 + serverOffsetSec;
            String ck = CKey.INSTANCE.generate(tick, ch[2], CKey.INSTANCE.getDLNA_FLAGS());
            String url = LIVEINFO
                + "&cnlid=" + ch[2] + "&livepid=" + ch[3]
                + "&cKey=" + ck + "&fntick=" + tick
                + "&guid=" + CKey.INSTANCE.getGUID()
                + "&estid=" + URLEncoder.encode(CKey.INSTANCE.estId(), "UTF-8")
                + (playbacktime > 0 ? "&playbacktime=" + playbacktime : "")
                + "&flowid=" + java.util.UUID.randomUUID() + System.nanoTime() + "_4330303&randnum=" + String.format(java.util.Locale.US, "%.16f", Math.random());
            String resp = NetBridge.get(url);
            int bar = resp.indexOf('|');
            String body = bar >= 0 ? resp.substring(bar + 1) : resp;
            JSONObject jo = new JSONObject(body);
            if (jo.optInt("iretcode", -1) != 0) { jlog("FRESH_IRET " + ch[1] + " pb=" + playbacktime + " " + jo.optInt("iretcode",-1) + " " + jo.optString("errinfo","")); return null; }
            String pu = jo.optString("playurl", "").trim();
            if (!pu.startsWith("http")) return null;
            pu = applyRevoi(pu, jo);
            String host = "";
            try { host = new java.net.URL(pu).getHost(); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
            jlog("FRESH_PU " + ch[1] + " pb=" + playbacktime + " host=" + host + " len=" + pu.length());
            return pu;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("FRESH_ERR " + t); return null; }
    }

    private static long backoffMs(int n) {
        if (n <= 1) return 60000L;
        if (n == 2) return 120000L;
        if (n == 3) return 240000L;
        return 600000L;
    }

    private static byte[] fetchUrlBytesRetry(String u, int tries) {
        for (int i = 0; i < tries; i++) {
            byte[] b = fetchUrlBytes(u);
            if (b != null && b.length > 0) return b;
            try { Thread.sleep(250); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
        }
        return null;
    }

    private static String resolveUrl(String base, String rel) {
        try { return new java.net.URI(base).resolve(rel).toString(); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; return rel; }
    }

    private static java.util.List<String[]> parsePlaylist(String text, String base) {
        java.util.List<String[]> out = new java.util.ArrayList<String[]>();
        double dur = 6.0;
        String pdt = "";
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String ln = lines[i].trim();
            if (ln.startsWith("#EXTINF:")) {
                try { dur = Double.parseDouble(ln.substring(8).split(",")[0].trim()); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; dur = 6.0; }
            } else if (ln.startsWith("#EXT-X-PROGRAM-DATE-TIME:")) {
                pdt = ln.substring(25);
            } else if (ln.length() > 0 && !ln.startsWith("#")) {
                out.add(new String[]{pdt, String.valueOf(dur), resolveUrl(base, ln)});
                pdt = "";
            }
        }
        return out;
    }

    private static String b64url(byte[] b) {
        return android.util.Base64.encodeToString(b, android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP | android.util.Base64.NO_PADDING);
    }

    private static String b64url(String s) {
        return b64url(s.getBytes(java.nio.charset.Charset.forName("UTF-8")));
    }

    private static String unb64url(String s) {
        int pad = (4 - s.length() % 4) % 4;
        StringBuilder sb = new StringBuilder(s);
        for (int i = 0; i < pad; i++) sb.append('=');
        byte[] b = android.util.Base64.decode(sb.toString(), android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP);
        return new String(b, java.nio.charset.Charset.forName("UTF-8"));
    }

    private static String queryParam(String q, String name) {
        if (q == null || q.length() == 0) return null;
        String[] parts = q.split("&");
        for (int i = 0; i < parts.length; i++) {
            int eq = parts[i].indexOf('=');
            if (eq > 0 && parts[i].substring(0, eq).equals(name)) return parts[i].substring(eq + 1);
        }
        return null;
    }

    private static String[] fetchSeekPlaylist(int idx, long pb) {
        String pk = idx + ":" + pb;
        int ci = (idx >= 0 ? idx : 0) & 63;
        synchronized (PU_FAIL) {
            long until = PU_FAIL_CH[ci];
            if (until > System.currentTimeMillis()) return null;
        }
        synchronized (PU_FAIL) {
            Long fms = PU_FAIL.get(pk);
            if (fms != null) {
                long fage = System.currentTimeMillis() - fms.longValue();
                if (fage >= 0 && fage < PU_FAIL_TTL_MS) { jlog("PU_FAILHIT " + idx + " pb=" + pb); return null; }
                PU_FAIL.remove(pk);
            }
        }
        String pu = null;
        long hitAge = -1L;
        long nowMs = System.currentTimeMillis();
        synchronized (SEEK_PU) {
            String v = SEEK_PU.get(pk);
            Long ms = SEEK_PU_MS.get(pk);
            if (v != null && ms != null) {
                long age = nowMs - ms.longValue();
                if (age >= 0 && age < SEEK_PU_TTL_MS) { pu = v; hitAge = age; }
            }
        }
        if (pu == null) {
            pu = freshPlayurl(idx, pb);
            if (pu == null) {
                long now2 = System.currentTimeMillis();
                synchronized (PU_FAIL) {
                    PU_FAIL.put(pk, Long.valueOf(now2));
                    int n = PU_FAIL_N[ci];
                    long prev = PU_FAIL_CH[ci] - (long) backoffMs(n);
                    if (prev > 0 && now2 - prev < 300000L) n = Math.min(n + 1, 4); else n = 1;
                    PU_FAIL_N[ci] = n;
                    PU_FAIL_CH[ci] = now2 + backoffMs(n);
                    jlog("PU_FAILSET " + idx + " pb=" + pb + " n=" + n + " backoff=" + (backoffMs(n) / 1000) + "s");
                }
                return null;
            }
            synchronized (PU_FAIL) { PU_FAIL.remove(pk); PU_FAIL_CH[ci] = 0L; PU_FAIL_N[ci] = 0; }
            synchronized (SEEK_PU) { SEEK_PU.put(pk, pu); SEEK_PU_MS.put(pk, Long.valueOf(nowMs)); }
            jlog("PU_NEW " + CHANNELS[idx][1] + " pb=" + pb);
        } else {
            jlog("PU_HIT " + CHANNELS[idx][1] + " pb=" + pb + " age=" + hitAge);
        }
        byte[] b = fetchUrlBytesRetry(pu, 2);
        if (b == null) {
            synchronized (SEEK_PU) { SEEK_PU.remove(pk); SEEK_PU_MS.remove(pk); }
            pu = freshPlayurl(idx, pb);
            if (pu == null) {
                long now2 = System.currentTimeMillis();
                synchronized (PU_FAIL) {
                    PU_FAIL.put(pk, Long.valueOf(now2));
                    int n = PU_FAIL_N[ci];
                    long prev = PU_FAIL_CH[ci] - (long) backoffMs(n);
                    if (prev > 0 && now2 - prev < 300000L) n = Math.min(n + 1, 4); else n = 1;
                    PU_FAIL_N[ci] = n;
                    PU_FAIL_CH[ci] = now2 + backoffMs(n);
                    jlog("PU_FAILSET " + idx + " pb=" + pb + " n=" + n + " backoff=" + (backoffMs(n) / 1000) + "s");
                }
                return null;
            }
            synchronized (PU_FAIL) { PU_FAIL.remove(pk); PU_FAIL_CH[ci] = 0L; PU_FAIL_N[ci] = 0; }
            synchronized (SEEK_PU) { SEEK_PU.put(pk, pu); SEEK_PU_MS.put(pk, Long.valueOf(System.currentTimeMillis())); }
            jlog("PU_REFRESH " + CHANNELS[idx][1] + " pb=" + pb);
            b = fetchUrlBytesRetry(pu, 2);
        }
        if (b == null) return null;
        String txt = new String(b, java.nio.charset.Charset.forName("UTF-8"));
        if (txt.indexOf("#EXTM3U") < 0) return null;
        boolean drm = txt.contains("#EXT-X-KEY:METHOD=SM4");
        jlog("PLURL " + pu);
        jlog("RAWPL " + CHANNELS[idx][1] + " pb=" + pb + " drm=" + drm + " key=" + txt.contains("#EXT-X-KEY") + " map=" + txt.contains("#EXT-X-MAP"));
        if (txt.indexOf("#EXT-X-STREAM-INF") >= 0) {
            String[] lines = txt.split("\n");
            String sub = null;
            for (int i = 0; i < lines.length && sub == null; i++) {
                if (lines[i].trim().startsWith("#EXT-X-STREAM-INF")) {
                    for (int j = i + 1; j < lines.length; j++) {
                        String s = lines[j].trim();
                        if (s.length() > 0 && !s.startsWith("#")) { sub = resolveUrl(pu, s); break; }
                    }
                }
            }
            if (sub == null) return null;
            byte[] b2 = fetchUrlBytesRetry(sub, 2);
            if (b2 == null) return null;
            txt = new String(b2, java.nio.charset.Charset.forName("UTF-8"));
            if (txt.contains("#EXT-X-KEY:")) drm = true;
            pu = sub;
        }
        return new String[]{txt, pu, drm ? "1" : "0"};
    }

    private static String seekPlaylist(int idx, String key, long startPb) {
        if (idx < 0 || idx >= CHANNELS.length) return null;
        refreshServerTime();
        SeekState st = SEEK_MAP.get(key);
        if (st == null) {
            st = new SeekState(startPb);
            SEEK_MAP.put(key, st);
            while (SEEK_MAP.size() > 8) {
                String oldest = null;
                long oms = Long.MAX_VALUE;
                for (java.util.Map.Entry<String, SeekState> e : SEEK_MAP.entrySet()) {
                    if (e.getValue().startedMs < oms) { oms = e.getValue().startedMs; oldest = e.getKey(); }
                }
                if (oldest == null) break;
                SEEK_MAP.remove(oldest);
            }
        }
        boolean needFetch;
        synchronized (st) {
            long nowMs0 = System.currentTimeMillis();
            needFetch = st.segs.isEmpty() || nowMs0 - st.lastFetchMs >= SEEK_REFETCH_MS;
            if (needFetch) st.lastFetchMs = nowMs0;
        }
        if (needFetch) {
            long nowMs = System.currentTimeMillis();
            long elapsed = (nowMs - st.startedMs) / 1000;
            long pb = startPb + elapsed;
            long edge = nowMs / 1000 + serverOffsetSec - SEEK_LAG_SEC;
            if (pb > edge) pb = edge;
            String[] got = fetchSeekPlaylist(idx, pb);
            if (got != null) {
                st.drm = "1".equals(got[2]);
                java.util.List<String[]> segs = parsePlaylist(got[0], got[1]);
                synchronized (st) {
                    for (int i = 0; i < segs.size(); i++) {
                        String[] s = segs.get(i);
                        String k = (s[0] != null && s[0].length() > 0) ? ("pdt:" + s[0]) : ("u:" + s[2]);
                        if (!st.segs.containsKey(k)) {
                            st.seq++;
                            st.segs.put(k, new String[]{String.valueOf(st.seq), s[1], s[0], s[2]});
                        }
                    }
                    while (st.segs.size() > SEEK_WINDOW_SEGS) {
                        java.util.Iterator<String> it = st.segs.keySet().iterator();
                        if (it.hasNext()) { it.next(); it.remove(); }
                    }
                }
            } else {
                jlog("SEEK_EMPTY " + CHANNELS[idx][1] + " pb=" + pb);
            }
        }
        synchronized (st) {
            if (st.segs.isEmpty()) return null;
            java.util.List<String[]> all = new java.util.ArrayList<String[]>(st.segs.values());
            int from = Math.max(0, all.size() - SEEK_PLAYLIST_SEGS);
            double target = 4.0;
            for (int i = from; i < all.size(); i++) {
                try { target = Math.max(target, Double.parseDouble(all.get(i)[1])); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;}
            }
            StringBuilder sb = new StringBuilder();
            sb.append("#EXTM3U\n#EXT-X-VERSION:3\n");
            sb.append("#EXT-X-TARGETDURATION:").append((long) Math.ceil(target)).append("\n");
            sb.append("#EXT-X-MEDIA-SEQUENCE:").append(all.get(from)[0]).append("\n");
            for (int i = from; i < all.size(); i++) {
                String[] s = all.get(i);
                if (s[2] != null && s[2].length() > 0) sb.append("#EXT-X-PROGRAM-DATE-TIME:").append(s[2]).append("\n");
                sb.append("#EXTINF:").append(s[1]).append(",\n");
                sb.append("http://127.0.0.1:").append(proxyPort).append("/abs/").append(idx).append("/").append(st.drm ? "1" : "0").append("/").append(b64url(s[3])).append("\n");
            }
            return sb.toString();
        }
    }

    private static final class SeekState {
        final long startPb;
        final long startedMs;
        long lastFetchMs = 0;
        long seq = 0;
        final java.util.LinkedHashMap<String, String[]> segs = new java.util.LinkedHashMap<String, String[]>();
        boolean drm = false;
        SeekState(long startPb) { this.startPb = startPb; this.startedMs = System.currentTimeMillis(); }
    }

    private static String replaySegName(int idx, String url) {
        String sid = queryParam(url.indexOf('?') >= 0 ? url.substring(url.indexOf('?') + 1) : "", "sid");
        String st = queryParam(url.indexOf('?') >= 0 ? url.substring(url.indexOf('?') + 1) : "", "starttime");
        if (sid == null && idx >= 0 && idx < CHANNELS.length) sid = CHANNELS[idx][2];
        if (sid == null || sid.length() < 8) return null;
        if (st == null) st = String.valueOf(System.currentTimeMillis() / 1000);
        return sid + "_dlna-" + st + ".ts";
    }

    private static String[] m3u8AndDir(int idx, boolean force) {
        String pu = PROXY_MAP.get("pu" + idx);
        if (pu == null || force) { pu = freshPlayurl(idx); if (pu != null) PROXY_MAP.put("pu" + idx, pu); }
        if (pu == null) return null;
        byte[] b = fetchUrlBytes(pu);
        if (b == null && !force) {
            pu = freshPlayurl(idx);
            if (pu != null) { PROXY_MAP.put("pu" + idx, pu); b = fetchUrlBytes(pu); }
        }
        if (b == null) return null;
        String m3u8 = new String(b, java.nio.charset.Charset.forName("UTF-8"));
        if (m3u8.indexOf("#EXTM3U") < 0) return null;
        String dir = pu.substring(0, pu.lastIndexOf('/') + 1);
        return new String[]{m3u8, dir, pu};
    }

    private static void handleProxy(Socket c) {
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            String req = br.readLine();
            if (req == null) { c.close(); return; }
            String target = req.split(" ")[1];
            String query = "";
            int qi = target.indexOf('?');
            if (qi >= 0) { query = target.substring(qi + 1); target = target.substring(0, qi); }
            String path = target.startsWith("/") ? target.substring(1) : target;
            byte[] body;
            String ctype = "application/vnd.apple.mpegurl";
            if (path.startsWith("abs/")) {
                String rest = path.substring(4);
                int p1 = rest.indexOf('/');
                int p2 = p1 >= 0 ? rest.indexOf('/', p1 + 1) : -1;
                String au;
                boolean drm = false;
                int idx = -1;
                if (p1 > 0 && p2 > p1) {
                    try { idx = Integer.parseInt(rest.substring(0, p1)); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
                    drm = "1".equals(rest.substring(p1 + 1, p2));
                    au = unb64url(rest.substring(p2 + 1));
                } else au = unb64url(rest);
                byte[] raw = fetchUrlBytesRetry(au, 3);
                if (raw != null && drm) {
                    String name = replaySegName(idx, au);
                    boolean sup = name != null && YspDrm.INSTANCE.supportsSegmentName(name);
                    if (sup) {
                        byte[] dec = YspDrm.INSTANCE.decrypt(raw, name);
                        boolean same = dec == null || dec == raw || (dec.length == raw.length && java.util.Arrays.equals(dec, raw));
                        if (!same) raw = dec;
                        jlog("ABS_DRM " + (idx >= 0 ? CHANNELS[idx][1] : "?") + " name=" + name + " applied=" + (!same) + " n=" + raw.length);
                    } else jlog("ABS_DRM_UNSUP " + (idx >= 0 ? CHANNELS[idx][1] : "?") + " name=" + name);
                }
                if (raw == null) jlog("ABS_FAIL " + au.substring(0, Math.min(80, au.length())));
                sendHttp(c, raw != null ? raw : new byte[0], "video/mp2t"); return;
            }
            if (path.startsWith("ts/")) {
                try {
                    String rest = path.substring(3);
                    int s1 = rest.indexOf('/');
                    int idx = -1;
                    try { idx = Integer.parseInt(s1 >= 0 ? rest.substring(0, s1) : rest); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
                    String tsName = s1 >= 0 ? rest.substring(s1 + 1) : "";
                    String[] md = m3u8AndDir(idx, false);
                    if (md != null) {
                        String realTs = md[1] + tsName;
                        byte[] raw = fetchUrlBytes(realTs);
                        if (raw == null) {
                            md = m3u8AndDir(idx, true);
                            if (md != null) { realTs = md[1] + tsName; raw = fetchUrlBytes(realTs); }
                        }
                        if (raw != null) {
                            boolean plain = tsName.contains("_dlna") || (md != null && md[2] != null && md[2].contains("encrypt=0"))
                                    || (md != null && !md[0].contains("#EXT-X-KEY:METHOD=SM4"));
                            boolean sup = !plain && YspDrm.INSTANCE.supportsSegmentName(tsName);
                            byte[] dec = sup ? YspDrm.INSTANCE.decrypt(raw, tsName) : null;
                            if (sup && dec != null) body = dec; else body = raw;
                            jlog("TS " + idx + " " + tsName + " plain=" + plain + " sup=" + sup + " n=" + body.length);
                        } else body = new byte[0];
                    } else body = new byte[0];
                } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("TSERR=" + t); body = new byte[0]; }
                sendHttp(c, body, "video/mp2t"); return;
            }
            if (path.startsWith("seek/")) {
                int idx = -1;
                try { idx = Integer.parseInt(path.substring(5)); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
                long tms = 0L;
                String tStr = queryParam(query, "time");
                if (tStr != null) { try { tms = Long.parseLong(tStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                if (tms <= 0L) tms = System.currentTimeMillis();
                refreshServerTime();
                long sec = tms / 1000L;
                long edge = System.currentTimeMillis() / 1000L + serverOffsetSec - 20L;
                if (sec > edge) sec = edge;
                String out = "{\"url\":\"http://127.0.0.1:" + proxyPort + "/live/" + idx + ".m3u8?pb=" + sec
                    + "\",\"format\":\"application/x-mpegURL\"}";
                jlog("SEEKREQ " + idx + " t=" + sec);
                sendHttp(c, out.getBytes("UTF-8"), "application/json; charset=utf-8"); return;
            }
            if (path.startsWith("pseg/")) {
                int idx = -1;
                String ip = path.substring(5);
                int dot = ip.indexOf('.');
                if (dot > 0) ip = ip.substring(0, dot);
                try { idx = Integer.parseInt(ip); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
                long t = 0L;
                YspDrm.Params prm = new YspDrm.Params();
                String pxStr = queryParam(query, "px");
                if (pxStr != null) { try { prm.prefix = Integer.parseInt(pxStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                String trStr = queryParam(query, "tr");
                if (trStr != null) { try { prm.trim = Integer.parseInt(trStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                String gpStr = queryParam(query, "gp");
                if (gpStr != null) { try { prm.gap = Integer.parseInt(gpStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                String ntStr = queryParam(query, "nt");
                if (ntStr != null) { try { prm.types = Integer.parseInt(ntStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                String drStr = queryParam(query, "dr");
                if (drStr != null) {
                    try { prm.mode = Integer.parseInt(drStr); jlog("DRM_MODE " + prm.mode); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
                }
                String tStr = queryParam(query, "t");
                if (tStr != null) { try { t = Long.parseLong(tStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                String real = (idx >= 0 && t > 0) ? psegByTime(idx, t) : null;
                if (real == null && idx >= 0 && t > 0 && !psegTailed(idx)) {
                    dropSegCache(idx);
                    try { Thread.sleep(150L); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
                    real = psegByTime(idx, t);
                    if (real != null) jlog("PSEG_RETRY_OK " + idx + " t=" + t);
                }
                if (real == null) { jlog("PSEG_MISS " + idx + " t=" + t); sendHttp(c, new byte[0], "video/mp2t"); return; }
                Boolean segDrm = drmOf(idx);
                boolean drm = segDrm != null ? segDrm.booleanValue()
                        : (idx >= 0 && idx < CHANNELS.length && isEncrypted(CHANNELS[idx][2]));
                jlog("PSEG_URL " + idx + " " + real);
                byte[] praw = fetchUrlBytesRetry(real, 3);
                if (praw != null && drm) {
                    String name = replaySegName(idx, real);
                    if (name != null && YspDrm.INSTANCE.supportsSegmentName(name)) {
                        int rawScore = tsSyncScore(praw);
                        byte[] dec = YspDrm.INSTANCE.decrypt(praw, name, prm);
                        boolean same = dec == null || dec == praw || (dec.length == praw.length && java.util.Arrays.equals(dec, praw));
                        if (!same) praw = dec;
                        jlog("PSEG_DRM " + idx + " name=" + name + " applied=" + (!same) + " raw=" + rawScore + " n=" + praw.length);
                    } else jlog("PSEG_DRM_UNSUP " + idx);
                } else if (praw != null) {
                    jlog("PSEG_PLAIN " + idx + " t=" + t);
                }
                if (praw == null) { jlog("PSEG_FAIL " + idx + " t=" + t); sendHttp(c, new byte[0], "video/mp2t"); return; }
                jlog("PSEG " + idx + " t=" + t + " drm=" + drm + " n=" + praw.length);
                sendHttp(c, praw, "video/mp2t"); return;
            }
            if (path.startsWith("live/")) {
                try {
                    int idx = -1;
                    String ip = path.substring(5);
                    int dot = ip.indexOf('.');
                    if (dot > 0) ip = ip.substring(0, dot);
                    try { idx = Integer.parseInt(ip); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
                    long pb = 0L;
                    long pe = 0L;
                    String sk = null;
                    String pbStr = queryParam(query, "pb");
                    String peStr = queryParam(query, "pe");
                    String backStr = queryParam(query, "back");
                    if (peStr != null) { try { pe = Long.parseLong(peStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                    if (pbStr != null) {
                        try { pb = Long.parseLong(pbStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
                        if (pb > 0) sk = idx + ":pb:" + pb;
                    } else if (backStr != null) {
                        try {
                            long back = Long.parseLong(backStr);
                            if (back > 0) {
                                refreshServerTime();
                                pb = System.currentTimeMillis() / 1000 + serverOffsetSec - back;
                                sk = idx + ":back:" + back;
                            }
                        } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
                    }
                    if (pb > 0 && sk != null) {
                        String pl = (pe > pb + 60) ? programPlaylist(idx, pb, pe) : null;
                        if (pl == null) pl = seekPlaylist(idx, sk, pb);
                        body = (pl != null ? pl : "#EXTM3U\n").getBytes("UTF-8");
                        jlog("SEEK " + idx + " " + sk + " len=" + body.length);
                        sendHttp(c, body, ctype); return;
                    }
                    String[] md = m3u8AndDir(idx, false);
                    if (md != null) {
                        StringBuilder out = new StringBuilder();
                        String[] lines = md[0].split("\n");
                        for (int i = 0; i < lines.length; i++) {
                            String ln = lines[i].trim();
                            if (ln.startsWith("#EXT-X-KEY")) continue;
                            if (!ln.startsWith("#") && ln.length() > 0 && !ln.startsWith("http")) ln = md[1] + ln;
                            if (!ln.startsWith("#") && ln.startsWith("http")) {
                                String nm = ln.substring(ln.lastIndexOf('/') + 1);
                                ln = "http://127.0.0.1:" + proxyPort + "/ts/" + idx + "/" + nm;
                            }
                            out.append(ln).append("\n");
                        }
                        body = out.toString().getBytes("UTF-8");
                        jlog("M3U " + idx + " len=" + body.length);
                    } else body = "#EXTM3U\n".getBytes("UTF-8");
                } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("M3UERR=" + t); body = "#EXTM3U\n".getBytes("UTF-8"); }
                sendHttp(c, body, ctype); return;
            }
            body = "#EXTM3U\n".getBytes("UTF-8");
            sendHttp(c, body, ctype);
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            try { c.close(); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
        }
    }

    private static final Map<String, String> PROG_PL = new java.util.LinkedHashMap<String, String>(8, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > 16; }
    };

    private static final Object SEG_LOCK = new Object();
    private static final java.util.Map<String, java.util.List<String[]>> SEG_CACHE = new java.util.HashMap<String, java.util.List<String[]>>();
    private static final java.util.Map<String, long[]> SEG_STATE = new java.util.HashMap<String, long[]>();
    private static final java.util.Map<String, Boolean> SEG_DRM = new java.util.HashMap<String, Boolean>();
    private static final java.util.Map<String, Boolean> PSEG_TAILED = new java.util.HashMap<String, Boolean>();

    private static final java.util.Map<String, java.util.LinkedHashMap<String, Boolean>> SEG_RECENT = new java.util.HashMap<String, java.util.LinkedHashMap<String, Boolean>>();
    private static final java.util.Map<String, java.util.LinkedHashMap<Long, String>> SEG_MEMO = new java.util.HashMap<String, java.util.LinkedHashMap<Long, String>>();

    private static long[] stateOf(int idx) {
        synchronized (SEG_LOCK) {
            long[] st = SEG_STATE.get("t" + idx);
            if (st == null) { st = new long[]{0L, 0L}; SEG_STATE.put("t" + idx, st); }
            return st;
        }
    }

    private static String keyOf(String url) {
        if (url == null) return "";
        int q = url.indexOf('?');
        String p = q >= 0 ? url.substring(0, q) : url;
        int sl = p.lastIndexOf('/');
        return sl >= 0 ? p.substring(sl + 1) : p;
    }

    private static java.util.LinkedHashMap<String, Boolean> recentOf(int idx) {
        synchronized (SEG_LOCK) {
            java.util.LinkedHashMap<String, Boolean> m = SEG_RECENT.get("r" + idx);
            if (m == null) {
                m = new java.util.LinkedHashMap<String, Boolean>(32, 0.75f, true) {
                    protected boolean removeEldestEntry(java.util.Map.Entry<String, Boolean> e) { return size() > 48; }
                };
                SEG_RECENT.put("r" + idx, m);
            }
            return m;
        }
    }

    private static boolean wasServed(int idx, String key) {
        java.util.LinkedHashMap<String, Boolean> m = recentOf(idx);
        synchronized (m) { return m.containsKey(key); }
    }

    private static void markServed(int idx, String key) {
        java.util.LinkedHashMap<String, Boolean> m = recentOf(idx);
        synchronized (m) { m.put(key, Boolean.TRUE); }
    }

    private static void clearServed(int idx) {
        java.util.LinkedHashMap<String, Boolean> m = recentOf(idx);
        synchronized (m) { m.clear(); }
    }

    private static java.util.LinkedHashMap<Long, String> memoOf(int idx) {
        synchronized (SEG_LOCK) {
            java.util.LinkedHashMap<Long, String> m = SEG_MEMO.get("m" + idx);
            if (m == null) {
                m = new java.util.LinkedHashMap<Long, String>(32, 0.75f, true) {
                    protected boolean removeEldestEntry(java.util.Map.Entry<Long, String> e) { return size() > 64; }
                };
                SEG_MEMO.put("m" + idx, m);
            }
            return m;
        }
    }

    private static double medianDur(java.util.List<String[]> segs) {
        java.util.List<Double> ds = new java.util.ArrayList<Double>();
        for (int i = 0; i < segs.size(); i++) {
            try { double d = Double.parseDouble(segs.get(i)[1]); if (d > 0) ds.add(Double.valueOf(d)); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
        }
        if (ds.isEmpty()) return 5.28;
        java.util.Collections.sort(ds);
        return ds.get(ds.size() / 2).doubleValue();
    }

    private static int bestBefore(java.util.List<String[]> segs, long t) {
        int best = -1;
        long bestSt = -1L;
        for (int i = 0; i < segs.size(); i++) {
            long st = stOf(segs.get(i));
            if (st <= t && st > bestSt) { bestSt = st; best = i; }
        }
        return best;
    }

    private static int nextAfter(int idx, java.util.List<String[]> segs, long lastSt, String lastKey) {
        for (int i = 0; i < segs.size(); i++) {
            long st = stOf(segs.get(i));
            if (st <= lastSt) continue;
            String k = keyOf(segs.get(i)[2]);
            if (lastKey != null && lastKey.length() > 0 && lastKey.equals(k)) continue;
            if (wasServed(idx, k)) continue;
            return i;
        }
        return -1;
    }
    private static final java.util.Map<String, Object> SEG_LOCKS = new java.util.HashMap<String, Object>();
    private static final java.util.Map<String, String> SEEK_PU = new java.util.LinkedHashMap<String, String>(16, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > 64; }
    };
    private static final java.util.Map<String, Long> SEEK_PU_MS = new java.util.HashMap<String, Long>();
    private static final long SEEK_PU_TTL_MS = 600000L;
    private static final java.util.Map<String, Long> PU_FAIL = new java.util.HashMap<String, Long>();
    private static final long PU_FAIL_TTL_MS = 30000L;
    private static final long[] PU_FAIL_CH = new long[64];
    private static final int[] PU_FAIL_N = new int[64];
    private static final long PU_FAIL_LAST = 0L;

    private static long stOf(String[] seg) {
        if (seg == null || seg.length < 1) return -1L;
        try { return Long.parseLong(seg[0]); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; return -1L; }
    }

    private static long starttimeOf(String url) {
        if (url == null) return -1L;
        int q = url.indexOf('?');
        if (q < 0) return -1L;
        String st = queryParam(url.substring(q + 1), "starttime");
        if (st == null) return -1L;
        try { return Long.parseLong(st); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; return -1L; }
    }

    private static int tsSyncScore(byte[] b) {
        if (b == null || b.length < 188 * 3) return -1;
        int total = Math.min(b.length / 188, 60);
        if (total <= 0) return -1;
        int ok = 0;
        for (int i = 0; i < total; i++) if (b[i * 188] == 0x47) ok++;
        return ok * 100 / total;
    }

    private static void dropSegCache(int idx) {
        synchronized (SEG_LOCK) {
            SEG_CACHE.remove("s" + idx);
            SEG_DRM.remove("d" + idx);
        }
    }

    private static Boolean drmOf(int idx) {
        synchronized (SEG_LOCK) { return SEG_DRM.get("d" + idx); }
    }

    private static boolean psegTailed(int idx) {
        synchronized (PSEG_TAILED) { return Boolean.TRUE.equals(PSEG_TAILED.get("t" + idx)); }
    }

    private static Object segFetchLock(int idx) {
        synchronized (SEG_LOCK) {
            Object o = SEG_LOCKS.get("l" + idx);
            if (o == null) { o = new Object(); SEG_LOCKS.put("l" + idx, o); }
            return o;
        }
    }

    private static java.util.List<String[]> segInRange(String key, long t) {
        synchronized (SEG_LOCK) {
            java.util.List<String[]> cur = SEG_CACHE.get(key);
            if (cur != null && !cur.isEmpty()) {
                long lo = stOf(cur.get(0));
                if (t >= lo - 900 && t <= lo + 900) return cur;
            }
        }
        return null;
    }

    private static java.util.List<String[]> segList(int idx, long t) {
        String key = "s" + idx;
        java.util.List<String[]> cur = segInRange(key, t);
        if (cur != null) return cur;
        synchronized (segFetchLock(idx)) {
            cur = segInRange(key, t);
            if (cur != null) return cur;
            String[] w = fetchSeekPlaylist(idx, t);
            if (w == null) return null;
            java.util.List<String[]> raw = parsePlaylist(w[0], w[1]);
            long winSt = 0L;
            for (int i = 0; i < raw.size(); i++) { long st = starttimeOf(raw.get(i)[2]); if (st > 0) { winSt = st; break; } }
            if (winSt <= 0) winSt = t;
            java.util.List<String[]> ok = new java.util.ArrayList<String[]>();
            java.util.LinkedHashMap<String, Boolean> seen = new java.util.LinkedHashMap<String, Boolean>();
            int dropped = 0;
            for (int i = 0; i < raw.size(); i++) {
                String u = raw.get(i)[2];
                String k = keyOf(u);
                if (k.length() == 0) { dropped++; continue; }
                if (seen.containsKey(k)) { dropped++; continue; }
                seen.put(k, Boolean.TRUE);
                ok.add(new String[]{ String.valueOf(winSt), raw.get(i)[1], u });
            }
            if (ok.isEmpty()) return null;
            synchronized (SEG_LOCK) {
                SEG_CACHE.put(key, ok);
                SEG_DRM.put("d" + idx, Boolean.valueOf("1".equals(w[2])));
            }
            jlog("PLSEG " + idx + " t=" + t + " n=" + ok.size() + " win=" + winSt + " drop=" + dropped
                + " k0=" + keyOf(ok.get(0)[2]) + " k1=" + keyOf(ok.get(ok.size() - 1)[2]));
            return ok;
        }
    }

    private static int indexOfKey(java.util.List<String[]> segs, String key) {
        if (key == null || key.length() == 0) return -1;
        for (int i = 0; i < segs.size(); i++) if (key.equals(keyOf(segs.get(i)[2]))) return i;
        return -1;
    }

    private static int firstUnservedFrom(int idx, java.util.List<String[]> segs, int from) {
        for (int i = (from < 0 ? 0 : from); i < segs.size(); i++) {
            String k = keyOf(segs.get(i)[2]);
            if (!wasServed(idx, k)) return i;
        }
        return -1;
    }

    private static int byClock(java.util.List<String[]> segs, long t) {
        long cur = stOf(segs.get(0));
        if (cur <= 0) return -1;
        for (int i = 0; i < segs.size(); i++) {
            double d = 5.0;
            try { d = Double.parseDouble(segs.get(i)[1]); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
            if (t < cur + (long) Math.round(d)) return i;
            cur += (long) Math.round(d);
        }
        return segs.size() - 1;
    }

    private static String psegByTime(int idx, long t) {
        synchronized (segFetchLock(idx)) {
            long[] state = stateOf(idx);
            long lastT = state[0];
            java.util.LinkedHashMap<Long, String> memo = memoOf(idx);
            if (lastT > 0 && Math.abs(t - lastT) <= 1) {
                String hit;
                synchronized (memo) { hit = memo.get(Long.valueOf(t)); }
                if (hit != null) { jlog("PSEG_REUSE " + idx + " t=" + t + " key=" + keyOf(hit)); return hit; }
            }
            java.util.List<String[]> segs = segList(idx, t);
            if (segs == null || segs.isEmpty()) return null;
            String lastKey = "";
            if (lastT > 0) { synchronized (memo) { String lu = memo.get(Long.valueOf(lastT)); if (lu != null) lastKey = keyOf(lu); } }
            long d = lastT > 0 ? t - lastT : Long.MIN_VALUE / 4;
            String mode;
            int pick = -1;
            if (lastT > 0 && (d < -1 || d > 90)) { clearServed(idx); lastKey = ""; synchronized (PSEG_TAILED) { PSEG_TAILED.remove("t" + idx); } }
            if (lastKey.length() > 0) {
                mode = "adv";
                int li = indexOfKey(segs, lastKey);
                pick = firstUnservedFrom(idx, segs, li >= 0 ? li + 1 : 0);
                if (pick < 0) {
                    dropSegCache(idx);
                    segs = segList(idx, t);
                    if (segs == null || segs.isEmpty()) { jlog("PSEG_FETCHNULL " + idx + " t=" + t); return null; }
                    li = indexOfKey(segs, lastKey);
                    pick = firstUnservedFrom(idx, segs, li >= 0 ? li + 1 : 0);
                }
                if (pick < 0) { synchronized (PSEG_TAILED) { PSEG_TAILED.put("t" + idx, Boolean.TRUE); } jlog("PSEG_TAIL " + idx + " t=" + t + " n=" + segs.size()); return null; }
            } else {
                mode = "seek";
                pick = byClock(segs, t);
                if (pick < 0) pick = 0;
                String pk = keyOf(segs.get(pick)[2]);
                if (wasServed(idx, pk)) {
                    int nx = firstUnservedFrom(idx, segs, pick + 1);
                    if (nx >= 0) pick = nx;
                }
            }
            String[] sel = segs.get(pick);
            String kSel = keyOf(sel[2]);
            state[0] = t;
            state[1] = stOf(sel);
            markServed(idx, kSel);
            synchronized (PSEG_TAILED) { PSEG_TAILED.remove("t" + idx); }
            synchronized (memo) { memo.put(Long.valueOf(t), sel[2]); }
            jlog("PSEG_PICK " + idx + " t=" + t + " win=" + stOf(sel) + " i=" + pick + "/" + segs.size() + " m=" + mode + " key=" + kSel);
            return sel[2];
        }
    }

    private static String programPlaylist(int idx, long pb, long pe) {
        refreshServerTime();
        long nowSec = System.currentTimeMillis() / 1000 + serverOffsetSec;
        if (pe > nowSec - 20) pe = nowSec - 20;
        if (pe - pb < 60) return null;
        if (pe - pb > 4 * 3600) pe = pb + 4 * 3600;
        String key = idx + ":" + pb + ":" + pe;
        synchronized (PROG_PL) { String c0 = PROG_PL.get(key); if (c0 != null) return c0; }
        double dur = 5.28;
        String[] w = fetchSeekPlaylist(idx, pb);
        if (w == null) { jlog("PROGPL_NOSRC " + idx + " pb=" + pb + " pe=" + pe); return null; }
        java.util.List<String[]> segs = parsePlaylist(w[0], w[1]);
        java.util.List<Double> ds = new java.util.ArrayList<Double>();
        for (int i = 0; i < segs.size(); i++) {
            try { double d = Double.parseDouble(segs.get(i)[1]); if (d > 0) ds.add(Double.valueOf(d)); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
        }
        if (!ds.isEmpty()) {
            java.util.Collections.sort(ds);
            dur = ds.get(ds.size() / 2).doubleValue();
        }
        if (dur < 2 || dur > 15) dur = 5.28;
        int count = (int) Math.floor((pe - pb) / dur);
        if (count < 1) count = 1;
        if (count > 5000) count = 5000;
        StringBuilder sb = new StringBuilder();
        sb.append("#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-PLAYLIST-TYPE:VOD\n");
        sb.append("#EXT-X-TARGETDURATION:").append((long) Math.ceil(dur) + 1).append("\n");
        sb.append("#EXT-X-MEDIA-SEQUENCE:0\n");
        for (int k = 0; k < count; k++) {
            long t = pb + Math.round(k * dur);
            sb.append("#EXTINF:").append(String.format(java.util.Locale.US, "%.3f", dur)).append(",\n");
            sb.append("http://127.0.0.1:").append(proxyPort).append("/pseg/").append(idx).append("?t=").append(t).append("\n");
        }
        sb.append("#EXT-X-ENDLIST\n");
        String out = sb.toString();
        synchronized (PROG_PL) { PROG_PL.put(key, out); }
        jlog("PROGPL " + idx + " pb=" + pb + " pe=" + pe + " dur=" + dur + " n=" + count);
        return out;
    }

    private static void sendRedirect(Socket c, String location) {
        try {
            OutputStream os = c.getOutputStream();
            os.write(("HTTP/1.1 302 Found\r\nLocation: " + location + "\r\nContent-Length: 0\r\nCache-Control: no-cache\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            os.flush(); c.close();
        } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
    }

    private static void sendHttp(Socket c, byte[] body, String ctype) {
        try {
            OutputStream os = c.getOutputStream();
            os.write(("HTTP/1.1 200 OK\r\nContent-Type: " + ctype + "\r\nContent-Length: " + body.length + "\r\nCache-Control: no-cache\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            os.write(body); os.flush(); c.close();
        } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
    }

    private static String proxyUrl(int idx) {
        ensureProxy();
        return "http://127.0.0.1:" + proxyPort + "/live/" + idx;
    }

    private static volatile String logPath = null;
    private static final Object LOG_LOCK = new Object();

    private static void jlog(String s) {
        try { android.util.Log.i("Ysp", s); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
        String line = System.currentTimeMillis() + " " + s + "\n";
        String[] paths = {
            "/sdcard/TV/ysp_java.log",
            "/sdcard/Android/data/com.fongmi.android.tv/files/ysp_java.log",
            "/sdcard/Android/data/com.fongmi.android.t9/files/ysp_java.log",
            "/storage/emulated/0/Android/data/com.fongmi.android.t9/files/ysp_java.log",
            "/data/local/tmp/ysp_java.log"
        };
        synchronized (LOG_LOCK) {
            String p = logPath;
            if (p != null && appendLog(p, line)) return;
            logPath = null;
            for (int i = 0; i < paths.length; i++) {
                if (appendLog(paths[i], line)) { logPath = paths[i]; return; }
            }
        }
    }

    private static boolean appendLog(String path, String line) {
        try {
            java.io.File f = new java.io.File(path);
            java.io.File par = f.getParentFile();
            if (par != null && !par.exists()) par.mkdirs();
            if (f.length() > 2L * 1024L * 1024L) {
                java.io.File old = new java.io.File(path + ".1");
                if (old.exists()) old.delete();
                f.renameTo(old);
            }
            java.io.FileOutputStream o = new java.io.FileOutputStream(f, true);
            try { o.write(line.getBytes("UTF-8")); } finally { o.close(); }
            return true;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return false;
        }
    }

    private static final class CrashHandler implements Thread.UncaughtExceptionHandler {
        private final Thread.UncaughtExceptionHandler prev;
        CrashHandler(Thread.UncaughtExceptionHandler prev) { this.prev = prev; }
        public void uncaughtException(Thread th, Throwable e) {
            try {
                jlog("CRASH " + th.getName() + " " + android.util.Log.getStackTraceString(e));
            } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore; }
            if (prev != null) prev.uncaughtException(th, e);
        }
    }

    private static void installCrashHandler() {
        try {
            Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler(new CrashHandler(prev));
            jlog("CRASH_HANDLER_ON");
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            jlog("CRASH_HANDLER_FAIL " + t);
        }
    }

    private static final String LIVEINFO =
        "https://liveinfo.ysp.cctv.cn/?spacode=23&app_version=305080&UPC=&platform=4330303&sdtfrom=v5028"
        + "&manufacturer=Phicomm&stream=0&sphttps=0&spdynamicrange=1&refer_pageId=page_tv_channels"
        + "&wxopenid=&UDN=uuid:d6a99ccb-d6dd-8e1d-0000-000049ba23c5_cctv"
        + "&spvcode=MSgzMDoyMTYwLDYwOjIxNjAsOTA6MjE2MCwxMjA6MjE2MHwzMDoyMTYwLDYwOjIxNjAsOTA6MjE2MCwxMjA6MjE2MCk%3D%0A"
        + "&spdemuxer=3&qq=&defnsrc=&appVer=V8.26.1034.0171&defn=fhd&encryptVer=4.2&spdrm=2"
        + "&pageId=page_tv_500102&newnettype=1&modelName=p230&adjust=1&vip_status=0"
        + "&modelNumber=v1&uhd_flag=0&cmd=2&otype=json";

    private static final String[][] CHANNELS = {
        {"央视","CCTV1","2024078201","600001859","22628854"},
        {"央视","CCTV2","2024075401","600001800","22628483"},
        {"央视","CCTV3","2024068501","600001801","22627085"},
        {"央视","CCTV4","2029797101","600001814","22626969"},
        {"央视","CCTV5","2024078401","600001818","22624627"},
        {"央视","CCTV5+","2024078001","600001817","22624542"},
        {"央视","CCTV6","2030868901","600001802","22608885"},
        {"央视","CCTV7","2024072001","600004092","22626178"},
        {"央视","CCTV8","2029793001","600001803","22627678"},
        {"央视","CCTV9","2024078601","600004078","22615311"},
        {"央视","CCTV10","2024078701","600001805","22627549"},
        {"央视","CCTV11","2027248701","600001806","22626786"},
        {"央视","CCTV12","2027248801","600001807","22626137"},
        {"央视","CCTV13","2029797201","600001811","22635752"},
        {"央视","CCTV14","2027248901","600001809","22615467"},
        {"央视","CCTV15","2027249001","600001815","22641066"},
        {"央视","CCTV16","2027249101","600098637","22624441"},
        {"央视","CCTV17","2027249401","600001810","22627407"},
        {"央视","CCTV4K","2029810301","600002264","22621308"},
        {"央视","CCTV8K","2026774101","600156816","22620621"},
        {"央视","CGTN","2024181701","600014550","22614334"},
        {"央视","CGTN法语频道","2024181801","600084704","22614085"},
        {"央视","CGTN俄语频道","2024181901","600084758","22614132"},
        {"央视","CGTN阿拉伯语频道","2024182001","600084782","22614145"},
        {"央视","CGTN西班牙语频道","2024182101","600084744","22614147"},
        {"央视","CGTN外语纪录频道","2024182301","600084781","22614346"},
        {"卫视","北京卫视","2024052703","600002309",""},
        {"卫视","东方卫视","2024054503","600002483",""},
        {"卫视","江苏卫视","2024171103","600002521",""},
        {"卫视","浙江卫视","2024054703","600002520",""},
        {"卫视","湖南卫视","2024054803","600002475",""},
        {"卫视","湖北卫视","2024171203","600002508",""},
        {"卫视","广东卫视","2024060903","600002485",""},
        {"卫视","广西卫视","2024060703","600002509",""},
        {"卫视","黑龙江卫视","2029797003","600002498",""},
        {"卫视","海南卫视","2024055603","600002506",""},
        {"卫视","重庆卫视","2024061103","600002531",""},
        {"卫视","深圳卫视","2024061303","600002481",""},
        {"卫视","四川卫视","2024061403","600002516",""},
        {"卫视","河南卫视","2029797303","600002525",""},
        {"卫视","福建东南卫视","2024061503","600002484",""},
        {"卫视","贵州卫视","2024061603","600002490",""},
        {"卫视","江西卫视","2024061703","600002503",""},
        {"卫视","辽宁卫视","2024171303","600002505",""},
        {"卫视","安徽卫视","2024171403","600002532",""},
        {"卫视","河北卫视","2024171503","600002493",""},
        {"卫视","山东卫视","2029787903","600002513",""},
        {"卫视","天津卫视","2019927003","600152137",""},
        {"卫视","新疆卫视","2050898603","600152138",""},
        {"卫视","兵团卫视","2025990501","600193252",""},
        {"卫视","国学频道","2029360403","600213139",""}
    };

    private static synchronized String soTag() {
        if (soTag == null) soTag = Integer.toHexString(System.identityHashCode(Ysp.class.getClassLoader()));
        return soTag;
    }

    private static void cleanupOldSo(File dir) {
        try {
            long cut = System.currentTimeMillis() - 7L * 24 * 3600 * 1000;
            File[] fs = dir.listFiles();
            if (fs == null) return;
            int n = 0;
            for (int i = 0; i < fs.length; i++) {
                String nm = fs[i].getName();
                if (nm.startsWith("lib") && nm.contains(".so.") && fs[i].lastModified() < cut) {
                    if (fs[i].delete()) n++;
                }
            }
            if (n > 0) jlog("SO_CLEAN removed=" + n);
        } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
    }

    private void loadSo(Context context, String name) throws Exception {
        File dir = new File(context.getCacheDir(), "jar");
        if (!dir.exists()) dir.mkdirs();
        cleanupOldSo(dir);
        File out = new File(dir, "lib" + name + ".so." + SO_VER + "." + soTag());
        if (!out.exists()) {
            String abi = System.getProperty("os.arch");
            String abiDir = (abi != null && abi.contains("64")) ? "arm64-v8a" : "armeabi-v7a";
            String res = "lib/" + abiDir + "/lib" + name + ".so";
            java.io.InputStream is = getClass().getClassLoader().getResourceAsStream(res);
            if (is == null) throw new RuntimeException("so not found: " + res);
            File tmp = new File(dir, out.getName() + ".tmp");
            java.io.FileOutputStream os = new java.io.FileOutputStream(tmp);
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
            os.close(); is.close();
            if (!tmp.renameTo(out)) { tmp.delete(); throw new RuntimeException("rename failed: " + out); }
        }
        System.load(out.getAbsolutePath());
    }

    @Override
    public void init(Context context) throws Exception {
        ctx = context;
        jlog("INIT pkg=" + context.getPackageName() + " arch=" + System.getProperty("os.arch") + " soTag=" + soTag());
        installCrashHandler();
        try { loadSo(context, "cmdhook"); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("HOOK_SO_FAIL " + t); }
        try { loadSo(context, "stdc++"); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("STDC_SO_FAIL " + t); }
        try { loadSo(context, "ckeygenerator"); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("CK_SO_FAIL " + t); }
        try { loadSo(context, "ckguard"); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("GUARD_SO_FAIL " + t); }
        try { installCmdHook(context.getPackageName()); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("HOOK_FAIL " + t); }
        try { CKey.INSTANCE.init(context); } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t; jlog("CK_INIT_ERR " + t); }
        jlog("CK_INIT_DONE");
    }

    @Override
    public String liveContent(String url) throws Exception {
        ensureProxy();
        long now = System.currentTimeMillis();
        long start = now - TIMESHIFT_WINDOW_MS;
        StringBuilder sb = new StringBuilder(1 << 16);
        sb.append("[");
        String cur = null;
        for (int i = 0; i < CHANNELS.length; i++) {
            if (!CHANNELS[i][0].equals(cur)) {
                if (cur != null) sb.append("]},");
                cur = CHANNELS[i][0];
                sb.append("{\"name\":\"").append(cur).append("\",\"channel\":[");
            } else sb.append(",");
            String name = CHANNELS[i][1];
            sb.append("{\"name\":\"").append(name).append("\"")
              .append(",\"tvgId\":\"").append(name).append("\"")
              .append(",\"tvgName\":\"").append(name).append("\"")
              .append(",\"urls\":[\"").append(proxyUrl(i)).append("\"]")
              .append(",\"catchup\":{\"type\":\"append\",\"source\":\".m3u8?pb=${utc:}&pe=${utcend:}\"}")
              .append(",\"timeshift\":{\"url\":\"http://127.0.0.1:").append(proxyPort)
              .append("/seek/").append(i).append("?time={time}\",\"start\":").append(start)
              .append(",\"window\":").append(TIMESHIFT_WINDOW_MS).append("}}");
        }
        if (cur != null) sb.append("]}");
        sb.append("]");
        jlog("LIVE json n=" + CHANNELS.length + " port=" + proxyPort + " winMs=" + TIMESHIFT_WINDOW_MS);
        return sb.toString();
    }
}
