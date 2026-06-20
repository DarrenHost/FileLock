package com.github.darrenhost.filelock;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

/**
 * 登录界面
 */
public class LoginActivity extends AppCompatActivity {
    
    private EditText editTextUsername;
    private EditText editTextPassword;
    private Button buttonLogin;
    private DataManager dataManager;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        dataManager = new DataManager(this);
        
        // 检查是否已初始化，未初始化则跳转到注册页面
        if (!dataManager.isInitialized()) {
            startActivity(new Intent(this, RegisterActivity.class));
            finish();
            return;
        }
        
        setContentView(R.layout.activity_login);
        
        editTextUsername = findViewById(R.id.editTextUsername);
        editTextPassword = findViewById(R.id.editTextPassword);
        buttonLogin = findViewById(R.id.buttonLogin);
        
        // 自动填充记住的用户名
        String rememberedUsername = dataManager.getRememberedUsername();
        if (!rememberedUsername.isEmpty()) {
            editTextUsername.setText(rememberedUsername);
            editTextPassword.requestFocus();
        }
        
        buttonLogin.setOnClickListener(v -> handleLogin());
    }
    
    private void handleLogin() {
        String username = editTextUsername.getText().toString().trim();
        String password = editTextPassword.getText().toString().trim();
        
        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter username and password", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (dataManager.validateLogin(username, password)) {
            // 登录成功，记住用户名
            dataManager.saveUsername(username);
            
            Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, "Username or password incorrect", Toast.LENGTH_SHORT).show();
        }
    }
}
