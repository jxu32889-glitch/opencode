package com.example.androidvirtual;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class SystemTools {

    private static final String TAG = "SystemTools";
    private final Context context;
    private final File toolsDir;
    private final AssetsManager assetsManager;
    
    public SystemTools(Context context) {
        this.context = context;
        this.toolsDir = new File(context.getFilesDir(), "tools");
        this.assetsManager = new AssetsManager(context);
        ensureToolsDirExists();
    }
    
    private void ensureToolsDirExists() {
        if (!toolsDir.exists()) {
            toolsDir.mkdirs();
        }
    }
    
    public void extractSystemTools() throws IOException {
        Log.i(TAG, "Extracting system tools...");
        
        // 提取基本的Linux工具
        extractTool("busybox", "busybox");
        extractTool("su", "su");
        extractTool("sh", "sh");
        extractTool("ls", "ls");
        extractTool("cp", "cp");
        extractTool("mv", "mv");
        extractTool("rm", "rm");
        extractTool("mkdir", "mkdir");
        extractTool("rmdir", "rmdir");
        extractTool("chmod", "chmod");
        extractTool("chown", "chown");
        extractTool("df", "df");
        extractTool("du", "du");
        extractTool("ps", "ps");
        extractTool("kill", "kill");
        extractTool("top", "top");
        extractTool("cat", "cat");
        extractTool("echo", "echo");
        extractTool("grep", "grep");
        extractTool("find", "find");
        extractTool("tar", "tar");
        extractTool("zip", "zip");
        extractTool("unzip", "unzip");
        extractTool("wget", "wget");
        extractTool("curl", "curl");
        extractTool("ssh", "ssh");
        extractTool("scp", "scp");
        extractTool("rsync", "rsync");
        extractTool("ping", "ping");
        extractTool("netstat", "netstat");
        extractTool("ifconfig", "ifconfig");
        extractTool("route", "route");
        extractTool("nslookup", "nslookup");
        extractTool("mount", "mount");
        extractTool("umount", "umount");
        extractTool("fdisk", "fdisk");
        extractTool("mkfs", "mkfs");
        extractTool("fsck", "fsck");
        
        Log.i(TAG, "System tools extracted successfully");
    }
    
    private void extractTool(String toolName, String assetPath) throws IOException {
        File toolFile = new File(toolsDir, toolName);
        if (!toolFile.exists()) {
            Log.i(TAG, "Extracting " + toolName + "...");
            copyAssetToStorage("tools/" + assetPath, toolFile);
            toolFile.setExecutable(true, false);
        }
    }
    
    private void copyAssetToStorage(String assetPath, File destFile) throws IOException {
        try (InputStream in = context.getAssets().open(assetPath);
             OutputStream out = new FileOutputStream(destFile)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }
    
    public File getToolsDir() {
        return toolsDir;
    }
    
    public File getTool(String toolName) {
        return new File(toolsDir, toolName);
    }
    
    public boolean isToolAvailable(String toolName) {
        File toolFile = new File(toolsDir, toolName);
        return toolFile.exists() && toolFile.canExecute();
    }
    
    public String getToolPath(String toolName) {
        File toolFile = new File(toolsDir, toolName);
        if (toolFile.exists() && toolFile.canExecute()) {
            return toolFile.getAbsolutePath();
        }
        return null;
    }
    
    public void createSystemDirectories() {
        // 创建基本的系统目录结构
        String[] directories = {
            "/system/bin",
            "/system/sbin",
            "/system/xbin",
            "/system/lib",
            "/system/lib64",
            "/system/etc",
            "/system/usr",
            "/system/usr/bin",
            "/system/usr/sbin",
            "/system/usr/lib",
            "/system/usr/lib64",
            "/system/var",
            "/system/var/log",
            "/system/var/run",
            "/system/var/tmp",
            "/system/tmp",
            "/data",
            "/data/data",
            "/data/local",
            "/data/local/tmp",
            "/sdcard",
            "/mnt",
            "/proc",
            "/sys",
            "/dev"
        };
        
        for (String dirPath : directories) {
            File dir = new File(toolsDir, dirPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }
        }
    }
    
    public void createSystemConfigFiles() {
        // 创建基本的系统配置文件
        createInitScript();
        createProfileScript();
        createEnvironmentFile();
        createFstabFile();
        createGroupFile();
        createPasswdFile();
    }
    
    private void createInitScript() {
        File initScript = new File(toolsDir, "init.sh");
        if (!initScript.exists()) {
            String scriptContent = "#!/system/bin/sh\n" +
                "# Android Virtual Machine init script\n" +
                "\n" +
                "# Set up environment\n" +
                "export PATH=/system/bin:/system/xbin:/sbin:/vendor/bin\n" +
                "export LD_LIBRARY_PATH=/system/lib:/system/lib64\n" +
                "\n" +
                "# Mount essential filesystems\n" +
                "mount -t proc proc /proc\n" +
                "mount -t sysfs sysfs /sys\n" +
                "mount -t tmpfs tmpfs /dev\n" +
                "\n" +
                "# Create device nodes\n" +
                "mknod /dev/null c 1 3\n" +
                "mknod /dev/zero c 1 5\n" +
                "mknod /dev/urandom c 1 9\n" +
                "mknod /dev/random c 1 8\n" +
                "mknod /dev/tty c 5 0\n" +
                "\n" +
                "# Start services\n" +
                "/system/bin/sh /system/etc/init.sh\n" +
                "\n" +
                "# Start shell\n" +
                "/system/bin/sh\n";
            
            try {
                java.io.FileWriter writer = new java.io.FileWriter(initScript);
                writer.write(scriptContent);
                writer.close();
                initScript.setExecutable(true, false);
            } catch (IOException e) {
                Log.e(TAG, "Failed to create init script", e);
            }
        }
    }
    
    private void createProfileScript() {
        File profileScript = new File(toolsDir, "profile");
        if (!profileScript.exists()) {
            String scriptContent = "# System-wide profile\n" +
                "\n" +
                "# PATH\n" +
                "PATH=\"/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin\"\n" +
                "export PATH\n" +
                "\n" +
                "# Environment variables\n" +
                "HOME=\"/root\"\n" +
                "USER=\"root\"\n" +
                "LOGNAME=\"root\"\n" +
                "TERM=\"xterm\"\n" +
                "SHELL=\"/system/bin/sh\"\n" +
                "LANG=\"C\"\n" +
                "export HOME USER LOGNAME TERM SHELL LANG\n" +
                "\n" +
                "# History\n" +
                "HISTSIZE=1000\n" +
                "HISTFILESIZE=2000\n" +
                "export HISTSIZE HISTFILESIZE\n" +
                "\n" +
                "# Aliases\n" +
                "alias ll='ls -alF'\n" +
                "alias la='ls -A'\n" +
                "alias l='ls -CF'\n" +
                "alias grep='grep --color=auto'\n" +
                "alias fgrep='fgrep --color=auto'\n" +
                "alias egrep='egrep --color=auto'\n" +
                "\n" +
                "# Functions\n" +
                "cd() {\n" +
                "    builtin cd \"$@\" && ls\n" +
                "}\n";
            
            try {
                java.io.FileWriter writer = new java.io.FileWriter(profileScript);
                writer.write(scriptContent);
                writer.close();
            } catch (IOException e) {
                Log.e(TAG, "Failed to create profile script", e);
            }
        }
    }
    
    private void createEnvironmentFile() {
        File envFile = new File(toolsDir, "environment");
        if (!envFile.exists()) {
            String envContent = "# System environment\n" +
                "PATH=\"/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin\"\n" +
                "ANDROID_ROOT=\"/system\"\n" +
                "ANDROID_DATA=\"/data\"\n" +
                "EXTERNAL_STORAGE=\"/sdcard\"\n" +
                "BOOTCLASSPATH=\"/system/framework/core.jar:/system/framework/core-junit.jar:/system/framework/ext.jar:/system/framework/framework.jar:/system/framework/telephony.jar:/system/framework/voip.jar:/system/framework/mms.jar\"\n";
            
            try {
                java.io.FileWriter writer = new java.io.FileWriter(envFile);
                writer.write(envContent);
                writer.close();
            } catch (IOException e) {
                Log.e(TAG, "Failed to create environment file", e);
            }
        }
    }
    
    private void createFstabFile() {
        File fstabFile = new File(toolsDir, "fstab");
        if (!fstabFile.exists()) {
            String fstabContent = "# Android Virtual Machine fstab\n" +
                "\n" +
                "# Mount points\n" +
                "system /system ext4 ro\n" +
                "data /data ext4 rw\n" +
                "cache /cache ext4 rw\n" +
                "sdcard /sdcard vfat rw\n" +
                "proc /proc proc defaults\n" +
                "sysfs /sys sysfs defaults\n" +
                "devpts /devpts devpts defaults\n" +
                "tmpfs /tmp tmpfs defaults\n";
            
            try {
                java.io.FileWriter writer = new java.io.FileWriter(fstabFile);
                writer.write(fstabContent);
                writer.close();
            } catch (IOException e) {
                Log.e(TAG, "Failed to create fstab file", e);
            }
        }
    }
    
    private void createGroupFile() {
        File groupFile = new File(toolsDir, "group");
        if (!groupFile.exists()) {
            String groupContent = "# System groups\n" +
                "root:x:0:\n" +
                "system:x:1:\n" +
                "radio:x:2:\n" +
                "bluetooth:x:3:\n" +
                "graphics:x:4:\n" +
                "input:x:5:\n" +
                "audio:x:6:\n" +
                "camera:x:7:\n" +
                "log:x:8:\n" +
                "compass:x:9:\n" +
                "media:x:10:\n" +
                "sdcard_r:x:11:\n" +
                "vpn:x:12:\n" +
                "net_bt_admin:x:13:\n" +
                "net_bt:x:14:\n" +
                "inet:x:15:\n" +
                "net_raw:x:16:\n" +
                "wifi:x:17:\n" +
                "dhcp:x:18:\n" +
                "shell:x:2000:\n" +
                "cache:x:2001:\n" +
                "diag:x:2002:\n";
            
            try {
                java.io.FileWriter writer = new java.io.FileWriter(groupFile);
                writer.write(groupContent);
                writer.close();
            } catch (IOException e) {
                Log.e(TAG, "Failed to create group file", e);
            }
        }
    }
    
    private void createPasswdFile() {
        File passwdFile = new File(toolsDir, "passwd");
        if (!passwdFile.exists()) {
            String passwdContent = "# System users\n" +
                "root:x:0:0:root:/system/bin/sh:/system/bin/sh\n" +
                "system:x:1:1:system:/system:/system/bin/sh\n" +
                "radio:x:2:2:radio:/system:/system/bin/sh\n" +
                "bluetooth:x:3:3:bluetooth:/system:/system/bin/sh\n" +
                "graphics:x:4:4:graphics:/system:/system/bin/sh\n" +
                "input:x:5:5:input:/system:/system/bin/sh\n" +
                "audio:x:6:6:audio:/system:/system/bin/sh\n" +
                "camera:x:7:7:camera:/system:/system/bin/sh\n" +
                "log:x:8:8:log:/system:/system/bin/sh\n" +
                "compass:x:9:9:compass:/system:/system/bin/sh\n" +
                "media:x:10:10:media:/system:/system/bin/sh\n" +
                "sdcard_r:x:11:11:sdcard_r:/system:/system/bin/sh\n" +
                "vpn:x:12:12:vpn:/system:/system/bin/sh\n" +
                "net_bt_admin:x:13:13:net_bt_admin:/system:/system/bin/sh\n" +
                "net_bt:x:14:14:net_bt:/system:/system/bin/sh\n" +
                "inet:x:15:15:inet:/system:/system/bin/sh\n" +
                "net_raw:x:16:16:net_raw:/system:/system/bin/sh\n" +
                "wifi:x:17:17:wifi:/system:/system/bin/sh\n" +
                "dhcp:x:18:18:dhcp:/system:/system/bin/sh\n" +
                "shell:x:2000:2000:shell:/system:/system/bin/sh\n" +
                "cache:x:2001:2001:cache:/system:/system/bin/sh\n" +
                "diag:x:2002:2002:diag:/system:/system/bin/sh\n";
            
            try {
                java.io.FileWriter writer = new java.io.FileWriter(passwdFile);
                writer.write(passwdContent);
                writer.close();
            } catch (IOException e) {
                Log.e(TAG, "Failed to create passwd file", e);
            }
        }
    }
}