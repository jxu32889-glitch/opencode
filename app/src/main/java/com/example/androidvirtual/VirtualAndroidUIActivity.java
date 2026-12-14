package com.example.androidvirtual;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

public class VirtualAndroidUIActivity extends Activity {

    private FrameLayout container;
    private Button btnClose;
    private TextView tvStatus;
    private Button btnRunCommand;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_virtual_ui);

        // 初始化组件
        initViews();
        
        // 检查虚拟环境是否在运行
        checkVirtualAndroidStatus();
    }

    private void initViews() {
        container = findViewById(R.id.container);
        btnClose = findViewById(R.id.btn_close);
        tvStatus = findViewById(R.id.tv_status);
        btnRunCommand = findViewById(R.id.btn_run_command);
        
        // 设置按钮点击事件
        btnClose.setOnClickListener(v -> finish());
        btnRunCommand.setOnClickListener(v -> runCommand());
    }

    private void checkVirtualAndroidStatus() {
        Intent intent = new Intent(this, VirtualAndroidManagerService.class);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        
        // 检查虚拟安卓是否在运行
        boolean isRunning = getVirtualAndroidManager().isRunning();
        if (isRunning) {
            tvStatus.setText("虚拟安卓环境正在运行");
            btnRunCommand.setEnabled(true);
        } else {
            tvStatus.setText("虚拟安卓环境未启动");
            btnRunCommand.setEnabled(false);
        }
    }

    private VirtualAndroidManager getVirtualAndroidManager() {
        // 这里应该实现一个Singleton模式或者通过Intent传递
        // 为了简化，我们直接使用虚拟安卓管理器的单例
        return VirtualAndroidManager.getInstance();
    }

    private void runCommand() {
        // 运行一个简单的命令
        btnRunCommand.setEnabled(false);
        tvStatus.setText("正在执行命令...");
        
        // 在实际实现中，这会通过ADB或其他方式运行命令
        new Thread(() -> {
            try {
                // 模拟命令执行
                Thread.sleep(1000);
                runOnUiThread(() -> {
                    tvStatus.setText("命令执行完成");
                    btnRunCommand.setEnabled(true);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    tvStatus.setText("命令执行失败");
                    btnRunCommand.setEnabled(true);
                });
            }
        }).start();
    }
}