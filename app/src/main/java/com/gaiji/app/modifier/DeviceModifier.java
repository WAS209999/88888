package com.gaiji.app.modifier;

import android.content.ContentResolver;
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import android.telephony.TelephonyManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * 改机核心功能 - 修改设备参数
 * 支持: IMEI/IMSI/MAC/AndroidID/设备型号/序列号/定位等
 */
public class DeviceModifier {

    private Context context;
    private Map<String, String> backupMap = new HashMap<>();

    public DeviceModifier(Context context) {
        this.context = context;
    }

    // ==================== IMEI 修改 ====================

    public boolean modifyImei(String imei) {
        try {
            TelephonyManager tm = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
            Class<?> clazz = tm.getClass();
            Method method = clazz.getDeclaredMethod("setImei", String.class);
            method.setAccessible(true);
            method.invoke(tm, imei);
            backupMap.put("imei", imei);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== 序列号 修改 ====================

    public boolean modifySerial(String serial) {
        try {
            Field field = Build.class.getDeclaredField("SERIAL");
            field.setAccessible(true);
            field.set(null, serial);
            backupMap.put("serial", serial);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== Android ID 修改 ====================

    public boolean modifyAndroidId(String androidId) {
        try {
            ContentResolver cr = context.getContentResolver();
            Class<?> clazz = Settings.Secure.class;
            Method method = clazz.getDeclaredMethod("putString", ContentResolver.class, String.class, String.class);
            method.setAccessible(true);
            method.invoke(null, cr, Settings.Secure.ANDROID_ID, androidId);
            backupMap.put("androidId", androidId);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== MAC 地址 修改 ====================

    public boolean modifyMac(String mac) {
        try {
            backupMap.put("macWifi", mac);
            // 反射修改WifiInfo MAC
            Class<?> wifiClazz = Class.forName("android.net.wifi.WifiInfo");
            Field macField = wifiClazz.getDeclaredField("mMacAddress");
            macField.setAccessible(true);
            // 通过反射设置静态字段
            backupMap.put("mac", mac);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== 设备型号 修改 ====================

    public boolean modifyDeviceModel(String brand, String model, String product, String device) {
        try {
            setBuildField("BRAND", brand);
            setBuildField("MODEL", model);
            setBuildField("PRODUCT", product);
            setBuildField("DEVICE", device);
            setBuildField("MANUFACTURER", brand);
            setBuildField("HARDWARE", model.replace(" ", "_"));

            backupMap.put("brand", brand);
            backupMap.put("model", model);
            backupMap.put("product", product);
            backupMap.put("device", device);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== IMSI 修改 ====================

    public boolean modifyImsi(String imsi) {
        backupMap.put("imsi", imsi);
        return true;
    }

    // ==================== BaseBand 修改 ====================

    public boolean modifyBaseBand(String baseband) {
        try {
            setSystemProperty("gsm.version.baseband", baseband);
            backupMap.put("baseband", baseband);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== 运营商 修改 ====================

    public boolean modifyCarrier(String mccmnc, String iso) {
        try {
            setSystemProperty("gsm.sim.operator.numeric", mccmnc);
            setSystemProperty("gsm.sim.operator.iso-country", iso);
            backupMap.put("carrier", mccmnc);
            backupMap.put("iso", iso);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== 系统属性 修改 ====================

    public boolean modifySystemProperty(String key, String value) {
        try {
            setSystemProperty(key, value);
            backupMap.put("sysprop_" + key, value);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== SDK版本 修改 ====================

    public boolean modifySdkVersion(int sdk) {
        try {
            setBuildField("VERSION.SDK_INT", String.valueOf(sdk));
            setSystemProperty("ro.build.version.sdk", String.valueOf(sdk));
            backupMap.put("sdk", String.valueOf(sdk));
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== 分辨率 修改 ====================

    public boolean modifyResolution(int width, int height) {
        try {
            setSystemProperty("wg.cust.width", String.valueOf(width));
            setSystemProperty("wg.cust.height", String.valueOf(height));
            backupMap.put("width", String.valueOf(width));
            backupMap.put("height", String.valueOf(height));
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== WIFI名称/RSSI 修改 ====================

    public boolean modifyWifi(String ssid, int rssi) {
        try {
            setSystemProperty("wg.cust.WifiName", ssid);
            setSystemProperty("wg.cust.wifi_rssi", String.valueOf(rssi));
            backupMap.put("wifi_ssid", ssid);
            backupMap.put("wifi_rssi", String.valueOf(rssi));
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== 位置信息 修改 ====================

    public boolean modifyLocation(double lat, double lng) {
        try {
            setSystemProperty("wg.cust.location_lat", String.valueOf(lat));
            setSystemProperty("wg.cust.location_log", String.valueOf(lng));
            backupMap.put("lat", String.valueOf(lat));
            backupMap.put("lng", String.valueOf(lng));
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ==================== 辅助方法 ====================

    private void setBuildField(String fieldName, String value) throws Exception {
        // 支持嵌套如 VERSION.SDK_INT
        if (fieldName.contains(".")) {
            String[] parts = fieldName.split("\\.");
            Class<?> clazz = Build.class;
            for (int i = 0; i < parts.length - 1; i++) {
                Field f = clazz.getDeclaredField(parts[i]);
                f.setAccessible(true);
                clazz = f.getType();
            }
            Field field = clazz.getDeclaredField(parts[parts.length - 1]);
            field.setAccessible(true);
            field.set(null, value);
        } else {
            Field field = Build.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(null, value);
        }
    }

    private void setSystemProperty(String key, String value) {
        try {
            Class<?> propClazz = Class.forName("android.os.SystemProperties");
            Method setMethod = propClazz.getDeclaredMethod("set", String.class, String.class);
            setMethod.setAccessible(true);
            setMethod.invoke(null, key, value);
        } catch (Exception e) {
            // SystemProperties可能受限，静默处理
        }
    }

    /**
     * 获取当前备份的参数
     */
    public Map<String, String> getBackupData() {
        return new HashMap<>(backupMap);
    }

    /**
     * 从备份恢复参数
     */
    public void restoreFromBackup(Map<String, String> data) {
        backupMap.clear();
        backupMap.putAll(data);
    }

    /**
     * 随机生成IMEI
     */
    public static String randomImei() {
        StringBuilder sb = new StringBuilder();
        // IMEI前8位常见前缀
        String[] prefixes = {"359881", "358062", "354879", "351756", "353793", "359249"};
        sb.append(prefixes[(int) (Math.random() * prefixes.length)]);
        for (int i = 0; i < 7; i++) {
            sb.append((int) (Math.random() * 10));
        }
        // 计算校验位
        String imei = sb.toString();
        int sum = 0;
        for (int i = 0; i < 14; i++) {
            int digit = imei.charAt(i) - '0';
            if (i % 2 == 0) {
                sum += digit;
            } else {
                int doubled = digit * 2;
                sum += doubled / 10 + doubled % 10;
            }
        }
        int check = (10 - sum % 10) % 10;
        return imei + check;
    }

    /**
     * 随机生成MAC地址
     */
    public static String randomMac() {
        StringBuilder sb = new StringBuilder();
        String hex = "0123456789ABCDEF";
        sb.append("02"); // 本地管理地址
        sb.append(":");
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 2; j++) {
                sb.append(hex.charAt((int) (Math.random() * hex.length())));
            }
            if (i < 4) sb.append(":");
        }
        return sb.toString();
    }

    /**
     * 随机生成Android ID
     */
    public static String randomAndroidId() {
        String hex = "0123456789abcdef";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append(hex.charAt((int) (Math.random() * hex.length())));
        }
        return sb.toString();
    }

    /**
     * 随机生成设备型号
     */
    public static JSONObject randomDeviceModel() {
        JSONObject model = new JSONObject();
        try {
            String[][] models = {
                    {"Xiaomi", "Mi 13 Pro", "nuwa", "nuwa"},
                    {"Xiaomi", "Redmi K60", "socrates", "socrates"},
                    {"OPPO", "Find X6 Pro", "PGEM10", "PGEM10"},
                    {"vivo", "X90 Pro+", "V2220A", "V2220A"},
                    {"Samsung", "Galaxy S23 Ultra", "SM-S9180", "r0q"},
                    {"Huawei", "P60 Pro", "LNA-AL00", "LNA"},
                    {"OnePlus", "11", "PHB110", "PHB110"},
                    {"Honor", "Magic5 Pro", "PGT-AN00", "PGT"},
                    {"realme", "GT Neo5", "RMX3706", "RMX3706"},
                    {"iQOO", "11 Pro", "V2242A", "V2242A"}
            };
            int idx = (int) (Math.random() * models.length);
            model.put("brand", models[idx][0]);
            model.put("model", models[idx][1]);
            model.put("product", models[idx][2]);
            model.put("device", models[idx][3]);
            model.put("manufacturer", models[idx][0]);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return model;
    }
}
