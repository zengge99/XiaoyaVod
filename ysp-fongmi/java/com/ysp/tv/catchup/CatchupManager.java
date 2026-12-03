package com.ysp.tv.catchup;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Keeps one CatchupSession per (channel, pb, pe) and one timeline cache per channel. */
public final class CatchupManager {
    private final WindowSource src;
    private final LinkedHashMap<String, CatchupSession> sessions =
            new LinkedHashMap<String, CatchupSession>(8, 0.75f, true);
    private final Map<Integer, TimelineCache> caches = new java.util.HashMap<Integer, TimelineCache>();

    public CatchupManager(WindowSource src) { this.src = src; }

    public TimelineCache cache(int idx) {
        synchronized (caches) {
            Integer k = Integer.valueOf(idx);
            TimelineCache c = caches.get(k);
            if (c == null) { c = new TimelineCache(); caches.put(k, c); }
            return c;
        }
    }

    public CatchupSession session(int idx, long pb, long pe) {
        if (idx < 0 || pb <= 0 || pe <= pb) return null;
        String key = idx + ":" + pb + ":" + pe;
        TimelineCache c = cache(idx);
        synchronized (sessions) {
            CatchupSession s = sessions.get(key);
            if (s != null) return s;
        }
        CatchupSession s = CatchupSession.build(src, c, idx, pb, pe);
        if (s == null) return null;
        synchronized (sessions) {
            sessions.put(key, s);
            if (sessions.size() > 8) {
                Iterator<String> it = sessions.keySet().iterator();
                while (sessions.size() > 8 && it.hasNext()) { it.next(); it.remove(); }
            }
        }
        return s;
    }
}
