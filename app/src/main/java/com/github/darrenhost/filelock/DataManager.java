package com.github.darrenhost.filelock;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.*;

/**
 * 本地数据存储管理类
 * 管理账号信息、后缀映射、工作目录等配置
 */
public class DataManager {
    
    private static final String PREF_NAME = "FileLockPrefs";
    private static final String KEY_IS_INITIALIZED = "isInitialized";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_PASSWORD = "password";
    private static final String KEY_SUFFIX_MAPPING = "suffixMapping";
    private static final String KEY_WORK_DIR = "workDirectory";
    private static final String KEY_REMEMBER_USERNAME = "rememberUsername";
    private static final String KEY_APP_VERSION = "appVersion";
    private static final int CURRENT_APP_VERSION = 5; // v2.3.0
    
    // 支持的图片和视频格式
    private static final Set<String> SUPPORTED_SUFFIXES = new HashSet<String>() {{
        // 图片格式
        add("jpg"); add("jpeg"); add("png"); add("gif"); add("bmp");
        add("webp"); add("heic"); add("raw");
        // 视频格式
        add("mp4"); add("avi"); add("mov"); add("wmv"); add("mkv");
        add("flv"); add("webm"); add("m4v"); add("mpeg"); add("mpg"); add("3gp");
    }};
    
    private SharedPreferences prefs;
    private Context context;
    
    public DataManager(Context context) {
        this.context = context;
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }
    
    /**
     * 检查是否已初始化（已注册账号）
     */
    public boolean isInitialized() {
        return prefs.getBoolean(KEY_IS_INITIALIZED, false);
    }
    
    /**
     * 设置已初始化标志
     */
    public void setInitialized(boolean initialized) {
        prefs.edit().putBoolean(KEY_IS_INITIALIZED, initialized).apply();
    }
    
    /**
     * 注册账号
     */
    public boolean register(String username, String password) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_USERNAME, SecurityUtils.encrypt(username));
        editor.putString(KEY_PASSWORD, SecurityUtils.encrypt(password));
        editor.putBoolean(KEY_IS_INITIALIZED, true);
        editor.putInt(KEY_APP_VERSION, CURRENT_APP_VERSION);
        
        // 初始化默认后缀映射（使用字母反转规则）
        Map<String, String> defaultMapping = generateDefaultMapping();
        saveSuffixMapping(defaultMapping);
        
        // 设置默认工作目录
        editor.putString(KEY_WORK_DIR, context.getExternalFilesDir(null).getAbsolutePath());
        
        return editor.commit();
    }
    
    /**
     * 检查并迁移旧版本数据
     */
    public void checkAndMigrateData() {
        int savedVersion = prefs.getInt(KEY_APP_VERSION, 0);
        if (savedVersion < CURRENT_APP_VERSION) {
            // 旧版本数据，需要更新后缀映射
            Map<String, String> currentMapping = getSuffixMapping();
            
            // 检查是否是旧格式（所有值都是"lock"）
            boolean isOldFormat = true;
            for (String value : currentMapping.values()) {
                if (!"lock".equals(value)) {
                    isOldFormat = false;
                    break;
                }
            }
            
            // 如果是旧格式，重新生成新映射
            if (isOldFormat || savedVersion == 0) {
                Map<String, String> newMapping = generateDefaultMapping();
                saveSuffixMapping(newMapping);
            }
            
            // 更新版本号
            prefs.edit().putInt(KEY_APP_VERSION, CURRENT_APP_VERSION).apply();
        }
    }
    
    /**
     * 生成默认后缀映射（a-z 反转为 z-a）
     */
    public Map<String, String> generateDefaultMapping() {
        Map<String, String> mapping = new HashMap<>();
        for (String suffix : SUPPORTED_SUFFIXES) {
            String reversed = SecurityUtils.reverseAlphabet(suffix);
            mapping.put(suffix, reversed);
        }
        return mapping;
    }
    
    /**
     * 验证登录
     */
    public boolean validateLogin(String username, String password) {
        String storedUsername = SecurityUtils.decrypt(prefs.getString(KEY_USERNAME, ""));
        String storedPassword = SecurityUtils.decrypt(prefs.getString(KEY_PASSWORD, ""));
        
        return username.equals(storedUsername) && password.equals(storedPassword);
    }
    
    /**
     * 获取用户名
     */
    public String getUsername() {
        return SecurityUtils.decrypt(prefs.getString(KEY_USERNAME, ""));
    }
    
    /**
     * 修改密码
     */
    public boolean changePassword(String oldPassword, String newPassword) {
        String storedPassword = SecurityUtils.decrypt(prefs.getString(KEY_PASSWORD, ""));
        if (!oldPassword.equals(storedPassword)) {
            return false;
        }
        
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_PASSWORD, SecurityUtils.encrypt(newPassword));
        return editor.commit();
    }
    
    /**
     * 获取后缀映射
     */
    public Map<String, String> getSuffixMapping() {
        String json = prefs.getString(KEY_SUFFIX_MAPPING, null);
        if (json == null) {
            return generateDefaultMapping();
        }
        
        Map<String, String> mapping = new HashMap<>();
        try {
            JSONObject obj = new JSONObject(json);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                mapping.put(key, obj.getString(key));
            }
        } catch (JSONException e) {
            e.printStackTrace();
            return generateDefaultMapping();
        }
        return mapping;
    }
    
    /**
     * 保存后缀映射
     */
    public boolean saveSuffixMapping(Map<String, String> mapping) {
        try {
            JSONObject obj = new JSONObject();
            for (Map.Entry<String, String> entry : mapping.entrySet()) {
                obj.put(entry.getKey(), entry.getValue());
            }
            
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString(KEY_SUFFIX_MAPPING, obj.toString());
            return editor.commit();
        } catch (JSONException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * 添加后缀映射规则
     */
    public boolean addSuffixRule(String originalSuffix, String encryptedSuffix) {
        Map<String, String> mapping = getSuffixMapping();
        mapping.put(originalSuffix.toLowerCase().replace(".", ""), encryptedSuffix.toLowerCase().replace(".", ""));
        return saveSuffixMapping(mapping);
    }
    
    /**
     * 删除后缀映射规则
     */
    public boolean removeSuffixRule(String originalSuffix) {
        Map<String, String> mapping = getSuffixMapping();
        mapping.remove(originalSuffix.toLowerCase().replace(".", ""));
        return saveSuffixMapping(mapping);
    }
    
    /**
     * 获取工作目录
     */
    public String getWorkDirectory() {
        return prefs.getString(KEY_WORK_DIR, context.getExternalFilesDir(null).getAbsolutePath());
    }
    
    /**
     * 设置工作目录
     */
    public boolean setWorkDirectory(String path) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_WORK_DIR, path);
        return editor.commit();
    }
    
    /**
     * 获取加密后的文件后缀
     */
    public String getEncryptedSuffix(String originalSuffix) {
        Map<String, String> mapping = getSuffixMapping();
        String cleanSuffix = originalSuffix.toLowerCase().replace(".", "");
        String encrypted = mapping.get(cleanSuffix);
        
        // 如果映射中存在，使用映射值；否则使用字母反转
        if (encrypted != null) {
            return encrypted;
        }
        return SecurityUtils.reverseAlphabet(cleanSuffix);
    }
    
    /**
     * 获取解密后的原始后缀
     */
    public String getOriginalSuffix(String encryptedSuffix) {
        Map<String, String> mapping = getSuffixMapping();
        String cleanSuffix = encryptedSuffix.toLowerCase().replace(".", "");
        
        // 反向查找映射
        for (Map.Entry<String, String> entry : mapping.entrySet()) {
            if (entry.getValue().equals(cleanSuffix)) {
                return entry.getKey();
            }
        }
        
        // 如果不在映射中，尝试用字母反转还原
        return SecurityUtils.reverseAlphabet(cleanSuffix);
    }
    
    /**
     * 检查文件是否已加密（通过后缀判断）
     */
    public boolean isEncryptedFile(String fileName) {
        int lastDot = fileName.lastIndexOf(".");
        if (lastDot <= 0) {
            return false;
        }
        
        String suffix = fileName.substring(lastDot + 1).toLowerCase();
        Map<String, String> mapping = getSuffixMapping();
        
        // 检查是否是映射中的加密后缀
        for (String encryptedSuffix : mapping.values()) {
            if (encryptedSuffix.equals(suffix)) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * 获取所有映射规则说明
     */
    public String getMappingDescription() {
        return "默认规则：字母反转 (a↔z, b↔y, c↔x...)\n例如：jpg → qlt, png → kmT";
    }
    
    /**
     * 记住用户名
     */
    public void saveUsername(String username) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_USERNAME, SecurityUtils.encrypt(username));
        editor.putBoolean(KEY_REMEMBER_USERNAME, true);
        editor.apply();
    }
    
    /**
     * 获取记住的用户名
     */
    public String getRememberedUsername() {
        if (prefs.getBoolean(KEY_REMEMBER_USERNAME, false)) {
            return SecurityUtils.decrypt(prefs.getString(KEY_USERNAME, ""));
        }
        return "";
    }
    
    /**
     * 清除记住的用户名
     */
    public void clearRememberedUsername() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.remove(KEY_USERNAME);
        editor.putBoolean(KEY_REMEMBER_USERNAME, false);
        editor.apply();
    }
    
    /**
     * 清除所有数据（用于卸载或重置）
     */
    public void clearAll() {
        prefs.edit().clear().apply();
    }
}
