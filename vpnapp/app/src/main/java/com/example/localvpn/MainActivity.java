package com.example.localvpn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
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
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            statusView.setText(VpnState.isRunning
                    ? "VPN 状态：运行中（全部应用流量经本地 VPN 管控）"
                    : "VPN 状态：未运行");
            logView.setText(VpnLogger.tail(200));
            statsView.setText(AppNetworkTracker.getNetworkStats());
            handler.postDelayed(this, 2000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        VpnLogger.init(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        // 状态显示
        statusView = new TextView(this);
        statusView.setTextSize(16);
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
        select.setOnClickListener(v -> chooseBlockedApps());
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
            AppNetworkTracker.clearAllStats();
            refresh.run();
        });
        buttonLayout.addView(clear);

        root.addView(buttonLayout);

        // 统计信息
        TextView statsTitle = new TextView(this);
        statsTitle.setText("\n应用网络统计：");
        root.addView(statsTitle);

        ScrollView statsScroll = new ScrollView(this);
        statsView = new TextView(this);
        statsView.setTextSize(12);
        statsView.setTextIsSelectable(true);
        statsScroll.addView(statsView);
        root.addView(statsScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // 日志区域
        TextView logTitle = new TextView(this);
        logTitle.setText("\n联网日志（最新在下方）：");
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
            Intent i = new Intent(this, LocalVpnService.class);
            i.setAction(LocalVpnService.ACTION_STOP);
            startService(i);
            Toast.makeText(this, "VPN 已停止", Toast.LENGTH_SHORT).show();
        } else {
            Intent consent = VpnService.prepare(this);
            if (consent != null) {
                startActivityForResult(consent, VPN_REQUEST);
            } else {
                startVpn();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_REQUEST && resultCode == RESULT_OK) {
            startVpn();
        }
    }

    private void startVpn() {
        AppNetworkTracker.start(this);
        NetworkBehaviorMonitor.start(this);
        
        Intent i = new Intent(this, LocalVpnService.class);
        i.setAction(LocalVpnService.ACTION_START);
        startService(i);
        Toast.makeText(this, "VPN 已启动", Toast.LENGTH_SHORT).show();
    }

    private void chooseBlockedApps() {
        final PackageManager pm = getPackageManager();
        List<PackageInfo> packs = pm.getInstalledPackages(0);
        ArrayList<PackageInfo> sorted = new ArrayList<>(packs);
        Collections.sort(sorted, new Comparator<PackageInfo>() {
            @Override
            public int compare(PackageInfo a, PackageInfo b) {
                return a.packageName.compareTo(b.packageName);
            }
        });

        SharedPreferences prefs = getSharedPreferences("vpn", MODE_PRIVATE);
        final Set<String> blocked = prefs.getStringSet("blocked", Collections.<String>emptySet());
        final List<String> pkgs = new ArrayList<>();
        final boolean[] checked = new boolean[sorted.size()];
        CharSequence[] items = new CharSequence[sorted.size()];

        for (int i = 0; i < sorted.size(); i++) {
            PackageInfo pi = sorted.get(i);
            String pkg = pi.packageName;
            pkgs.add(pkg);
            String label = pkg;
            if (pi.applicationInfo != null) {
                label = String.valueOf(pm.getApplicationLabel(pi.applicationInfo));
            }
            items[i] = label + "\n" + pkg;
            checked[i] = blocked.contains(pkg);
        }

        new AlertDialog.Builder(this)
                .setTitle("选择要管控的应用（勾选禁止联网）")
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("保存并应用", (dialog, which) -> {
                    Set<String> now = new HashSet<>();
                    for (int i = 0; i < pkgs.size(); i++) {
                        if (checked[i] && !pkgs.get(i).equals(getPackageName())) {
                            now.add(pkgs.get(i));
                        }
                    }
                    prefs.edit().putStringSet("blocked", now).apply();
                    VpnLogger.log("已更新管控应用列表，数量=" + now.size());
                    
                    if (VpnState.isRunning) {
                        // 重新启动VPN以应用新的管控列表
                        Intent i = new Intent(this, LocalVpnService.class);
                        i.setAction(LocalVpnService.ACTION_STOP);
                        startService(i);
                        startVpn();
                    }
                    
                    Toast.makeText(this, "管控应用已更新", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showNetworkStats() {
        String stats = AppNetworkTracker.getNetworkStats();
        new AlertDialog.Builder(this)
                .setTitle("应用网络统计")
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
}