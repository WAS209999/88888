package com.gaiji.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.gaiji.app.api.ApiManager;
import com.gaiji.app.auth.AuthManager;
import com.gaiji.app.ui.MainPagerAdapter;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 主Activity - 改机软件
 */
public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;
    private AuthManager authManager;
    private ExecutorService executor = Executors.newSingleThreadExecutor();
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    private String[] permissions = {
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.ACCESS_WIFI_STATE,
            Manifest.permission.ACCESS_NETWORK_STATE,
            Manifest.permission.INTERNET,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        authManager = AuthManager.getInstance(this);

        // 检查权限
        if (!checkPermissions()) {
            requestPermissions();
            return;
        }

        // 检查授权
        checkAuthorization();
    }

    private void checkAuthorization() {
        executor.execute(() -> {
            AuthManager.AuthResult result = authManager.checkAuth();
            mainHandler.post(() -> {
                if (!result.success) {
                    showAuthDialog();
                } else {
                    initApp();
                }
            });
        });
    }

    private void showAuthDialog() {
        setContentView(R.layout.activity_auth);

        findViewById(R.id.btn_activate).setOnClickListener(v -> {
            String phone = ((android.widget.EditText) findViewById(R.id.et_phone_number)).getText().toString().trim();
            String code = ((android.widget.EditText) findViewById(R.id.et_active_code)).getText().toString().trim();

            if (phone.isEmpty()) {
                Toast.makeText(this, "请输入手机号", Toast.LENGTH_SHORT).show();
                return;
            }

            ((android.widget.Button) v).setEnabled(false);
            ((android.widget.Button) v).setText("激活中...");

            executor.execute(() -> {
                AuthManager.AuthResult regResult = authManager.registerDevice(phone, code);
                mainHandler.post(() -> {
                    if (regResult.success) {
                        Toast.makeText(this, "授权成功", Toast.LENGTH_LONG).show();
                        initApp();
                    } else {
                        ((android.widget.Button) v).setEnabled(true);
                        ((android.widget.Button) v).setText("激活");

                        new AlertDialog.Builder(this)
                                .setTitle("授权失败")
                                .setMessage(regResult.message)
                                .setPositiveButton("确定", null)
                                .show();
                    }
                });
            });
        });

        // 显示设备ID
        ((android.widget.TextView) findViewById(R.id.tv_device_id))
                .setText("设备ID: " + authManager.getDeviceId());
    }

    private void initApp() {
        setContentView(R.layout.activity_main);

        // 设置TabLayout + ViewPager
        TabLayout tabLayout = findViewById(R.id.tab_layout);
        ViewPager2 viewPager = findViewById(R.id.view_pager);

        MainPagerAdapter adapter = new MainPagerAdapter(this);
        viewPager.setAdapter(adapter);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            switch (position) {
                case 0: tab.setText("改机"); break;
                case 1: tab.setText("备份"); break;
                case 2: tab.setText("设置"); break;
            }
        }).attach();

        // 启动本地API服务（监听19091端口）
        ApiManager.getInstance().setCallback((action, params) -> {
            try {
                JSONObject result = new JSONObject();
                result.put("action", action);
                result.put("success", true);
                result.put("timestamp", System.currentTimeMillis());
                return result.toString();
            } catch (Exception e) {
                return "{\"error\":\"" + e.getMessage() + "\"}";
            }
        });
        ApiManager.getInstance().startLocalServer();
    }

    private boolean checkPermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        for (String perm : permissions) {
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private void requestPermissions() {
        ActivityCompat.requestPermissions(this, permissions, PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] perms, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, perms, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            for (int r : grantResults) {
                if (r != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "需要所有权限才能使用", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
            }
            checkAuthorization();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ApiManager.getInstance().stopLocalServer();
    }
}
