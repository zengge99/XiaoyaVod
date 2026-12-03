package com.ysp.tv.catchup;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;

/** Per-channel LRU of real segments, keyed by global sequence number. */
public final class TimelineCache {
    private final int cap;
    private final LinkedHashMap<Long, Seg> map = new LinkedHashMap<Long, Seg>(128, 0.75f, true);

    public TimelineCache() { this(768); }

    public TimelineCache(int cap) { this.cap = cap; }

    public synchronized boolean has(long seq) { return map.containsKey(Long.valueOf(seq)); }

    public synchronized Seg get(long seq) { return map.get(Long.valueOf(seq)); }

    public synchronized void add(List<Seg> segs) {
        if (segs == null) return;
        for (int i = 0; i < segs.size(); i++) {
            Seg s = segs.get(i);
            if (s != null && s.seq >= 0) map.put(Long.valueOf(s.seq), s);
        }
        trim();
    }

    public synchronized void add(Window w) { if (w != null) add(w.segs); }

    public synchronized int size() { return map.size(); }

    /** Latest cached segment covering unix second t, or null. */
    public synchronized Seg cover(long t) {
        Seg best = null;
        for (Seg s : map.values()) {
            if (s.pdt <= t && t < s.endSec() && (best == null || s.pdt >= best.pdt)) best = s;
        }
        return best;
    }

    private void trim() {
        if (map.size() <= cap) return;
        Iterator<Long> it = map.keySet().iterator();
        while (map.size() > cap && it.hasNext()) { it.next(); it.remove(); }
    }
}
