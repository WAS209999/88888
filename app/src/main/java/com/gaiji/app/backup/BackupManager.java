package com.gaiji.app.backup;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * 设备参数备份/还原管理器
 */
public class BackupManager {

    private Context context;
    private File backupDir;
    private static final String BACKUP_DIR = "gaiji_backups";
    private static final String BACKUP_EXT = ".gbak";

    public BackupManager(Context context) {
        this.context = context;
        this.backupDir = new File(context.getFilesDir(), BACKUP_DIR);
        if (!backupDir.exists()) {
            backupDir.mkdirs();
        }
    }

    /**
     * 备份设备参数
     * @param data 要备份的参数Map
     * @param name 备份名称（可为空，自动生成）
     * @return 备份文件名
     */
    public String backup(Map<String, String> data, String name) {
        try {
            JSONObject backup = new JSONObject();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA);

            // 备份信息头
            backup.put("backupName", name == null || name.isEmpty() ? "备份_" + sdf.format(new Date()) : name);
            backup.put("createTime", System.currentTimeMillis());
            backup.put("deviceModel", android.os.Build.MODEL);
            backup.put("version", "1.0");

            // 备份数据
            JSONObject params = new JSONObject();
            for (Map.Entry<String, String> entry : data.entrySet()) {
                params.put(entry.getKey(), entry.getValue());
            }
            backup.put("params", params);

            // 保存文件
            String fileName = backup.getString("backupName").replaceAll("[\\\\/:*?\"<>|]", "_") + BACKUP_EXT;
            File file = new File(backupDir, fileName);

            FileOutputStream fos = new FileOutputStream(file);
            OutputStreamWriter writer = new OutputStreamWriter(fos, "UTF-8");
            writer.write(backup.toString(2));
            writer.flush();
            writer.close();
            fos.close();

            return file.getAbsolutePath();

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 还原备份
     * @param filePath 备份文件路径
     * @return 还原后的参数Map
     */
    public Map<String, String> restore(String filePath) {
        try {
            File file = new File(filePath);
            if (!file.exists()) return null;

            FileInputStream fis = new FileInputStream(file);
            BufferedReader reader = new BufferedReader(new InputStreamReader(fis, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            fis.close();

            JSONObject backup = new JSONObject(sb.toString());
            JSONObject params = backup.getJSONObject("params");

            Map<String, String> result = new HashMap<>();
            Iterator<String> keys = params.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                result.put(key, params.getString(key));
            }

            return result;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 获取所有备份列表
     */
    public JSONArray getBackupList() {
        JSONArray list = new JSONArray();
        try {
            File[] files = backupDir.listFiles((dir, name) -> name.endsWith(BACKUP_EXT));
            if (files == null) return list;

            for (File file : files) {
                try {
                    FileInputStream fis = new FileInputStream(file);
                    BufferedReader reader = new BufferedReader(new InputStreamReader(fis, "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();
                    fis.close();

                    JSONObject backup = new JSONObject(sb.toString());
                    backup.put("filePath", file.getAbsolutePath());
                    backup.put("fileSize", file.length());
                    list.put(backup);

                } catch (Exception ignored) {
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /**
     * 删除备份
     */
    public boolean deleteBackup(String filePath) {
        File file = new File(filePath);
        return file.exists() && file.delete();
    }

    /**
     * 导出备份到指定目录
     */
    public boolean exportBackup(String filePath, String exportDir) {
        try {
            File src = new File(filePath);
            if (!src.exists()) return false;

            File destDir = new File(exportDir);
            if (!destDir.exists()) destDir.mkdirs();

            File dest = new File(destDir, src.getName());
            FileInputStream fis = new FileInputStream(src);
            FileOutputStream fos = new FileOutputStream(dest);

            byte[] buffer = new byte[4096];
            int len;
            while ((len = fis.read(buffer)) > 0) {
                fos.write(buffer, 0, len);
            }
            fos.flush();
            fos.close();
            fis.close();

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 获取备份目录
     */
    public String getBackupDir() {
        return backupDir.getAbsolutePath();
    }
}
