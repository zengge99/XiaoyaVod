package com.ysp.tv.catchup;

/** Fetches one CDN window for a channel at an absolute playbacktime anchor. */
public interface WindowSource {
    Window fetch(int idx, long playbacktime);
}
