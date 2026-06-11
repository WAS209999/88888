package com.gaiji.app.backup;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.gaiji.app.R;
import com.gaiji.app.modifier.DeviceModifier;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Map;

/**
 * 备份还原Fragment
 */
public class BackupFragment extends Fragment {

    private BackupManager backupManager;
    private DeviceModifier modifier;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_backup, container, false);

        backupManager = new BackupManager(requireContext());
        modifier = new DeviceModifier(requireContext());

        setupUI(view);

        return view;
    }

    private void setupUI(View view) {
        // 创建备份
        view.findViewById(R.id.btn_create_backup).setOnClickListener(v -> {
            // 使用当前设备参数创建备份
            Map<String, String> data = new java.util.HashMap<>();
            data.put("brand", android.os.Build.BRAND);
            data.put("model", android.os.Build.MODEL);
            data.put("product", android.os.Build.PRODUCT);
            data.put("device", android.os.Build.DEVICE);
            data.put("androidId", android.provider.Settings.Secure.getString(
                    requireContext().getContentResolver(),
                    android.provider.Settings.Secure.ANDROID_ID));

            String path = backupManager.backup(data, null);
            if (path != null) {
                Toast.makeText(getContext(), "备份成功: " + path, Toast.LENGTH_LONG).show();
                refreshBackupList(view);
            } else {
                Toast.makeText(getContext(), "备份失败", Toast.LENGTH_SHORT).show();
            }
        });

        // 刷新列表
        view.findViewById(R.id.btn_refresh_backup).setOnClickListener(v -> refreshBackupList(view));

        // 初始加载
        refreshBackupList(view);
    }

    private void refreshBackupList(View view) {
        ViewGroup container = view.findViewById(R.id.backup_list_container);
        container.removeAllViews();

        JSONArray list = backupManager.getBackupList();
        if (list.length() == 0) {
            TextView tv = new TextView(getContext());
            tv.setText("暂无备份");
            tv.setPadding(20, 20, 20, 20);
            container.addView(tv);
            return;
        }

        for (int i = 0; i < list.length(); i++) {
            try {
                JSONObject backup = list.getJSONObject(i);
                View itemView = LayoutInflater.from(getContext())
                        .inflate(R.layout.item_backup, container, false);

                String name = backup.optString("backupName", "未命名");
                long time = backup.optLong("createTime", 0);
                String device = backup.optString("deviceModel", "");
                String path = backup.optString("filePath", "");

                ((TextView) itemView.findViewById(R.id.tv_backup_name)).setText(name);
                ((TextView) itemView.findViewById(R.id.tv_backup_time)).setText(
                        new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA)
                                .format(new java.util.Date(time)));
                ((TextView) itemView.findViewById(R.id.tv_backup_device)).setText(device);

                // 还原按钮
                itemView.findViewById(R.id.btn_restore).setOnClickListener(v -> {
                    Map<String, String> data = backupManager.restore(path);
                    if (data != null) {
                        modifier.restoreFromBackup(data);
                        Toast.makeText(getContext(), "还原成功", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(), "还原失败", Toast.LENGTH_SHORT).show();
                    }
                });

                // 删除按钮
                itemView.findViewById(R.id.btn_delete).setOnClickListener(v -> {
                    if (backupManager.deleteBackup(path)) {
                        Toast.makeText(getContext(), "已删除", Toast.LENGTH_SHORT).show();
                        refreshBackupList(view);
                    }
                });

                container.addView(itemView);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
