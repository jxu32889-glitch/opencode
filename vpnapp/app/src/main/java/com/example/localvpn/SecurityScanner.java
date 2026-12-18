package com.example.localvpn;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;

import java.io.File;
import java.util.List;

public class SecurityScanner {

    private static final String[] ROOT_PATHS = {
            "/system/bin/su", "/system/xbin/su", "/sbin/su",
            "/data/local/su", "/data/local/bin/su", "/data/local/xbin/su"
    };

    public static String scan(Context ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== 本地安全检测报告 ===\n");

        sb.append("\n[1] Root / 越狱检测\n");
        boolean root = false;
        for (String p : ROOT_PATHS) {
            if (new File(p).exists()) {
                root = true;
                sb.append("发现可疑文件: ").append(p).append("\n");
            }
        }
        if (Build.TAGS != null && Build.TAGS.contains("test-keys")) {
            root = true;
            sb.append("系统 Build.TAGS 含 test-keys（可能是自定义 ROM）\n");
        }
        if (!root) sb.append("未发现常见 Root 痕迹\n");

        sb.append("\n[2] 无障碍/设备管理（常被间谍软件滥用）\n");
        String enabledAcc = Settings.Secure.getString(ctx.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabledAcc != null && !enabledAcc.isEmpty()) {
            sb.append("已启用无障碍服务: ").append(enabledAcc).append("\n");
        } else {
            sb.append("未启用无障碍服务\n");
        }
        android.app.admin.DevicePolicyManager dpm = (android.app.admin.DevicePolicyManager)
                ctx.getSystemService(Context.DEVICE_POLICY_SERVICE);
        if (dpm != null && dpm.getActiveAdmins() != null && dpm.getActiveAdmins().size() > 0) {
            for (android.content.ComponentName cn : dpm.getActiveAdmins()) {
                sb.append("已激活设备管理器: ").append(cn.getPackageName()).append("\n");
            }
        } else {
            sb.append("未激活设备管理器\n");
        }

        sb.append("\n[3] 高危权限应用审计（疑似间谍软件特征）\n");
        PackageManager pm = ctx.getPackageManager();
        List<PackageInfo> packs = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS);
        int flagged = 0;
        for (PackageInfo pi : packs) {
            String[] perms = pi.requestedPermissions;
            if (perms == null) continue;
            boolean internet = false, sms = false, admin = false, overlay = false, calllog = false;
            for (String p : perms) {
                if (p.equals("android.permission.INTERNET")) internet = true;
                if (p.equals("android.permission.RECEIVE_SMS") || p.equals("android.permission.READ_SMS")
                        || p.equals("android.permission.SEND_SMS")) sms = true;
                if (p.equals("android.permission.BIND_DEVICE_ADMIN")) admin = true;
                if (p.equals("android.permission.SYSTEM_ALERT_WINDOW")) overlay = true;
                if (p.equals("android.permission.READ_CALL_LOG") || p.equals("android.permission.PROCESS_OUTGOING_CALLS")) calllog = true;
            }
            if (internet && (sms || admin || overlay || calllog)) {
                flagged++;
                String label = pi.applicationInfo != null
                        ? String.valueOf(pm.getApplicationLabel(pi.applicationInfo)) : pi.packageName;
                sb.append("• ").append(label).append(" (").append(pi.packageName).append("):");
                if (sms) sb.append(" 短信权限");
                if (admin) sb.append(" 设备管理");
                if (overlay) sb.append(" 悬浮窗");
                if (calllog) sb.append(" 通话记录");
                sb.append(" + 联网\n");
                if (flagged >= 30) {
                    sb.append("...(结果过多已截断)\n");
                    break;
                }
            }
        }
        if (flagged == 0) sb.append("未发现同时具备高危权限与联网能力的应用\n");

        sb.append("\n[4] 网络防护状态\n");
        sb.append(VpnState.isRunning ? "本地 VPN 运行中，全部应用流量已被接管\n" : "本地 VPN 未运行，流量未被接管\n");
        sb.append("\n说明：本检测为本地启发式审计，不能替代专业杀毒引擎。\n");
        return sb.toString();
    }
}
