package com.github.darrenhost.filelock;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.io.File;
import java.util.*;

/**
 * 主界面 - 文件浏览与加解密
 */
public class MainActivity extends AppCompatActivity {
    
    private static final int PERMISSION_REQUEST_CODE = 100;
    
    private TextView textViewPath;
    private TextView textViewPathSub;
    private RecyclerView recyclerViewFiles;
    private ImageButton buttonBack;
    private ImageButton buttonSettings;
    private ImageButton buttonHome;
    private View filterBar;
    private View buttonFilterAll;
    private View buttonFilterEncrypted;
    private View buttonFilterNormal;
    private View cardBatchOps;
    private View buttonEncrypt;
    private View buttonDecrypt;
    private View buttonSelectAll;
    private View buttonCancelSelect;
    private File currentDirectory;
    private List<FileItem> fileList;
    private List<FileItem> filteredList;
    private FileAdapter adapter;
    private DataManager dataManager;
    private Set<Integer> selectedPositions = new HashSet<>();
    private int currentFilter = FILTER_ALL; // 0=全部，1=已加密，2=未加密
    
    private static final int FILTER_ALL = 0;
    private static final int FILTER_ENCRYPTED = 1;
    private static final int FILTER_NORMAL = 2;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        dataManager = new DataManager(this);
        
        // 检查并迁移旧版本数据
        dataManager.checkAndMigrateData();
        
        // 检查权限
        if (!checkPermissions()) {
            requestPermissions();
            return;
        }
        
        initViews();
        
        // 加载工作目录
        String workDirPath = dataManager.getWorkDirectory();
        currentDirectory = new File(workDirPath);
        if (!currentDirectory.exists()) {
            currentDirectory = Environment.getExternalStorageDirectory();
        }
        
        loadFiles();
    }
    
    private boolean checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        } else {
            int read = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE);
            int write = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE);
            return read == PackageManager.PERMISSION_GRANTED && write == PackageManager.PERMISSION_GRANTED;
        }
    }
    
    private void requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                startActivity(intent);
            }
        } else {
            ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE},
                PERMISSION_REQUEST_CODE);
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initViews();
                currentDirectory = Environment.getExternalStorageDirectory();
                loadFiles();
            } else {
                Toast.makeText(this, "File permission required", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            loadFiles();
        }
    }
    
    private void initViews() {
        textViewPath = findViewById(R.id.textViewPath);
        textViewPathSub = findViewById(R.id.textViewPathSub);
        recyclerViewFiles = findViewById(R.id.recyclerViewFiles);
        buttonBack = findViewById(R.id.buttonBack);
        buttonSettings = findViewById(R.id.buttonSettings);
        buttonHome = findViewById(R.id.buttonHome);
        filterBar = findViewById(R.id.filterBar);
        buttonFilterAll = findViewById(R.id.buttonFilterAll);
        buttonFilterEncrypted = findViewById(R.id.buttonFilterEncrypted);
        buttonFilterNormal = findViewById(R.id.buttonFilterNormal);
        cardBatchOps = findViewById(R.id.cardBatchOps);
        buttonEncrypt = findViewById(R.id.buttonEncrypt);
        buttonDecrypt = findViewById(R.id.buttonDecrypt);
        buttonSelectAll = findViewById(R.id.buttonSelectAll);
        buttonCancelSelect = findViewById(R.id.buttonCancelSelect);
        
        fileList = new ArrayList<>();
        filteredList = new ArrayList<>();
        adapter = new FileAdapter(filteredList);
        recyclerViewFiles.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewFiles.setAdapter(adapter);
        
        buttonBack.setOnClickListener(v -> goBack());
        buttonSettings.setOnClickListener(v -> {
            startActivity(new Intent(this, SettingsActivity.class));
        });
        buttonHome.setOnClickListener(v -> goToWorkDirectory());
        
        // 筛选按钮
        buttonFilterAll.setOnClickListener(v -> setFilter(FILTER_ALL));
        buttonFilterEncrypted.setOnClickListener(v -> setFilter(FILTER_ENCRYPTED));
        buttonFilterNormal.setOnClickListener(v -> setFilter(FILTER_NORMAL));
        
        buttonEncrypt.setOnClickListener(v -> encryptSelectedFiles());
        buttonDecrypt.setOnClickListener(v -> decryptSelectedFiles());
        buttonSelectAll.setOnClickListener(v -> selectAllFiles());
        buttonCancelSelect.setOnClickListener(v -> cancelSelection());
    }
    
    private void setFilter(int filterType) {
        currentFilter = filterType;
        
        // 更新按钮样式
        int activeColor = 0xFFd4af37; // 金色
        int inactiveColor = 0xFF444444; // 灰色
        
        if (filterType == FILTER_ALL) {
            ((com.google.android.material.button.MaterialButton) buttonFilterAll).setBackgroundTintList(android.content.res.ColorStateList.valueOf(activeColor));
            ((com.google.android.material.button.MaterialButton) buttonFilterEncrypted).setBackgroundTintList(android.content.res.ColorStateList.valueOf(inactiveColor));
            ((com.google.android.material.button.MaterialButton) buttonFilterNormal).setBackgroundTintList(android.content.res.ColorStateList.valueOf(inactiveColor));
        } else if (filterType == FILTER_ENCRYPTED) {
            ((com.google.android.material.button.MaterialButton) buttonFilterAll).setBackgroundTintList(android.content.res.ColorStateList.valueOf(inactiveColor));
            ((com.google.android.material.button.MaterialButton) buttonFilterEncrypted).setBackgroundTintList(android.content.res.ColorStateList.valueOf(activeColor));
            ((com.google.android.material.button.MaterialButton) buttonFilterNormal).setBackgroundTintList(android.content.res.ColorStateList.valueOf(inactiveColor));
        } else {
            ((com.google.android.material.button.MaterialButton) buttonFilterAll).setBackgroundTintList(android.content.res.ColorStateList.valueOf(inactiveColor));
            ((com.google.android.material.button.MaterialButton) buttonFilterEncrypted).setBackgroundTintList(android.content.res.ColorStateList.valueOf(inactiveColor));
            ((com.google.android.material.button.MaterialButton) buttonFilterNormal).setBackgroundTintList(android.content.res.ColorStateList.valueOf(activeColor));
        }
        
        applyFilter();
    }
    
    private void applyFilter() {
        filteredList.clear();
        selectedPositions.clear();
        
        for (FileItem item : fileList) {
            boolean show = false;
            
            if (item.isFolder) {
                show = true; // 文件夹始终显示
            } else {
                boolean isEncrypted = dataManager.isEncryptedFile(item.file.getName());
                if (currentFilter == FILTER_ALL) {
                    show = true;
                } else if (currentFilter == FILTER_ENCRYPTED) {
                    show = isEncrypted;
                } else if (currentFilter == FILTER_NORMAL) {
                    show = !isEncrypted;
                }
            }
            
            if (show) {
                filteredList.add(item);
            }
        }
        
        adapter.notifyDataSetChanged();
        
        // 更新状态提示
        int fileCount = filteredList.size() - 1;
        if (fileCount < 0) fileCount = 0;
        
        String filterText = "";
        if (currentFilter == FILTER_ENCRYPTED) filterText = " (已加密)";
        else if (currentFilter == FILTER_NORMAL) filterText = " (未加密)";
        
        textViewPathSub.setText("📁 " + fileCount + " 个文件" + filterText);
    }
    
    private void goBack() {
        File parent = currentDirectory.getParentFile();
        if (parent != null && parent.canRead()) {
            currentDirectory = parent;
            loadFiles();
        }
    }
    
    private void goToWorkDirectory() {
        String workDirPath = dataManager.getWorkDirectory();
        currentDirectory = new File(workDirPath);
        if (currentDirectory.exists()) {
            loadFiles();
        } else {
            Toast.makeText(this, "Work directory not found", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void loadFiles() {
        fileList.clear();
        selectedPositions.clear();
        updateBatchOpsVisibility();
        
        textViewPath.setText(currentDirectory.getAbsolutePath());
        
        File parent = currentDirectory.getParentFile();
        if (parent != null && parent.canRead()) {
            fileList.add(new FileItem(parent, true, ".."));
        }
        
        File[] files = currentDirectory.listFiles();
        if (files != null) {
            Arrays.sort(files, (f1, f2) -> {
                if (f1.isDirectory() && !f2.isDirectory()) return -1;
                if (!f1.isDirectory() && f2.isDirectory()) return 1;
                return f1.getName().compareToIgnoreCase(f2.getName());
            });
            
            for (File file : files) {
                // 显示所有文件夹（包括隐藏文件夹），但不显示隐藏文件
                if (file.isDirectory() || !file.isHidden()) {
                    fileList.add(new FileItem(file, file.isDirectory(), file.getName()));
                }
            }
        }
        
        // 应用当前筛选
        applyFilter();
        updateBackButtonVisibility();
    }
    
    private void updateBackButtonVisibility() {
        File parent = currentDirectory.getParentFile();
        buttonBack.setVisibility((parent != null && parent.canRead()) ? View.VISIBLE : View.GONE);
    }
    
    private void updateBatchOpsVisibility() {
        if (selectedPositions.isEmpty()) {
            cardBatchOps.setVisibility(View.GONE);
        } else {
            cardBatchOps.setVisibility(View.VISIBLE);
        }
    }
    
    private void selectAllFiles() {
        selectedPositions.clear();
        for (int i = 0; i < filteredList.size(); i++) {
            if (!filteredList.get(i).isFolder) {
                selectedPositions.add(i);
            }
        }
        // 强制刷新整个列表
        adapter.notifyDataSetChanged();
        updateBatchOpsVisibility();
        Toast.makeText(this, "✅ Selected " + selectedPositions.size() + " files", Toast.LENGTH_SHORT).show();
    }
    
    private void cancelSelection() {
        selectedPositions.clear();
        // 强制刷新整个列表
        adapter.notifyDataSetChanged();
        updateBatchOpsVisibility();
        Toast.makeText(this, "❌ Selection cleared", Toast.LENGTH_SHORT).show();
    }
    
    private void encryptSelectedFiles() {
        if (selectedPositions.isEmpty()) {
            Toast.makeText(this, "⚠️ Please select files first", Toast.LENGTH_SHORT).show();
            return;
        }
        
        int successCount = 0;
        int skipCount = 0;
        
        for (int position : selectedPositions) {
            if (position < filteredList.size()) {
                FileItem item = filteredList.get(position);
                if (!item.isFolder) {
                    if (encryptFile(item.file)) {
                        successCount++;
                    } else {
                        skipCount++;
                    }
                }
            }
        }
        
        // 显示结果提示
        String message;
        if (successCount > 0 && skipCount > 0) {
            message = "✅ Encryption Complete\n\nEncrypted: " + successCount + " files\nSkipped: " + skipCount + " (already encrypted or unsupported)";
        } else if (successCount > 0) {
            message = "✅ Encryption Complete\n\nSuccessfully encrypted " + successCount + " files";
        } else if (skipCount > 0) {
            message = "⚠️ No Action\n\nSkipped " + skipCount + " files\n(These files may already be encrypted)";
        } else {
            message = "⚠️ 未选择有效文件";
        }
        
        new AlertDialog.Builder(this)
            .setTitle("Encryption Result")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show();
        
        selectedPositions.clear();
        updateBatchOpsVisibility();
        loadFiles();
    }
    
    private boolean encryptFile(File file) {
        if (file == null || !file.exists() || file.isDirectory()) {
            return false;
        }
        
        String name = file.getName();
        
        // 已经是加密文件，跳过
        if (dataManager.isEncryptedFile(name)) {
            return false;
        }
        
        int lastDot = name.lastIndexOf(".");
        String originalSuffix = lastDot > 0 ? name.substring(lastDot + 1) : "";
        
        // 获取加密后缀（使用字母反转）
        String encryptedSuffix = dataManager.getEncryptedSuffix(originalSuffix);
        if (encryptedSuffix == null || encryptedSuffix.equals(originalSuffix)) {
            return false;
        }
        
        String newName = lastDot > 0 ? name.substring(0, lastDot) : name;
        newName = newName + "." + encryptedSuffix;
        
        File newFile = new File(file.getParent(), newName);
        return file.renameTo(newFile);
    }
    
    private void decryptSelectedFiles() {
        if (selectedPositions.isEmpty()) {
            Toast.makeText(this, "⚠️ Please select files to decrypt", Toast.LENGTH_SHORT).show();
            return;
        }
        
        int successCount = 0;
        int skipCount = 0;
        
        for (int position : selectedPositions) {
            if (position < filteredList.size()) {
                FileItem item = filteredList.get(position);
                if (!item.isFolder) {
                    if (decryptFile(item.file)) {
                        successCount++;
                    } else {
                        skipCount++;
                    }
                }
            }
        }
        
        // 显示结果提示
        String message;
        if (successCount > 0 && skipCount > 0) {
            message = "✅ Decryption Complete\n\nDecrypted: " + successCount + " files\nSkipped: " + skipCount + " (unencrypted files)";
        } else if (successCount > 0) {
            message = "✅ Decryption Complete\n\nSuccessfully decrypted " + successCount + " files";
        } else if (skipCount > 0) {
            message = "⚠️ No Action\n\nSkipped " + skipCount + " files\n(These files are not encrypted)";
        } else {
            message = "⚠️ 未选择有效文件";
        }
        
        new AlertDialog.Builder(this)
            .setTitle("Decryption Result")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show();
        
        selectedPositions.clear();
        updateBatchOpsVisibility();
        loadFiles();
    }
    
    private boolean decryptFile(File file) {
        if (file == null || !file.exists() || file.isDirectory()) {
            return false;
        }
        
        String name = file.getName();
        int lastDot = name.lastIndexOf(".");
        
        if (lastDot <= 0) {
            return false;
        }
        
        // 检查是否是加密文件
        if (!dataManager.isEncryptedFile(name)) {
            return false;
        }
        
        // 获取原始后缀
        String encryptedSuffix = name.substring(lastDot + 1);
        String originalSuffix = dataManager.getOriginalSuffix(encryptedSuffix);
        String baseName = name.substring(0, lastDot);
        File newFile = new File(file.getParent(), baseName + "." + originalSuffix);
        
        // 如果目标文件已存在，添加序号避免冲突
        int counter = 1;
        while (newFile.exists()) {
            String newName = baseName + "_decrypted_" + counter + "." + originalSuffix;
            newFile = new File(file.getParent(), newName);
            counter++;
        }
        
        return file.renameTo(newFile);
    }
    
    private void openFileWithSystem(File file) {
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, getContentMimeType(file));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            
            // 创建选择器
            Intent chooser = Intent.createChooser(intent, "选择打开方式");
            startActivity(chooser);
        } catch (Exception e) {
            Toast.makeText(this, "❌ Unable to open this file", Toast.LENGTH_SHORT).show();
        }
    }
    
    private String getContentMimeType(File file) {
        String name = file.getName().toLowerCase();
        int lastDot = name.lastIndexOf(".");
        if (lastDot <= 0) {
            return "*/*";
        }
        
        String ext = name.substring(lastDot + 1);
        switch (ext) {
            case "jpg":
            case "jpeg":
            case "png":
            case "gif":
            case "bmp":
            case "webp":
            case "heic":
                return "image/*";
            case "mp4":
            case "avi":
            case "mov":
            case "wmv":
            case "mkv":
            case "flv":
            case "webm":
                return "video/*";
            case "pdf":
                return "application/pdf";
            case "txt":
                return "text/plain";
            case "doc":
            case "docx":
                return "application/msword";
            case "xls":
            case "xlsx":
                return "application/vnd.ms-excel";
            default:
                return "*/*";
        }
    }
    
    // 文件项数据类
    static class FileItem {
        File file;
        boolean isFolder;
        String displayName;
        boolean isEncrypted;
        
        FileItem(File file, boolean isFolder, String displayName) {
            this.file = file;
            this.isFolder = isFolder;
            this.displayName = displayName;
            this.isEncrypted = false;
        }
    }
    
    // 文件列表适配器
    class FileAdapter extends RecyclerView.Adapter<FileAdapter.ViewHolder> {
        private List<FileItem> items;
        
        FileAdapter(List<FileItem> items) {
            this.items = items;
        }
        
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_file, parent, false);
            return new ViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            FileItem item = items.get(position);
            
            if (item.isFolder) {
                holder.imageViewIcon.setImageResource(android.R.drawable.ic_menu_gallery);
                holder.textViewInfo.setText("📁 文件夹");
                holder.viewEncryptedMark.setVisibility(View.GONE);
            } else {
                // 检查是否是加密文件
                item.isEncrypted = dataManager.isEncryptedFile(item.file.getName());
                
                if (item.isEncrypted) {
                    holder.imageViewIcon.setImageResource(android.R.drawable.ic_lock_lock);
                    holder.textViewInfo.setText("🔒 已加密 | " + getFileSize(item.file));
                    holder.viewEncryptedMark.setVisibility(View.VISIBLE);
                } else {
                    holder.imageViewIcon.setImageResource(android.R.drawable.ic_menu_save);
                    holder.textViewInfo.setText("📄 " + getFileSize(item.file));
                    holder.viewEncryptedMark.setVisibility(View.GONE);
                }
            }
            
            holder.textViewName.setText(item.displayName);
            
            // 关键：确保复选框状态正确绑定
            boolean isSelected = selectedPositions.contains(position);
            holder.checkBoxSelect.setChecked(isSelected);
            
            // 点击打开文件或进入文件夹
            holder.itemView.setOnClickListener(v -> {
                if (item.isFolder) {
                    if ("..".equals(item.displayName)) {
                        goBack();
                    } else {
                        currentDirectory = item.file;
                        loadFiles();
                    }
                } else {
                    // 非文件夹：打开文件
                    openFileWithSystem(item.file);
                }
            });
            
            // 长按选择文件
            holder.itemView.setOnLongClickListener(v -> {
                if (!item.isFolder) {
                    toggleSelection(position);
                    return true;
                }
                return false;
            });
            
            // 复选框点击
            holder.checkBoxSelect.setOnClickListener(v -> {
                if (!item.isFolder) {
                    toggleSelection(position);
                }
            });
        }
        
        private String getFileSize(File file) {
            long size = file.length();
            if (size < 1024) return size + " B";
            if (size < 1024 * 1024) return (size / 1024) + " KB";
            return String.format("%.1f MB", size / (1024.0 * 1024.0));
        }
        
        private void toggleSelection(int position) {
            if (selectedPositions.contains(position)) {
                selectedPositions.remove(position);
            } else {
                selectedPositions.add(position);
            }
            notifyItemChanged(position);
            updateBatchOpsVisibility();
        }
        
        @Override
        public int getItemCount() {
            return items.size();
        }
        
        class ViewHolder extends RecyclerView.ViewHolder {
            ImageView imageViewIcon;
            TextView textViewName;
            TextView textViewInfo;
            CheckBox checkBoxSelect;
            View viewEncryptedMark;
            
            ViewHolder(View itemView) {
                super(itemView);
                imageViewIcon = itemView.findViewById(R.id.imageViewIcon);
                textViewName = itemView.findViewById(R.id.textViewName);
                textViewInfo = itemView.findViewById(R.id.textViewInfo);
                checkBoxSelect = itemView.findViewById(R.id.checkBoxSelect);
                viewEncryptedMark = itemView.findViewById(R.id.viewEncryptedMark);
            }
        }
    }
}
