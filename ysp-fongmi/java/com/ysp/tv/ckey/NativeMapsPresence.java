package com.ysp.tv.ckey;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;

/**
 * 纯 Java 版 NativeMapsPresence（原 Kotlin 实现的等价移植）。
 * 预映射两个 so 并预热 comm 类，让 native 侧的 /proc/self/maps 检查通过。
 */
public final class NativeMapsPresence {
    private static final String TAG = "MapsPresence";
    private static final String COMM = "com.tencent.qqlive.tvkplayer.vinfo.ckey.comm.";
    private static final String[] TARGETS = {"libTPCore-master.so", "libDownloadProxy.so"};
    private static final String[] COMM_CLASSES = {"ChallengeUtil", "AESUtil", "RSASignature"};

    private static final List<MappedByteBuffer> held = new ArrayList<MappedByteBuffer>();
    private static volatile boolean done;
    private static volatile String diag = "n/a";

    public static final NativeMapsPresence INSTANCE = new NativeMapsPresence();
    public static final int $stable = 8;

    private NativeMapsPresence() {
    }

    public String getDiag() {
        return diag;
    }

    private static int mapsHit() {
        try {
            byte[] data = readAll(new File("/proc/self/maps"));
            String text = new String(data, java.nio.charset.StandardCharsets.UTF_8);
            int n = 0;
            for (String t : TARGETS) {
                if (text.contains(t)) n++;
            }
            return n;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return -1;
        }
    }

    private static byte[] readAll(File f) throws Exception {
        RandomAccessFile raf = new RandomAccessFile(f, "r");
        try {
            long len = raf.length();
            byte[] buf = new byte[(int) len];
            raf.readFully(buf);
            return buf;
        } finally {
            raf.close();
        }
    }

    private static int classesLoadable() {
        int n = 0;
        for (String c : COMM_CLASSES) {
            try {
                Class.forName(COMM + c);
                n++;
            } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;
            }
        }
        return n;
    }

    public synchronized void ensure(Context context) {
        if (done) return;
        done = true;
        String dir = context.getApplicationInfo().nativeLibraryDir;
        for (String name : TARGETS) {
            File f = new File(dir, name);
            if (!f.exists()) {
                Log.w(TAG, "缺文件: " + f.getAbsolutePath() + "（检查 extractNativeLibs=true 与 abi）");
                continue;
            }
            try {
                MappedByteBuffer map = new RandomAccessFile(f, "r").getChannel()
                        .map(FileChannel.MapMode.READ_ONLY, 0L, f.length());
                map.load();
                held.add(map);
                Log.i(TAG, "mapped " + name + " len=" + f.length());
            } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
                Log.e(TAG, "map " + name + " failed", t);
            }
        }
        for (String c : COMM_CLASSES) {
            try {
                Class.forName(COMM + c);
            } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
                Log.w(TAG, "preload " + c + " failed", t);
            }
        }
        diag = "map=" + held.size() + " hit=" + mapsHit() + " cls=" + classesLoadable();
        Log.i(TAG, diag);
    }
}
