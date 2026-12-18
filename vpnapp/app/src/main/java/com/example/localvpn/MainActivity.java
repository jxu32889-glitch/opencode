package com.example.localvpn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int VPN_REQUEST = 100;
    private TextView statusView;
    private TextView logView;
    private TextView statsView;
    private ListView appListView;
    private ArrayAdapter<String> appAdapter;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            statusView.setText(VpnState.isRunning
                    ? "VPN 状态：运行中（全部应用流量经本地 VPN 管控）"
                    : "VPN 状态：未运行");
            logView.setText(VpnLogger.tail(200));
            statsView.setText(NetworkBehaviorMonitor.getStatsReport());
            
            // 更新应用列表
            updateAppList();
            handler.postDelayed(this, 2000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        VpnLogger.init(this);

        // 设置主布局
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        // 状态显示
        statusView = new TextView(this);
        statusView.setTextSize(16);
        statusView.setTextColor(getResources().getColor(android.R.color.holo_blue_dark));
        root.addView(statusView);

        // 控制按钮区域
        LinearLayout buttonLayout = new LinearLayout(this);
        buttonLayout.setOrientation(LinearLayout.HORIZONTAL);

        Button toggle = new Button(this);
        toggle.setText("启动 / 停止 本地 VPN");
        toggle.setOnClickListener(v -> toggleVpn());
        buttonLayout.addView(toggle);

        Button select = new Button(this);
        select.setText("选择管控应用");
        select.setOnClickListener(v -> showAppSelectionDialog());
        buttonLayout.addView(select);

        Button stats = new Button(this);
        stats.setText("网络统计");
        stats.setOnClickListener(v -> showNetworkStats());
        buttonLayout.addView(stats);

        Button scan = new Button(this);
        scan.setText("安全检测");
        scan.setOnClickListener(v -> runSecurityScan());
        buttonLayout.addView(scan);

        Button clear = new Button(this);
        clear.setText("清空日志");
        clear.setOnClickListener(v -> {
            VpnLogger.clear();
            NetworkBehaviorMonitor.clearAllStats();
            refresh.run();
        });
        buttonLayout.addView(clear);

        Button export = new Button(this);
        export.setText("导出报告");
        export.setOnClickListener(v -> exportReport());
        buttonLayout.addView(export);

        root.addView(buttonLayout);

        // 统计信息
        TextView statsTitle = new TextView(this);
        statsTitle.setText("\n网络行为统计：");
        statsTitle.setTextSize(14);
        statsTitle.setTextColor(getResources().getColor(android.R.color.holo_orange_dark));
        root.addView(statsTitle);

        ScrollView statsScroll = new ScrollView(this);
        statsView = new TextView(this);
        statsView.setTextSize(12);
        statsView.setTextIsSelectable(true);
        statsView.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        statsScroll.addView(statsView);
        root.addView(statsScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // 应用列表
        TextView appListTitle = new TextView(this);
        appListTitle.setText("\n应用网络状态：");
        appListTitle.setTextSize(14);
        appListTitle.setTextColor(getResources().getColor(android.R.color.holo_purple_dark));
        root.addView(appListTitle);

        appListView = new ListView(this);
        appAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        appListView.setAdapter(appAdapter);
        root.addView(appListView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // 日志区域
        TextView logTitle = new TextView(this);
        logTitle.setText("\n联网日志（最新在下方）：");
        logTitle.setTextSize(14);
        logTitle.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        root.addView(logTitle);

        ScrollView scroll = new ScrollView(this);
        logView = new TextView(this);
        logView.setTextSize(12);
        logView.setTextIsSelectable(true);
        scroll.addView(logView);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 2f));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(refresh);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refresh);
    }

    private void toggleVpn() {
        if (VpnState.isRunning) {
            stopVpn();
        } else {
            startVpn();
        }
    }

    private void startVpn() {
        // 请求VPN权限
        Intent consent = VpnService.prepare(this);
        if (consent != null) {
            startActivityForResult(consent, VPN_REQUEST);
        } else {
            doStartVpn();
        }
    }

    private void doStartVpn() {
        AppNetworkTracker.start(this);
        NetworkBehaviorMonitor.start(this);
        
        Intent i = new Intent(this, LocalVpnService.class);
        i.setAction(LocalVpnService.ACTION_START);
        startService(i);
        
        Toast.makeText(this, "VPN 已启动", Toast.LENGTH_SHORT).show();
        VpnLogger.log("VPN 服务已启动");
    }

    private void stopVpn() {
        Intent i = new Intent(this, LocalVpnService.class);
        i.setAction(LocalVpnService.ACTION_STOP);
        startService(i);
        
        AppNetworkTracker.stop();
        NetworkBehaviorMonitor.stop();
        
        Toast.makeText(this, "VPN 已停止", Toast.LENGTH_SHORT).show();
        VpnLogger.log("VPN 服务已停止");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_REQUEST && resultCode == RESULT_OK) {
            doStartVpn();
        } else if (requestCode == VPN_REQUEST && resultCode != RESULT_OK) {
            Toast.makeText(this, "VPN 权限被拒绝", Toast.LENGTH_LONG).show();
            VpnLogger.log("VPN 权限被用户拒绝");
        }
    }

    private void showAppSelectionDialog() {
        final PackageManager pm = getPackageManager();
        List<PackageInfo> packs = pm.getInstalledPackages(0);
        ArrayList<PackageInfo> sorted = new ArrayList<>(packs);
        Collections.sort(sorted, new Comparator<PackageInfo>() {
            @Override
            public int compare(PackageInfo a, PackageInfo b) {
                return getApplicationName(a).compareTo(getApplicationName(b));
            }
        });

        SharedPreferences prefs = getSharedPreferences("vpn", MODE_PRIVATE);
        final Set<String> blocked = prefs.getStringSet("blocked", Collections.<String>emptySet());
        
        // 创建自定义对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("选择要管控的应用（勾选禁止联网）");
        
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        
        List<CheckBox> checkBoxes = new ArrayList<>();
        List<String> packageNames = new ArrayList<>();
        
        for (PackageInfo pi : sorted) {
            CheckBox cb = new CheckBox(this);
            String appName = getApplicationName(pi);
            cb.setText(appName + "\n" + pi.packageName);
            cb.setChecked(blocked.contains(pi.packageName));
            cb.setTag(pi.packageName);
            
            layout.addView(cb);
            checkBoxes.add(cb);
            packageNames.add(pi.packageName);
        }
        
        builder.setView(layout);
        
        builder.setPositiveButton("保存并应用", (dialog, which) -> {
            Set<String> newBlocked = new HashSet<>();
            for (int i = 0; i < checkBoxes.size(); i++) {
                CheckBox cb = checkBoxes.get(i);
                if (cb.isChecked()) {
                    String pkg = (String) cb.getTag();
                    if (!pkg.equals(getPackageName())) {
                        newBlocked.add(pkg);
                    }
                }
            }
            
            prefs.edit().putStringSet("blocked", newBlocked).apply();
            VpnLogger.log("已更新管控应用列表，数量=" + newBlocked.size());
            
            // 如果VPN正在运行，重新启动以应用新的管控列表
            if (VpnState.isRunning) {
                stopVpn();
                doStartVpn();
            }
            
            Toast.makeText(this, "管控应用已更新", Toast.LENGTH_SHORT).show();
        });
        
        builder.setNegativeButton("取消", null);
        builder.setNeutralButton("全选", (dialog, which) -> {
            for (CheckBox cb : checkBoxes) {
                cb.setChecked(true);
            }
        });
        
        builder.show();
    }

    private String getApplicationName(PackageInfo pi) {
        try {
            if (pi.applicationInfo != null) {
                return String.valueOf(getPackageManager().getApplicationLabel(pi.applicationInfo));
            }
        } catch (Exception e) {
            Log.e("MainActivity", "无法获取应用名称", e);
        }
        return pi.packageName;
    }

    private void updateAppList() {
        if (!VpnState.isRunning) {
            appAdapter.clear();
            appAdapter.add("VPN 未运行");
            return;
        }
        
        String stats = NetworkBehaviorMonitor.getStatsReport();
        String[] lines = stats.split("\n");
        
        List<String> appItems = new ArrayList<>();
        for (String line : lines) {
            if (line.contains("UID:") && line.contains("连接次数:")) {
                appItems.add(line);
            }
        }
        
        appAdapter.clear();
        appAdapter.addAll(appItems);
    }

    private void showNetworkStats() {
        String stats = NetworkBehaviorMonitor.getStatsReport();
        new AlertDialog.Builder(this)
                .setTitle("网络行为统计")
                .setMessage(stats)
                .setPositiveButton("关闭", null)
                .show();
    }

    private void runSecurityScan() {
        String report = SecurityScanner.scan(this);
        VpnLogger.log("已执行安全检测");
        new AlertDialog.Builder(this)
                .setTitle("安全检测结果")
                .setMessage(report)
                .setPositiveButton("关闭", null)
                .show();
    }

    private void exportReport() {
        String report = generateReport();
        
        // 保存报告到文件
        try {
            java.io.File reportFile = new java.io.File(getFilesDir(), "vpn_report_" + 
                new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date()) + ".txt");
            java.io.FileWriter writer = new java.io.FileWriter(reportFile);
            writer.write(report);
            writer.close();
            
            Toast.makeText(this, "报告已导出到: " + reportFile.getAbsolutePath(), Toast.LENGTH_LONG).show();
            VpnLogger.log("报告已导出: " + reportFile.getAbsolutePath());
        } catch (Exception e) {
            Toast.makeText(this, "导出报告失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            VpnLogger.log("导出报告失败: " + e.getMessage());
        }
    }

    private String generateReport() {
        StringBuilder report = new StringBuilder();
        report.append("=== Local VPN Guard 报告 ===\n");
        report.append("生成时间: ").append(new java.util.Date()).append("\n\n");
        
        report.append("=== VPN 状态 ===\n");
        report.append("运行状态: ").append(VpnState.isRunning ? "运行中" : "已停止").append("\n\n");
        
        report.append("=== 网络统计 ===\n");
        report.append(NetworkBehaviorMonitor.getStatsReport()).append("\n");
        
        report.append("=== 应用管控 ===\n");
        SharedPreferences prefs = getSharedPreferences("vpn", MODE_PRIVATE);
        Set<String> blocked = prefs.getStringSet("blocked", Collections.<String>emptySet());
        report.append("管控应用数量: ").append(blocked.size()).append("\n");
        for (String pkg : blocked) {
            report.append("  - ").append(pkg).append("\n");
        }
        report.append("\n");
        
        report.append("=== 安全检测 ===\n");
        report.append(SecurityScanner.scan(this)).append("\n");
        
        report.append("=== 联网日志 ===\n");
        report.append(VpnLogger.tail(500)).append("\n");
        
        return report.toString();
    }
}