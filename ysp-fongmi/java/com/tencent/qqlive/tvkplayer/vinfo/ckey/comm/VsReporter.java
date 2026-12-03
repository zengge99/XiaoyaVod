package com.tencent.qqlive.tvkplayer.vinfo.ckey.comm;

import android.content.Context;
import android.util.Log;

public class VsReporter {
    private static final String TAG = "VsReporter";

    public static void reportChallenge(Context context, String str, String str2, String str3, String str4, String str5) {
        Log.d(TAG, "reportChallenge sLog=" + str + " sResult=" + str2 + " sType=" + str5);
    }

    public static void reportRevoi(Context context, String str, String str2, String str3, String str4, String str5) {
        Log.d(TAG, "reportRevoi sLog=" + str + " sResult=" + str2 + " sType=" + str5);
    }

    public static void reportRegisterEst(Context context, Integer num, String str, String str2) {
        Log.d(TAG, "reportRegisterEst code=" + num);
    }
}
