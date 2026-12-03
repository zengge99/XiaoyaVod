package com.tencent.qqlive.tvkplayer.vinfo.ckey;

import java.io.ByteArrayOutputStream;
import java.util.Random;

/**
 * 纯 Java 版 GuardCodec（原 Kotlin 实现的等价移植）。
 * 对外 API 与原类保持一致：INSTANCE / encode / encodeFixed / encodeWith。
 */
public final class GuardCodec {
    public static final GuardCodec INSTANCE = new GuardCodec();
    public static final int $stable = 8;

    private static final byte[] MASK = {-77, -55, 83, -96, 105, 19, -83, 77};

    private GuardCodec() {
    }

    private static long u32(long v) {
        return v & 0xFFFFFFFFL;
    }

    private static long[] encryptWords(long l0, long r0) {
        long j = l0 & 0xFFFFFFFFL;
        long j2 = r0 & 0xFFFFFFFFL;
        long u32 = u32(0x9E3779B9L);
        for (int i = 0; i < 16; i++) {
            j = u32(j + ((u32((16 * j2) + 286113473) ^ u32(j2 + u32)) ^ u32((j2 >> 5) + 203679698)));
            j2 = u32(j2 + ((u32((16 * j) - 446030675) ^ u32(u32 + j)) ^ u32((j >> 5) + 1762979611)));
            u32 = u32(u32 - 1640531527L);
        }
        return new long[]{j, j2};
    }

    private static byte[] encryptBlock(byte[] block) {
        long[] w = encryptWords(beU32(block, 0), beU32(block, 4));
        byte[] out = new byte[8];
        putBeU32(out, 0, w[0]);
        putBeU32(out, 4, w[1]);
        return out;
    }

    private static long beU32(byte[] b, int off) {
        return (b[off + 3] & 255) | ((b[off] & 255) << 24) | ((b[off + 1] & 255) << 16) | ((b[off + 2] & 255) << 8);
    }

    private static void putBeU32(byte[] b, int off, long v) {
        b[off] = (byte) ((v >> 24) & 255);
        b[off + 1] = (byte) ((v >> 16) & 255);
        b[off + 2] = (byte) ((v >> 8) & 255);
        b[off + 3] = (byte) (v & 255);
    }

    private static long hash131(byte[] data) {
        long j = 0;
        for (byte b : data) {
            j = u32((b & 255) + (131 * j));
        }
        return j & 0x7FFFFFFFL;
    }

    private static byte[] tail5(String s) {
        byte[] bytes = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (bytes.length <= 5) return bytes;
        byte[] out = new byte[5];
        System.arraycopy(bytes, bytes.length - 5, out, 0, 5);
        return out;
    }

    private static byte[] buildFrame(long ts, String androidId, String key1, String key2, String challenge) {
        byte[][] parts = new byte[][]{tail5(androidId), tail5(key1), tail5(key2),
                challenge.getBytes(java.nio.charset.StandardCharsets.UTF_8)};
        ByteArrayOutputStreamBE be = new ByteArrayOutputStreamBE();
        be.u32(ts);
        for (byte[] part : parts) {
            be.u16(part.length);
            be.bytes(part);
        }
        byte[] inner = be.toByteArray();
        ByteArrayOutputStreamBE outer = new ByteArrayOutputStreamBE();
        outer.u16(inner.length);
        outer.bytes(inner);
        return outer.toByteArray();
    }

    public String encode(long ts, String androidId, String key1, String key2, String challenge, Random rng) {
        byte[] frame = buildFrame(ts, androidId, key1, key2, challenge);
        int pad = (8 - ((frame.length + 2) % 8)) % 8;
        int n = pad + 3;
        byte[] rnd = new byte[n];
        for (int i = 0; i < n; i++) {
            rnd[i] = (byte) rng.nextInt(256);
        }
        return encodeWith(frame, pad, rnd);
    }

    public String encodeFixed(long ts, String androidId, String key1, String key2, String challenge, int fill) {
        byte[] frame = buildFrame(ts, androidId, key1, key2, challenge);
        int pad = (8 - ((frame.length + 2) % 8)) % 8;
        int n = pad + 3;
        byte[] rnd = new byte[n];
        for (int i = 0; i < n; i++) {
            rnd[i] = (byte) (fill & 255);
        }
        return encodeWith(frame, pad, rnd);
    }

    public String encodeWith(byte[] frame, int pad, byte[] rnd) {
        ByteArrayOutputStreamBE be = new ByteArrayOutputStreamBE();
        be.m1byte(pad | (rnd[0] & 248));
        for (int i = 1; i < rnd.length; i++) {
            be.m1byte(rnd[i]);
        }
        be.bytes(frame);
        byte[] data = be.toByteArray();
        int need = data.length % 8 == 0 ? 8 : 8 - (data.length % 8);
        byte[] plus = new byte[data.length + need];
        System.arraycopy(data, 0, plus, 0, data.length);

        ByteArrayOutputStreamBE enc = new ByteArrayOutputStreamBE();
        byte[] k1 = new byte[8];
        byte[] k2 = new byte[8];
        for (int off = 0; off < plus.length; off += 8) {
            byte[] block = new byte[8];
            for (int i = 0; i < 8; i++) {
                block[i] = (byte) (plus[off + i] ^ k1[i]);
            }
            byte[] e = encryptBlock(block);
            byte[] o = new byte[8];
            for (int i = 0; i < 8; i++) {
                o[i] = (byte) (e[i] ^ k2[i]);
            }
            enc.bytes(o);
            k1 = o;
            k2 = block;
        }
        byte[] body = enc.toByteArray();
        byte[] hash = new byte[4];
        putBeU32(hash, 0, hash131(frame));
        byte[] all = new byte[body.length + 4];
        System.arraycopy(body, 0, all, 0, body.length);
        System.arraycopy(hash, 0, all, body.length, 4);
        StringBuilder sb = new StringBuilder(all.length * 2);
        for (int i = 0; i < all.length; i++) {
            int v = (all[i] ^ MASK[i & 7]) & 255;
            sb.append(Character.toUpperCase(Character.forDigit(v >> 4, 16)));
            sb.append(Character.toUpperCase(Character.forDigit(v & 15, 16)));
        }
        return sb.toString();
    }

    private static final class ByteArrayOutputStreamBE {
        private final ByteArrayOutputStream buf = new ByteArrayOutputStream();

        void m1byte(int v) {
            buf.write(v & 255);
        }

        void u16(int v) {
            buf.write((v >> 8) & 255);
            buf.write(v & 255);
        }

        void u32(long v) {
            buf.write((int) ((v >> 24) & 255));
            buf.write((int) ((v >> 16) & 255));
            buf.write((int) ((v >> 8) & 255));
            buf.write((int) (v & 255));
        }

        void bytes(byte[] b) {
            buf.write(b, 0, b.length);
        }

        byte[] toByteArray() {
            return buf.toByteArray();
        }
    }
}
