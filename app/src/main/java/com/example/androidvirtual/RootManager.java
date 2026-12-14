package com.example.androidvirtual;

import android.content.Context;
import android.os.Environment;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class RootManager {

    private static final String TAG = "RootManager";
    private final Context context;
    private final File containerDir;
    private final File binDir;
    private final File etcDir;
    private final File usrDir;

    public RootManager(Context context) {
        this.context = context;
        this.containerDir = new File(context.getFilesDir(), "android-container");
        this.binDir = new File(containerDir, "bin");
        this.etcDir = new File(containerDir, "etc");
        this.usrDir = new File(containerDir, "usr");
    }

    public void setupRootEnvironment() {
        try {
            Log.i(TAG, "Setting up root environment...");
            
            // 创建必要的目录结构
            createDirectoryStructure();
            
            // 复制root工具
            copyRootTools();
            
            // 配置root权限
            configureRootPermissions();
            
            // 设置环境变量
            setupEnvironment();
            
            Log.i(TAG, "Root environment setup completed");
        } catch (Exception e) {
            Log.e(TAG, "Failed to setup root environment", e);
        }
    }

    private void createDirectoryStructure() {
        // 创建基本目录结构
        createDirectory(binDir);
        createDirectory(etcDir);
        createDirectory(usrDir);
        createDirectory(new File(usrDir, "bin"));
        createDirectory(new File(usrDir, "lib"));
        createDirectory(new File(usrDir, "include"));
        createDirectory(new File(usrDir, "share"));
        
        // 创建系统目录
        File systemDir = new File(containerDir, "system");
        createDirectory(new File(systemDir, "bin"));
        createDirectory(new File(systemDir, "lib"));
        createDirectory(new File(systemDir, "etc"));
        createDirectory(new File(systemDir, "usr"));
    }

    private void createDirectory(File dir) {
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    private void copyRootTools() {
        try {
            // 复制su二进制文件
            copyAsset("tools/su", new File(binDir, "su"));
            copyAsset("tools/su", new File(new File(usrDir, "bin"), "su"));
            
            // 复制busybox
            copyAsset("tools/busybox", new File(binDir, "busybox"));
            copyAsset("tools/busybox", new File(new File(usrDir, "bin"), "busybox"));
            
            // 复制其他root工具
            copyAsset("tools/which", new File(binDir, "which"));
            copyAsset("tools/which", new File(new File(usrDir, "bin"), "which"));
            copyAsset("tools/ls", new File(binDir, "ls"));
            copyAsset("tools/ls", new File(new File(usrDir, "bin"), "ls"));
            copyAsset("tools/pkill", new File(binDir, "pkill"));
            copyAsset("tools/pkill", new File(new File(usrDir, "bin"), "pkill"));
            
            // 设置执行权限
            setExecutable(binDir.listFiles());
            setExecutable(new File(usrDir, "bin").listFiles());
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to copy root tools", e);
        }
    }

    private void copyAsset(String assetPath, File destFile) throws IOException {
        try (InputStream in = context.getAssets().open(assetPath);
             OutputStream out = new FileOutputStream(destFile)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }

    private void setExecutable(File[] files) {
        if (files != null) {
            for (File file : files) {
                if (file != null) {
                    file.setExecutable(true);
                }
            }
        }
    }

    private void configureRootPermissions() {
        try {
            // 创建sudoers文件
            File sudoersFile = new File(etcDir, "sudoers");
            String sudoersContent = 
                "# Grant root permissions\n" +
                "root ALL=(ALL) ALL\n" +
                "%sudo ALL=(ALL) ALL\n" +
                "Defaults secure_path=\"/system/bin:/system/xbin:/sbin:/vendor/bin:/bin\"\n";
            writeToFile(sudoersFile, sudoersContent);
            
            // 创建passwd文件
            File passwdFile = new File(etcDir, "passwd");
            String passwdContent = 
                "root:x:0:0:root:/system/bin/sh:/system/bin/sh\n" +
                "system:x:1000:1000:system:/system:/system/bin/sh\n" +
                "shell:x:2000:2000:shell:/system:/system/bin/sh\n";
            writeToFile(passwdFile, passwdContent);
            
            // 创建group文件
            File groupFile = new File(etcDir, "group");
            String groupContent = 
                "root:x:0:\n" +
                "system:x:1000:\n" +
                "shell:x:2000:\n" +
                "sudo:x:3000:root\n";
            writeToFile(groupFile, groupContent);
            
            // 创建profile文件
            File profileFile = new File(etcDir, "profile");
            String profileContent = 
                "#!/system/bin/sh\n" +
                "export PATH=/system/bin:/system/xbin:/sbin:/vendor/bin:/usr/bin:/bin\n" +
                "export HOME=/root\n" +
                "export USER=root\n" +
                "export LOGNAME=root\n" +
                "export PS1='[\\u@\\h \\W]\\$ '\n";
            writeToFile(profileFile, profileContent);
            
            // 设置权限
            sudoersFile.setReadable(true, false);
            sudoersFile.setWritable(false, false);
            sudoersFile.setExecutable(false, false);
            
            passwdFile.setReadable(true, false);
            passwdFile.setWritable(false, false);
            passwdFile.setExecutable(false, false);
            
            groupFile.setReadable(true, false);
            groupFile.setWritable(false, false);
            groupFile.setExecutable(false, false);
            
            profileFile.setReadable(true, false);
            profileFile.setWritable(false, false);
            profileFile.setExecutable(true, false);
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to configure root permissions", e);
        }
    }

    private void setupEnvironment() {
        try {
            // 创建环境变量文件
            File envFile = new File(etcDir, "environment");
            String envContent = 
                "PATH=/system/bin:/system/xbin:/sbin:/vendor/bin:/usr/bin:/bin\n" +
                "HOME=/root\n" +
                "USER=root\n" +
                "LOGNAME=root\n" +
                "LANG=en_US.UTF-8\n" +
                "LC_ALL=C\n";
            writeToFile(envFile, envContent);
            
            // 创建.bashrc文件
            File bashrcFile = new File(containerDir, "root/.bashrc");
            String bashrcContent = 
                "#!/system/bin/sh\n" +
                "export PATH=/system/bin:/system/xbin:/sbin:/vendor/bin:/usr/bin:/bin\n" +
                "export HOME=/root\n" +
                "export USER=root\n" +
                "export LOGNAME=root\n" +
                "alias ll='ls -la'\n" +
                "alias la='ls -A'\n" +
                "alias l='ls -CF'\n" +
                "alias grep='grep --color=auto'\n";
            writeToFile(bashrcFile, bashrcContent);
            
            // 创建root目录
            File rootDir = new File(containerDir, "root");
            if (!rootDir.exists()) {
                rootDir.mkdirs();
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to setup environment", e);
        }
    }

    public boolean grantRootAccess(String packageName) {
        try {
            // 为指定应用授予root权限
            File sudoersFile = new File(etcDir, "sudoers");
            String sudoersContent = readFromFile(sudoersFile);
            
            // 添加应用到sudoers
            String appEntry = packageName + " ALL=(ALL) NOPASSWD:ALL\n";
            if (!sudoersContent.contains(appEntry)) {
                sudoersContent += appEntry;
                writeToFile(sudoersFile, sudoersContent);
            }
            
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to grant root access", e);
            return false;
        }
    }

    public boolean revokeRootAccess(String packageName) {
        try {
            // 移除应用的root权限
            File sudoersFile = new File(etcDir, "sudoers");
            String sudoersContent = readFromFile(sudoersFile);
            
            // 移除应用条目
            String appEntry = packageName + " ALL=(ALL) NOPASSWD:ALL\n";
            if (sudoersContent.contains(appEntry)) {
                sudoersContent = sudoersContent.replace(appEntry, "");
                writeToFile(sudoersFile, sudoersContent);
            }
            
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to revoke root access", e);
            return false;
        }
    }

    private String readFromFile(File file) throws IOException {
        StringBuilder content = new StringBuilder();
        try (InputStream in = new java.io.FileInputStream(file)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                content.append(new String(buffer, 0, bytesRead));
            }
        }
        return content.toString();
    }

    private void writeToFile(File file, String content) throws IOException {
        try (OutputStream out = new java.io.FileOutputStream(file)) {
            out.write(content.getBytes());
        }
    }

    public String getRootPath() {
        return containerDir.getAbsolutePath();
    }

    public String getBinPath() {
        return binDir.getAbsolutePath();
    }

    public String getEtcPath() {
        return etcDir.getAbsolutePath();
    }
}