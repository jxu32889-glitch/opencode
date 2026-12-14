package com.example.androidvirtual;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;

public class AppStoreActivity extends AppCompatActivity {

    private static final int REQUEST_PERMISSIONS = 1001;
    private ListView appListView;
    private TextView tvEmpty;
    private Button btnRefresh;
    private AppStore appStore;
    private AppAdapter appAdapter;
    private List<AppStore.AppInfo> appList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_store);

        // 初始化组件
        initViews();
        
        // 检查权限
        checkPermissions();
        
        // 初始化应用商店
        appStore = new AppStore(this);
        
        // 设置适配器
        appList = new ArrayList<>();
        appAdapter = new AppAdapter(this, appList);
        appListView.setAdapter(appAdapter);
        
        // 设置按钮点击事件
        setupButtons();
    }

    private void initViews() {
        appListView = findViewById(R.id.app_list);
        tvEmpty = findViewById(R.id.tv_empty);
        btnRefresh = findViewById(R.id.btn_refresh);
    }

    private void checkPermissions() {
        String[] permissions = {
            Manifest.permission.INTERNET,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE
        };

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.INTERNET) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, permissions, REQUEST_PERMISSIONS);
        }
    }

    private void setupButtons() {
        btnRefresh.setOnClickListener(v -> {
            appStore.refreshAppList();
            updateAppList();
        });
    }

    private void updateAppList() {
        appList.clear();
        appList.addAll(appStore.getInstalledApps());
        
        if (appList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            appListView.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            appListView.setVisibility(View.VISIBLE);
            appAdapter.notifyDataSetChanged();
        }
    }

    private void updateAppList(List<AppStore.AppInfo> apps) {
        appList.clear();
        appList.addAll(apps);
        
        if (appList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            appListView.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            appListView.setVisibility(View.VISIBLE);
            appAdapter.notifyDataSetChanged();
        }
    }

    private void checkPermissions() {
        String[] permissions = {
            Manifest.permission.INTERNET,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE
        };

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.INTERNET) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, permissions, REQUEST_PERMISSIONS);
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
                Toast.makeText(this, "需要所有权限才能正常运行", Toast.LENGTH_LONG).show();
            }
        }
    }
}