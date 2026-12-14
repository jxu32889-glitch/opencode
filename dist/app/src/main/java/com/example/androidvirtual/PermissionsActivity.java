package com.example.androidvirtual;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class PermissionsActivity extends AppCompatActivity {

    private static final int REQUEST_PERMISSIONS = 1001;
    private Button btnGrantRoot;
    private Button btnRevokeRoot;
    private TextView tvStatus;
    private VirtualAndroidManager virtualAndroidManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_permissions);

        // 初始化组件
        initViews();
        
        // 初始化虚拟安卓管理器
        virtualAndroidManager = new VirtualAndroidManager(this);
        
        // 设置按钮点击事件
        setupButtons();
        
        // 检查权限
        checkPermissions();
    }

    private void initViews() {
        btnGrantRoot = findViewById(R.id.btn_grant_root);
        btnRevokeRoot = findViewById(R.id.btn_revoke_root);
        tvStatus = findViewById(R.id.tv_status);
    }

    private void setupButtons() {
        btnGrantRoot.setOnClickListener(v -> grantRootAccess());
        btnRevokeRoot.setOnClickListener(v -> revokeRootAccess());
    }

    private void checkPermissions() {
        // 检查是否已经授予root权限
        boolean hasRoot = virtualAndroidManager.isRootGrantedToApp();
        if (hasRoot) {
            tvStatus.setText("已授予Root权限");
            btnGrantRoot.setEnabled(false);
            btnRevokeRoot.setEnabled(true);
        } else {
            tvStatus.setText("未授予Root权限");
            btnGrantRoot.setEnabled(true);
            btnRevokeRoot.setEnabled(false);
        }
    }

    private void grantRootAccess() {
        // 尝试授予root权限给当前应用
        boolean success = virtualAndroidManager.grantRootAccess(getPackageName());
        if (success) {
            tvStatus.setText("已授予Root权限");
            btnGrantRoot.setEnabled(false);
            btnRevokeRoot.setEnabled(true);
            Toast.makeText(this, "Root权限已授予", Toast.LENGTH_SHORT).show();
        } else {
            tvStatus.setText("授予Root权限失败");
            Toast.makeText(this, "授予Root权限失败", Toast.LENGTH_SHORT).show();
        }
    }

    private void revokeRootAccess() {
        // 撤销root权限
        boolean success = virtualAndroidManager.revokeRootAccess(getPackageName());
        if (success) {
            tvStatus.setText("已撤销Root权限");
            btnGrantRoot.setEnabled(true);
            btnRevokeRoot.setEnabled(false);
            Toast.makeText(this, "Root权限已撤销", Toast.LENGTH_SHORT).show();
        } else {
            tvStatus.setText("撤销Root权限失败");
            Toast.makeText(this, "撤销Root权限失败", Toast.LENGTH_SHORT).show();
        }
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
                tvStatus.setText("需要所有权限才能正常运行");
                Toast.makeText(this, "需要所有权限才能正常运行", Toast.LENGTH_LONG).show();
            }
        }
    }
}