package com.gaiji.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.gaiji.app.R;
import com.gaiji.app.auth.AuthManager;
import com.gaiji.app.api.ApiManager;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 设置Fragment
 */
public class SettingsFragment extends Fragment {

    private AuthManager authManager;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        authManager = AuthManager.getInstance(requireContext());

        setupUI(view);

        return view;
    }

    private void setupUI(View view) {
        // 设备ID
        ((TextView) view.findViewById(R.id.tv_device_id)).setText(authManager.getDeviceId());

        // 授权状态
        ((TextView) view.findViewById(R.id.tv_auth_status)).setText(
                authManager.isAuthorized() ? "已授权" : "未授权");

        // 到期时间
        long expireTime = requireContext().getSharedPreferences("gaiji_auth", 0)
                .getLong("expire_time", 0);
        if (expireTime > 0) {
            ((TextView) view.findViewById(R.id.tv_expire_time)).setText(
                    new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
                            .format(new Date(expireTime)));
        }

        // 剩余天数
        ((TextView) view.findViewById(R.id.tv_remaining_days)).setText(
                authManager.getRemainingDays() + "天");

        // API端口信息
        ((TextView) view.findViewById(R.id.tv_api_info)).setText(
                "HTTP接口: http://127.0.0.1:19091");
    }
}
