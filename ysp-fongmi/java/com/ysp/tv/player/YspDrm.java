package com.ysp.tv.player;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * 央视频回放 TM 解密（自研移植版，替换 prebuilt dex 里的 CctvDrmSegmentDecryptor）。
 *
 * 算法（与反编译结果一致）：
 *   1. 逐 188 字节 TS 包，取视频 PID（出现次数最多的 PID）的 ES payload
 *   2. 在 ES 里找 NAL 起始码（00 00 00 01 / 00 00 01），只看 nal_type 1/5（slice）
 *   3. 每个 slice NAL 跳过前 CLEAR_PREFIX_BYTES 字节，余下按 16 字节块做 SM4-CBC 解密
 *   4. 解出来的字节按 ES 偏移映射回原 segment
 *
 * MODE：
 *   0 = 完全对齐原实现（尾部不足 16 字节的余数保持原样）
 *   1 = 余数也用 CTR 方式（keystream = E(前一个密文块)）解出来
 */
public final class YspDrm {

    public static final YspDrm INSTANCE = new YspDrm();

    /** 单次请求的解密参数；不得跨请求共享（并发请求各持一份）。 */
    public static final class Params {
        public int prefix = 32;
        public int trim = 0;
        public int types = 0;
        public int gap = 0;
        public int mode = 0;
    }

    private static final Params DEFAULT_PARAMS = new Params();

    private static final int CLEAR_PREFIX_BYTES = 32;
    private static final int TS = 188;

    private static final Map<String, byte[][]> MATERIALS = new HashMap<String, byte[][]>();

    private static void put(String id, String key, String iv) {
        try {
            MATERIALS.put(id, new byte[][]{key.getBytes("US-ASCII"), iv.getBytes("US-ASCII")});
        } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;
        }
    }

    static {
        put("20272487", "entuqw6iysy3wbii", "4d6a41794e7a4930");
        put("20272488", "c0f8gsqdmpp70on4", "4d6a41794e7a4930");
        put("20272489", "c3mlxfmtnpxa4w23", "4d6a41794e7a4930");
        put("20272490", "3b8gpwojp6iupshf", "4d6a41794e7a4930");
        put("20272491", "xxwv5cup3036o78o", "4d6a41794e7a4930");
        put("20272493", "35iw0i8cklmymq9i", "4d6a41794e7a4930");
        put("20272494", "vk1rkla5ugfej9x2", "4d6a41794e7a4930");
        put("20298103", "9qhqly40wcej7gga", "4d6a41794f546778");
        put("20268742", "wf5rybj7idliwsm4", "4d6a41794e6a6733");
        put("20256371", "29svfr6bcmeb9uu0", "4d6a41794e54597a");
        put("20268743", "vbwr8evii37cw8jg", "4d6a41794e6a6733");
    }

    private YspDrm() {
    }

    public String contentId(String segmentName) {
        if (segmentName == null || segmentName.length() < 8) return null;
        String take = segmentName.substring(0, 8);
        for (int i = 0; i < take.length(); i++) {
            char c = take.charAt(i);
            if (c < '0' || c > '9') return null;
        }
        return take;
    }

    public boolean supportsSegmentName(String name) {
        String id = contentId(name);
        return id != null && MATERIALS.containsKey(id);
    }

    public byte[] decrypt(byte[] segment, String segmentName) {
        return decrypt(segment, segmentName, DEFAULT_PARAMS);
    }

    public byte[] decrypt(byte[] segment, String segmentName, Params prm) {
        if (segment == null || segment.length < TS || segment[0] != 0x47) return segment;
        byte[][] mat = MATERIALS.get(contentId(segmentName));
        if (mat == null) return segment;
        Integer pidObj = findVideoPid(segment);
        if (pidObj == null) return segment;
        int pid = pidObj.intValue();

        ByteArrayOutputStream es = new ByteArrayOutputStream(segment.length);
        ArrayList<int[]> maps = new ArrayList<int[]>();
        ArrayList<int[]> pes = new ArrayList<int[]>();
        int pesStart = -1;

        int i = 0;
        while (true) {
            int end = i + TS;
            if (end > segment.length) break;
            if (segment[i] != 0x47) {
                i++;
                continue;
            }
            int b1 = segment[i + 1] & 0xFF;
            int pktPid = ((b1 & 0x1F) << 8) | (segment[i + 2] & 0xFF);
            if (pktPid == pid) {
                int afc = (segment[i + 3] >> 4) & 3;
                int p = i + 4;
                if (afc == 2 || afc == 3) p += (segment[p] & 0xFF) + 1;
                if (p < end) {
                    if ((b1 & 0x40) != 0 && p + 9 <= end
                            && segment[p] == 0 && segment[p + 1] == 0 && segment[p + 2] == 1) {
                        p += (segment[p + 8] & 0xFF) + 9;
                    }
                    if (p < end) {
                        int off = es.size();
                        if ((b1 & 0x40) != 0) {
                            if (pesStart >= 0) pes.add(new int[]{pesStart, off});
                            pesStart = off;
                        }
                        es.write(segment, p, end - p);
                        maps.add(new int[]{p, off, end - p});
                    }
                }
            }
            i = end;
        }

        byte[] esb = es.toByteArray();
        if (esb.length == 0) return segment;

        if (pesStart >= 0) pes.add(new int[]{pesStart, esb.length});
        ArrayList<int[]> ranges = (prm.types == 2) ? decryptPesNals(esb, pes, mat[0], mat[1], prm)
                                                   : decryptSliceNals(esb, mat[0], mat[1], prm);
        if (ranges.isEmpty()) return segment;

        byte[] out = new byte[segment.length];
        System.arraycopy(segment, 0, out, 0, segment.length);
        for (int k = 0; k < maps.size(); k++) {
            int[] mp = maps.get(k);
            int fo = mp[0];
            int eo = mp[1];
            int ln = mp[2];
            for (int r = 0; r < ranges.size(); r++) {
                int[] rg = ranges.get(r);
                int max = Math.max(rg[0], eo);
                int min = Math.min(rg[1], eo + ln);
                if (max < min) System.arraycopy(esb, max, out, fo + (max - eo), min - max);
            }
        }
        return out;
    }

    private Integer findVideoPid(byte[] segment) {
        HashMap<Integer, Integer> counts = new HashMap<Integer, Integer>();
        int i = 0;
        while (i + TS <= segment.length) {
            if (segment[i] == 0x47) {
                int pid = ((segment[i + 1] & 0x1F) << 8) | (segment[i + 2] & 0xFF);
                Integer c = counts.get(Integer.valueOf(pid));
                counts.put(Integer.valueOf(pid), Integer.valueOf(c == null ? 1 : c.intValue() + 1));
            }
            i += TS;
        }
        int bestPid = -1;
        int best = -1;
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
            int v = e.getValue().intValue();
            if (v > best) {
                best = v;
                bestPid = e.getKey().intValue();
            }
        }
        return bestPid < 0 ? null : Integer.valueOf(bestPid);
    }

    private ArrayList<int[]> decryptPesNals(byte[] es, ArrayList<int[]> pes, byte[] key, byte[] iv, Params prm) {
        ArrayList<int[]> out = new ArrayList<int[]>();
        for (int k = 0; k < pes.size(); k++) {
            int s0 = pes.get(k)[0];
            int e0 = pes.get(k)[1];
            int sc = 0;
            if (s0 + 3 < e0 && es[s0] == 0 && es[s0 + 1] == 0 && es[s0 + 2] == 0 && es[s0 + 3] == 1) sc = 4;
            else if (s0 + 2 < e0 && es[s0] == 0 && es[s0 + 1] == 0 && es[s0 + 2] == 1) sc = 3;
            if (sc == 0) continue;
            int nalStart = s0 + sc;
            if (nalStart >= e0) continue;
            int type = es[nalStart] & 0x1F;
            if (type != 1 && type != 5) continue;
            int encStart = nalStart + prm.prefix;
            if (encStart >= e0) continue;
            int avail0 = e0 - encStart - prm.trim;
            int len = avail0 <= 1 ? 0 : ((avail0 - 1) / 16) * 16;
            if (len <= 0) continue;
            cbcDecrypt(es, encStart, len, key, iv);
            out.add(new int[]{encStart, encStart + len});
        }
        return out;
    }

    private ArrayList<int[]> decryptSliceNals(byte[] es, byte[] key, byte[] iv, Params prm) {
        ArrayList<int[]> out = new ArrayList<int[]>();
        int n = es.length;
        int i = 0;
        int lastPos = -1;
        int lastLen = 0;
        while (i < n - 3) {
            boolean sc4 = es[i] == 0 && es[i + 1] == 0 && es[i + 2] == 0 && es[i + 3] == 1;
            boolean sc3 = es[i] == 0 && es[i + 1] == 0 && es[i + 2] == 1;
            if (sc4 || sc3) {
                int scLen = sc4 ? 4 : 3;
                boolean keep = true;
                if (lastPos >= 0 && prm.gap > 0 && i - (lastPos + lastLen) < prm.gap) keep = false;
                if (keep) {
                    if (lastPos >= 0) handleNal(es, lastPos + lastLen, i, key, iv, out, prm);
                    lastPos = i;
                    lastLen = scLen;
                }
                i += scLen;
                continue;
            }
            i++;
        }
        if (lastPos >= 0) handleNal(es, lastPos + lastLen, n, key, iv, out, prm);
        return out;
    }

    private void handleNal(byte[] es, int nalStart, int next, byte[] key, byte[] iv, ArrayList<int[]> out, Params prm) {
        if (nalStart >= next) return;
        int type = es[nalStart] & 0x1F;
        if (prm.types == 0) {
            if (type != 1 && type != 5) return;
        } else {
            if (type < 1 || type > 5) return;
        }
        int encStart = nalStart + prm.prefix;
        if (encStart >= next) return;
        int mode = prm.mode;
        int avail = next - encStart - prm.trim;
        if (avail <= 0) return;
        int len;
        if (mode == 1) {
            len = avail;
        } else {
            // 上游加密器的 off-by-one：最后一个 16 字节块即使刚好整块也保持明文。
            // 即实际密文长度 = ((avail - 1) / 16) * 16；写成 avail/16*16 会在
            // avail%16==0 时多解一个块，把画面最底一行宏块解坏。
            len = avail <= 1 ? 0 : ((avail - 1) / 16) * 16;
        }
        if (len <= 0) return;
        int full = (len / 16) * 16;
        if (full > 0) cbcDecrypt(es, encStart, full, key, iv);
        if (len > full) tailDecrypt(es, encStart, full, len, key, iv);
        out.add(new int[]{encStart, encStart + len});
    }

    private void cbcDecrypt(byte[] buf, int off, int len, byte[] key, byte[] iv) {
        int[] rk = decryptKeys(key);
        byte[] prev = new byte[16];
        System.arraycopy(iv, 0, prev, 0, 16);
        byte[] blk = new byte[16];
        byte[] d = new byte[16];
        for (int p = 0; p < len; p += 16) {
            int o = off + p;
            System.arraycopy(buf, o, blk, 0, 16);
            block(blk, 0, rk, d);
            for (int j = 0; j < 16; j++) buf[o + j] = (byte) (d[j] ^ prev[j]);
            System.arraycopy(blk, 0, prev, 0, 16);
        }
    }

    /** 尾部不足 16 字节：CBC 的 keystream 就是 E(前一个密文块) */
    private void tailDecrypt(byte[] buf, int off, int full, int len, byte[] key, byte[] iv) {
        int rem = len - full;
        if (rem <= 0) return;
        byte[] prev = new byte[16];
        if (full == 0) {
            System.arraycopy(iv, 0, prev, 0, 16);
        } else {
            System.arraycopy(buf, off + full - 16, prev, 0, 16);
        }
        int[] ek = encryptKeys(key);
        byte[] ks = new byte[16];
        block(prev, 0, ek, ks);
        int o = off + full;
        for (int j = 0; j < rem; j++) buf[o + j] = (byte) (buf[o + j] ^ ks[j]);
    }

    private static final java.util.concurrent.ConcurrentHashMap<String, int[]> KEY_CACHE =
            new java.util.concurrent.ConcurrentHashMap<String, int[]>();

    private int[] encryptKeys(byte[] key) {
        return keysFor(key, false);
    }

    private int[] decryptKeys(byte[] key) {
        return keysFor(key, true);
    }

    private int[] keysFor(byte[] key, boolean reverse) {
        String k = new String(key, java.nio.charset.StandardCharsets.US_ASCII) + (reverse ? "D" : "E");
        int[] r = KEY_CACHE.get(k);
        if (r != null) return r;
        r = expandKey(key, reverse);
        int[] prev = KEY_CACHE.putIfAbsent(k, r);
        return prev != null ? prev : r;
    }

    private int[] expandKey(byte[] key, boolean reverse) {
        int[] k = new int[36];
        for (int i = 0; i < 4; i++) k[i] = readInt(key, i * 4) ^ FK[i];
        for (int i = 0; i < 32; i++) {
            k[i + 4] = k[i] ^ keyTransform(k[i + 1] ^ k[i + 2] ^ k[i + 3] ^ CK[i]);
        }
        int[] rk = new int[32];
        for (int i = 0; i < 32; i++) rk[i] = reverse ? k[35 - i] : k[i + 4];
        return rk;
    }

    private static void block(byte[] in, int off, int[] rk, byte[] out) {
        int x0 = readInt(in, off);
        int x1 = readInt(in, off + 4);
        int x2 = readInt(in, off + 8);
        int x3 = readInt(in, off + 12);
        for (int i = 0; i < 32; i++) {
            int x4 = x0 ^ roundTransform(x1 ^ x2 ^ x3 ^ rk[i]);
            x0 = x1;
            x1 = x2;
            x2 = x3;
            x3 = x4;
        }
        writeInt(out, 0, x3);
        writeInt(out, 4, x2);
        writeInt(out, 8, x1);
        writeInt(out, 12, x0);
    }

    private static int roundTransform(int v) {
        int s = substitute(v);
        return rotl(s, 24) ^ (rotl(s, 2) ^ s ^ rotl(s, 10)) ^ rotl(s, 18);
    }

    private static int keyTransform(int v) {
        int s = substitute(v);
        return rotl(s, 23) ^ (rotl(s, 13) ^ s);
    }

    private static int substitute(int v) {
        return (SBOX[v & 0xFF] & 0xFF)
                | ((SBOX[(v >>> 24) & 0xFF] & 0xFF) << 24)
                | ((SBOX[(v >>> 16) & 0xFF] & 0xFF) << 16)
                | ((SBOX[(v >>> 8) & 0xFF] & 0xFF) << 8);
    }

    private static int rotl(int v, int n) {
        return (v << n) | (v >>> (32 - n));
    }

    private static int readInt(byte[] b, int o) {
        return ((b[o] & 0xFF) << 24) | ((b[o + 1] & 0xFF) << 16) | ((b[o + 2] & 0xFF) << 8) | (b[o + 3] & 0xFF);
    }

    private static void writeInt(byte[] b, int o, int v) {
        b[o] = (byte) (v >>> 24);
        b[o + 1] = (byte) (v >>> 16);
        b[o + 2] = (byte) (v >>> 8);
        b[o + 3] = (byte) v;
    }

    private static final int[] FK = {0xA3B1BAC6, 0x56AA3350, 0x677D9197, 0xB27022DC};

    private static final int[] CK = {
            0x00070E15, 0x1C232A31, 0x383F464D, 0x545B6269,
            0x70777E85, 0x8C939AA1, 0xA8AFB6BD, 0xC4CBD2D9,
            0xE0E7EEF5, 0xFC030A11, 0x181F262D, 0x343B4249,
            0x50575E65, 0x6C737A81, 0x888F969D, 0xA4ABB2B9,
            0xC0C7CED5, 0xDCE3EAF1, 0xF8FF060D, 0x141B2229,
            0x30373E45, 0x4C535A61, 0x686F767D, 0x848B9299,
            0xA0A7AEB5, 0xBCC3CAD1, 0xD8DFE6ED, 0xF4FB0209,
            0x10171E25, 0x2C333A41, 0x484F565D, 0x646B7279};

    private static final int[] SBOX = {
            214, 144, 233, 254, 204, 225, 61, 183, 22, 182, 20, 194, 40, 251, 44, 5,
            43, 103, 154, 118, 42, 190, 4, 195, 170, 68, 19, 38, 73, 134, 6, 153,
            156, 66, 80, 244, 145, 239, 152, 122, 51, 84, 11, 67, 237, 207, 172, 98,
            228, 179, 28, 169, 201, 8, 232, 149, 128, 223, 148, 250, 117, 143, 63, 166,
            71, 7, 167, 252, 243, 115, 23, 186, 131, 89, 60, 25, 230, 133, 79, 168,
            104, 107, 129, 178, 113, 100, 218, 139, 248, 235, 15, 75, 112, 86, 157, 53,
            30, 36, 14, 94, 99, 88, 209, 162, 37, 34, 124, 59, 1, 33, 120, 135,
            212, 0, 70, 87, 159, 211, 39, 82, 76, 54, 2, 231, 160, 196, 200, 158,
            234, 191, 138, 210, 64, 199, 56, 181, 163, 247, 242, 206, 249, 97, 21, 161,
            224, 174, 93, 164, 155, 52, 26, 85, 173, 147, 50, 48, 245, 140, 177, 227,
            29, 246, 226, 46, 130, 102, 202, 96, 192, 41, 35, 171, 13, 83, 78, 111,
            213, 219, 55, 69, 222, 253, 142, 47, 3, 255, 106, 114, 109, 108, 91, 81,
            141, 27, 175, 146, 187, 221, 188, 127, 17, 217, 92, 65, 31, 16, 90, 216,
            10, 193, 49, 136, 165, 205, 123, 189, 45, 116, 208, 18, 184, 229, 180, 176,
            137, 105, 151, 74, 12, 150, 119, 126, 101, 185, 241, 9, 197, 110, 198, 132,
            24, 240, 125, 236, 58, 220, 77, 32, 121, 238, 95, 62, 215, 203, 57, 72};
}
