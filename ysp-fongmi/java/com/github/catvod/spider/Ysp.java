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
import com.ysp.tv.player.CctvDrmSegmentDecryptor;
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
    private static final long TS_WINDOW_MS = 21600000L;
    private static String soTag = null;
    private static volatile long serverOffsetSec = 0;
    private static volatile long lastServerFetchMs = 0;
    private static final String[] ENC_CNLID = {"2027248701","2027248801","2027248901","2027249001","2027249401","2029810301"};

    // ===== 时移/回放（playbacktime + 滚动窗口） =====
    private static final int SEEK_LAG_SEC = 20;
    private static final int SEEK_WINDOW_SEGS = 40;
    private static final int SEEK_PLAYLIST_SEGS = 10;
    private static final long SEEK_REFETCH_MS = 1200;
    private static final Map<String, SeekState> SEEK_MAP = new ConcurrentHashMap<String, SeekState>();

    // ===== 单档回看（EPG 节目长度 + 全量清单 + 按需取段） =====
    private static final int PROG_DEFAULT_LEN = 1800;
    private static final int PROG_MAX_SEGS = 1800;
    private static volatile byte[] LAST_SEG = null;
    private static final Map<String, byte[]> SEG_CACHE = new java.util.LinkedHashMap<String, byte[]>(8, 0.75f, false) {
        protected boolean removeEldestEntry(Map.Entry<String, byte[]> e) { return size() > 8; }
    };
    private static final Map<String, String> SEG_RES = new java.util.LinkedHashMap<String, String>(128, 0.75f, false) {
        protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > 128; }
    };

    private static boolean isEncrypted(String cnlid) {
        for (int i = 0; i < ENC_CNLID.length; i++) if (ENC_CNLID[i].equals(cnlid)) return true;
        return false;
    }

    private static String readFile(File f) {
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            in.close();
            return new String(b.toByteArray(), "UTF-8");
        } catch (Throwable t) { return null; }
    }

    public static native void installCmdHook(String pkg);

    private static synchronized void ensureProxy() {
        if (proxyStarted) return;
        InetAddress loop = null;
        try { loop = InetAddress.getByName("127.0.0.1"); } catch (Throwable ignore) {}
        ServerSocket srv = null;
        for (int i = 0; i < PORT_TRIES && srv == null; i++) {
            try { srv = new ServerSocket(PREFERRED_PORT + i, 8, loop); } catch (Throwable ignore) {}
        }
        if (srv == null) {
            try { srv = new ServerSocket(0, 8, loop); }
            catch (Throwable t) { jlog("PROXY_FAIL " + t); return; }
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
            while (true) {
                try {
                    Socket c = srv.accept();
                    Thread t = new Thread(new ClientHandler(c), "ysp-proxy-h");
                    t.setDaemon(true);
                    t.start();
                } catch (Throwable ignore) {}
            }
        }
    }

    private static class ClientHandler implements Runnable {
        private final Socket c;
        ClientHandler(Socket sock) { this.c = sock; }
        public void run() { handleProxy(c); }
    }

    private static byte[] fetchUrlBytes(String u) {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
            c.setRequestProperty("User-Agent", "qqlive");
            c.setRequestProperty("Referer", "https://www.yangshipin.cn/");
            c.setConnectTimeout(8000); c.setReadTimeout(8000);
            int code = c.getResponseCode();
            if (code >= 400) { jlog("FETCH_HTTP " + code + " " + u.substring(u.lastIndexOf('/')+1)); c.disconnect(); return null; }
            java.io.InputStream is = c.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int r;
            while ((r = is.read(buf)) > 0) bos.write(buf, 0, r);
            is.close(); c.disconnect();
            return bos.toByteArray();
        } catch (Throwable t) { jlog("FETCH_ERR=" + t); return null; }
    }

    private static void refreshServerTime() {
        try {
            long nowMs = System.currentTimeMillis();
            if (lastServerFetchMs > 0 && nowMs - lastServerFetchMs < 300000) return;
            lastServerFetchMs = nowMs;
            long local = nowMs / 1000;
            String u = "https://playvv.ysp.cctv.cn/checktime?otype=ojson&guid=" + CKey.INSTANCE.getGUID()
                + "&randnum=" + String.format(java.util.Locale.US, "%.16f", Math.random());
            String resp = NetBridge.get(u);
            int bar = resp.indexOf('|');
            String body = bar >= 0 ? resp.substring(bar + 1) : resp;
            JSONObject jo = new JSONObject(body);
            long t = jo.optLong("t", 0);
            if (t > 0) { serverOffsetSec = t - local; jlog("CHECKTIME offset=" + serverOffsetSec + " t=" + t); }
        } catch (Throwable t) { jlog("CHECKTIME_ERR " + t); }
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
        } catch (Throwable t) { jlog("REVOI_ERR " + t); return pu; }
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
            try { host = new java.net.URL(pu).getHost(); } catch (Throwable ignore) {}
            jlog("FRESH_PU " + ch[1] + " pb=" + playbacktime + " host=" + host + " len=" + pu.length());
            return pu;
        } catch (Throwable t) { jlog("FRESH_ERR " + t); return null; }
    }

    private static byte[] fetchUrlBytesRetry(String u, int tries) {
        for (int i = 0; i < tries; i++) {
            byte[] b = fetchUrlBytes(u);
            if (b != null && b.length > 0) return b;
            try { Thread.sleep(250); } catch (Throwable ignore) {}
        }
        return null;
    }

    private static String resolveUrl(String base, String rel) {
        try { return new java.net.URI(base).resolve(rel).toString(); } catch (Throwable t) { return rel; }
    }

    private static java.util.List<String[]> parsePlaylist(String text, String base) {
        java.util.List<String[]> out = new java.util.ArrayList<String[]>();
        double dur = 6.0;
        String pdt = "";
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String ln = lines[i].trim();
            if (ln.startsWith("#EXTINF:")) {
                try { dur = Double.parseDouble(ln.substring(8).split(",")[0].trim()); } catch (Throwable t) { dur = 6.0; }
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

    private static String[] fetchSeekPlaylist(int idx, long pb) { return fetchSeekPlaylist(idx, pb, false); }

    private static String[] fetchSeekPlaylist(int idx, long pb, boolean quiet) {
        String pu = freshPlayurl(idx, pb);
        if (pu == null) return null;
        byte[] b = fetchUrlBytesRetry(pu, 2);
        if (b == null) { pu = freshPlayurl(idx, pb); if (pu == null) return null; b = fetchUrlBytesRetry(pu, 2); }
        if (b == null) return null;
        String txt = new String(b, java.nio.charset.Charset.forName("UTF-8"));
        if (txt.indexOf("#EXTM3U") < 0) return null;
        boolean drm = txt.contains("#EXT-X-KEY:METHOD=SM4");
        if (!quiet) jlog("RAWPL " + CHANNELS[idx][1] + " pb=" + pb + " drm=" + drm + " key=" + txt.contains("#EXT-X-KEY") + " map=" + txt.contains("#EXT-X-MAP"));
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
                java.util.Iterator<String> it = SEEK_MAP.keySet().iterator();
                if (!it.hasNext()) break;
                it.next();
                it.remove();
            }
        }
        long nowMs = System.currentTimeMillis();
        if (st.segs.isEmpty() || nowMs - st.lastFetchMs >= SEEK_REFETCH_MS) {
            st.lastFetchMs = nowMs;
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
                try { target = Math.max(target, Double.parseDouble(all.get(i)[1])); } catch (Throwable t) {}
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

    private static String replaySegName(int idx, String url) { return replaySegName(idx, url, -1); }

    private static String replaySegName(int idx, String url, long stExplicit) {
        String sid = queryParam(url.indexOf('?') >= 0 ? url.substring(url.indexOf('?') + 1) : "", "sid");
        String st = queryParam(url.indexOf('?') >= 0 ? url.substring(url.indexOf('?') + 1) : "", "starttime");
        if (sid == null && idx >= 0 && idx < CHANNELS.length) sid = CHANNELS[idx][2];
        if (sid == null || sid.length() < 8) return null;
        if (stExplicit > 0) st = String.valueOf(stExplicit);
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

    private static String liveBody(int idx) {
        String[] md = m3u8AndDir(idx, false);
        if (md == null) return "#EXTM3U\n";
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
        jlog("M3U " + idx + " len=" + out.length());
        return out.toString();
    }

    private static String segStarttime(String u) {
        int q = u.indexOf('?');
        if (q < 0) return null;
        return queryParam(u.substring(q + 1), "starttime");
    }

    private static String withStarttime(String u, long st) {
        int q = u.indexOf('?');
        String head = q >= 0 ? u.substring(0, q) : u;
        String tail = q >= 0 ? u.substring(q) : "";
        String head2 = head.replaceAll("(_dlna-)(\\d{8,})", "$1" + st);
        if (head2.equals(head)) {
            head2 = head.replaceAll("(drm-|-|/)(\\d{10})(\\.ts)", "$1" + st + "$3");
        }
        if (q < 0) return head2;
        String[] parts = tail.substring(1).split("&");
        StringBuilder sb = new StringBuilder(head2).append('?');
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append('&');
            int eq = parts[i].indexOf('=');
            if (eq > 0 && parts[i].substring(0, eq).equals("starttime")) sb.append("starttime=").append(st);
            else sb.append(parts[i]);
        }
        return sb.toString();
    }

    private static String resolveSegUrl(int idx, long st) {
        String key = idx + ":" + st;
        synchronized (SEG_RES) { String c = SEG_RES.get(key); if (c != null) return c; }
        String[] got = fetchSeekPlaylist(idx, st);
        if (got == null) { jlog("RES_NOPL " + key); return null; }
        java.util.List<String[]> segs = parsePlaylist(got[0], got[1]);
        if (segs.isEmpty()) { jlog("RES_EMPTY " + key); return null; }
        String best = null; long bestDiff = Long.MAX_VALUE; String bestSt = null; double bestDur = 4;
        for (int i = 0; i < segs.size(); i++) {
            String ss = segStarttime(segs.get(i)[2]);
            if (ss == null) continue;
            long t = -1;
            try { t = Long.parseLong(ss); } catch (Throwable ignore) {}
            if (t <= 0) continue;
            long diff = Math.abs(t - st);
            if (diff < bestDiff) { bestDiff = diff; best = segs.get(i)[2]; bestSt = ss; try { bestDur = Double.parseDouble(segs.get(i)[1]); } catch (Throwable ignore) {} }
        }
        if (best == null) { jlog("RES_NOST " + key + " n=" + segs.size()); return null; }
        synchronized (SEG_RES) {
            for (int i = 0; i < segs.size(); i++) {
                String ss = segStarttime(segs.get(i)[2]);
                if (ss != null) SEG_RES.put(idx + ":" + ss, segs.get(i)[2]);
            }
            SEG_RES.put(key, best);
        }
        jlog("RES " + key + " -> st=" + bestSt + " diff=" + bestDiff + " dur=" + bestDur + " u=" + clip(best));
        return best;
    }

    private static String crcOf(byte[] b) {
        try {
            java.util.zip.CRC32 c = new java.util.zip.CRC32();
            c.update(b, 0, Math.min(b.length, 4096));
            return Long.toHexString(c.getValue());
        } catch (Throwable t) { return "?"; }
    }

    private static String clip(String s) {
        if (s == null) return "null";
        return s.length() <= 160 ? s : s.substring(0, 160) + "...";
    }

    private static final Map<String, java.util.List<String[]>> PROG_CACHE = new java.util.LinkedHashMap<String, java.util.List<String[]>>(4, 0.75f, false) {
        protected boolean removeEldestEntry(Map.Entry<String, java.util.List<String[]>> e) { return size() > 4; }
    };

    private static volatile int LastPdtN = 0;

    private static long parsePdt(String s) {
        if (s == null) return -1;
        String t = s.trim();
        if (t.length() < 19) return -1;
        try {
            int y = Integer.parseInt(t.substring(0, 4));
            int mo = Integer.parseInt(t.substring(5, 7));
            int d = Integer.parseInt(t.substring(8, 10));
            int h = Integer.parseInt(t.substring(11, 13));
            int mi = Integer.parseInt(t.substring(14, 16));
            int se = Integer.parseInt(t.substring(17, 19));
            java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
            c.clear();
            c.set(y, mo - 1, d, h, mi, se);
            long epoch = c.getTimeInMillis() / 1000;
            int idx = -1;
            for (int i = 19; i < t.length(); i++) {
                char ch = t.charAt(i);
                if (ch == '+' || ch == '-') { idx = i; break; }
            }
            if (idx > 0 && t.length() >= idx + 6) {
                int oh = Integer.parseInt(t.substring(idx + 1, idx + 3));
                int om = Integer.parseInt(t.substring(idx + 4, idx + 6));
                int off = oh * 3600 + om * 60;
                epoch += (t.charAt(idx) == '+') ? -off : off;
            }
            return epoch;
        } catch (Throwable e) { return -1; }
    }

    private static java.util.List<String[]> deriveSegs(java.util.List<String[]> segs, long startAt) {
        java.util.List<String[]> out = new java.util.ArrayList<String[]>();
        double cur = startAt;
        int pdtN = 0;
        for (int i = 0; i < segs.size(); i++) {
            double d = 4.0;
            try { d = Double.parseDouble(segs.get(i)[1]); } catch (Throwable ignore) {}
            long st = Math.round(cur);
            long pdt = parsePdt(segs.get(i)[0]);
            if (pdt > 0) { st = pdt; pdtN++; }
            else if (i == 0) {
                String ex = segStarttime(segs.get(i)[2]);
                if (ex != null) { try { st = Long.parseLong(ex); } catch (Throwable ignore) {} }
            }
            out.add(new String[]{String.valueOf(st), String.format(java.util.Locale.US, "%.3f", d), segs.get(i)[2], String.valueOf(startAt)});
            cur = st + d;
        }
        LastPdtN = pdtN;
        return out;
    }

    private static java.util.List<String[]> sampleProgram(int idx, long pb, int len) {
        String ck = idx + ":" + pb + ":" + len;
        synchronized (PROG_CACHE) {
            java.util.List<String[]> c = PROG_CACHE.get(ck);
            if (c != null) return c;
        }
        final int step = 24;
        int n = (int) Math.ceil((double) len / step);
        if (n < 1) n = 1;
        if (n > 150) n = 150;
        java.util.List<String[]> all = new java.util.ArrayList<String[]>();
        ExecutorService pool = Executors.newFixedThreadPool(12);
        try {
            java.util.List<Future<java.util.List<String[]>>> fs = new java.util.ArrayList<Future<java.util.List<String[]>>>();
            for (int i = 0; i < n; i++) {
                final long t = pb + (long) i * step;
                fs.add(pool.submit(new Callable<java.util.List<String[]>>() {
                    public java.util.List<String[]> call() {
                        String[] g = fetchSeekPlaylist(idx, t, true);
                        if (g == null) return null;
                        java.util.List<String[]> ds = deriveSegs(parsePlaylist(g[0], g[1]), t);
                        java.util.List<String[]> keep = new java.util.ArrayList<String[]>();
                        for (int j = 0; j < ds.size(); j++) {
                            long stv = -1;
                            try { stv = Long.parseLong(ds.get(j)[0]); } catch (Throwable ignore) {}
                            if (stv >= t && stv < t + 24) keep.add(ds.get(j));
                        }
                        return keep;
                    }
                }));
            }
            for (int i = 0; i < fs.size(); i++) {
                try {
                    java.util.List<String[]> ss = fs.get(i).get(25, java.util.concurrent.TimeUnit.SECONDS);
                    if (ss != null) all.addAll(ss);
                } catch (Throwable ignore) {}
            }
        } finally { pool.shutdownNow(); }
        java.util.TreeMap<Long, String[]> map = new java.util.TreeMap<Long, String[]>();
        for (int i = 0; i < all.size(); i++) {
            long t = -1;
            try { t = Long.parseLong(all.get(i)[0]); } catch (Throwable ignore) {}
            if (t < pb || t >= pb + len) continue;
            Long lo = map.floorKey(t);
            Long hi = map.ceilingKey(t);
            if (lo != null && t - lo < 2) continue;
            if (hi != null && hi - t < 2) continue;
            map.put(t, all.get(i));
        }
        // 补洞：起点到下一个分片之间超过 8s 的，按缺口时间再拉一次
        int fixes = 0;
        java.util.List<Long> keys = new java.util.ArrayList<Long>(map.keySet());
        for (int i = 0; i + 1 < keys.size() && fixes < 12; i++) {
            long a = keys.get(i);
            long b = keys.get(i + 1);
            if (b - a > 8) {
                fixes++;
                String[] g = fetchSeekPlaylist(idx, a + 2, true);
                if (g != null) {
                    java.util.List<String[]> ss = deriveSegs(parsePlaylist(g[0], g[1]), a + 2);
                    for (int j = 0; j < ss.size(); j++) {
                        long t = -1;
                        try { t = Long.parseLong(ss.get(j)[0]); } catch (Throwable ignore) {}
                        if (t < a + 2 || t >= a + 2 + 24) continue;
                        if (t < pb || t >= pb + len) continue;
                        Long lo2 = map.floorKey(t);
                        Long hi2 = map.ceilingKey(t);
                        if (lo2 != null && t - lo2 < 3) continue;
                        if (hi2 != null && hi2 - t < 3) continue;
                        map.put(t, ss.get(j));
                    }
                }
            }
        }
        java.util.List<String[]> out = new java.util.ArrayList<String[]>(map.values());
        synchronized (PROG_CACHE) { PROG_CACHE.put(ck, out); }
        jlog("PROG_SAMPLE " + idx + " pb=" + pb + " len=" + len + " req=" + n + " got=" + out.size() + " fixes=" + fixes);
        return out;
    }

    private static String progPlaylist(int idx, long pb, int len) {
        java.util.List<String[]> sampled = sampleProgram(idx, pb, len);
        if (sampled.size() >= 3) {
            String[] got0 = fetchSeekPlaylist(idx, pb, true);
            boolean drm0 = got0 != null && "1".equals(got0[2]);
            double total = 0;
            StringBuilder ssb = new StringBuilder("#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-PLAYLIST-TYPE:VOD\n");
            double maxDur = 4;
            int sn = sampled.size();
            double[] durs = new double[sn];
            int gaps = 0;
            for (int i = 0; i < sn; i++) {
                double d = 4.0;
                try { d = Double.parseDouble(sampled.get(i)[1]); } catch (Throwable ignore) {}
                if (i + 1 < sn) {
                    try {
                        long a = Long.parseLong(sampled.get(i)[0]);
                        long b = Long.parseLong(sampled.get(i + 1)[0]);
                        long diff = b - a;
                        if (diff >= 1 && diff <= 30) d = diff;
                        else if (diff > 30) { d = 6.0; gaps++; }
                    } catch (Throwable ignore) {}
                }
                durs[i] = d;
                if (d > maxDur) maxDur = d;
                total += d;
            }
            ssb.append("#EXT-X-TARGETDURATION:").append((long) Math.ceil(maxDur)).append("\n#EXT-X-MEDIA-SEQUENCE:0\n");
            String lastWin = null;
            int disc = 0;
            for (int i = 0; i < sampled.size(); i++) {
                String[] sg = sampled.get(i);
                String win = sg.length > 3 ? sg[3] : "";
                if (lastWin != null && !lastWin.equals(win)) { ssb.append("#EXT-X-DISCONTINUITY\n"); disc++; }
                lastWin = win;
                double d = durs[i];
                ssb.append("#EXTINF:").append(String.format(java.util.Locale.US, "%.3f", d)).append(",\n");
                ssb.append("http://127.0.0.1:").append(proxyPort).append("/abs/").append(idx).append("/").append(drm0 ? "1" : "0").append("/").append(sg[0]).append("/").append(b64url(sg[2])).append("\n");
            }
            ssb.append("#EXT-X-ENDLIST\n");
            String st0 = segStarttime(sampled.get(0)[2]);
            String stN = segStarttime(sampled.get(sampled.size() - 1)[2]);
            jlog("PROG " + idx + " pb=" + pb + " len=" + len + " REAL segs=" + sampled.size() + " total=" + Math.round(total) + " gaps=" + gaps + " disc=" + disc + " pdt=" + LastPdtN + " st0=" + st0 + " stN=" + stN);
            return ssb.toString();
        }
        String[] got = fetchSeekPlaylist(idx, pb);
        if (got == null) { jlog("PROG_NOPL " + idx + " pb=" + pb); return null; }
        boolean drm = "1".equals(got[2]);
        java.util.List<String[]> segs = parsePlaylist(got[0], got[1]);
        if (segs.isEmpty()) { jlog("PROG_EMPTY " + idx + " pb=" + pb); return null; }
        long anchorSt = -1;
        double dur = 0;
        String anchor = null;
        for (int i = 0; i < segs.size(); i++) {
            String st = segStarttime(segs.get(i)[2]);
            if (st == null) continue;
            try { anchorSt = Long.parseLong(st); } catch (Throwable t) { anchorSt = -1; }
            try { dur = Double.parseDouble(segs.get(i)[1]); } catch (Throwable t) { dur = 4.0; }
            if (anchorSt > 0) { anchor = segs.get(i)[2]; break; }
        }
        StringBuilder sb = new StringBuilder("#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-PLAYLIST-TYPE:VOD\n");
        jlog("PROG_RAW " + idx + " pb=" + pb + " n=" + segs.size() + " drm=" + drm + " anchorSt=" + anchorSt + " dur=" + dur + " first=" + clip(segs.get(0)[2]));
        if (anchor != null && dur >= 1.0) {
            int count = (int) Math.ceil((double) len / dur);
            if (count < 1) count = 1;
            if (count > PROG_MAX_SEGS) count = PROG_MAX_SEGS;
            String durStr = String.format(java.util.Locale.US, "%.3f", dur);
            java.util.HashSet<String> uniq = new java.util.HashSet<String>();
            sb.append("#EXT-X-TARGETDURATION:").append((long) Math.ceil(dur)).append("\n");
            sb.append("#EXT-X-MEDIA-SEQUENCE:0\n");
            for (int k = 0; k < count; k++) {
                String u = withStarttime(anchor, anchorSt + Math.round(k * dur));
                uniq.add(u);
                sb.append("#EXTINF:").append(durStr).append(",\n");
                sb.append("http://127.0.0.1:").append(proxyPort).append("/absq/").append(idx).append("/").append(drm ? "1" : "0").append("/").append(anchorSt + Math.round(k * dur)).append("\n");
            }
            sb.append("#EXT-X-ENDLIST\n");
            jlog("PROG " + idx + " pb=" + pb + " len=" + len + " segs=" + count + " uniq=" + uniq.size() + " lastSt=" + (anchorSt + Math.round((count - 1) * dur)));
            if (uniq.size() <= 1) jlog("PROG_SAMEURL anchor=" + clip(anchor));
            return sb.toString();
        }
        double total = 0;
        for (int i = 0; i < segs.size(); i++) {
            String[] sg = segs.get(i);
            double d = 4.0;
            try { d = Double.parseDouble(sg[1]); } catch (Throwable t) {}
            total += d;
            sb.append("#EXTINF:").append(String.format(java.util.Locale.US, "%.3f", d)).append(",\n");
            sb.append("http://127.0.0.1:").append(proxyPort).append("/abs/").append(idx).append("/").append(drm ? "1" : "0").append("/").append(b64url(sg[2])).append("\n");
        }
        sb.append("#EXT-X-ENDLIST\n");
        jlog("PROG_RAWONLY " + idx + " pb=" + pb + " segs=" + segs.size() + " total=" + total);
        return sb.toString();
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
                long stAbs = -1;
                if (p1 > 0 && p2 > p1) {
                    try { idx = Integer.parseInt(rest.substring(0, p1)); } catch (Throwable ignore) {}
                    drm = "1".equals(rest.substring(p1 + 1, p2));
                    int p3 = rest.indexOf('/', p2 + 1);
                    if (p3 > p2) {
                        try { stAbs = Long.parseLong(rest.substring(p2 + 1, p3)); } catch (Throwable ignore) {}
                        au = unb64url(rest.substring(p3 + 1));
                    } else au = unb64url(rest.substring(p2 + 1));
                } else au = unb64url(rest);
                byte[] raw = fetchUrlBytesRetry(au, 3);
                if (raw == null) raw = fetchUrlBytesRetry(au, 2);
                if (raw == null) {
                    String sts = segStarttime(au);
                    if (sts != null) {
                        try {
                            long stt = Long.parseLong(sts);
                            synchronized (SEG_RES) { SEG_RES.remove(idx + ":" + stt); }
                            String fresh = resolveSegUrl(idx, stt);
                            if (fresh != null && !fresh.equals(au)) { au = fresh; raw = fetchUrlBytesRetry(au, 2); jlog("ABS_RERES " + idx + " st=" + stt); }
                        } catch (Throwable ignore) {}
                    }
                }
                if (raw == null && LAST_SEG != null) { raw = LAST_SEG; jlog("ABS_STALE " + au.substring(0, Math.min(60, au.length()))); }
                if (raw != null && drm) {
                    String name = replaySegName(idx, au, stAbs);
                    boolean sup = name != null && CctvDrmSegmentDecryptor.INSTANCE.supportsSegmentName(name);
                    if (sup) {
                        byte[] dec = CctvDrmSegmentDecryptor.INSTANCE.decrypt(raw, name);
                        boolean same = dec == null || dec == raw || (dec.length == raw.length && java.util.Arrays.equals(dec, raw));
                        if (!same) raw = dec;
                        jlog("ABS_DRM " + (idx >= 0 ? CHANNELS[idx][1] : "?") + " name=" + name + " applied=" + (!same) + " n=" + raw.length);
                    } else jlog("ABS_DRM_UNSUP " + (idx >= 0 ? CHANNELS[idx][1] : "?") + " name=" + name);
                }
                if (raw != null) {
                    LAST_SEG = raw;
                    synchronized (SEG_CACHE) { SEG_CACHE.put(au, raw); }
                    jlog("ABS_OK st=" + stAbs + " n=" + raw.length + " crc=" + crcOf(raw));
                }
                else jlog("ABS_FAIL " + au.substring(0, Math.min(80, au.length())));
                sendHttp(c, raw != null ? raw : new byte[0], "video/mp2t"); return;
            }
            if (path.startsWith("absq/")) {
                int idx = -1; boolean drm = false; long st = 0;
                try {
                    String rest = path.substring(5);
                    int p1 = rest.indexOf('/');
                    int p2 = p1 >= 0 ? rest.indexOf('/', p1 + 1) : -1;
                    if (p1 > 0 && p2 > p1) {
                        try { idx = Integer.parseInt(rest.substring(0, p1)); } catch (Throwable ignore) {}
                        drm = "1".equals(rest.substring(p1 + 1, p2));
                        try { st = Long.parseLong(rest.substring(p2 + 1)); } catch (Throwable ignore) {}
                    }
                } catch (Throwable ignore) {}
                byte[] raw = null;
                String au = st > 0 ? resolveSegUrl(idx, st) : null;
                if (au != null) {
                    raw = fetchUrlBytesRetry(au, 3);
                    if (raw == null) raw = fetchUrlBytesRetry(au, 2);
                    if (raw != null && drm) {
                        String name = replaySegName(idx, au);
                        boolean sup = name != null && CctvDrmSegmentDecryptor.INSTANCE.supportsSegmentName(name);
                        if (sup) {
                            byte[] dec = CctvDrmSegmentDecryptor.INSTANCE.decrypt(raw, name);
                            boolean same = dec == null || dec == raw || (dec.length == raw.length && java.util.Arrays.equals(dec, raw));
                            if (!same) raw = dec;
                            jlog("ABSQ_DRM " + idx + " name=" + name + " applied=" + (!same));
                        } else jlog("ABSQ_DRM_UNSUP " + idx + " name=" + name);
                    }
                }
                if (raw == null && LAST_SEG != null) { raw = LAST_SEG; jlog("ABSQ_STALE " + idx + " st=" + st); }
                if (raw != null) { LAST_SEG = raw; jlog("ABSQ_OK st=" + st + " n=" + raw.length + " crc=" + crcOf(raw) + " u=" + clip(au)); }
                else jlog("ABSQ_FAIL " + idx + " st=" + st);
                sendHttp(c, raw != null ? raw : new byte[0], "video/mp2t"); return;
            }
            if (path.startsWith("ts/")) {
                try {
                    String rest = path.substring(3);
                    int s1 = rest.indexOf('/');
                    int idx = -1;
                    try { idx = Integer.parseInt(s1 >= 0 ? rest.substring(0, s1) : rest); } catch (Throwable ignore) {}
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
                            boolean plain = tsName.contains("_dlna") || (md != null && md[2] != null && md[2].contains("encrypt=0"));
                            boolean sup = !plain && CctvDrmSegmentDecryptor.INSTANCE.supportsSegmentName(tsName);
                            byte[] dec = sup ? CctvDrmSegmentDecryptor.INSTANCE.decrypt(raw, tsName) : null;
                            if (sup && dec != null) body = dec; else body = raw;
                            jlog("TS " + idx + " " + tsName + " plain=" + plain + " sup=" + sup + " n=" + body.length);
                        } else body = new byte[0];
                    } else body = new byte[0];
                } catch (Throwable t) { jlog("TSERR=" + t); body = new byte[0]; }
                sendHttp(c, body, "video/mp2t"); return;
            }
            if (path.startsWith("seek/")) {
                try {
                    int idx = -1;
                    try { idx = Integer.parseInt(path.substring(5)); } catch (Throwable ignore) {}
                    long tMs = 0;
                    String tStr = queryParam(query, "time");
                    if (tStr != null) { try { tMs = Long.parseLong(tStr); } catch (Throwable ignore) {} }
                    refreshServerTime();
                    long nowSec = System.currentTimeMillis() / 1000 + serverOffsetSec;
                    long pb = tMs > 0 ? tMs / 1000 : nowSec - 60;
                    long edge = nowSec - 5;
                    if (pb > edge) pb = edge;
                    long floor = nowSec - TS_WINDOW_MS / 1000;
                    if (pb < floor) pb = floor;
                    if (pb < 1) pb = 1;
                    jlog("SEEKREQ " + idx + " t=" + tMs);
                    sendHttp(c, ("{\"url\":\"http://127.0.0.1:" + proxyPort + "/live/" + idx + "?pb=" + pb
                        + "\",\"format\":\"application/vnd.apple.mpegurl\"}").getBytes("UTF-8"), "application/json"); return;
                } catch (Throwable t) { jlog("SEEKERR=" + t); }
                sendHttp(c, "{}".getBytes("UTF-8"), "application/json"); return;
            }
            if (path.startsWith("prog/")) {
                try {
                    int idx = -1;
                    try { idx = Integer.parseInt(path.substring(5)); } catch (Throwable ignore) {}
                    long pb = 0L;
                    int len = PROG_DEFAULT_LEN;
                    String pbStr = queryParam(query, "pb");
                    String lenStr = queryParam(query, "len");
                    if (pbStr != null) { try { pb = Long.parseLong(pbStr); } catch (Throwable ignore) {} }
                    if (lenStr != null) { try { len = Integer.parseInt(lenStr); } catch (Throwable ignore) {} }
                    if (len < 60) len = 60;
                    if (len > 4 * 3600) len = 4 * 3600;
                    String pl = pb > 0 ? progPlaylist(idx, pb, len) : liveBody(idx);
                    body = (pl != null ? pl : "#EXTM3U\n").getBytes("UTF-8");
                    sendHttp(c, body, ctype); return;
                } catch (Throwable t) { jlog("PROGERR=" + t); body = "#EXTM3U\n".getBytes("UTF-8"); }
                sendHttp(c, body, ctype); return;
            }
            if (path.startsWith("live/")) {
                try {
                    int idx = -1;
                    try { idx = Integer.parseInt(path.substring(5)); } catch (Throwable ignore) {}
                    long pb = 0L;
                    String sk = null;
                    String pbStr = queryParam(query, "pb");
                    String backStr = queryParam(query, "back");
                    if (pbStr != null) {
                        try { pb = Long.parseLong(pbStr); } catch (Throwable ignore) {}
                        if (pb > 0) sk = idx + ":pb:" + pb;
                    } else if (backStr != null) {
                        try {
                            long back = Long.parseLong(backStr);
                            if (back > 0) {
                                refreshServerTime();
                                pb = System.currentTimeMillis() / 1000 + serverOffsetSec - back;
                                sk = idx + ":back:" + back;
                            }
                        } catch (Throwable ignore) {}
                    }
                    if (pb > 0 && sk != null) {
                        String pl = seekPlaylist(idx, sk, pb);
                        body = (pl != null ? pl : "#EXTM3U\n").getBytes("UTF-8");
                        jlog("SEEK " + idx + " " + sk + " len=" + body.length);
                        sendHttp(c, body, ctype); return;
                    }
                    body = liveBody(idx).getBytes("UTF-8");
                } catch (Throwable t) { jlog("M3UERR=" + t); body = "#EXTM3U\n".getBytes("UTF-8"); }
                sendHttp(c, body, ctype); return;
            }
            body = "#EXTM3U\n".getBytes("UTF-8");
            sendHttp(c, body, ctype);
        } catch (Throwable t) {
            try { c.close(); } catch (Throwable ignore) {}
        }
    }

    private static void sendHttp(Socket c, byte[] body, String ctype) {
        try {
            OutputStream os = c.getOutputStream();
            os.write(("HTTP/1.1 200 OK\r\nContent-Type: " + ctype + "\r\nContent-Length: " + body.length + "\r\nCache-Control: no-cache\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            os.write(body); os.flush(); c.close();
        } catch (Throwable ignore) {}
    }

    private static String proxyUrl(int idx) {
        ensureProxy();
        return "http://127.0.0.1:" + proxyPort + "/live/" + idx;
    }

    private static String progUrl(int idx) {
        ensureProxy();
        return "http://127.0.0.1:" + proxyPort + "/prog/" + idx;
    }

    private static void jlog(String s) {
        String[] paths = {
            "/sdcard/TV/ysp_java.log",
            "/sdcard/Android/data/com.fongmi.android.tv/files/ysp_java.log",
            "/data/local/tmp/ysp_java.log"
        };
        for (int i = 0; i < paths.length; i++) {
            try {
                java.io.File f = new java.io.File(paths[i]);
                java.io.File par = f.getParentFile();
                if (par != null && !par.exists()) par.mkdirs();
                java.io.FileOutputStream o = new java.io.FileOutputStream(f, true);
                o.write((System.currentTimeMillis() + " " + s + "\n").getBytes("UTF-8"));
                o.close();
                return;
            } catch (Throwable ignore) {}
        }
    }

    private static void installCrashHandler() { jlog("CRASH_HANDLER_SKIP"); }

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
        } catch (Throwable ignore) {}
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
        try { loadSo(context, "cmdhook"); } catch (Throwable t) { jlog("HOOK_SO_FAIL " + t); }
        try { loadSo(context, "stdc++"); } catch (Throwable t) { jlog("STDC_SO_FAIL " + t); }
        try { loadSo(context, "ckeygenerator"); } catch (Throwable t) { jlog("CK_SO_FAIL " + t); }
        try { loadSo(context, "ckguard"); } catch (Throwable t) { jlog("GUARD_SO_FAIL " + t); }
        try { installCmdHook(context.getPackageName()); } catch (Throwable t) { jlog("HOOK_FAIL " + t); }
        try { CKey.INSTANCE.init(context); } catch (Throwable t) { jlog("CK_INIT_ERR " + t); }
        jlog("CK_INIT_DONE");
    }


    private static boolean hostHasTimeshift() {
        try { Class.forName("com.fongmi.android.tv.bean.Timeshift"); return true; } catch (Throwable t) { return false; }
    }

    private String liveContentJson() throws Exception {
        org.json.JSONArray groups = new org.json.JSONArray();
        java.util.LinkedHashMap<String, org.json.JSONArray> gm = new java.util.LinkedHashMap<String, org.json.JSONArray>();
        long now = System.currentTimeMillis();
        for (int i = 0; i < CHANNELS.length; i++) {
            org.json.JSONArray chs = gm.get(CHANNELS[i][0]);
            if (chs == null) { chs = new org.json.JSONArray(); gm.put(CHANNELS[i][0], chs); }
            org.json.JSONObject c = new org.json.JSONObject();
            c.put("name", CHANNELS[i][1]);
            c.put("tvgId", CHANNELS[i][1]);
            c.put("tvgName", CHANNELS[i][1]);
            org.json.JSONArray urls = new org.json.JSONArray();
            urls.put("http://127.0.0.1:" + proxyPort + "/live/" + i);
            c.put("urls", urls);
            org.json.JSONObject ts = new org.json.JSONObject();
            ts.put("url", "http://127.0.0.1:" + proxyPort + "/seek/" + i + "?time={time}");
            ts.put("start", now - TS_WINDOW_MS);
            ts.put("window", TS_WINDOW_MS);
            c.put("timeshift", ts);
            chs.put(c);
        }
        for (Map.Entry<String, org.json.JSONArray> e : gm.entrySet()) {
            org.json.JSONObject g = new org.json.JSONObject();
            g.put("name", e.getKey());
            g.put("channel", e.getValue());
            groups.put(g);
        }
        jlog("LIVE json n=" + CHANNELS.length + " port=" + proxyPort + " winMs=" + TS_WINDOW_MS);
        return groups.toString();
    }

    @Override
    public String liveContent(String url) throws Exception {
        ensureProxy();
        if (hostHasTimeshift()) return liveContentJson();
        StringBuilder sb = new StringBuilder("#EXTM3U\n");
        for (int i = 0; i < CHANNELS.length; i++) {
            sb.append("#EXTINF:-1 tvg-id=\"").append(CHANNELS[i][1])
              .append("\" tvg-name=\"").append(CHANNELS[i][1])
              .append("\" group-title=\"").append(CHANNELS[i][0])
              .append("\" catchup=\"append\" catchup-source=\"?pb=${utc:}\"")
              .append(",").append(CHANNELS[i][1]).append("\n");
            sb.append(progUrl(i)).append("\n");
        }
        jlog("LIVE list n=" + CHANNELS.length + " port=" + proxyPort + " winMs=" + TS_WINDOW_MS);
        return sb.toString();
    }
}
