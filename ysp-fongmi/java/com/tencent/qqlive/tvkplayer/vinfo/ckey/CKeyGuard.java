package com.tencent.qqlive.tvkplayer.vinfo.ckey;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;
import java.util.zip.GZIPOutputStream;

/**
 * 纯 Java 版 CKeyGuard（原 Kotlin 实现的等价移植）。
 * native 方法名/签名必须与 libckguard.so 的 JNI 符号一一对应，不能改。
 */
public final class CKeyGuard {
    private static final String ORIG_PKG = "com.cctv.yangshipin.app.androidp";
    private static final String TAG = "CKeyGuard";
    private static volatile boolean inited;
    private static volatile int lastGuardLen = -1;
    private static volatile GuardMode mode = GuardMode.SYNTH_ORIG;
    private static volatile String lastGuardInfo = "";
    public static final CKeyGuard INSTANCE = new CKeyGuard();
    public static final int $stable = 8;

    private static final Random RNG = new Random();

    private native int registerEstId(String versionName, String deviceId, byte[] gzip, String estPath);

    private native byte[] sGuard(Context context, long timeSec, String androidId, String appVer);

    private native void sGuardInit(Context context, String androidId, String extra);

    private native String sRevoi(Context context, String str);

    private native String sVersion();

    private CKeyGuard() {
    }

    public String getRevoi(Context context, String str) {
        if (str == null) return "";
        try {
            String r = sRevoi(context, str);
            return r == null ? "" : r;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return "";
        }
    }

    public int getLastGuardLen() {
        return lastGuardLen;
    }

    public String getStatus() {
        return !inited ? "guard 未初始化" : "guard 就绪";
    }

    public void init(Context context, String versionName) {
        Context app = context.getApplicationContext();
        try {
            sGuardInit(app, "ffff", versionName);
            inited = true;
            String v;
            try {
                v = sVersion();
            } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
                v = null;
            }
            Log.i(TAG, "sGuardInit ok, version=" + v);
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            Log.e(TAG, "sGuardInit failed", t);
        }
        registerEst(app, versionName);
    }

    private void registerEst(Context context, String versionName) {
        try {
            File est = new File(context.getFilesDir(), "est");
            if (est.exists()) {
                String cur = readText(est).trim();
                if (cur.length() >= 8) {
                    Log.i(TAG, "est 已存在，跳过 registerEst");
                    return;
                }
                Log.w(TAG, "est 内容异常 len=" + cur.length() + "，重新注册");
                if (!est.delete()) Log.w(TAG, "删除异常 est 失败");
            }
            byte[] plain = deviceInfo(context).getBytes(StandardCharsets.UTF_8);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            GZIPOutputStream gz = new GZIPOutputStream(bos);
            gz.write(plain);
            gz.close();
            byte[] gzipped = bos.toByteArray();
            FileOutputStream fos = new FileOutputStream(new File(context.getFilesDir(), "estInfoGzip"));
            try {
                fos.write(gzipped);
            } finally {
                fos.close();
            }
            int code = registerEstId(versionName, "", gzipped, est.getAbsolutePath());
            String got = est.exists() ? readText(est).trim() : "";
            Log.i(TAG, "registerEstId code=" + code + " est=" + est.exists() + " len=" + got.length());
            if (got.length() < 8) {
                Log.e(TAG, "registerEst 产物异常 len=" + got.length() + "，下次重试");
                if (est.exists()) est.delete();
            } else {
                Log.i(TAG, "est=" + take(got, 20) + "…");
            }
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            Log.e(TAG, "registerEst failed", t);
        }
    }

    private static String readText(File f) {
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8));
            try {
                StringBuilder sb = new StringBuilder();
                char[] buf = new char[4096];
                int n;
                while ((n = br.read(buf)) > 0) sb.append(buf, 0, n);
                return sb.toString();
            } finally {
                br.close();
            }
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return "";
        }
    }

    private static String take(String s, int n) {
        if (s == null) return "";
        return s.length() <= n ? s : s.substring(0, n);
    }

    public String estId(Context context) {
        try {
            File f = new File(context.getFilesDir(), "est");
            if (!f.exists()) return "";
            String text = readText(f);
            String[] parts = text.split("\r\n");
            return parts.length > 0 ? parts[0].trim() : "";
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return "";
        }
    }

    private String deviceInfo(Context context) {
        String tz = String.valueOf(TimeZone.getDefault().getID());
        String ua = System.getProperty("http.agent");
        if (ua == null) ua = "";
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        String mem;
        try {
            ActivityManager am = (ActivityManager) context.getSystemService("activity");
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            mem = String.format(Locale.US, "%.2f GB", mi.totalMem / 1.073741824E9d);
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            mem = "";
        }
        JSONObject o = new JSONObject();
        try {
            o.put("k71", "[" + tz + "]");
            o.put("k70", ua);
            o.put("k73", String.valueOf(Build.VERSION.SDK_INT));
            o.put("k72", "[" + dm.density + "," + dm.widthPixels + "," + dm.heightPixels + "]");
            o.put("k31", "a=-1&b=-1&c=0&s=0");
            o.put("k75", String.valueOf(System.currentTimeMillis()));
            o.put("k30", "0");
            o.put("k74", "48");
            o.put("k33", "B14=17506&q=610532474");
            o.put("k77", mem);
            o.put("k32", "d=1&e=1&f=1567542329&g=ABSENT,ABSENT&h=&i=&r=&j=&k=&t=wlan0&l=0&m="
                    + (System.currentTimeMillis() / 1000L) + "&n=0&u=13&v=");
        } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;
        }
        return o.toString();
    }

    public static final class GuardMode {
        public static final GuardMode NATIVE = new GuardMode("NATIVE");
        public static final GuardMode SYNTH_TV = new GuardMode("SYNTH_TV");
        public static final GuardMode SYNTH_ORIG = new GuardMode("SYNTH_ORIG");
        private final String label;

        private GuardMode(String label) {
            this.label = label;
        }

        public String toString() {
            return label;
        }
    }

    public GuardMode getMode() {
        return mode;
    }

    public void setMode(GuardMode guardMode) {
        if (guardMode == null) throw new NullPointerException("guardMode");
        mode = guardMode;
    }

    public String getLastGuardInfo() {
        return lastGuardInfo;
    }

    public String genGuard(Context context, String appVer) {
        long now = System.currentTimeMillis() / 1000L;
        String androidId = androidId(context);
        try {
            String nativeGuard = "";
            try {
                byte[] ng = sGuard(context.getApplicationContext(), now, androidId, appVer);
                nativeGuard = ng == null ? "" : new String(ng, StandardCharsets.UTF_8);
            } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
                Log.w(TAG, "sGuard 调用失败，使用合成路径", t);
            }
            String out;
            if (mode == GuardMode.NATIVE && nativeGuard.length() > 0) {
                out = nativeGuard;
            } else if (mode == GuardMode.SYNTH_TV) {
                out = GuardCodec.INSTANCE.encode(now, androidId, tvKey1(context), ORIG_PKG, "1100", RNG);
            } else {
                out = GuardCodec.INSTANCE.encode(now, "", ORIG_PKG, ORIG_PKG, "1100", RNG);
            }
            lastGuardLen = out.length();
            lastGuardInfo = mode + " native=" + nativeGuard.length() + " out=" + out.length();
            Log.i(TAG, "genGuard mode=" + mode + " nativeLen=" + nativeGuard.length() + " outLen=" + out.length() + " head=" + take(out, 6));
            return out;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            Log.e(TAG, "genGuard failed", t);
            return "";
        }
    }

    private static String tvKey1(Context context) {
        return ORIG_PKG;
    }

    private static String androidId(Context context) {
        try {
            String v = Settings.Secure.getString(context.getContentResolver(), "android_id");
            return v == null ? "" : v;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return "";
        }
    }
}
