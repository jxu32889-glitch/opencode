package com.example.androidvirtual;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiManager;
import android.util.Log;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.List;

public class NetworkManager {

    private static final String TAG = "NetworkManager";
    private final Context context;
    private final File networkDir;
    private final SystemTools systemTools;
    
    public NetworkManager(Context context) {
        this.context = context;
        this.networkDir = new File(context.getFilesDir(), "network");
        this.systemTools = new SystemTools(context);
        ensureNetworkDirExists();
    }
    
    private void ensureNetworkDirExists() {
        if (!networkDir.exists()) {
            networkDir.mkdirs();
        }
    }
    
    public boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = 
            (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
        return false;
    }
    
    public String getIpAddress() {
        try {
            List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
            for (NetworkInterface intf : interfaces) {
                List<InetAddress> addrs = Collections.list(intf.getInetAddresses());
                for (InetAddress addr : addrs) {
                    if (!addr.isLoopbackAddress()) {
                        String sAddr = addr.getHostAddress();
                        boolean isIPv4 = sAddr.indexOf(':') < 0;
                        if (isIPv4) {
                            return sAddr;
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting IP address", e);
        }
        return null;
    }
    
    public String getMacAddress() {
        try {
            List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
            for (NetworkInterface intf : interfaces) {
                byte[] mac = intf.getHardwareAddress();
                if (mac != null) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < mac.length; i++) {
                        sb.append(String.format("%02X:", mac[i]));
                    }
                    if (sb.length() > 0) {
                        sb.deleteCharAt(sb.length() - 1);
                    }
                    return sb.toString();
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting MAC address", e);
        }
        return null;
    }
    
    public boolean isWifiEnabled() {
        WifiManager wifi = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        return wifi != null && wifi.isWifiEnabled();
    }
    
    public boolean enableWifi() {
        WifiManager wifi = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wifi != null) {
            return wifi.setWifiEnabled(true);
        }
        return false;
    }
    
    public boolean disableWifi() {
        WifiManager wifi = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wifi != null) {
            return wifi.setWifiEnabled(false);
        }
        return false;
    }
    
    public String getNetworkInfo() {
        StringBuilder info = new StringBuilder();
        info.append("Network Status:\n");
        info.append("Available: ").append(isNetworkAvailable()).append("\n");
        info.append("WiFi Enabled: ").append(isWifiEnabled()).append("\n");
        info.append("IP Address: ").append(getIpAddress()).append("\n");
        info.append("MAC Address: ").append(getMacAddress()).append("\n");
        return info.toString();
    }
    
    public void createNetworkConfig() {
        // 创建网络配置文件
        createHostsFile();
        createResolvConfFile();
        createNetworkInterfacesFile();
        createIptablesRulesFile();
    }
    
    private void createHostsFile() {
        File hostsFile = new File(networkDir, "hosts");
        if (!hostsFile.exists()) {
            String hostsContent = "# Android Virtual Machine hosts file\n" +
                "\n" +
                "127.0.0.1       localhost\n" +
                "::1             ip6-localhost ip6-loopback\n" +
                "fe00::0         ip6-localnet\n" +
                "ff00::0         ip6-mcastprefix\n" +
                "ff02::1         ip6-allnodes\n" +
                "ff02::2         ip6-allrouters\n" +
                "\n" +
                "# Virtual Android Machine\n" +
                "127.0.0.1       android-virtual\n" +
                "127.0.0.1       android-virtual.local\n";
            
            try {
                java.io.FileWriter writer = new java.io.FileWriter(hostsFile);
                writer.write(hostsContent);
                writer.close();
            } catch (IOException e) {
                Log.e(TAG, "Failed to create hosts file", e);
            }
        }
    }
    
    private void createResolvConfFile() {
        File resolvConfFile = new File(networkDir, "resolv.conf");
        if (!resolvConfFile.exists()) {
            String resolvContent = "# Android Virtual Machine DNS configuration\n" +
                "\n" +
                "nameserver 8.8.8.8\n" +
                "nameserver 8.8.4.4\n" +
                "nameserver 1.1.1.1\n" +
                "nameserver 1.0.0.1\n" +
                "\n" +
                "search local\n";
            
            try {
                java.io.FileWriter writer = new java.io.FileWriter(resolvConfFile);
                writer.write(resolvContent);
                writer.close();
            } catch (IOException e) {
                Log.e(TAG, "Failed to create resolv.conf file", e);
            }
        }
    }
    
    private void createNetworkInterfacesFile() {
        File interfacesFile = new File(networkDir, "interfaces");
        if (!interfacesFile.exists()) {
            String interfacesContent = "# Android Virtual Machine network interfaces\n" +
                "\n" +
                "auto lo\n" +
                "iface lo inet loopback\n" +
                "\n" +
                "auto eth0\n" +
                "iface eth0 inet dhcp\n" +
                "\n" +
                "auto wlan0\n" +
                "iface wlan0 inet dhcp\n" +
                "    wpa-ssid \"AndroidVirtual\"\n" +
                "    wpa-psk \"androidvirtual123\"\n" +
                "\n" +
                "auto usb0\n" +
                "iface usb0 inet static\n" +
                "    address 192.168.2.2\n" +
                "    netmask 255.255.255.0\n" +
                "    gateway 192.168.2.1\n";
            
            try {
                java.io.FileWriter writer = new java.io.FileWriter(interfacesFile);
                writer.write(interfacesContent);
                writer.close();
            } catch (IOException e) {
                Log.e(TAG, "Failed to create interfaces file", e);
            }
        }
    }
    
    private void createIptablesRulesFile() {
        File iptablesFile = new File(networkDir, "iptables.rules");
        if (!iptablesFile.exists()) {
            String iptablesContent = "# Android Virtual Machine iptables rules\n" +
                "\n" +
                "# Default policies\n" +
                "*filter\n" +
                ":INPUT ACCEPT [0:0]\n" +
                ":FORWARD ACCEPT [0:0]\n" +
                ":OUTPUT ACCEPT [0:0]\n" +
                "\n" +
                "# Allow loopback\n" +
                "-A INPUT -i lo -j ACCEPT\n" +
                "-A OUTPUT -o lo -j ACCEPT\n" +
                "\n" +
                "# Allow established connections\n" +
                "-A INPUT -m conntrack --ctstate ESTABLISHED,RELATED -j ACCEPT\n" +
                "\n" +
                "# Allow ICMP\n" +
                "-A INPUT -p icmp -j ACCEPT\n" +
                "\n" +
                "# Allow SSH\n" +
                "-A INPUT -p tcp --dport 22 -j ACCEPT\n" +
                "\n" +
                "# Allow HTTP/HTTPS\n" +
                "-A INPUT -p tcp --dport 80 -j ACCEPT\n" +
                "-A INPUT -p tcp --dport 443 -j ACCEPT\n" +
                "\n" +
                "# Allow ADB\n" +
                "-A INPUT -p tcp --dport 5555 -j ACCEPT\n" +
                "\n" +
                "# Drop everything else\n" +
                "-A INPUT -j DROP\n" +
                "COMMIT\n";
            
            try {
                java.io.FileWriter writer = new java.io.FileWriter(iptablesFile);
                writer.write(iptablesContent);
                writer.close();
            } catch (IOException e) {
                Log.e(TAG, "Failed to create iptables rules file", e);
            }
        }
    }
    
    public void applyNetworkConfig() {
        // 应用网络配置
        if (systemTools.isToolAvailable("iptables")) {
            try {
                // 应用iptables规则
                String iptablesPath = systemTools.getToolPath("iptables");
                ProcessBuilder pb = new ProcessBuilder(iptablesPath, "-F");
                pb.start().waitFor();
                
                pb = new ProcessBuilder(iptablesPath, "-X");
                pb.start().waitFor();
                
                pb = new ProcessBuilder(iptablesPath, "-P", "INPUT", "ACCEPT");
                pb.start().waitFor();
                
                pb = new ProcessBuilder(iptablesPath, "-P", "FORWARD", "ACCEPT");
                pb.start().waitFor();
                
                pb = new ProcessBuilder(iptablesPath, "-P", "OUTPUT", "ACCEPT");
                pb.start().waitFor();
                
                Log.i(TAG, "Network configuration applied successfully");
            } catch (Exception e) {
                Log.e(TAG, "Error applying network configuration", e);
            }
        }
    }
    
    public File getNetworkDir() {
        return networkDir;
    }
    
    public String readNetworkConfig(String fileName) {
        File configFile = new File(networkDir, fileName);
        if (configFile.exists()) {
            try {
                StringBuilder content = new StringBuilder();
                BufferedReader reader = new BufferedReader(new FileReader(configFile));
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line).append("\n");
                }
                reader.close();
                return content.toString();
            } catch (IOException e) {
                Log.e(TAG, "Error reading network config file", e);
            }
        }
        return null;
    }
}