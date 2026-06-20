package com.github.darrenhost.filelock;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.io.File;
import java.util.*;

/**
 * 设置界面
 */
public class SettingsActivity extends AppCompatActivity {
    
    private EditText editTextOldPassword;
    private EditText editTextNewPassword;
    private EditText editTextConfirmPassword;
    private Button buttonChangePassword;
    private EditText editTextOriginalSuffix;
    private EditText editTextEncryptedSuffix;
    private Button buttonAddRule;
    private Button buttonDeleteRule;
    private TextView textViewRules;
    private TextView textViewWorkDir;
    private Button buttonSelectWorkDir;
    private Button buttonResetWorkDir;
    private Button buttonLogout;
    private ImageButton buttonBack;
    
    private DataManager dataManager;
    private Map<String, String> suffixMapping;
    
    // 使用新的 ActivityResultLauncher
    private ActivityResultLauncher<Intent> directoryLauncher;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        
        dataManager = new DataManager(this);
        suffixMapping = dataManager.getSuffixMapping();
        
        // 注册目录选择器回调
        directoryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        // 获取持久化权限
                        getContentResolver().takePersistableUriPermission(
                            uri, 
                            Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        );
                        // 保存 URI 字符串
                        dataManager.setWorkDirectory(uri.toString());
                        textViewWorkDir.setText("已选择目录：" + uri.getLastPathSegment());
                        Toast.makeText(this, "✅ Directory updated", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        );
        
        initViews();
        loadSettings();
    }
    
    private void initViews() {
        editTextOldPassword = findViewById(R.id.editTextOldPassword);
        editTextNewPassword = findViewById(R.id.editTextNewPassword);
        editTextConfirmPassword = findViewById(R.id.editTextConfirmPassword);
        buttonChangePassword = findViewById(R.id.buttonChangePassword);
        editTextOriginalSuffix = findViewById(R.id.editTextOriginalSuffix);
        editTextEncryptedSuffix = findViewById(R.id.editTextEncryptedSuffix);
        buttonAddRule = findViewById(R.id.buttonAddRule);
        buttonDeleteRule = findViewById(R.id.buttonDeleteRule);
        textViewRules = findViewById(R.id.textViewRules);
        textViewWorkDir = findViewById(R.id.textViewWorkDir);
        buttonSelectWorkDir = findViewById(R.id.buttonSelectWorkDir);
        buttonResetWorkDir = findViewById(R.id.buttonResetWorkDir);
        buttonLogout = findViewById(R.id.buttonLogout);
        buttonBack = findViewById(R.id.buttonBack);
        
        buttonBack.setOnClickListener(v -> finish());
        buttonChangePassword.setOnClickListener(v -> handleChangePassword());
        buttonAddRule.setOnClickListener(v -> handleAddRule());
        buttonDeleteRule.setOnClickListener(v -> handleDeleteRule());
        buttonSelectWorkDir.setOnClickListener(v -> selectWorkDirectory());
        buttonResetWorkDir.setOnClickListener(v -> resetWorkDirectory());
        buttonLogout.setOnClickListener(v -> handleLogout());
    }
    
    private void loadSettings() {
        updateRulesDisplay();
        
        String workDir = dataManager.getWorkDirectory();
        if (workDir.startsWith("content://")) {
            textViewWorkDir.setText("已选择目录：" + workDir.substring(workDir.lastIndexOf('/') + 1));
        } else {
            textViewWorkDir.setText(workDir);
        }
    }
    
    private void updateRulesDisplay() {
        StringBuilder sb = new StringBuilder("📋 映射规则：字母反转 (a↔z, b↔y, c↔x...)\n\n");
        sb.append("示例：\n");
        sb.append("  • jpg → qlt\n");
        sb.append("  • png → kmT\n");
        sb.append("  • mp4 → nkT\n");
        sb.append("  • avi → zer\n\n");
        
        Map<String, String> mapping = dataManager.getSuffixMapping();
        List<String> keys = new ArrayList<>(mapping.keySet());
        Collections.sort(keys);
        
        sb.append("当前支持的格式：\n\n");
        for (String key : keys) {
            sb.append("• .").append(key).append(" → .").append(mapping.get(key)).append("\n");
        }
        
        textViewRules.setText(sb.toString());
    }
    
    private void handleChangePassword() {
        String oldPassword = editTextOldPassword.getText().toString().trim();
        String newPassword = editTextNewPassword.getText().toString().trim();
        String confirmPassword = editTextConfirmPassword.getText().toString().trim();
        
        if (oldPassword.isEmpty()) {
            Toast.makeText(this, "Please enter old password", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (newPassword.isEmpty()) {
            Toast.makeText(this, "Please enter new password", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (confirmPassword.isEmpty()) {
            Toast.makeText(this, "Please confirm new password", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (!newPassword.equals(confirmPassword)) {
            Toast.makeText(this, "New passwords do not match", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (dataManager.changePassword(oldPassword, newPassword)) {
            Toast.makeText(this, "✅ Password changed successfully", Toast.LENGTH_SHORT).show();
            editTextOldPassword.setText("");
            editTextNewPassword.setText("");
            editTextConfirmPassword.setText("");
        } else {
            Toast.makeText(this, "❌ Old password incorrect", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void handleAddRule() {
        String originalSuffix = editTextOriginalSuffix.getText().toString().trim().toLowerCase();
        String encryptedSuffix = editTextEncryptedSuffix.getText().toString().trim().toLowerCase();
        
        if (originalSuffix.startsWith(".")) {
            originalSuffix = originalSuffix.substring(1);
        }
        if (encryptedSuffix.startsWith(".")) {
            encryptedSuffix = encryptedSuffix.substring(1);
        }
        
        if (originalSuffix.isEmpty()) {
            Toast.makeText(this, "Please enter original suffix", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (encryptedSuffix.isEmpty()) {
            // 如果未输入加密后缀，使用字母反转规则自动生成
            encryptedSuffix = SecurityUtils.reverseAlphabet(originalSuffix);
            editTextEncryptedSuffix.setText(encryptedSuffix);
        }
        
        suffixMapping.put(originalSuffix, encryptedSuffix);
        
        if (dataManager.saveSuffixMapping(suffixMapping)) {
            Toast.makeText(this, "✅ Added successfully", Toast.LENGTH_SHORT).show();
            editTextOriginalSuffix.setText("");
            editTextEncryptedSuffix.setText("");
            updateRulesDisplay();
        } else {
            Toast.makeText(this, "❌ Add failed", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void handleDeleteRule() {
        String originalSuffix = editTextOriginalSuffix.getText().toString().trim().toLowerCase();
        
        if (originalSuffix.startsWith(".")) {
            originalSuffix = originalSuffix.substring(1);
        }
        
        if (originalSuffix.isEmpty()) {
            Toast.makeText(this, "Please enter suffix to delete", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (!suffixMapping.containsKey(originalSuffix)) {
            Toast.makeText(this, "Suffix rule not found", Toast.LENGTH_SHORT).show();
            return;
        }
        
        final String suffixToDelete = originalSuffix;
        
        new AlertDialog.Builder(this)
            .setTitle("Confirm Delete")
            .setMessage("Delete ." + suffixToDelete + " mapping rule?")
            .setPositiveButton("Delete", (dialog, which) -> {
                suffixMapping.remove(suffixToDelete);
                if (dataManager.saveSuffixMapping(suffixMapping)) {
                    Toast.makeText(SettingsActivity.this, "✅ Deleted successfully", Toast.LENGTH_SHORT).show();
                    editTextOriginalSuffix.setText("");
                    editTextEncryptedSuffix.setText("");
                    updateRulesDisplay();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    private void selectWorkDirectory() {
        // 使用 Storage Access Framework 选择目录
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        directoryLauncher.launch(intent);
    }
    
    private void resetWorkDirectory() {
        String defaultDir = Environment.getExternalStorageDirectory().getAbsolutePath();
        dataManager.setWorkDirectory(defaultDir);
        textViewWorkDir.setText(defaultDir);
        Toast.makeText(this, "✅ Reset to default directory", Toast.LENGTH_SHORT).show();
    }
    
    private void handleLogout() {
        new AlertDialog.Builder(this)
            .setTitle("Confirm Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Logout", (dialog, which) -> {
                Intent intent = new Intent(SettingsActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            })
            .setNegativeButton("取消", null)
            .show();
    }
}
