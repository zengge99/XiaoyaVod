package com.tencent.qqlive.tvkplayer.vinfo.ckey.comm;

import android.util.Log;

public class VsUtils {
    public static final String dataFmStr = "yyyy-MM-dd HH:mm:ss";
    public static final String onlyDayFmStr = "yyyy-MM-dd";

    public static byte[] unzipDatas(byte[] bArr, int i) {
        if (bArr == null || i == -1) {
            return bArr;
        }
        try {
            return CompressUtil.uncompress(i, bArr);
        } catch (Throwable th) { if (th instanceof VirtualMachineError || th instanceof ThreadDeath) throw (Error) th;
            Log.e("VsUtils", "unzipDatas failed type=" + i, th);
            return null;
        }
    }

    public static byte[] zipDatas(byte[] bArr, int i) {
        if (bArr == null || i == -1) {
            return bArr;
        }
        try {
            return CompressUtil.compress(i, bArr);
        } catch (Throwable th) { if (th instanceof VirtualMachineError || th instanceof ThreadDeath) throw (Error) th;
            Log.e("VsUtils", "zipDatas failed type=" + i, th);
            return null;
        }
    }
}
