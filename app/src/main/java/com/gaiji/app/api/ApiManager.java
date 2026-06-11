package com.gaiji.app.api;

import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * API接口管理 - 提供HTTP接口供外部程序调用改机功能
 * 监听本地端口，接收JSON命令执行改机操作
 */
public class ApiManager {

    private static final String TAG = "ApiManager";
    private static ApiManager instance;
    private boolean serverRunning = false;
    private ApiCallback callback;

    public interface ApiCallback {
        String onExecuteCommand(String action, JSONObject params);
    }

    public static synchronized ApiManager getInstance() {
        if (instance == null) {
            instance = new ApiManager();
        }
        return instance;
    }

    public void setCallback(ApiCallback callback) {
        this.callback = callback;
    }

    /**
     * 启动本地HTTP服务（在子线程中运行）
     * 监听 19091 端口，接收JSON请求
     */
    public void startLocalServer() {
        if (serverRunning) return;
        serverRunning = true;

        new Thread(() -> {
            try {
                // 使用ServerSocket监听本地端口
                java.net.ServerSocket serverSocket = new java.net.ServerSocket(19091);
                while (serverRunning) {
                    try {
                        java.net.Socket client = serverSocket.accept();
                        handleClient(client);
                    } catch (Exception ignored) {
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                serverRunning = false;
            }
        }).start();
    }

    private void handleClient(java.net.Socket client) {
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(client.getInputStream(), "UTF-8"));
            StringBuilder request = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {
                if (line.contains("{")) {
                    request.append(line);
                }
            }

            String response = "{\"error\":\"empty request\"}";
            if (request.length() > 0) {
                try {
                    JSONObject json = new JSONObject(request.toString());
                    String action = json.optString("action", "");
                    JSONObject params = json.optJSONObject("params");

                    if (callback != null) {
                        response = callback.onExecuteCommand(action, params);
                    }
                } catch (Exception e) {
                    response = "{\"error\":\"" + e.getMessage() + "\"}";
                }
            }

            OutputStream os = client.getOutputStream();
            String httpResponse = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: application/json\r\n" +
                    "Access-Control-Allow-Origin: *\r\n" +
                    "Content-Length: " + response.getBytes("UTF-8").length + "\r\n" +
                    "\r\n" +
                    response;
            os.write(httpResponse.getBytes("UTF-8"));
            os.flush();
            os.close();
            client.close();

        } catch (Exception ignored) {
        }
    }

    /**
     * 停止本地服务
     */
    public void stopLocalServer() {
        serverRunning = false;
    }

    /**
     * 发送远程API请求到改机服务器
     * @param apiUrl 服务器地址
     * @param action 操作
     * @param params 参数
     * @return 服务器响应
     */
    public String requestRemote(String apiUrl, String action, JSONObject params) {
        try {
            JSONObject request = new JSONObject();
            request.put("action", action);
            request.put("params", params != null ? params : new JSONObject());
            request.put("timestamp", System.currentTimeMillis());
            request.put("sdk", Build.VERSION.SDK_INT);

            URL url = new URL(apiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("User-Agent", "GaijiApp/1.0");

            OutputStream os = conn.getOutputStream();
            os.write(request.toString().getBytes("UTF-8"));
            os.flush();
            os.close();

            int code = conn.getResponseCode();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(code == 200 ? conn.getInputStream() : conn.getErrorStream()));
            StringBuilder response = new StringBuilder();
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();
            return response.toString();

        } catch (Exception e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }

    private String line;
}
