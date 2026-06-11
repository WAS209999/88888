package com.gaiji.app.auth;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 授权管理器
 * 对接服务器: 124.221.108.170:8083
 */
public class AuthManager {

    private static final String TAG = "AuthManager";
    private static final String SERVER_URL = "http://124.221.108.170:8083";
    private static final String API_CHECK = "/api/auth.php?action=check";
    private static final String API_REGISTER = "/api/auth.php?action=register";

    private static final String PREF_NAME = "gaiji_auth";
    private static final String KEY_DEVICE_ID = "device_id";
    private static final String KEY_AUTHORIZED = "authorized";
    private static final String KEY_EXPIRE_TIME = "expire_time";
    private static final String KEY_DAY_NUMBER = "day_number";

    private Context context;
    private SharedPreferences prefs;
    private static AuthManager instance;

    public AuthManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized AuthManager getInstance(Context context) {
        if (instance == null) {
            instance = new AuthManager(context);
        }
        return instance;
    }

    /**
     * 获取设备ID（8位随机码）
     */
    public String getDeviceId() {
        String deviceId = prefs.getString(KEY_DEVICE_ID, null);
        if (deviceId == null) {
            deviceId = generateDeviceId();
            prefs.edit().putString(KEY_DEVICE_ID, deviceId).apply();
        }
        return deviceId;
    }

    private String generateDeviceId() {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            int idx = (int) (Math.random() * chars.length());
            sb.append(chars.charAt(idx));
        }
        return sb.toString();
    }

    /**
     * 检查授权状态（同步网络请求，在子线程调用）
     */
    public AuthResult checkAuth() {
        try {
            JSONObject params = new JSONObject();
            params.put("deviceId", getDeviceId());
            params.put("deviceInfo", getDeviceInfo());

            String response = post(API_CHECK, params.toString());
            JSONObject result = new JSONObject(response);

            boolean authorized = result.optBoolean("authorized", false);
            long expireTime = result.optLong("expireTime", 0);
            int dayNumber = result.optInt("dayNumber", 0);
            int fromDayNumber = result.optInt("fromDayNumber", -1);

            // 缓存到本地
            prefs.edit()
                    .putBoolean(KEY_AUTHORIZED, authorized)
                    .putLong(KEY_EXPIRE_TIME, expireTime)
                    .putInt(KEY_DAY_NUMBER, dayNumber)
                    .apply();

            return new AuthResult(authorized, expireTime, dayNumber, fromDayNumber, result.optString("message", ""));

        } catch (Exception e) {
            // 网络失败时使用本地缓存
            boolean cached = prefs.getBoolean(KEY_AUTHORIZED, false);
            long expireTime = prefs.getLong(KEY_EXPIRE_TIME, 0);
            int dayNumber = prefs.getInt(KEY_DAY_NUMBER, 0);
            return new AuthResult(cached, expireTime, dayNumber, -1, "网络错误");
        }
    }

    /**
     * 注册设备
     */
    public AuthResult registerDevice(String phoneNumber, String activeCode) {
        try {
            JSONObject params = new JSONObject();
            params.put("deviceId", getDeviceId());
            params.put("phoneNumber", phoneNumber);
            params.put("activeCode", activeCode == null ? "" : activeCode);
            params.put("deviceInfo", getDeviceInfo());

            String response = post(API_REGISTER, params.toString());
            JSONObject result = new JSONObject(response);

            boolean success = result.optBoolean("success", false);
            if (success) {
                long expireTime = result.optLong("expireTime", 0);
                int dayNumber = result.optInt("dayNumber", 30);
                prefs.edit()
                        .putBoolean(KEY_AUTHORIZED, true)
                        .putLong(KEY_EXPIRE_TIME, expireTime)
                        .putInt(KEY_DAY_NUMBER, dayNumber)
                        .apply();
            }

            return new AuthResult(success, result.optLong("expireTime", 0),
                    result.optInt("dayNumber", 0), 0,
                    result.optString("message", ""));

        } catch (Exception e) {
            return new AuthResult(false, 0, 0, 0, "网络错误: " + e.getMessage());
        }
    }

    /**
     * 获取设备信息JSON
     */
    private JSONObject getDeviceInfo() {
        JSONObject info = new JSONObject();
        try {
            info.put("deviceId", getDeviceId());
            info.put("androidId", Settings.Secure.getString(context.getContentResolver(),
                    Settings.Secure.ANDROID_ID));
            info.put("brand", Build.BRAND);
            info.put("model", Build.MODEL);
            info.put("product", Build.PRODUCT);
            info.put("device", Build.DEVICE);
            info.put("version", Build.VERSION.RELEASE);
            info.put("sdk", Build.VERSION.SDK_INT);
            info.put("fingerprint", Build.FINGERPRINT);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return info;
    }

    /**
     * 本地是否已授权（缓存判断）
     */
    public boolean isAuthorized() {
        return prefs.getBoolean(KEY_AUTHORIZED, false) && getRemainingDays() > 0;
    }

    /**
     * 获取剩余天数
     */
    public int getRemainingDays() {
        long expireTime = prefs.getLong(KEY_EXPIRE_TIME, 0);
        if (expireTime == 0) return 0;
        long diff = expireTime - System.currentTimeMillis();
        if (diff <= 0) return 0;
        return (int) (diff / (1000 * 60 * 60 * 24));
    }

    /**
     * HTTP POST请求
     */
    private String post(String api, String params) throws Exception {
        URL url = new URL(SERVER_URL + api);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("User-Agent", "GaijiApp/1.0");

        OutputStream os = conn.getOutputStream();
        os.write(params.getBytes("UTF-8"));
        os.flush();
        os.close();

        int code = conn.getResponseCode();
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(code == 200 ? conn.getInputStream() : conn.getErrorStream()));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        reader.close();
        return response.toString();
    }

    /**
     * 授权结果
     */
    public static class AuthResult {
        public final boolean success;
        public final long expireTime;
        public final int dayNumber;
        public final int fromDayNumber;
        public final String message;

        public AuthResult(boolean success, long expireTime, int dayNumber, int fromDayNumber, String message) {
            this.success = success;
            this.expireTime = expireTime;
            this.dayNumber = dayNumber;
            this.fromDayNumber = fromDayNumber;
            this.message = message;
        }
    }
}
