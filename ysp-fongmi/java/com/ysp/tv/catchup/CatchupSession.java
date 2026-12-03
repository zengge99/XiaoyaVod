package com.ysp.tv.catchup;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * One catchup program [pb, pe] for one channel.
 *
 * Timeline is derived from the global segment sequence, never from an assumed
 * segment duration:
 *   S0 = seq covering pb, Sp = seq covering pe, M = Sp - S0 + 1
 *   origin = pdt of S0, dur = (pe - origin) / M
 * Entry i of the playlist maps to (seq = S0 + i, t = origin + i * dur).
 */
public final class CatchupSession {
    public static final int SLACK = 10;

    private final WindowSource src;
    private final TimelineCache cache;

    public final int idx;
    public final long pb;
    public final long pe;
    public final long s0;
    public final long sp;
    public final long m;
    public final long origin;
    public final double dur;
    public final boolean drm;

    private final Seg first;
    private Seg cursor;
    private Seg lastRet;
    private long lastReqSeq = Long.MIN_VALUE;
    private long lastReqT = Long.MIN_VALUE;

    private CatchupSession(WindowSource src, TimelineCache cache, int idx, long pb, long pe,
                           Seg a, Seg b, boolean drm) {
        this.src = src;
        this.cache = cache;
        this.idx = idx;
        this.pb = pb;
        this.pe = pe;
        this.first = a;
        this.s0 = a.seq;
        this.sp = Math.max(a.seq, b == null ? a.seq : b.seq);
        this.m = Math.max(1L, sp - s0 + 1L);
        long o = a.pdt;
        double d = (pe - o) / (double) m;
        if (d < 1.0 || d > 30.0) d = 5.3;
        this.origin = o;
        this.dur = d;
        this.drm = drm;
    }

    public static CatchupSession build(WindowSource src, TimelineCache cache, int idx, long pb, long pe) {
        if (src == null || pb <= 0 || pe <= pb) return null;
        Seg a = cache != null ? cache.cover(pb) : null;
        Window wa = null;
        if (a == null) {
            wa = windowAt(src, cache, idx, pb);
            if (wa == null) return null;
            a = pick(wa, pb);
            if (a == null) return null;
        }
        Seg b = cache != null ? cache.cover(pe) : null;
        Window wb = null;
        if (b == null) {
            wb = windowAt(src, cache, idx, pe);
            b = wb != null ? pick(wb, pe) : null;
        }
        boolean drm = (wa != null && wa.drm) || (wb != null && wb.drm);
        return new CatchupSession(src, cache, idx, pb, pe, a, b, drm);
    }

    private static Window windowAt(WindowSource src, TimelineCache cache, int idx, long t) {
        Window w = src.fetch(idx, t - SLACK);
        if (w == null) return null;
        if (cache != null) cache.add(w);
        return w;
    }

    private static Seg findAt(WindowSource src, TimelineCache cache, int idx, long t) {
        return pick(windowAt(src, cache, idx, t), t);
    }

    private static Seg pick(Window w, long t) {
        if (w == null || w.segs.isEmpty()) return null;
        Seg best = null;
        List<Seg> segs = w.segs;
        for (int i = 0; i < segs.size(); i++) {
            Seg s = segs.get(i);
            if (s.pdt <= t && (best == null || s.pdt >= best.pdt)) best = s;
        }
        return best != null ? best : segs.get(0);
    }

    public Seg firstSeg() { return first; }

    public boolean isDrm() { return drm; }

    /** Build the synthetic VOD playlist served to the player. */
    public String playlist(String base) {
        StringBuilder sb = new StringBuilder(64 + (int) Math.min(6L * m, 262144L));
        sb.append("#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-PLAYLIST-TYPE:VOD\n#EXT-X-INDEPENDENT-SEGMENTS\n");
        sb.append("#EXT-X-TARGETDURATION:").append((long) Math.ceil(dur) + 1).append("\n");
        sb.append("#EXT-X-MEDIA-SEQUENCE:0\n");
        for (long i = 0; i < m; i++) {
            long seq = s0 + i;
            long t = origin + Math.round(i * dur);
            // 每片都以 IDR 开头（#EXT-X-INDEPENDENT-SEGMENTS），上游片长并不均匀
            // （实测 4~9s），这里用均匀 EXTINF 会让 ExoPlayer 按时间轴裁掉下一片开头
            // 的参考帧 -> 花屏。逐片声明 DISCONTINUITY，让播放器按片独立对齐时间轴。
            sb.append("#EXT-X-DISCONTINUITY\n");
            sb.append("#EXTINF:").append(String.format(Locale.US, "%.3f", dur)).append(",\n");
            sb.append(base).append("seg/").append(idx)
              .append("?s=").append(seq).append("&t=").append(t)
              .append("&pb=").append(pb).append("&pe=").append(pe).append("\n");
        }
        sb.append("#EXT-X-ENDLIST\n");
        return sb.toString();
    }

    /**
     * Resolve a playlist entry (seq, t) to a real segment.
     * Continuity is decided by playlist seq (+1), never by wall clock.
     */
    public synchronized Seg resolve(long seq, long t) {
        if (lastRet != null && seq == lastReqSeq && t == lastReqT) return lastRet;

        Seg s;
        if (cursor == null && seq == s0) {
            s = first;
        } else if (cursor != null && lastReqSeq != Long.MIN_VALUE && seq == lastReqSeq + 1) {
            s = advance(cursor);
        } else {
            // cold jump: always land by PDT (a cached seg with this seq may not cover t)
            s = findAt(src, cache, idx, t);
        }
        if (s != null) {
            cursor = s;
            lastReqSeq = seq;
            lastReqT = t;
            lastRet = s;
        }
        return s;
    }

    private Seg advance(Seg cur) {
        Seg s = cache.get(cur.seq + 1);
        if (s != null) return s;
        Window w = src.fetch(idx, cur.pdt - 1);
        if (w == null) return null;
        cache.add(w);
        s = cache.get(cur.seq + 1);
        if (s != null) return s;
        Seg best = null;
        for (int i = 0; i < w.segs.size(); i++) {
            Seg c = w.segs.get(i);
            if (c.seq > cur.seq && (best == null || c.seq < best.seq)) best = c;
        }
        return best != null ? best : w.last();
    }

    static String fmtPdt(long unix) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(new Date(unix * 1000L)) + "Z";
    }
}
