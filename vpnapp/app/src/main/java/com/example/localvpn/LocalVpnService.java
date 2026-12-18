package com.example.localvpn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.Socket;
import java.util.Collections;
import java.util.Set;

public class LocalVpnService extends VpnService {
    public static final String ACTION_START = "com.example.localvpn.START";
    public static final String ACTION_STOP = "com.example.localvpn.STOP";
    private static final String CHANNEL_ID = "local_vpn";

    private ParcelFileDescriptor tunInterface;
    private Thread worker;
    private Thread forwarder;
    private TrafficAnalyzer trafficAnalyzer;
    
    // 黑名单应用
    private Set<String> blockedApps;
    private SharedPreferences prefs;

    @Override
    public void onCreate() {
        super.onCreate();
        VpnLogger.init(this);
        trafficAnalyzer = new TrafficAnalyzer();
        prefs = getSharedPreferences("vpn", MODE_PRIVATE);
        blockedApps = prefs.getStringSet("blocked", Collections.<String>emptySet());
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
        b.setBlocking(false); // 用代码控制拦截

        // 读取黑名单
        blockedApps = prefs.getStringSet("blocked", Collections.<String>emptySet());
        int applied = 0;
        for (String pkg : blockedApps) {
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

        // 启动数据包读取线程
        final FileInputStream in = new FileInputStream(tunInterface.getFileDescriptor());
        worker = new Thread(() -> {
            byte[] buf = new byte[32767];
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    int len = in.read(buf);
                    if (len <= 0) break;
                    
                    // 处理数据包
                    processPacket(buf, len);
                }
            } catch (IOException e) {
                if (VpnState.isRunning) VpnLogger.log("读取隧道中断: " + e.getMessage());
            }
        }, "vpn-reader");
        worker.start();

        // 启动数据包转发线程
        forwarder = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    forwardPackets();
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    break;
                }
            }
        }, "packet-forwarder");
        forwarder.start();
    }

    private void stopTunnel() {
        VpnState.isRunning = false;
        if (worker != null) {
            worker.interrupt();
            worker = null;
        }
        if (forwarder != null) {
            forwarder.interrupt();
            forwarder = null;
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

    // 处理接收到的数据包
    private void processPacket(byte[] buf, int len) {
        if (len < 20) return;
        
        int version = (buf[0] >> 4) & 0x0f;
        if (version == 4) {
            int ihl = (buf[0] & 0x0f) * 4;
            if (ihl < 20 || len < ihl + 4) return;
            
            int proto = buf[9] & 0xff;
            String srcIp = ipv4(buf, 12);
            String dstIp = ipv4(buf, 16);
            
            if (proto == 6 || proto == 17) {
                int srcPort = ((buf[ihl] & 0xff) << 8) | (buf[ihl + 1] & 0xff);
                int dstPort = ((buf[ihl + 2] & 0xff) << 8) | (buf[ihl + 3] & 0xff);
                
                // 检查是否为黑名单应用
                boolean isBlocked = isBlockedApp(srcIp, srcPort, dstIp, dstPort);
                
                // 记录日志
                String protoStr = proto == 6 ? "TCP" : "UDP";
                String logEntry = protoStr + " " + srcIp + ":" + srcPort + " -> " + dstIp + ":" + dstPort + " len=" + len;
                if (isBlocked) {
                    logEntry += " [拦截]";
                    VpnLogger.log(logEntry);
                    return; // 拦截的包不转发
                } else {
                    logEntry += " [放行]";
                    VpnLogger.log(logEntry);
                }
                
                // 将放行的包加入转发队列
                forwardQueue.offer(new PacketInfo(buf, len, srcIp, srcPort, dstIp, dstPort, proto));
            }
        } else if (version == 6) {
            // IPv6 处理
            if (len < 44) return;
            int proto = buf[6] & 0xff;
            String srcIp = ipv6(buf, 8);
            String dstIp = ipv6(buf, 24);
            
            if (proto == 6 || proto == 17) {
                int srcPort = ((buf[40] & 0xff) << 8) | (buf[41] & 0xff);
                int dstPort = ((buf[42] & 0xff) << 8) | (buf[43] & 0xff);
                
                boolean isBlocked = isBlockedApp(srcIp, srcPort, dstIp, dstPort);
                
                String protoStr = proto == 6 ? "TCP" : "UDP";
                String logEntry = protoStr + " " + srcIp + ":" + srcPort + " -> " + dstIp + ":" + dstPort + " len=" + len;
                if (isBlocked) {
                    logEntry += " [拦截]";
                    VpnLogger.log(logEntry);
                    return;
                } else {
                    logEntry += " [放行]";
                    VpnLogger.log(logEntry);
                }
                
                forwardQueue.offer(new PacketInfo(buf, len, srcIp, srcPort, dstIp, dstPort, proto));
            }
        }
    }

    // 检查是否为黑名单应用
    private boolean isBlockedApp(String srcIp, int srcPort, String dstIp, int dstPort) {
        // 简化实现：检查目标IP是否在黑名单中
        // 实际实现需要通过TrafficStats或其他方式获取应用UID
        return blockedApps.contains(dstIp); // 临时实现
    }

    // 转发队列
    private final java.util.concurrent.ConcurrentLinkedQueue<PacketInfo> forwardQueue = new java.util.concurrent.ConcurrentLinkedQueue<>();

    // 转发数据包
    private void forwardPackets() {
        PacketInfo packet = forwardQueue.poll();
        if (packet != null) {
            forwardPacket(packet);
        }
    }

    // 转发单个数据包
    private void forwardPacket(PacketInfo packet) {
        try {
            if (packet.protocol == 6) {
                // TCP 转发
                Socket socket = new Socket(packet.destIp, packet.destPort);
                socket.getOutputStream().write(packet.data, 0, packet.length);
                socket.close();
            } else if (packet.protocol == 17) {
                // UDP 转发
                DatagramSocket socket = new DatagramSocket();
                DatagramPacket dp = new DatagramPacket(packet.data, packet.length, 
                    InetAddress.getByName(packet.destIp), packet.destPort);
                socket.send(dp);
                socket.close();
            }
        } catch (Exception e) {
            VpnLogger.log("转发数据包失败: " + e.getMessage());
        }
    }

    // 恢复隧道（网络状态变化时调用）
    public static void restoreTunnel() {
        // 这里可以添加恢复隧道的逻辑
        VpnLogger.log("恢复VPN隧道");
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

    // 数据包信息
    private static class PacketInfo {
        byte[] data;
        int length;
        String sourceIp;
        int sourcePort;
        String destIp;
        int destPort;
        int protocol;
        
        public PacketInfo(byte[] data, int length, String sourceIp, int sourcePort, 
                         String destIp, int destPort, int protocol) {
            this.data = data;
            this.length = length;
            this.sourceIp = sourceIp;
            this.sourcePort = sourcePort;
            this.destIp = destIp;
            this.destPort = destPort;
            this.protocol = protocol;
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
                        Thread.sleep(5000);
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
            // 实现流量分析逻辑
            VpnLogger.log("执行网络行为分析...");
        }
    }
}