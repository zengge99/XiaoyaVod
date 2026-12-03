package com.ysp.tv.catchup;

/** One real CDN segment: global sequence number + true program-date-time start. */
public final class Seg {
    public final long seq;
    public final long pdt;
    public final double dur;
    public final String url;

    public Seg(long seq, long pdt, double dur, String url) {
        this.seq = seq;
        this.pdt = pdt;
        this.dur = dur;
        this.url = url;
    }

    public long endSec() { return pdt + Math.round(dur); }

    public String toString() {
        return seq + "@" + pdt + "+" + dur;
    }
}
