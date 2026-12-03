package com.ysp.svc;

import java.io.*;
import java.net.*;

public class NetBridge {
    public static String get(String url) {
        HttpURLConnection c = null;
        InputStream is = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestProperty("User-Agent", "qqlive");
            c.setConnectTimeout(12000);
            c.setReadTimeout(12000);
            int code = c.getResponseCode();
            is = code < 400 ? c.getInputStream() : c.getErrorStream();
            if (is == null) return code + "|";
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) != -1) b.write(buf, 0, n);
            return code + "|" + new String(b.toByteArray(), "UTF-8");
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return "ERR|" + t;
        } finally {
            if (is != null) { try { is.close(); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
            if (c != null) { try { c.disconnect(); } catch (Throwable ignore) { if (ignore instanceof VirtualMachineError || ignore instanceof ThreadDeath) throw (Error) ignore;} }
        }
    }
}
