package com.example.localvpn;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class VpnLogger {
    private static final long MAX_BYTES = 256 * 1024;
    private static final long KEEP_BYTES = 64 * 1024;
    private static File logFile;
    private static final SimpleDateFormat TIME = new SimpleDateFormat("HH:mm:ss", Locale.US);

    public static synchronized void init(Context context) {
        if (logFile == null) {
            logFile = new File(context.getFilesDir(), "vpn_traffic.log");
        }
    }

    public static synchronized void log(String msg) {
        if (logFile == null) return;
        String line = TIME.format(new Date()) + " " + msg + "\n";
        try {
            if (logFile.length() > MAX_BYTES) rotate();
            FileOutputStream fos = new FileOutputStream(logFile, true);
            fos.write(line.getBytes(StandardCharsets.UTF_8));
            fos.close();
        } catch (Exception ignored) {
        }
    }

    private static void rotate() {
        try {
            long len = logFile.length();
            long start = Math.max(0, len - KEEP_BYTES);
            byte[] buf = new byte[(int) (len - start)];
            RandomAccessFile raf = new RandomAccessFile(logFile, "r");
            raf.seek(start);
            raf.readFully(buf);
            raf.close();
            FileOutputStream fos = new FileOutputStream(logFile, false);
            fos.write(buf);
            fos.close();
        } catch (Exception ignored) {
        }
    }

    public static synchronized void clear() {
        if (logFile != null && logFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            logFile.delete();
        }
    }

    public static synchronized String tail(int maxLines) {
        if (logFile == null || !logFile.exists()) return "";
        try {
            RandomAccessFile raf = new RandomAccessFile(logFile, "r");
            long len = raf.length();
            long start = Math.max(0, len - 64 * 1024);
            byte[] buf = new byte[(int) (len - start)];
            raf.seek(start);
            raf.readFully(buf);
            raf.close();
            String all = new String(buf, StandardCharsets.UTF_8);
            String[] lines = all.split("\n");
            int from = Math.max(0, lines.length - maxLines);
            StringBuilder sb = new StringBuilder();
            for (int i = from; i < lines.length; i++) {
                if (lines[i].isEmpty()) continue;
                sb.append(lines[i]).append("\n");
            }
            return sb.toString();
        } catch (Exception e) {
            return "读取日志失败: " + e.getMessage();
        }
    }
}
