package com.ysp.tv.ckey;

import android.os.Build;
import android.os.Process;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

/**
 * 纯 Java 版 BssIdentity（原 Kotlin 实现的等价移植）。
 * 通过 sun.misc.Unsafe 把 libckeygenerator.so .bss 里的身份槽改回官方值。
 */
public final class BssIdentity {
    private static final String TAG = "BssIdentity";
    private static final long BSS_OFFSET_ARM64 = 380288L;
    private static final long BSS_OFFSET_ARMV7 = 207984L;
    private static final String ORIG_H1 = "1341368F";
    private static final String ORIG_H2 = "C0764B5A";
    private static final String ORIG_FLAGS = "1011010";
    private static final String PKG_TV = "tencent.videolite.android.application.VideoLiteApplication";
    private static final String PKG_ORIG = "cctv.yangshipin.app.androidp";
    private static final String TAIL64 = "A7C9F7F11807FAC9FD0AB03599AF01B";
    private static final String TAIL32 = "7A7C9F7F11807FAC9FD0AB03599AF01B";

    private static final long[] SLOT_POS_ARM64 = {2304L, 6400L, 12040L, 12296L, 12808L, 12556L, 10756L, 14401L};
    private static final String[] SLOT_VAL_ARM64 = {ORIG_H1, ORIG_H1, ORIG_H2, ORIG_H2, ORIG_FLAGS, PKG_TV, PKG_ORIG, TAIL64};
    private static final long[] SLOT_POS_ARMV7 = {2816L, 6912L, 12552L, 12808L, 13320L, 13068L, 11268L, 14372L};
    private static final String[] SLOT_VAL_ARMV7 = {ORIG_H1, ORIG_H1, ORIG_H2, ORIG_H2, ORIG_FLAGS, PKG_TV, PKG_ORIG, TAIL32};

    private static volatile Object unsafe;
    private static volatile Method putByte;
    private static volatile Method getByte;
    private static volatile boolean ready;
    private static volatile Thread watchdog;

    public static final BssIdentity INSTANCE = new BssIdentity();
    public static final int $stable = 8;

    private BssIdentity() {
    }

    private static boolean is64Bit() {
        if (Build.VERSION.SDK_INT >= 23) {
            return Process.is64Bit();
        }
        String arch = System.getProperty("os.arch");
        return arch != null && arch.contains("64");
    }

    private static long bssOffset() {
        return is64Bit() ? BSS_OFFSET_ARM64 : BSS_OFFSET_ARMV7;
    }

    private static long[] slotPos() {
        return is64Bit() ? SLOT_POS_ARM64 : SLOT_POS_ARMV7;
    }

    private static String[] slotVal() {
        return is64Bit() ? SLOT_VAL_ARM64 : SLOT_VAL_ARMV7;
    }

    private static synchronized boolean initUnsafe() {
        if (ready) return unsafe != null;
        ready = true;
        try {
            Class<?> cls = Class.forName("sun.misc.Unsafe");
            Field f;
            try {
                f = cls.getDeclaredField("theUnsafe");
            } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
                f = cls.getDeclaredField("theInstance");
            }
            f.setAccessible(true);
            unsafe = f.get(null);
            putByte = cls.getMethod("putByte", long.class, byte.class);
            getByte = cls.getMethod("getByte", long.class);
            return true;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            Log.e(TAG, "Unsafe 初始化失败", t);
            return false;
        }
    }

    private static Long moduleBase() {
        try {
            BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(new File("/proc/self/maps")), StandardCharsets.UTF_8));
            try {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.contains("libckeygenerator.so") && line.contains(" 00000000 ")) {
                        int dash = line.indexOf('-');
                        if (dash <= 0) continue;
                        return Long.parseLong(line.substring(0, dash), 16);
                    }
                }
                return null;
            } finally {
                br.close();
            }
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return null;
        }
    }

    public synchronized boolean apply() {
        Object u = unsafe;
        if (u == null) {
            if (!initUnsafe()) return false;
            u = unsafe;
            if (u == null) return false;
        }
        Method put = putByte;
        if (put == null) return false;
        Long base = moduleBase();
        if (base == null) return false;
        long bss = base + bssOffset();
        try {
            long[] pos = slotPos();
            String[] val = slotVal();
            for (int k = 0; k < pos.length; k++) {
                long at = pos[k] + bss;
                String s = val[k];
                for (int i = 0; i < s.length(); i++) {
                    put.invoke(u, at + i, (byte) s.charAt(i));
                }
                put.invoke(u, at + s.length(), (byte) 0);
            }
            return verify(u, bss);
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            Log.e(TAG, "写 .bss 身份槽失败", t);
            return false;
        }
    }

    private static boolean verify(Object u, long bss) {
        try {
            Method get = getByte;
            if (get == null) return false;
            long[] pos = slotPos();
            String[] val = slotVal();
            for (int k = 0; k < pos.length; k++) {
                String s = val[k];
                for (int i = 0; i < s.length(); i++) {
                    Object b = get.invoke(u, bss + pos[k] + i);
                    if (b == null || ((Byte) b).byteValue() != s.charAt(i)) return false;
                }
            }
            return true;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return false;
        }
    }

    private static final class Watchdog implements Runnable {
        public void run() {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        INSTANCE.apply();
                    } catch (Throwable e) {
                        if (e instanceof VirtualMachineError || e instanceof ThreadDeath) throw (Error) e;
                    }
                    try {
                        Thread.sleep(60L);
                    } catch (InterruptedException ie) {
                        return;
                    }
                }
            } finally {
                synchronized (BssIdentity.class) {
                    if (watchdog == Thread.currentThread()) watchdog = null;
                }
            }
        }
    }

    public synchronized void startWatchdog() {
        if (watchdog != null && watchdog.isAlive()) return;
        Thread t = new Thread(new Watchdog(), "bss-identity-watchdog");
        t.setDaemon(true);
        t.start();
        watchdog = t;
    }
}
