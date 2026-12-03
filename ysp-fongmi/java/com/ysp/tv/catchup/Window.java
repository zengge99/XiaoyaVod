package com.ysp.tv.catchup;

import java.util.List;

/** A window of consecutive segments returned by the CDN for one playbacktime anchor. */
public final class Window {
    public final List<Seg> segs;
    public final boolean drm;
    public final long anchor;

    public Window(long anchor, List<Seg> segs, boolean drm) {
        this.anchor = anchor;
        this.segs = segs;
        this.drm = drm;
    }

    public Seg first() { return segs.isEmpty() ? null : segs.get(0); }
    public Seg last() { return segs.isEmpty() ? null : segs.get(segs.size() - 1); }
}
