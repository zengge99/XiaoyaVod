package com.ysp.tv.ckey;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.tencent.qqlive.tvkplayer.vinfo.ckey.CKeyFacade;
import com.tencent.qqlive.tvkplayer.vinfo.ckey.CKeyGuard;
import com.ysp.tv.FakeContext;

import java.util.UUID;

/**
 * 纯 Java 版 CKey（原 Kotlin 实现的等价移植）。
 * 注意：类名/包名保持不变，CKeyFacade/CKeyGuard 的 native 绑定依赖它设置的静态字段。
 */
public final class CKey {
    public static final int $stable = 8;
    public static final int PLATFORM = 4330303;
    public static final String APP_VER = "V8.26.1034.0171";
    public static final String SDTFROM = "v5028";

    private static final String PREFS = "ysp_identity";
    private static final String STA_GUID_KEY = "sta_guid";
    private static final String DEVICE_GUID_KEY = "device_guid";
    private static final String DEFAULT_STA_GUID = "c47863009da419d9a6ffe33fca9858b7";
    private static final String DEFAULT_DEVICE_GUID = "9bf306ee-033e-4382-8d3e-d5211a579238";
    private static final String VSKEY = "009DF0A7B3CAEF867BF84AC4FAF092CCA3D302A8467C451604C53A0691DA6CA9DFE6C44FB39195BDBC5484AB5CDA4AC0DB336340F3294F8A1FA1F1A688D99328C6D4FA7BAE387B575E76439B81B8AF364AD54F14";

    private static final int[] FLAGS = {0, 0, 0};
    private static final int[] DLNA_FLAGS = {1, 0, 0};

    private static volatile Context appContext;
    private static volatile boolean inited;
    private static volatile boolean nativeInited;
    private static volatile int lastCKeyLen;
    private static volatile String loadError;
    private static volatile String staGuid = DEFAULT_STA_GUID;
    private static volatile String deviceGuid = DEFAULT_DEVICE_GUID;

    public static final CKey INSTANCE = new CKey();

    private CKey() {
    }

    public int[] getDLNA_FLAGS() {
        return DLNA_FLAGS;
    }

    public String getGUID() {
        return staGuid;
    }

    public String getDEVICE_GUID() {
        return deviceGuid;
    }

    public boolean getLoaded() {
        return true;
    }

    public String getStatus() {
        return "cKey 引擎就绪";
    }

    public void reset() {
        inited = false;
    }

    public void init(Context context) {
        Context wrapped = new FakeContext(context);
        if (!getLoaded() || inited) return;
        try {
            Context app = wrapped.getApplicationContext();
            appContext = app;
            SharedPreferences prefs = wrapped.getSharedPreferences(PREFS, 0);

            String sta = prefs.getString(STA_GUID_KEY, null);
            if (sta == null || sta.trim().isEmpty()) {
                sta = UUID.randomUUID().toString().replace("-", "");
                prefs.edit().putString(STA_GUID_KEY, sta).apply();
            }
            staGuid = sta;

            String dev = prefs.getString(DEVICE_GUID_KEY, null);
            if (dev == null || dev.trim().isEmpty()) {
                dev = UUID.randomUUID().toString();
                prefs.edit().putString(DEVICE_GUID_KEY, dev).apply();
            }
            deviceGuid = dev;

            CKeyFacade.mBsGuid = staGuid;
            CKeyFacade.mGuid = deviceGuid;
            CKeyFacade.mVsKey = VSKEY;
            CKeyFacade.mPlatform = "4330303";
            CKeyFacade.mSdtfrom = SDTFROM;
            CKeyFacade.mPkgName = "com.cctv.yangshipin.app.androidp";
            CKeyFacade.mBeaconID = staGuid;
            CKeyFacade.mContext = app;

            if (!nativeInited) {
                NativeMapsPresence.INSTANCE.ensure(wrapped);
                CKeyGuard.INSTANCE.init(wrapped, versionName(wrapped));
                new CKeyFacade().CkeyMoudleInit(staGuid, deviceGuid, VSKEY, app);
                nativeInited = true;
            }
            inited = true;
            BssIdentity.INSTANCE.startWatchdog();

            String ver;
            try {
                ver = CKeyFacade.getCKeyVersion();
            } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
                ver = null;
            }
            Log.i("CKey", "CkeyMoudleInit ok, version=" + ver);
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            loadError = String.valueOf(t);
            Log.e("CKey", "CkeyMoudleInit failed", t);
        }
    }

    private String versionName(Context context) {
        try {
            String v = context.getPackageManager()
                    .getPackageInfo("com.cctv.yangshipin.app.androidp", 0).versionName;
            return v == null ? "" : v;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return "";
        }
    }

    public int getLastCKeyLen() {
        return lastCKeyLen;
    }

    public String generate(long fntick, String vid) {
        return generate(fntick, vid, FLAGS);
    }

    public synchronized String generate(long fntick, String vid, int[] flags) {
        if (vid == null) throw new NullPointerException("vid");
        if (flags == null) throw new NullPointerException("flags");
        if (!getLoaded()) return "";
        for (int i = 0; i < 12; i++) {
            String r = call(fntick, vid, flags);
            lastCKeyLen = r.length();
            if (r.length() >= 400) {
                Log.i("CKey", "GenCKey length=" + r.length());
                return r;
            }
            if (i == 11) {
                Log.e("CKey", "GenCKey short result len=" + r.length());
                return r;
            }
            try {
                Thread.sleep(250L);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return r;
            }
        }
        return "";
    }

    private String call(long fntick, String vid, int[] flags) {
        try {
            Log.i("CKey", "BssIdentity apply=" + BssIdentity.INSTANCE.apply());
            return CKeyFacade.getCKey(getGUID(), fntick, vid, APP_VER, "4330303", SDTFROM, flags, flags.length, guard());
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            Log.e("CKey", "getCKey failed", t);
            return "";
        }
    }

    private String guard() {
        try {
            Context c = appContext;
            if (c == null) return "";
            String g = CKeyGuard.INSTANCE.genGuard(c, APP_VER);
            return g == null ? "" : g;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return "";
        }
    }

    public String revoi(String code) {
        if (code == null || code.length() == 0) return "";
        Context c = appContext;
        if (c == null) return "";
        try {
            String r = CKeyGuard.INSTANCE.getRevoi(c, code);
            return r == null ? "" : r;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return "";
        }
    }

    public String estId() {
        Context c = appContext;
        if (c == null) return "";
        try {
            String r = CKeyGuard.INSTANCE.estId(c);
            return r == null ? "" : r;
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return "";
        }
    }
}
