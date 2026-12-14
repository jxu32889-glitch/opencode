package com.example.androidvirtual;

import android.content.Context;
import android.os.Environment;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;

public class VirtualAndroidManager {

    private static final String TAG = "VirtualAndroidManager";
    private final Context context;
    private final File containerDir;
    private final File kernelDir;
    private final File systemDir;
    private final File dataDir;
    private final File cacheDir;
    private final File sdcardDir;
    private final AssetsManager assetsManager;
    private final SystemTools systemTools;
    private final NetworkManager networkManager;
    private boolean isInitialized = false;

    public VirtualAndroidManager(Context context) {
        this.context = context;
        this.containerDir = new File(context.getFilesDir(), "android-container");
        this.kernelDir = new File(containerDir, "kernel");
        this.systemDir = new File(containerDir, "system");
        this.dataDir = new File(containerDir, "data");
        this.cacheDir = new File(containerDir, "cache");
        this.sdcardDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "android-virtual-sdcard");
        this.assetsManager = new AssetsManager(context);
        this.systemTools = new SystemTools(context);
        this.networkManager = new NetworkManager(context);
    }

    public boolean isVirtualizationSupported() {
        try {
            // 检查是否支持ARM架构
            String arch = System.getProperty("os.arch");
            if (!arch.contains("arm") && !arch.contains("aarch64")) {
                Log.e(TAG, "Unsupported architecture: " + arch);
                return false;
            }

            // 检查是否有必要的二进制文件
            File qemuBinary = assetsManager.getQEMUBinary();
            if (!qemuBinary.exists()) {
                Log.e(TAG, "QEMU binary not found");
                return false;
            }

            // 检查是否有内核文件
            File kernelFile = assetsManager.getKernelFile();
            if (!kernelFile.exists()) {
                Log.e(TAG, "Kernel not found");
                return false;
            }

            // 检查是否有系统镜像
            File systemImage = assetsManager.getSystemImage();
            if (!systemImage.exists()) {
                Log.e(TAG, "System image not found");
                return false;
            }

            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error checking virtualization support", e);
            return false;
        }
    }

    public boolean isInitialized() {
        return isInitialized;
    }

    public void initialize() {
        if (isInitialized) {
            return;
        }

        try {
            Log.i(TAG, "Initializing virtual Android environment...");
            
            // 1. 创建容器目录结构
            createDirectoryStructure();
            
            // 2. 提取资源文件
            assetsManager.extractQEMU();
            assetsManager.extractKernel();
            assetsManager.extractSystemImage();
            assetsManager.extractRootTools();
            assetsManager.extractAppStoreApps();
            
            // 3. 设置内核文件
            setupKernel();
            
            // 4. 设置系统文件
            setupSystemFiles();
            
            // 5. 设置root环境
            setupRootEnvironment();
            
            // 6. 设置存储卡
            setupStorageCard();
            
            // 7. 提取系统工具
            systemTools.extractSystemTools();
            systemTools.createSystemDirectories();
            systemTools.createSystemConfigFiles();
            
            // 8. 设置网络配置
            networkManager.createNetworkConfig();
            networkManager.applyNetworkConfig();
            
            isInitialized = true;
            Log.i(TAG, "Virtual Android environment initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize virtual Android environment", e);
        }
    }

    private void createDirectoryStructure() {
        // 创建所有必要的目录
        createDirSilently(kernelDir);
        createDirSilently(systemDir);
        createDirSilently(dataDir);
        createDirSilently(cacheDir);
        createDirSilently(sdcardDir);
    }

    private void createDirSilently(File dir) {
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    private void setupKernel() {
        try {
            // 提取内核文件
            assetsManager.extractKernel();
            // 复制到容器目录
            File kernelFile = new File(kernelDir, "kernel-qemu");
            if (!kernelFile.exists()) {
                copyFile(assetsManager.getKernelFile(), kernelFile);
            }
        } catch (IOException e) {
            Log.e(TAG, "Failed to setup kernel", e);
        }
    }

    private void setupSystemFiles() {
        try {
            // 提取系统镜像
            assetsManager.extractSystemImage();
            // 复制系统镜像到容器目录
            File systemImage = new File(systemDir, "system.img");
            if (!systemImage.exists()) {
                copyFile(assetsManager.getSystemImage(), systemImage);
            }
            
            // 创建系统目录结构
            createDirSilently(new File(systemDir, "bin"));
            createDirSilently(new File(systemDir, "lib"));
            createDirSilently(new File(systemDir, "etc"));
            createDirSilently(new File(systemDir, "usr"));
            createDirSilently(new File(systemDir, "opt"));
            createDirSilently(new File(systemDir, "var"));
            createDirSilently(new File(systemDir, "usr/src"));
            
            // 复制必要的系统文件
            copySystemFiles();
        } catch (IOException e) {
            Log.e(TAG, "Failed to setup system files", e);
        }
    }

    private void setupRootEnvironment() {
        try {
            // 提取root工具
            assetsManager.extractRootTools();
            
            // 创建root用户目录结构
            File rootDir = new File(containerDir, "root");
            if (!rootDir.exists()) {
                rootDir.mkdirs();
            }
            
            // 创建bin目录
            File binDir = new File(containerDir, "bin");
            if (!binDir.exists()) {
                createDirSilently(binDir);
            }
            
            // 创建etc目录
            File etcDir = new File(containerDir, "etc");
            if (!etcDir.exists()) {
                createDirSilently(etcDir);
            }
            
            // 创建usr目录
            File usrDir = new File(containerDir, "usr");
            if (!usrDir.exists()) {
                createDirSilently(usrDir);
                createDirSilently(new File(usrDir, "bin"));
                createDirSilently(new File(usrDir, "lib"));
                createDirSilently(new File(usrDir, "include"));
                createDirSilently(new File(usrDir, "share"));
            }
            
            // 复制root工具到容器目录
            copyRootToolsToContainer();
            
        } catch (IOException e) {
            Log.e(TAG, "Failed to setup root environment", e);
        }
    }

    private void setupStorageCard() {
        // 创建SD卡目录结构
        if (!sdcardDir.exists()) {
            sdcardDir.mkdirs();
        }
        
        // 创建Android目录
        File androidDir = new File(sdcardDir, "Android");
        if (!androidDir.exists()) {
            androidDir.mkdirs();
        }
        
        // 创建media目录
        File mediaDir = new File(sdcardDir, "media");
        if (!mediaDir.exists()) {
            mediaDir.mkdirs();
        }
    }

    private void copyFile(File source, File dest) throws IOException {
        try (InputStream in = new FileInputStream(source);
             OutputStream out = new FileOutputStream(dest)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }
    
    private void copySystemFiles() throws IOException {
        // 复制必要的系统库
        copyFile(new File(assetsManager.getAssetsDir(), "system/lib/libc.so"), new File(systemDir, "lib/libc.so"));
        copyFile(new File(assetsManager.getAssetsDir(), "system/lib/liblog.so"), new File(systemDir, "lib/liblog.so"));
        copyFile(new File(assetsManager.getAssetsDir(), "system/lib/libutils.so"), new File(systemDir, "lib/libutils.so"));
        
        // 复制init脚本
        copyFile(new File(assetsManager.getAssetsDir(), "system/init.rc"), new File(systemDir, "init.rc"));
    }
    
    private void copyRootToolsToContainer() throws IOException {
        // 复制su到容器bin目录
        copyFile(assetsManager.getSuBinary(), new File(containerDir, "bin/su"));
        copyFile(assetsManager.getSuBinary(), new File(containerDir, "root/su"));
        
        // 复制busybox到容器bin目录
        copyFile(assetsManager.getBusybox(), new File(containerDir, "bin/busybox"));
        copyFile(assetsManager.getBusybox(), new File(containerDir, "root/busybox"));
        
        // 设置可执行权限
        new File(containerDir, "bin/su").setExecutable(true, false);
        new File(containerDir, "root/su").setExecutable(true, false);
        new File(containerDir, "bin/busybox").setExecutable(true, false);
        new File(containerDir, "root/busybox").setExecutable(true, false);
    }

    private void createDirSilently(File dir) {
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    public boolean start() {
        if (isInitialized) {
            Log.w(TAG, "Virtual Android environment already initialized");
            return true;
        }
        
        if (!isVirtualizationSupported()) {
            Log.e(TAG, "Virtualization not supported");
            return false;
        }
        
        try {
            initialize();
            return startQEMU();
        } catch (Exception e) {
            Log.e(TAG, "Failed to start virtual Android", e);
            return false;
        }
    }

    private boolean startQEMU() {
        try {
            // 确保所有目录都已创建
            if (!isInitialized) {
                initialize();
            }
            
            // 设置root权限
            setupRootEnvironment();
            
            // 设置存储卡
            setupStorageCard();
            
            // 启动QEMU
            return startVirtualProcess();
        } catch (Exception e) {
            Log.e(TAG, "Error starting QEMU", e);
            return false;
        }
    }

    private boolean startVirtualProcess() {
        try {
            // 提取必要的资源
            assetsManager.extractQEMU();
            assetsManager.extractKernel();
            assetsManager.extractSystemImage();
            
            // 启动QEMU
            String qemuPath = assetsManager.getQEMUBinary().getAbsolutePath();
            String kernelPath = assetsManager.getKernelFile().getAbsolutePath();
            String systemImagePath = assetsManager.getSystemImage().getAbsolutePath();
            
            String[] cmd = {
                qemuPath,
                "-kernel", kernelPath,
                "-m", "512",
                "-append", "androidboot.hardware=ranchu",
                "-initrd", systemImagePath,
                "-virtfs", "local,path=" + containerDir.getAbsolutePath() + 
                           ",mount_tag=android,security_model=passthrough",
                "-nographic",
                "-monitor", "none",
                "-serial", "stdio"
            };
            
            Log.i(TAG, "Starting QEMU with command: " + Arrays.toString(cmd));
            
            qemuProcess = Runtime.getRuntime().exec(cmd);
            isRunning = true;
            
            // 启动监控线程
            startMonitoring();
            
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Failed to start QEMU process", e);
            return false;
        }
    }

    private void startMonitoring() {
        qemuMonitorThread = new Thread(() -> {
            try {
                if (qemuProcess != null) {
                    InputStream inputStream = qemuProcess.getInputStream();
                    byte[] buffer = new byte[1024];
                    int bytesRead;
                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        String output = new String(buffer, 0, bytesRead);
                        Log.d(TAG, "QEMU Output: " + output);
                        // 可以在这里添加实时日志显示到UI
                    }
                }
            } catch (IOException e) {
                Log.e(TAG, "Error reading QEMU output", e);
            }
        });
        qemuMonitorThread.start();
    }

    public boolean isRunning() {
        return isRunning;
    }

    public String getContainerPath() {
        return containerDir.getAbsolutePath();
    }

    public String getKernelPath() {
        return kernelDir.getAbsolutePath();
    }

    public String getSystemPath() {
        return systemDir.getAbsolutePath();
    }

    public String getDataPath() {
        return dataDir.getAbsolutePath();
    }

    public String getCachePath() {
        return cacheDir.getAbsolutePath();
    }

    public String getSdcardPath() {
        return sdcardDir.getAbsolutePath();
    }

    public boolean isRunning() {
        return isRunning;
    }

    public void stop() {
        if (qemuProcess != null) {
            try {
                qemuProcess.destroy();
                qemuProcess.waitFor();
            } catch (Exception e) {
                Log.e(TAG, "Error stopping virtual Android", e);
            }
        }
        isRunning = false;
    }
}