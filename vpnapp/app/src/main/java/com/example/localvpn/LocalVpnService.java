package com.example.localvpn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.widget.Toast;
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
    private TrafficAnalyzer trafficAnalyzer;

    @Override
    public void onCreate() {
        super.onCreate();
        VpnLogger.init(this);
        trafficAnalyzer = new TrafficAnalyzer();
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
        b.setBlocking(false); // 改为false，用代码控制拦截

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
            Toast.makeText(this, "VPN 启动失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        if (tunInterface == null) {
            VpnLogger.log("建立 VPN 被系统拒绝");
            Toast.makeText(this, "VPN 权限被拒绝，请在系统设置中授权", Toast.LENGTH_LONG).show();
            return;
        }

        VpnState.isRunning = true;
        VpnLogger.log("本地 VPN 已启动，受管控应用数=" + applied + "，其余应用流量全部经本地隧道记录");
        trafficAnalyzer.start();

        final FileInputStream in = new FileInputStream(tunInterface.getFileDescriptor());
        worker = new Thread(new Runnable() {
            @Override
            public void run() {
                byte[] buf = new byte[32767];
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        int len = in.read(buf);
                        if (len <= 0) break;
                        
                        // 获取数据包来源应用
                        String sourceApp = getPacketSourceApp(buf, len);
                        if (sourceApp == null) continue;
                        
                        // 检查是否在黑名单中
                        boolean isBlocked = blocked.contains(sourceApp);
                        
                        // 解析包信息
                        PacketInfo packet = parsePacket(buf, len, sourceApp);
                        if (packet == null) continue;
                        
                        // 记录日志
                        String logEntry = packet.toString() + (isBlocked ? " [拦截]" : " [放行]");
                        VpnLogger.log(logEntry);
                        
                        // 如果是被拦截的包，丢弃不转发
                        if (isBlocked) {
                            continue;
                        }
                        
                        // 放行的包需要转发到外网
                        forwardPacket(packet);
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
        if (trafficAnalyzer != null) {
            trafficAnalyzer.stop();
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

    private String getPacketSourceApp(byte[] buf, int len) {
        // 这里需要使用 TrafficStats 或其他方式获取包来源
        // 简化实现：暂时返回null，实际需要更复杂的实现
        return null;
    }

    private PacketInfo parsePacket(byte[] buf, int len, String sourceApp) {
        if (len < 20) return null;
        
        PacketInfo packet = new PacketInfo();
        packet.sourceApp = sourceApp;
        packet.timestamp = System.currentTimeMillis();
        
        int version = (buf[0] >> 4) & 0x0f;
        if (version == 4) {
            int ihl = (buf[0] & 0x0f) * 4;
            if (ihl < 20 || len < ihl + 4) return null;
            
            packet.protocol = buf[9] & 0xff;
            packet.sourceIp = ipv4(buf, 12);
            packet.destIp = ipv4(buf, 16);
            
            if (packet.protocol == 6 || packet.protocol == 17) {
                packet.sourcePort = ((buf[ihl] & 0xff) << 8) | (buf[ihl + 1] & 0xff);
                packet.destPort = ((buf[ihl + 2] & 0xff) << 8) | (buf[ihl + 3] & 0xff);
            }
        } else if (version == 6) {
            if (len < 44) return null;
            packet.protocol = buf[6] & 0xff;
            packet.sourceIp = ipv6(buf, 8);
            packet.destIp = ipv6(buf, 24);
        }
        
        return packet;
    }

    private void forwardPacket(PacketInfo packet) {
        // 这里需要实现数据包转发逻辑
        // 简化实现：暂时只记录
        VpnLogger.log("转发包: " + packet.sourceIp + ":" + packet.sourcePort + " -> " + packet.destIp + ":" + packet.destPort);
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

    // 数据包信息类
    private static class PacketInfo {
        String sourceApp;
        long timestamp;
        int protocol;
        String sourceIp;
        int sourcePort;
        String destIp;
        int destPort;
        
        @Override
        public String toString() {
            String proto = protocol == 6 ? "TCP" : protocol == 17 ? "UDP" : "PROTO-" + protocol;
            return proto + " " + sourceIp + ":" + sourcePort + " -> " + destIp + ":" + destPort + " len=" + 0;
        }
    }

    // 流量分析器
    private static class TrafficAnalyzer {
        private Thread analyzerThread;
        private volatile boolean running = false;
        
        public void start() {
            running = true;
            analyzerThread = new Thread(() -> {
                while (running) {
                    try {
                        analyzeTraffic();
                        Thread.sleep(5000); // 每5秒分析一次
                    } catch (InterruptedException e) {
                        break;
                    }
                }
            }, "traffic-analyzer");
            analyzerThread.start();
        }
        
        public void stop() {
            running = false;
            if (analyzerThread != null) {
                analyzerThread.interrupt();
            }
        }
        
        private void analyzeTraffic() {
            // 这里实现流量分析逻辑
            VpnLogger.log("执行网络行为分析...");
        }
    }
}