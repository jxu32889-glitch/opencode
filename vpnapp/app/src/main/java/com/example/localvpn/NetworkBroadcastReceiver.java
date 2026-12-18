package com.example.localvpn;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;

public class NetworkBroadcastReceiver extends BroadcastReceiver {
    private static final String TAG = "NetworkBroadcastReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        
        if (action.equals(ConnectivityManager.CONNECTIVITY_ACTION)) {
            handleConnectivityChange(context);
        } else if (action.equals("android.net.wifi.WIFI_STATE_CHANGED")) {
            handleWifiStateChange(context);
        }
    }
    
    private void handleConnectivityChange(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return;
        
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
        boolean isConnected = activeNetwork != null && activeNetwork.isConnected();
        
        if (isConnected) {
            String networkType = activeNetwork.getTypeName();
            VpnLogger.log("网络连接已建立: " + networkType);
            
            // 如果VPN正在运行，确保流量正常转发
            if (VpnState.isRunning) {
                VpnLogger.log("VPN运行中，确保流量正常转发");
                LocalVpnService.restoreTunnel();
            }
        } else {
            VpnLogger.log("网络连接已断开");
            
            // 如果VPN正在运行，记录状态
            if (VpnState.isRunning) {
                VpnLogger.log("VPN运行中，网络断开，等待恢复");
            }
        }
    }
    
    private void handleWifiStateChange(Context context) {
        int wifiState = intent.getIntExtra("wifi_state", -1);
        
        switch (wifiState) {
            case 0: // WIFI_STATE_DISABLED
                VpnLogger.log("WiFi 已关闭");
                break;
            case 1: // WIFI_STATE_DISABLING
                VpnLogger.log("WiFi 正在关闭");
                break;
            case 2: // WIFI_STATE_ENABLED
                VpnLogger.log("WiFi 已开启");
                break;
            case 3: // WIFI_STATE_ENABLING
                VpnLogger.log("WiFi 正在开启");
                break;
            case 4: // WIFI_STATE_UNKNOWN
                VpnLogger.log("WiFi 状态未知");
                break;
        }
    }
}