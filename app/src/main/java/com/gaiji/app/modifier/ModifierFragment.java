package com.gaiji.app.modifier;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.gaiji.app.backup.BackupManager;
import com.gaiji.app.R;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * 改机Fragment - 修改设备参数
 */
public class ModifierFragment extends Fragment {

    private DeviceModifier modifier;
    private BackupManager backupManager;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_modifier, container, false);

        modifier = new DeviceModifier(requireContext());
        backupManager = new BackupManager(requireContext());

        setupModifierUI(view);

        return view;
    }

    private void setupModifierUI(View view) {
        // 一键改机
        view.findViewById(R.id.btn_random_all).setOnClickListener(v -> randomAll());

        // IMEI修改
        ((Button) view.findViewById(R.id.btn_imei_random)).setOnClickListener(v -> {
            String imei = DeviceModifier.randomImei();
            ((EditText) view.findViewById(R.id.et_imei)).setText(imei);
            if (modifier.modifyImei(imei)) {
                showSuccess("IMEI修改成功");
            }
        });

        // 设备型号随机
        ((Button) view.findViewById(R.id.btn_model_random)).setOnClickListener(v -> {
            JSONObject model = DeviceModifier.randomDeviceModel();
            try {
                String brand = model.getString("brand");
                String modelName = model.getString("model");
                ((EditText) view.findViewById(R.id.et_brand)).setText(brand);
                ((EditText) view.findViewById(R.id.et_model)).setText(modelName);
                if (modifier.modifyDeviceModel(brand, modelName,
                        model.getString("product"),
                        model.getString("device"))) {
                    showSuccess("设备型号修改成功");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        // Android ID随机
        ((Button) view.findViewById(R.id.btn_android_id_random)).setOnClickListener(v -> {
            String aid = DeviceModifier.randomAndroidId();
            ((EditText) view.findViewById(R.id.et_android_id)).setText(aid);
        });
        view.findViewById(R.id.btn_android_id_apply).setOnClickListener(v -> {
            String aid = ((EditText) view.findViewById(R.id.et_android_id)).getText().toString();
            if (modifier.modifyAndroidId(aid)) {
                showSuccess("Android ID修改成功");
            }
        });

        // MAC随机
        ((Button) view.findViewById(R.id.btn_mac_random)).setOnClickListener(v -> {
            String mac = DeviceModifier.randomMac();
            ((EditText) view.findViewById(R.id.et_mac)).setText(mac);
        });
        view.findViewById(R.id.btn_mac_apply).setOnClickListener(v -> {
            String mac = ((EditText) view.findViewById(R.id.et_mac)).getText().toString();
            if (modifier.modifyMac(mac)) {
                showSuccess("MAC地址修改成功");
            }
        });

        // 序列号随机
        ((Button) view.findViewById(R.id.btn_serial_random)).setOnClickListener(v -> {
            String serial = "UKQ" + System.currentTimeMillis() % 10000000;
            ((EditText) view.findViewById(R.id.et_serial)).setText(serial);
        });
        view.findViewById(R.id.btn_serial_apply).setOnClickListener(v -> {
            String serial = ((EditText) view.findViewById(R.id.et_serial)).getText().toString();
            if (modifier.modifySerial(serial)) {
                showSuccess("序列号修改成功");
            }
        });

        // IMSI
        ((Button) view.findViewById(R.id.btn_imsi_random)).setOnClickListener(v -> {
            EditText et = view.findViewById(R.id.et_imsi);
            et.setText("46002" + String.format("%010d", (long)(Math.random() * 10000000000L)));
        });
        view.findViewById(R.id.btn_imsi_apply).setOnClickListener(v -> {
            String imsi = ((EditText) view.findViewById(R.id.et_imsi)).getText().toString();
            if (modifier.modifyImsi(imsi)) {
                showSuccess("IMSI修改成功");
            }
        });

        // 应用所有修改
        view.findViewById(R.id.btn_apply_all).setOnClickListener(v -> applyAll(view));
    }

    private void randomAll() {
        // 一键随机所有参数
        String imei = DeviceModifier.randomImei();
        String androidId = DeviceModifier.randomAndroidId();
        String mac = DeviceModifier.randomMac();
        String serial = "UKQ" + System.currentTimeMillis() % 10000000;

        modifier.modifyImei(imei);
        modifier.modifyAndroidId(androidId);
        modifier.modifyMac(mac);
        modifier.modifySerial(serial);

        showSuccess("一键改机完成！\nIMEI: " + imei + "\nAndroidID: " + androidId + "\nMAC: " + mac + "\nSerial: " + serial);

        // 自动备份
        backupManager.backup(modifier.getBackupData(), "一键改机_" + System.currentTimeMillis() % 10000);
    }

    private void applyAll(View view) {
        Map<String, String> data = modifier.getBackupData();

        // 保存备份
        String path = backupManager.backup(data, null);
        if (path != null) {
            Toast.makeText(getContext(), "已自动备份到: " + path, Toast.LENGTH_LONG).show();
        }
    }

    private void showSuccess(String msg) {
        Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
    }
}
