package com.ysp.tv.catchup;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses a YSP media playlist window into Seg objects.
 *
 * The only trustworthy per-segment start is #EXT-X-PROGRAM-DATE-TIME.
 * The global sequence comes from #EXT-X-MEDIA-SEQUENCE (+ index), with the
 * segment file name (0-36-<seq>.ts) as fallback.
 */
public final class WindowParser {

    public static Window parse(String text, String base, boolean drmHint) {
        if (text == null || text.indexOf("#EXTM3U") < 0) return null;
        List<Seg> out = new ArrayList<Seg>();
        long mediaSeq = -1L;
        long pdt = -1L;
        double dur = 0.0;
        boolean drm = drmHint;
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String ln = lines[i].trim();
            if (ln.length() == 0) continue;
            if (ln.startsWith("#EXT-X-MEDIA-SEQUENCE:")) {
                mediaSeq = parseLong(ln.substring(22).trim(), -1L);
            } else if (ln.startsWith("#EXTINF:")) {
                double d = parseDouble(ln.substring(8).split(",")[0].trim(), 0.0);
                if (d > 0.2) dur = d;
            } else if (ln.startsWith("#EXT-X-PROGRAM-DATE-TIME:")) {
                pdt = parsePdt(ln.substring(25).trim());
            } else if (ln.startsWith("#EXT-X-KEY")) {
                if (ln.indexOf("SM4") >= 0 || ln.indexOf("METHOD=AES") >= 0) drm = true;
            } else if (ln.charAt(0) != '#') {
                Seg prev = out.isEmpty() ? null : out.get(out.size() - 1);
                long seq = mediaSeq >= 0 ? mediaSeq + out.size() : seqFromName(ln);
                long start = pdt;
                if (start < 0 && prev != null) start = prev.pdt + Math.round(prev.dur);
                if (seq < 0 || start < 0) return null;
                double use = dur > 0.2 ? dur : 6.0;
                out.add(new Seg(seq, start, use, resolve(base, ln)));
                pdt = -1L;
            }
        }
        if (out.isEmpty()) return null;
        return new Window(out.get(0).pdt, out, drm);
    }

    private static long seqFromName(String url) {
        int q = url.indexOf('?');
        String p = q >= 0 ? url.substring(0, q) : url;
        int dot = p.lastIndexOf(".ts");
        if (dot < 0) dot = p.length();
        int dash = p.lastIndexOf('-', dot);
        if (dash < 0 || dash + 1 >= dot) return -1L;
        return parseLong(p.substring(dash + 1, dot), -1L);
    }

    private static String resolve(String base, String rel) {
        if (base == null || base.length() == 0) return rel;
        if (rel.startsWith("http://") || rel.startsWith("https://")) return rel;
        try { return new java.net.URI(base).resolve(rel).toString(); }
        catch (Throwable t) { return rel; }
    }

    /** yyyy-MM-ddTHH:mm:ss[.fff](Z|±HH:MM) -> unix seconds. */
    public static long parsePdt(String s) {
        if (s == null || s.length() < 19) return -1L;
        try {
            int y = Integer.parseInt(s.substring(0, 4));
            int mo = Integer.parseInt(s.substring(5, 7));
            int d = Integer.parseInt(s.substring(8, 10));
            int h = Integer.parseInt(s.substring(11, 13));
            int mi = Integer.parseInt(s.substring(14, 16));
            int se = Integer.parseInt(s.substring(17, 19));
            int i = 19;
            if (i < s.length() && s.charAt(i) == '.') {
                i++;
                while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
            }
            long off = 0L;
            if (i < s.length()) {
                char c = s.charAt(i);
                if (c == 'Z' || c == 'z') {
                    off = 0L;
                } else if (c == '+' || c == '-') {
                    int oh = Integer.parseInt(s.substring(i + 1, i + 3));
                    int om = 0;
                    int j = i + 3;
                    if (j < s.length() && s.charAt(j) == ':') j++;
                    if (j + 1 < s.length()) om = Integer.parseInt(s.substring(j, j + 2));
                    off = (oh * 3600L + om * 60L) * (c == '-' ? -1 : 1);
                }
            }
            long days = daysFromCivil(y, mo, d);
            return days * 86400L + h * 3600L + mi * 60L + se - off;
        } catch (Throwable t) {
            return -1L;
        }
    }

    private static long daysFromCivil(int y, int m, int d) {
        y -= m <= 2 ? 1 : 0;
        long era = (y >= 0 ? y : y - 399) / 400;
        long yoe = y - era * 400;
        long doy = (153L * (m + (m > 2 ? -3 : 9)) + 2) / 5 + d - 1;
        long doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097L + doe - 719468L;
    }

    private static long parseLong(String s, long def) {
        try { return Long.parseLong(s); } catch (Throwable t) { return def; }
    }

    private static double parseDouble(String s, double def) {
        try { return Double.parseDouble(s); } catch (Throwable t) { return def; }
    }
}
