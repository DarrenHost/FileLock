package com.github.darrenhost.filelock;

import android.app.Application;
import android.content.Context;
import android.os.Build;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 全局异常捕获和日志记录
 */
public class AppApplication extends Application {
    
    private static AppApplication instance;
    
    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        
        // 注册全局异常捕获
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            saveCrashLog(throwable);
            android.os.Process.killProcess(android.os.Process.myPid());
            System.exit(1);
        });
    }
    
    public static AppApplication getInstance() {
        return instance;
    }
    
    /**
     * 保存崩溃日志
     */
    private void saveCrashLog(Throwable throwable) {
        try {
            // 创建 logs 目录
            File logsDir = new File(getExternalFilesDir(null), "logs");
            if (!logsDir.exists()) {
                logsDir.mkdirs();
            }
            
            // 生成日志文件名
            String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault())
                .format(new Date());
            String logFileName = "crash_" + timestamp + ".log";
            File logFile = new File(logsDir, logFileName);
            
            // 写入日志
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            throwable.printStackTrace(pw);
            
            // 添加设备信息
            StringBuilder sb = new StringBuilder();
            sb.append("========== Crash Log ==========\n");
            sb.append("Time: ").append(timestamp).append("\n");
            sb.append("App Version: 2.7.0 (9)\n");
            sb.append("Device: ").append(Build.MODEL).append("\n");
            sb.append("Android Version: ").append(Build.VERSION.RELEASE)
              .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
            sb.append("Manufacturer: ").append(Build.MANUFACTURER).append("\n");
            sb.append("\n========== Stack Trace ==========\n");
            sb.append(sw.toString());
            sb.append("\n================================\n");
            
            FileWriter writer = new FileWriter(logFile);
            writer.write(sb.toString());
            writer.close();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
