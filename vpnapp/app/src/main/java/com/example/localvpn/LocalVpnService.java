package com.example.localvpn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.Set;

public class LocalVpnService extends VpnService {
    public static final String ACTION_START = "com.example.localvpn.START";
    public static final String ACTION_STOP = "com.example.localvpn.STOP";
    private static final String CHANNEL_ID = "local_vpn";

    private ParcelFileDescriptor tunInterface;
    private Thread worker;

    @Override
    public void onCreate() {
        super.onCreate();
        VpnLogger.init(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;
        if (ACTION_STOP.equals(action)) {
            stopTunnel();
            stopSelf();
            return START_NOT_STICKY;
        }
        startTunnel();
        return START_STICKY;
    }

    private void ensureForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Local VPN", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
        }
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        nb.setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("Local VPN 运行中")
                .setContentText("全部应用流量正在被本地 VPN 管控与记录");
        startForeground(1001, nb.build());
    }

    private void startTunnel() {
        stopTunnel();
        try {
            ensureForeground();
        } catch (Exception ignored) {
        }

        Builder b = new Builder();
        b.setSession("LocalVpnGuard");
        b.addAddress("10.111.222.1", 32);
        b.addRoute("0.0.0.0", 0);
        b.addDnsServer("8.8.8.8");
        b.setBlocking(true);

        SharedPreferences prefs = getSharedPreferences("vpn", MODE_PRIVATE);
        Set<String> blocked = prefs.getStringSet("blocked", Collections.<String>emptySet());
        int applied = 0;
        for (String pkg : blocked) {
            try {
                b.addDisallowedApplication(pkg);
                applied++;
            } catch (Exception ignored) {
            }
        }

        try {
            tunInterface = b.establish();
        } catch (Exception e) {
            VpnLogger.log("建立 VPN 失败: " + e.getMessage());
            return;
        }
        if (tunInterface == null) {
            VpnLogger.log("建立 VPN 被系统拒绝");
            return;
        }

        VpnState.isRunning = true;
        VpnLogger.log("本地 VPN 已启动，受管控应用数=" + applied + "，其余应用流量全部经本地隧道记录");

        final FileInputStream in = new FileInputStream(tunInterface.getFileDescriptor());
        worker = new Thread(new Runnable() {
            @Override
            public void run() {
                byte[] buf = new byte[32767];
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        int len = in.read(buf);
                        if (len <= 0) break;
                        logPacket(buf, len);
                    }
                } catch (IOException e) {
                    if (VpnState.isRunning) VpnLogger.log("读取隧道中断: " + e.getMessage());
                }
            }
        }, "vpn-reader");
        worker.start();
    }

    private void stopTunnel() {
        VpnState.isRunning = false;
        if (worker != null) {
            worker.interrupt();
            worker = null;
        }
        if (tunInterface != null) {
            try {
                tunInterface.close();
            } catch (Exception ignored) {
            }
            tunInterface = null;
        }
        try {
            stopForeground(true);
        } catch (Exception ignored) {
        }
    }

    private void logPacket(byte[] buf, int len) {
        if (len < 20) return;
        int version = (buf[0] >> 4) & 0x0f;
        if (version == 4) {
            int ihl = (buf[0] & 0x0f) * 4;
            if (ihl < 20 || len < ihl + 4) return;
            int proto = buf[9] & 0xff;
            String src = ipv4(buf, 12);
            String dst = ipv4(buf, 16);
            if (proto == 6 || proto == 17) {
                int sp = ((buf[ihl] & 0xff) << 8) | (buf[ihl + 1] & 0xff);
                int dp = ((buf[ihl + 2] & 0xff) << 8) | (buf[ihl + 3] & 0xff);
                VpnLogger.log((proto == 6 ? "TCP " : "UDP ") + src + ":" + sp + " -> " + dst + ":" + dp + " len=" + len);
            } else {
                VpnLogger.log("IPv4 proto=" + proto + " " + src + " -> " + dst + " len=" + len);
            }
        } else if (version == 6) {
            if (len < 44) return;
            int next = buf[6] & 0xff;
            VpnLogger.log("IPv6 next=" + next + " " + ipv6(buf, 8) + " -> " + ipv6(buf, 24) + " len=" + len);
        }
    }

    private static String ipv4(byte[] b, int off) {
        return (b[off] & 0xff) + "." + (b[off + 1] & 0xff) + "." + (b[off + 2] & 0xff) + "." + (b[off + 3] & 0xff);
    }

    private static String ipv6(byte[] b, int off) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i += 2) {
            if (i > 0) sb.append(':');
            int v = ((b[off + i] & 0xff) << 8) | (b[off + i + 1] & 0xff);
            sb.append(Integer.toHexString(v));
        }
        return sb.toString();
    }

    @Override
    public void onDestroy() {
        stopTunnel();
        super.onDestroy();
    }
}
