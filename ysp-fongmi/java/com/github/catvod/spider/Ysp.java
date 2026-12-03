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
import com.ysp.tv.catchup.CatchupManager;
import com.ysp.tv.catchup.CatchupSession;
import com.ysp.tv.catchup.Seg;
import com.ysp.tv.catchup.Window;
import com.ysp.tv.catchup.WindowParser;
import com.ysp.tv.catchup.WindowSource;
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
    private static final String SO_VER = "20261203f";
    private static String soTag = null;
    private static volatile long serverOffsetSec = 0;
    private static volatile long lastServerOkMs = 0;
    private static volatile long lastServerTryMs = 0;
    private static final String[] ENC_CNLID = {"2027248701","2027248801","2027248901","2027249001","2027249401","2029810301"};

    // ===== 回看/时移：全局片号 + 每片 PDT（实现见 com.ysp.tv.catchup） =====
    private static final long TIMESHIFT_WINDOW_MS = 24L * 3600L * 1000L;
    private static final long EDGE_LAG_SEC = 20L;
    private static final long MAX_CATCHUP_SEC = 4L * 3600L;
    private static final long PU_TTL_MS = 90000L;
    private static final Map<Integer, String> PU_URL = new ConcurrentHashMap<Integer, String>();
    private static final Map<Integer, Long> PU_MS = new ConcurrentHashMap<Integer, Long>();
    private static final Map<Integer, long[]> WIN_COOLDOWN = new ConcurrentHashMap<Integer, long[]>();
    private static final Map<Integer, Integer> WIN_FAIL_N = new ConcurrentHashMap<Integer, Integer>();
    private static final WindowSource WINDOW_SOURCE = new WindowSource() {
        public Window fetch(int idx, long playbacktime) { return Ysp.fetchWindow(idx, playbacktime); }
    };
    private static final CatchupManager CATCHUP = new CatchupManager(WINDOW_SOURCE);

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
            c.setConnectTimeout(8000); c.setReadTimeout(15000);
            int code = c.getResponseCode();
            if (code >= 400) { jlog("FETCH_HTTP " + code + " " + u.substring(u.lastIndexOf('/')+1)); return null; }
            long exp = -1L;
            String cl = c.getHeaderField("Content-Length");
            if (cl != null) { try { exp = Long.parseLong(cl.trim()); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
            is = c.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int r;
            while ((r = is.read(buf)) > 0) bos.write(buf, 0, r);
            if (exp > 0 && bos.size() != exp) {
                jlog("FETCH_SHORT " + bos.size() + "/" + exp + " " + u.substring(u.lastIndexOf('/')+1));
                return null;
            }
            byte[] got = bos.toByteArray();
            String low = u.toLowerCase();
            if (low.indexOf(".ts") >= 0 && !tsOk(got)) {
                jlog("TSBAD n=" + got.length + " " + u.substring(u.lastIndexOf('/')+1));
                return null;
            }
            return got;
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

    private static boolean tsOk(byte[] b) {
        if (b == null || b.length < 188 || b.length % 188 != 0) return false;
        if (b[0] != 0x47) return false;
        int last = b.length - 188;
        if (b[last] != 0x47) return false;
        int mid = (b.length / 376) * 188;
        return b[mid] == 0x47;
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

    private static String playurlFor(int idx, long playbacktime) {
        Integer k = Integer.valueOf(idx);
        long now = System.currentTimeMillis();
        String u = PU_URL.get(k);
        Long ms = PU_MS.get(k);
        if (u != null && ms != null && now - ms.longValue() < PU_TTL_MS) return u;
        u = freshPlayurl(idx, playbacktime);
        if (u == null) return null;
        // revoi 是一次性 token，不复用
        if (u.indexOf("revoi=") < 0) {
            PU_URL.put(k, u);
            PU_MS.put(k, Long.valueOf(now));
        }
        return u;
    }

    private static Window fetchWindow(int idx, long pt) {
        if (idx < 0 || idx >= CHANNELS.length || pt <= 0) return null;
        Integer k = Integer.valueOf(idx);
        long now = System.currentTimeMillis();
        long[] cd = WIN_COOLDOWN.get(k);
        if (cd != null && cd[0] > now) return null;
        String pu = playurlFor(idx, pt);
        if (pu == null) { markWinFail(idx); return null; }
        byte[] b = fetchUrlBytesRetry(pu, 2);
        if (b == null) {
            PU_URL.remove(k); PU_MS.remove(k);
            pu = playurlFor(idx, pt);
            if (pu != null) b = fetchUrlBytesRetry(pu, 2);
        }
        if (b == null) { markWinFail(idx); return null; }
        String txt = new String(b, java.nio.charset.Charset.forName("UTF-8"));
        if (txt.indexOf("#EXTM3U") < 0) { markWinFail(idx); return null; }
        boolean drm = txt.indexOf("#EXT-X-KEY") >= 0;
        if (txt.indexOf("#EXT-X-STREAM-INF") >= 0) {
            String sub = null;
            String[] lines = txt.split("\n");
            for (int i = 0; i < lines.length && sub == null; i++) {
                if (lines[i].trim().startsWith("#EXT-X-STREAM-INF")) {
                    for (int j = i + 1; j < lines.length; j++) {
                        String s = lines[j].trim();
                        if (s.length() > 0 && !s.startsWith("#")) { sub = resolveUrl(pu, s); break; }
                    }
                }
            }
            if (sub == null) { markWinFail(idx); return null; }
            byte[] b2 = fetchUrlBytesRetry(sub, 2);
            if (b2 == null) { markWinFail(idx); return null; }
            txt = new String(b2, java.nio.charset.Charset.forName("UTF-8"));
            drm = drm || txt.indexOf("#EXT-X-KEY") >= 0;
            pu = sub;
        }
        Window w = WindowParser.parse(txt, pu, drm);
        if (w == null) { markWinFail(idx); return null; }
        WIN_COOLDOWN.remove(k);
        WIN_FAIL_N.remove(k);
        jlog("WIN " + CHANNELS[idx][1] + " pt=" + pt + " n=" + w.segs.size()
            + " s0=" + w.first().seq + " pdt0=" + w.first().pdt + " drm=" + w.drm);
        return w;
    }

    private static void markWinFail(int idx) {
        Integer k = Integer.valueOf(idx);
        int n = WIN_FAIL_N.containsKey(k) ? WIN_FAIL_N.get(k).intValue() + 1 : 1;
        if (n > 4) n = 4;
        WIN_FAIL_N.put(k, Integer.valueOf(n));
        long cd = backoffMs(n);
        WIN_COOLDOWN.put(k, new long[]{System.currentTimeMillis() + cd});
        jlog("WIN_FAIL " + idx + " n=" + n + " cd=" + (cd / 1000) + "s");
    }

    /** DRM 分片名：<sid>_dlna-<真实分片起点秒>.ts（sid 取分片 URL 的 sid 参数，回退频道 cnlid） */
    private static String replaySegName(int idx, String url, long segStart) {
        String sid = null;
        if (url != null) {
            int q = url.indexOf('?');
            if (q >= 0) sid = queryParam(url.substring(q + 1), "sid");
        }
        if ((sid == null || sid.length() < 8) && idx >= 0 && idx < CHANNELS.length) sid = CHANNELS[idx][2];
        if (sid == null || sid.length() < 8 || segStart <= 0) return null;
        return sid + "_dlna-" + segStart + ".ts";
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
                long edge = System.currentTimeMillis() / 1000L + serverOffsetSec - EDGE_LAG_SEC;
                long sec = tms / 1000L;
                if (sec > edge) sec = edge;
                if (sec < edge - TIMESHIFT_WINDOW_MS / 1000L) sec = edge - TIMESHIFT_WINDOW_MS / 1000L;
                String out = "{\"url\":\"http://127.0.0.1:" + proxyPort + "/live/" + idx + ".m3u8?pb=" + sec
                    + "&pe=" + edge + "\",\"format\":\"application/x-mpegURL\"}";
                jlog("SEEKREQ " + idx + " t=" + sec);
                sendHttp(c, out.getBytes("UTF-8"), "application/json; charset=utf-8"); return;
            }
            if (path.startsWith("seg/")) {
                int idx = -1;
                String ip = path.substring(4);
                int dot = ip.indexOf('.');
                if (dot > 0) ip = ip.substring(0, dot);
                try { idx = Integer.parseInt(ip); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
                long seq = -1L, t = 0L, pb = 0L, pe = 0L;
                String sStr = queryParam(query, "s");
                if (sStr != null) { try { seq = Long.parseLong(sStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                String tStr = queryParam(query, "t");
                if (tStr != null) { try { t = Long.parseLong(tStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                String pbStr = queryParam(query, "pb");
                if (pbStr != null) { try { pb = Long.parseLong(pbStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                String peStr = queryParam(query, "pe");
                if (peStr != null) { try { pe = Long.parseLong(peStr); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
                CatchupSession cs = CATCHUP.session(idx, pb, pe);
                Seg seg = cs != null ? cs.resolve(seq, t) : null;
                if (seg == null) { jlog("SEG_MISS " + idx + " s=" + seq + " t=" + t); sendHttp(c, new byte[0], "video/mp2t"); return; }
                boolean drm = cs.isDrm() || (idx >= 0 && idx < CHANNELS.length && isEncrypted(CHANNELS[idx][2]));
                jlog("SEG " + idx + " s=" + seq + " -> " + seg.seq + "@" + seg.pdt + " drm=" + drm);
                byte[] raw = fetchUrlBytesRetry(seg.url, 10);
                if (raw != null && drm) {
                    String name = replaySegName(idx, seg.url, seg.pdt);
                    try {
                        if (name != null && YspDrm.INSTANCE.supportsSegmentName(name)) {
                            byte[] dec = YspDrm.INSTANCE.decrypt(raw, name);
                            boolean same = dec == null || dec == raw || (dec.length == raw.length && java.util.Arrays.equals(dec, raw));
                            if (!same) raw = dec;
                            jlog("SEG_DRM " + idx + " name=" + name + " applied=" + (!same) + " n=" + raw.length);
                        } else jlog("SEG_DRM_UNSUP " + idx + " name=" + name);
                    } catch (Throwable te) {
                        if (te instanceof VirtualMachineError || te instanceof ThreadDeath) throw (Error) te;
                        jlog("SEG_DRM_ERR " + idx + " name=" + name + " " + te);
                    }
                }
                if (raw == null) { jlog("SEG_FAIL " + idx + " s=" + seq + " " + seg.url.substring(seg.url.lastIndexOf('/')+1)); sendHttpCode(c, 503, new byte[0], "video/mp2t"); return; }
                sendHttp(c, raw, "video/mp2t"); return;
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
                    if (pb > 0) {
                        refreshServerTime();
                        long edge = System.currentTimeMillis() / 1000L + serverOffsetSec - EDGE_LAG_SEC;
                        if (pe <= pb) pe = edge;
                        if (pe > edge) pe = edge;
                        if (pe - pb > MAX_CATCHUP_SEC) pe = pb + MAX_CATCHUP_SEC;
                        String pl = null;
                        if (pe - pb >= 30) {
                            CatchupSession cs = CATCHUP.session(idx, pb, pe);
                            if (cs != null) pl = cs.playlist("http://127.0.0.1:" + proxyPort + "/");
                        }
                        body = (pl != null ? pl : "#EXTM3U\n").getBytes("UTF-8");
                        jlog("CATCHUP " + idx + " pb=" + pb + " pe=" + pe + " len=" + body.length);                        sendHttp(c, body, ctype); return;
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

    private static void sendRedirect(Socket c, String location) {
        try {
            OutputStream os = c.getOutputStream();
            os.write(("HTTP/1.1 302 Found\r\nLocation: " + location + "\r\nContent-Length: 0\r\nCache-Control: no-cache\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            os.flush(); c.close();
        } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;}
    }

    private static void sendHttpCode(Socket c, int code, byte[] body, String ctype) {
        try {
            OutputStream os = c.getOutputStream();
            os.write(("HTTP/1.1 " + code + " X\r\nContent-Type: " + ctype + "\r\nContent-Length: " + body.length + "\r\nCache-Control: no-cache\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            os.write(body); os.flush(); c.close();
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
        jlog("INIT v=" + SO_VER + " pkg=" + context.getPackageName() + " arch=" + System.getProperty("os.arch") + " soTag=" + soTag());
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
