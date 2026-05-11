package com.example.bai60;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {
    private EditText etUsername, etPassword;
    private RadioGroup rgRole;
    private Button btnLogin;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        rgRole = findViewById(R.id.rgRole);
        btnLogin = findViewById(R.id.btnLogin);

        dbHelper = new DatabaseHelper(this);

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String username = etUsername.getText().toString().trim();
                String password = etPassword.getText().toString().trim();

                // Kiểm tra nếu username hoặc password rỗng
                if (username.isEmpty() || password.isEmpty()) {
                    Toast.makeText(LoginActivity.this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
                    return;
                }

                int selectedRoleId = rgRole.getCheckedRadioButtonId();

                // Kiểm tra nếu chưa chọn role
                if (selectedRoleId == -1) {
                    Toast.makeText(LoginActivity.this, "Vui lòng chọn vai trò", Toast.LENGTH_SHORT).show();
                    return;
                }

                String role = (selectedRoleId == R.id.rbStudent) ? "student" : "lecturer";

                if (dbHelper.validateUser(username, password, role)) {
                    Intent intent;
                    if (role.equals("student")) {
                        intent = new Intent(LoginActivity.this, StudentActivity.class);
                    } else {
                        intent = new Intent(LoginActivity.this, LecturerActivity.class);
                    }
                    intent.putExtra("username", username);
                    startActivity(intent);
                    finish(); // Đóng màn hình đăng nhập
                } else {
                    Toast.makeText(LoginActivity.this, "Sai tài khoản hoặc mật khẩu", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
