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
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            statusView.setText(VpnState.isRunning
                    ? "VPN 状态：运行中（全部应用流量经本地 VPN 管控）"
                    : "VPN 状态：未运行");
            logView.setText(VpnLogger.tail(200));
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

        statusView = new TextView(this);
        statusView.setTextSize(16);
        root.addView(statusView);

        Button toggle = new Button(this);
        toggle.setText("启动 / 停止 本地 VPN");
        toggle.setOnClickListener(v -> toggleVpn());
        root.addView(toggle);

        Button select = new Button(this);
        select.setText("选择要管控(禁止联网)的应用");
        select.setOnClickListener(v -> chooseBlockedApps());
        root.addView(select);

        Button scan = new Button(this);
        scan.setText("安全检测（Root/间谍软件权限审计）");
        scan.setOnClickListener(v -> runSecurityScan());
        root.addView(scan);

        Button clear = new Button(this);
        clear.setText("清空联网日志");
        clear.setOnClickListener(v -> {
            VpnLogger.clear();
            refresh.run();
        });
        root.addView(clear);

        TextView logTitle = new TextView(this);
        logTitle.setText("\n联网日志（最新在下方）：");
        root.addView(logTitle);

        ScrollView scroll = new ScrollView(this);
        logView = new TextView(this);
        logView.setTextSize(12);
        logView.setTextIsSelectable(true);
        scroll.addView(logView);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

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
            return;
        }
        Intent consent = VpnService.prepare(this);
        if (consent != null) {
            startActivityForResult(consent, VPN_REQUEST);
        } else {
            startVpn();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_REQUEST && resultCode == RESULT_OK) startVpn();
    }

    private void startVpn() {
        Intent i = new Intent(this, LocalVpnService.class);
        i.setAction(LocalVpnService.ACTION_START);
        startService(i);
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
                .setTitle("勾选禁止联网的应用")
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("保存并应用", (dialog, which) -> {
                    Set<String> now = new HashSet<>();
                    for (int i = 0; i < pkgs.size(); i++) {
                        if (checked[i] && !pkgs.get(i).equals(getPackageName())) now.add(pkgs.get(i));
                    }
                    prefs.edit().putStringSet("blocked", now).apply();
                    VpnLogger.log("已更新管控应用列表，数量=" + now.size());
                    if (VpnState.isRunning) startVpn();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void runSecurityScan() {
        String report = SecurityScanner.scan(this);
        VpnLogger.log("已执行安全检测（Root/无障碍/设备管理/高危权限审计）");
        new AlertDialog.Builder(this)
                .setTitle("安全检测结果")
                .setMessage(report)
                .setPositiveButton("关闭", null)
                .show();
    }
}
