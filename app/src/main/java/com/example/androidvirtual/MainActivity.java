package com.example.androidvirtual;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_PERMISSIONS = 1001;
    private VirtualEnvironment virtualEnvironment;
    private Button btnStartVirtual;
    private Button btnManageRoot;
    private Button btnOpenStore;
    private Button btnEnvironmentStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 初始化组件
        initViews();
        
        // 检查权限
        checkPermissions();
        
        // 初始化虚拟环境
        virtualEnvironment = new VirtualEnvironment(this);
        
        // 设置按钮点击事件
        setupButtons();
    }

    private void initViews() {
        btnStartVirtual = findViewById(R.id.btn_start_virtual);
        btnManageRoot = findViewById(R.id.btn_manage_root);
        btnOpenStore = findViewById(R.id.btn_open_store);
        btnEnvironmentStatus = findViewById(R.id.btn_environment_status);
    }

    private void checkPermissions() {
        String[] permissions = {
            Manifest.permission.INTERNET,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE
        };

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+ 需要请求管理所有文件权限
            if (!Environment.isExternalStorageManager()) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                startActivity(intent);
            }
        } else {
            // Android 10及以下版本
            for (String permission : permissions) {
                if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this, permissions, REQUEST_PERMISSIONS);
                    break;
                }
            }
        }
    }

    private void setupButtons() {
        btnStartVirtual.setOnClickListener(v -> {
            if (virtualEnvironment.getVirtualAndroidManager().isVirtualizationSupported()) {
                if (virtualEnvironment.isRunning()) {
                    stopVirtualAndroid();
                } else {
                    startVirtualAndroid();
                }
            } else {
                Toast.makeText(this, "设备不支持虚拟化", Toast.LENGTH_LONG).show();
            }
        });

        btnManageRoot.setOnClickListener(v -> {
            Intent intent = new Intent(this, PermissionsActivity.class);
            startActivity(intent);
        });

        btnOpenStore.setOnClickListener(v -> {
            Intent intent = new Intent(this, AppStoreActivity.class);
            startActivity(intent);
        });
        
        btnEnvironmentStatus.setOnClickListener(v -> {
            showEnvironmentStatus();
        });
    }

    private void startVirtualAndroid() {
        Toast.makeText(this, "正在启动虚拟安卓环境...", Toast.LENGTH_SHORT).show();
        
        new Thread(() -> {
            try {
                virtualEnvironment.start();
                runOnUiThread(() -> {
                    if (virtualEnvironment.isRunning()) {
                        Toast.makeText(MainActivity.this, "虚拟安卓环境已启动", Toast.LENGTH_SHORT).show();
                        // 更新按钮状态
                        btnStartVirtual.setText("停止虚拟安卓");
                        // 这里可以启动虚拟安卓的UI
                        startVirtualAndroidUI();
                    } else {
                        Toast.makeText(MainActivity.this, "启动失败", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "启动失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }
    
    private void stopVirtualAndroid() {
        Toast.makeText(this, "正在停止虚拟安卓环境...", Toast.LENGTH_SHORT).show();
        
        new Thread(() -> {
            try {
                virtualEnvironment.stop();
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "虚拟安卓环境已停止", Toast.LENGTH_SHORT).show();
                    // 更新按钮状态
                    btnStartVirtual.setText("启动虚拟安卓");
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "停止失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }
    
    private void showEnvironmentStatus() {
        Map<String, Object> status = virtualEnvironment.getEnvironmentState();
        StringBuilder statusText = new StringBuilder();
        statusText.append("虚拟环境状态:\n");
        statusText.append("运行状态: ").append(status.get("is_running") ? "运行中" : "已停止").append("\n");
        statusText.append("网络可用: ").append(status.get("network_available")).append("\n");
        statusText.append("WiFi已启用: ").append(status.get("wifi_enabled")).append("\n");
        statusText.append("IP地址: ").append(status.get("ip_address")).append("\n");
        statusText.append("MAC地址: ").append(status.get("mac_address")).append("\n");
        
        Toast.makeText(this, statusText.toString(), Toast.LENGTH_LONG).show();
    }

    private void startVirtualAndroidUI() {
        // 启动虚拟安卓的UI界面
        // 这里可以启动一个WebView或者VNC客户端来显示虚拟安卓界面
        Intent intent = new Intent(this, VirtualAndroidUIActivity.class);
        startActivity(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        if (requestCode == REQUEST_PERMISSIONS) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            
            if (!allGranted) {
                Toast.makeText(this, "需要所有权限才能正常运行", Toast.LENGTH_LONG).show();
            }
        }
    }
}