package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MintgramPlugins {

    public static class PluginInfo {
        public String id;
        public String name;
        public String description;
        public String author;
        public String version;
        public String fileName;
        public boolean enabled;
    }

    private static final String PREFS = "mintgram_plugins";
    private static final Pattern META_PATTERN = Pattern.compile("__(id|name|description|author|version)__\\s*=\\s*[\"']([^\"']*)[\"']");

    public static File getPluginsDir() {
        File dir = new File(ApplicationLoader.getFilesDirFixed(), "mintgram_plugins");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static List<PluginInfo> getPlugins() {
        List<PluginInfo> list = new ArrayList<>();
        File dir = getPluginsDir();
        File[] files = dir.listFiles();
        if (files == null) {
            return list;
        }
        SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        for (File f : files) {
            if (!f.isFile() || !f.getName().endsWith(".plugin")) {
                continue;
            }
            PluginInfo info = parsePluginFile(f);
            info.enabled = prefs.getBoolean("enabled_" + info.id, true);
            list.add(info);
        }
        return list;
    }

    public static PluginInfo parsePluginFile(File file) {
        PluginInfo info = new PluginInfo();
        info.fileName = file.getName();
        info.id = file.getName().replace(".plugin", "");
        info.name = info.id;
        info.description = "";
        info.author = "Unknown";
        info.version = "1.0";
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buf = new byte[(int) Math.min(file.length(), 16384)];
            int n = fis.read(buf);
            if (n > 0) {
                String content = new String(buf, 0, n, "UTF-8");
                Matcher m = META_PATTERN.matcher(content);
                while (m.find()) {
                    String k = m.group(1);
                    String v = m.group(2);
                    if ("id".equals(k) && !TextUtils.isEmpty(v)) info.id = v;
                    else if ("name".equals(k) && !TextUtils.isEmpty(v)) info.name = v;
                    else if ("description".equals(k)) info.description = v;
                    else if ("author".equals(k)) info.author = v;
                    else if ("version".equals(k)) info.version = v;
                }
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return info;
    }

    public static boolean importPlugin(String fileName, byte[] data) {
        if (TextUtils.isEmpty(fileName) || data == null || data.length == 0) {
            return false;
        }
        if (!fileName.endsWith(".plugin")) {
            fileName += ".plugin";
        }
        File out = new File(getPluginsDir(), new File(fileName).getName());
        try (FileOutputStream fos = new FileOutputStream(out)) {
            fos.write(data);
            return true;
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        }
    }

    public static void setPluginEnabled(String id, boolean enabled) {
        ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean("enabled_" + id, enabled).apply();
    }

    public static void deletePlugin(PluginInfo info) {
        if (info == null || TextUtils.isEmpty(info.fileName)) {
            return;
        }
        new File(getPluginsDir(), info.fileName).delete();
    }
}
