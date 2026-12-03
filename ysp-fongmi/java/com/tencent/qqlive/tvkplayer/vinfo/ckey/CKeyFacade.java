package com.tencent.qqlive.tvkplayer.vinfo.ckey;

import android.content.Context;
import android.util.Log;
import java.nio.charset.StandardCharsets;

public class CKeyFacade {
    public static String mAppKey = "";
    public static String mBeaconID = "";
    public static String mBsGuid = "";
    public static Context mContext = null;
    public static String mExtInfo = "";
    public static String mGuid = "";
    public static String mJarVersion = "V1.0.031";
    public static String mOmgID = "";
    public static String mOpenID = "";
    public static String mPkgName = "";
    public static String mPlatform = "";
    public static String mSdtfrom = "";
    public static String mSoVersion = "";
    public static String mUin = "";
    public static String mVsKey = "";
    public static String mVuid = "";
    public static String strSoName = "ckeygenerator";

    public static native byte[] GenCKey(long j, int i, String str, String str2, String str3, String str4, String str5, String str6, int[] iArr, int i2, String str7, String str8);

    public static native String getCKeyVersion();

    public native void CkeyMoudleInit(String str, String str2, String str3, Context context);

    public static String getCKey(String str, long j, String str2, String str3, String str4, String str5, int[] iArr, int i, String str6) {
        try {
            mBsGuid = str;
            return new String(GenCKey(j, Integer.parseInt(str4), str3, str2, getfd(str5), mVsKey, str, mGuid, iArr, i, str6, ""), StandardCharsets.UTF_8);
        } catch (Throwable th) { if (th instanceof VirtualMachineError || th instanceof ThreadDeath) throw (Error) th;
            Log.e("CKeyFacade", "getCKey failed", th);
            return "";
        }
    }

    private static String getfd(String str) {
        if (str == null || str.length() <= 2) {
            return "ffff";
        }
        char[] charArray = str.substring(1).toCharArray();
        for (int i = 0; i < charArray.length; i++) {
            charArray[i] = (char) (charArray[i] + '1' + i + i);
        }
        return new String(charArray);
    }
}
