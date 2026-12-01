package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import com.chaquo.python.PyObject;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MintgramPlugins {

    public static class PluginSetting {
        public int index = -1;
        public String type;
        public String key;
        public String text;
        public String subtext;
        public String defaultValue;
        public boolean red;
        public List<String> items = new ArrayList<>();
    }

    public static final String[] PERMISSION_KEYS = {"hooks", "messages", "network", "storage"};
    public static final String[] PERMISSION_NAMES = {
            "Модификация интерфейса (хуки)",
            "Чтение и изменение сообщений",
            "Доступ в сеть (интернет)",
            "Доступ к хранилищу и файлам"
    };

    public static boolean hasPermission(String pluginId, String perm) {
        if (ApplicationLoader.applicationContext == null || TextUtils.isEmpty(pluginId) || TextUtils.isEmpty(perm)) {
            return true;
        }
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("perm_" + pluginId + "_" + perm, true);
    }

    public static void setPermission(String pluginId, String perm, boolean allowed) {
        if (ApplicationLoader.applicationContext == null || TextUtils.isEmpty(pluginId) || TextUtils.isEmpty(perm)) {
            return;
        }
        ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean("perm_" + pluginId + "_" + perm, allowed).apply();
    }

    public static class PluginInfo {
        public String id;
        public String name;
        public String description;
        public String author;
        public String version;
        public String fileName;
        public boolean enabled;
        public List<PluginSetting> settings = new ArrayList<>();

        public boolean hasSettings() {
            return settings != null && !settings.isEmpty();
        }
    }

    private static final String PREFS = "mintgram_plugins";
    private static final Pattern META_PATTERN = Pattern.compile("__(id|name|description|author|version)__\\s*=\\s*[\"']([^\"']*)[\"']");
    private static boolean pythonInitialized = false;
    private static boolean crashHandlerInstalled = false;
    private static volatile String currentActivePlugin = null;
    private static final StringBuilder LOG_BUFFER = new StringBuilder();

    public static synchronized void appendLog(String msg) {
        if (TextUtils.isEmpty(msg)) return;
        String time = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(new java.util.Date());
        LOG_BUFFER.append("[").append(time).append("] ").append(msg).append("\n");
        if (LOG_BUFFER.length() > 16384) {
            LOG_BUFFER.delete(0, LOG_BUFFER.length() - 12000);
        }
    }

    public static synchronized String getLogs() {
        return LOG_BUFFER.length() == 0 ? "Логов пока нет." : LOG_BUFFER.toString();
    }

    public static synchronized void clearLogs() {
        LOG_BUFFER.setLength(0);
    }

    public interface PyMethodHookCallback {
        void beforeHookedMethod(de.robv.android.xposed.XC_MethodHook.MethodHookParam param);
        void afterHookedMethod(de.robv.android.xposed.XC_MethodHook.MethodHookParam param);
    }

    public static de.robv.android.xposed.XC_MethodHook.Unhook hookMethodWithCallback(java.lang.reflect.Member method, PyMethodHookCallback callback) {
        if (method == null || callback == null) {
            return null;
        }
        return de.robv.android.xposed.XposedBridge.hookMethod(method, new de.robv.android.xposed.XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                callback.beforeHookedMethod(param);
            }

            @Override
            protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                callback.afterHookedMethod(param);
            }
        });
    }

    private static synchronized void installCrashHandler() {
        if (crashHandlerInstalled) {
            return;
        }
        crashHandlerInstalled = true;
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                if (ApplicationLoader.applicationContext != null) {
                    String trace = android.util.Log.getStackTraceString(e);
                    String active = currentActivePlugin;
                    boolean pluginRelated = !TextUtils.isEmpty(active)
                            || (trace != null && (trace.contains("MintgramPlugins")
                            || trace.contains("com.chaquo.python")
                            || trace.contains("top.canyie.pine")
                            || trace.contains("de.robv.android.xposed")
                            || trace.contains("CpbNative")
                            || trace.contains("plugin_loader")
                            || trace.contains("base_plugin")));
                    if (pluginRelated) {
                        String culprit = !TextUtils.isEmpty(active) ? active : "Неизвестный плагин";
                        ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit().putString("crashedPluginName", culprit).commit();
                        ApplicationLoader.applicationContext.getSharedPreferences("mintgram_config", Context.MODE_PRIVATE)
                                .edit().putBoolean("pluginsSystemEnabled", false).commit();
                        MintgramConfig.pluginsSystemEnabled = false;
                    }
                }
            } catch (Throwable ignore) {
            }
            if (prev != null) {
                prev.uncaughtException(t, e);
            }
        });
    }

    public static void checkAndShowCrashDialog(Activity activity) {
        if (activity == null || ApplicationLoader.applicationContext == null) {
            return;
        }
        SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String crashed = prefs.getString("crashedPluginName", "");
        if (TextUtils.isEmpty(crashed)) {
            return;
        }
        prefs.edit().remove("crashedPluginName").apply();
        new AlertDialog.Builder(activity)
                .setTitle("Система плагинов отключена")
                .setMessage("Приложение аварийно завершилось из-за плагина: " + crashed + ".\n\nДля диагностики система плагинов автоматически отключена. Вы можете удалить или отключить проблемный плагин и снова включить систему в настройках Mintgram.")
                .setPositiveButton("Понятно", null)
                .show();
    }

    public static void setPluginsSystemEnabled(boolean enabled) {
        MintgramConfig.setBool("pluginsSystemEnabled", enabled);
        if (!enabled) {
            for (PluginInfo p : getPlugins()) {
                unloadSinglePlugin(p.id);
            }
            appendLog("Система плагинов отключена");
        } else {
            pythonInitialized = false;
            init();
        }
    }

    public static synchronized void init() {
        if (ApplicationLoader.applicationContext == null) {
            return;
        }
        installCrashHandler();
        MintgramConfig.ensureLoaded();
        if (!MintgramConfig.pluginsSystemEnabled || pythonInitialized) {
            return;
        }
        try {
            if (!AndroidUtilities.isTv() && (android.os.Build.SUPPORTED_ABIS.length == 0 || !android.os.Build.SUPPORTED_ABIS[0].contains("x86"))) {
                top.canyie.pine.PineConfig.debug = false;
                top.canyie.pine.PineConfig.debuggable = false;
                top.canyie.pine.PineConfig.disableHiddenApiPolicy = true;
                top.canyie.pine.PineConfig.disableHiddenApiPolicyForPlatformDomain = true;
                try {
                    top.canyie.pine.Pine.disableJitInline();
                    top.canyie.pine.Pine.setHookMode(top.canyie.pine.Pine.HookMode.REPLACEMENT);
                } catch (Throwable ignore) {
                }
            }
            if (!Python.isStarted()) {
                Python.start(new AndroidPlatform(ApplicationLoader.applicationContext));
            }
            pythonInitialized = true;
            appendLog("Python runtime started");
            PyObject loader = Python.getInstance().getModule("plugin_loader");
            for (PluginInfo info : getPlugins()) {
                if (info.enabled) {
                    currentActivePlugin = info.name + " (" + info.id + ")";
                    File f = new File(getPluginsDir(), info.fileName);
                    loader.callAttr("load_plugin", info.id, f.getAbsolutePath());
                    currentActivePlugin = null;
                }
            }
        } catch (Throwable e) {
            currentActivePlugin = null;
            appendLog("Plugin init error: " + e.toString());
            FileLog.e(e);
        }
    }

    public static void loadSinglePlugin(PluginInfo info) {
        if (info == null || !MintgramConfig.pluginsSystemEnabled) return;
        try {
            init();
            File f = new File(getPluginsDir(), info.fileName);
            if (f.exists() && Python.isStarted()) {
                currentActivePlugin = info.name + " (" + info.id + ")";
                Python.getInstance().getModule("plugin_loader").callAttr("load_plugin", info.id, f.getAbsolutePath());
                currentActivePlugin = null;
            }
        } catch (Throwable e) {
            currentActivePlugin = null;
            appendLog("Load plugin error (" + info.id + "): " + e.toString());
            FileLog.e(e);
        }
    }

    public static void unloadSinglePlugin(String id) {
        if (TextUtils.isEmpty(id)) return;
        try {
            if (Python.isStarted()) {
                Python.getInstance().getModule("plugin_loader").callAttr("unload_plugin", id);
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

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
            String lower = f.getName().toLowerCase();
            if (!f.isFile() || (!lower.endsWith(".plugin") && !lower.endsWith(".py"))) {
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
            byte[] buf = new byte[(int) Math.min(file.length(), 65536)];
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
                parsePluginSettings(content, info.settings);
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return info;
    }

    private static void parsePluginSettings(String content, List<PluginSetting> out) {
        Matcher callMatcher = Pattern.compile("(Switch|Input|Selector|Header)\\s*\\(([^)]*)\\)").matcher(content);
        while (callMatcher.find()) {
            String kind = callMatcher.group(1).toLowerCase();
            String args = callMatcher.group(2);
            PluginSetting s = new PluginSetting();
            s.type = kind;
            s.key = extractArg(args, "key");
            s.text = extractArg(args, "text");
            s.subtext = extractArg(args, "subtext");
            s.defaultValue = extractRawDefault(args);
            if ("selector".equals(kind)) {
                Matcher itemsMatcher = Pattern.compile("items\\s*=\\s*\\[([^\\]]*)\\]").matcher(args);
                if (itemsMatcher.find()) {
                    Matcher itemStr = Pattern.compile("[\"']([^\"']*)[\"']").matcher(itemsMatcher.group(1));
                    while (itemStr.find()) {
                        s.items.add(itemStr.group(1));
                    }
                }
            }
            if ("header".equals(kind) && !TextUtils.isEmpty(s.text)) {
                out.add(s);
            } else if (!TextUtils.isEmpty(s.key) || !TextUtils.isEmpty(s.text)) {
                if (TextUtils.isEmpty(s.key)) {
                    s.key = s.text;
                }
                if (TextUtils.isEmpty(s.text)) {
                    s.text = s.key;
                }
                out.add(s);
            }
        }
    }

    private static String extractArg(String args, String name) {
        Matcher m = Pattern.compile(name + "\\s*=\\s*[\"']([^\"']*)[\"']").matcher(args);
        return m.find() ? m.group(1) : "";
    }

    private static String extractRawDefault(String args) {
        Matcher strM = Pattern.compile("default\\s*=\\s*[\"']([^\"']*)[\"']").matcher(args);
        if (strM.find()) {
            return strM.group(1);
        }
        Matcher rawM = Pattern.compile("default\\s*=\\s*(True|False|true|false|\\d+)").matcher(args);
        if (rawM.find()) {
            return rawM.group(1).toLowerCase();
        }
        return "";
    }

    public static boolean getPluginSettingBool(String pluginId, String key, boolean def) {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("setting_" + pluginId + "_" + key, def);
    }

    public static void setPluginSettingBool(String pluginId, String key, boolean val) {
        ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean("setting_" + pluginId + "_" + key, val).apply();
    }

    public static String getPluginSettingString(String pluginId, String key, String def) {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("setting_" + pluginId + "_" + key, def);
    }

    public static void setPluginSettingString(String pluginId, String key, String val) {
        ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString("setting_" + pluginId + "_" + key, val).apply();
    }

    public static int getPluginSettingInt(String pluginId, String key, int def) {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt("setting_" + pluginId + "_" + key, def);
    }

    public static void setPluginSettingInt(String pluginId, String key, int val) {
        ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt("setting_" + pluginId + "_" + key, val).apply();
    }

    public static void showPluginSettingsSheet(Activity activity, PluginInfo info, Theme.ResourcesProvider resourcesProvider, Runnable onUpdate) {
        if (activity == null || info == null) {
            return;
        }
        BottomSheet.Builder builder = new BottomSheet.Builder(activity, false, resourcesProvider);
        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);

        HeaderCell titleCell = new HeaderCell(activity, resourcesProvider);
        titleCell.setText(info.name + " v" + info.version);
        container.addView(titleCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextCheckCell enabledCell = new TextCheckCell(activity, resourcesProvider);
        enabledCell.setTextAndCheck("Включить плагин", info.enabled, true);
        enabledCell.setOnClickListener(v -> {
            info.enabled = !info.enabled;
            setPluginEnabled(info.id, info.enabled);
            enabledCell.setChecked(info.enabled);
            if (onUpdate != null) onUpdate.run();
        });
        container.addView(enabledCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        if (Python.isStarted()) {
            try {
                String json = Python.getInstance().getModule("plugin_loader").callAttr("get_plugin_settings_json", info.id).toString();
                org.json.JSONArray arr = new org.json.JSONArray(json);
                if (arr.length() > 0) {
                    List<PluginSetting> live = new ArrayList<>();
                    for (int j = 0; j < arr.length(); j++) {
                        org.json.JSONObject obj = arr.getJSONObject(j);
                        PluginSetting s = new PluginSetting();
                        s.index = obj.optInt("index", j);
                        s.type = obj.optString("type");
                        s.key = obj.optString("key");
                        s.text = obj.optString("text");
                        s.subtext = obj.optString("subtext");
                        s.defaultValue = obj.optString("default");
                        s.red = obj.optBoolean("red", false);
                        org.json.JSONArray itemsArr = obj.optJSONArray("items");
                        if (itemsArr != null) {
                            for (int k = 0; k < itemsArr.length(); k++) {
                                s.items.add(itemsArr.optString(k));
                            }
                        }
                        if (!TextUtils.isEmpty(s.text) || !TextUtils.isEmpty(s.key) || "divider".equals(s.type)) {
                            if (TextUtils.isEmpty(s.key)) s.key = s.text;
                            if (TextUtils.isEmpty(s.text)) s.text = s.key;
                            live.add(s);
                        }
                    }
                    if (!live.isEmpty()) {
                        info.settings = live;
                    }
                }
            } catch (Throwable ignore) {
            }
        }
        BottomSheet sheet = builder.create();
        for (int i = 0; i < info.settings.size(); i++) {
            PluginSetting s = info.settings.get(i);
            boolean divider = i < info.settings.size() - 1;
            if ("header".equals(s.type)) {
                HeaderCell h = new HeaderCell(activity, resourcesProvider);
                h.setText(s.text);
                container.addView(h, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            } else if ("divider".equals(s.type)) {
                org.telegram.ui.Cells.ShadowSectionCell div = new org.telegram.ui.Cells.ShadowSectionCell(activity, resourcesProvider);
                container.addView(div, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            } else if ("text".equals(s.type)) {
                TextSettingsCell c = new TextSettingsCell(activity, resourcesProvider);
                c.setText(s.text, divider);
                if (s.red) {
                    c.setTextColor(Theme.getColor(Theme.key_text_RedRegular, resourcesProvider));
                }
                final int settingIdx = s.index;
                c.setOnClickListener(v -> {
                    if (Python.isStarted() && settingIdx >= 0) {
                        try {
                            Python.getInstance().getModule("plugin_loader").callAttr("trigger_setting_click", info.id, settingIdx, v);
                        } catch (Throwable ignore) {
                        }
                    }
                });
                container.addView(c, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            } else if ("switch".equals(s.type)) {
                boolean def = "true".equalsIgnoreCase(s.defaultValue);
                boolean val = getPluginSettingBool(info.id, s.key, def);
                TextCheckCell c = new TextCheckCell(activity, resourcesProvider);
                if (!TextUtils.isEmpty(s.subtext)) {
                    c.setTextAndValueAndCheck(s.text, s.subtext, val, true, divider);
                } else {
                    c.setTextAndCheck(s.text, val, divider);
                }
                final int settingIdx = s.index;
                c.setOnClickListener(v -> {
                    boolean next = !getPluginSettingBool(info.id, s.key, def);
                    setPluginSettingBool(info.id, s.key, next);
                    c.setChecked(next);
                    if (Python.isStarted() && settingIdx >= 0) {
                        try {
                            Python.getInstance().getModule("plugin_loader").callAttr("trigger_setting_change", info.id, settingIdx, next);
                        } catch (Throwable ignore) {
                        }
                    }
                });
                container.addView(c, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            } else if ("input".equals(s.type)) {
                TextSettingsCell c = new TextSettingsCell(activity, resourcesProvider);
                String val = getPluginSettingString(info.id, s.key, s.defaultValue);
                c.setTextAndValue(s.text, TextUtils.isEmpty(val) ? "Не задано" : val, divider);
                c.setOnClickListener(v -> {
                    EditText edit = new EditText(activity);
                    edit.setText(getPluginSettingString(info.id, s.key, s.defaultValue));
                    edit.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
                    int pad = AndroidUtilities.dp(20);
                    LinearLayout wrap = new LinearLayout(activity);
                    wrap.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
                    wrap.addView(edit, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                    new AlertDialog.Builder(activity, resourcesProvider)
                            .setTitle(s.text)
                            .setView(wrap)
                            .setPositiveButton("Сохранить", (d, w) -> {
                                String next = edit.getText().toString();
                                setPluginSettingString(info.id, s.key, next);
                                c.setTextAndValue(s.text, TextUtils.isEmpty(next) ? "Не задано" : next, divider);
                            })
                            .setNegativeButton("Отмена", null)
                            .show();
                });
                container.addView(c, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            } else if ("selector".equals(s.type)) {
                int defIdx = 0;
                try {
                    if (!TextUtils.isEmpty(s.defaultValue)) defIdx = Integer.parseInt(s.defaultValue);
                } catch (Throwable ignore) {
                }
                int finalDefIdx = defIdx;
                int cur = getPluginSettingInt(info.id, s.key, finalDefIdx);
                String curLabel = (cur >= 0 && cur < s.items.size()) ? s.items.get(cur) : String.valueOf(cur);
                TextSettingsCell c = new TextSettingsCell(activity, resourcesProvider);
                c.setTextAndValue(s.text, curLabel, divider);
                c.setOnClickListener(v -> {
                    if (s.items.isEmpty()) return;
                    CharSequence[] items = s.items.toArray(new CharSequence[0]);
                    new AlertDialog.Builder(activity, resourcesProvider)
                            .setTitle(s.text)
                            .setItems(items, (d, which) -> {
                                setPluginSettingInt(info.id, s.key, which);
                                c.setTextAndValue(s.text, s.items.get(which), divider);
                            })
                            .show();
                });
                container.addView(c, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            }
        }

        HeaderCell permHeader = new HeaderCell(activity, resourcesProvider);
        permHeader.setText("Разрешения (Безопасность)");
        container.addView(permHeader, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        for (int pi = 0; pi < PERMISSION_KEYS.length; pi++) {
            final String pKey = PERMISSION_KEYS[pi];
            TextCheckCell pc = new TextCheckCell(activity, resourcesProvider);
            pc.setTextAndCheck(PERMISSION_NAMES[pi], hasPermission(info.id, pKey), pi < PERMISSION_KEYS.length - 1);
            pc.setOnClickListener(v -> {
                boolean next = !hasPermission(info.id, pKey);
                setPermission(info.id, pKey, next);
                pc.setChecked(next);
                if (info.enabled) {
                    loadSinglePlugin(info);
                }
            });
            container.addView(pc, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        TextSettingsCell deleteCell = new TextSettingsCell(activity, resourcesProvider);
        deleteCell.setText("Удалить плагин", false);
        deleteCell.setTextColor(Theme.getColor(Theme.key_text_RedRegular, resourcesProvider));
        deleteCell.setOnClickListener(v -> {
            sheet.dismiss();
            deletePlugin(info);
            if (onUpdate != null) onUpdate.run();
        });
        container.addView(deleteCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(activity);
        scroll.addView(container, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        builder.setCustomView(scroll);
        sheet.show();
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
            PluginInfo info = parsePluginFile(out);
            setPluginEnabled(info.id, true);
            loadSinglePlugin(info);
            return true;
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        }
    }

    public static void setPluginEnabled(String id, boolean enabled) {
        ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean("enabled_" + id, enabled).apply();
        if (enabled) {
            for (PluginInfo p : getPlugins()) {
                if (id.equals(p.id)) {
                    loadSinglePlugin(p);
                    break;
                }
            }
        } else {
            unloadSinglePlugin(id);
        }
    }

    public static void deletePlugin(PluginInfo info) {
        if (info == null || TextUtils.isEmpty(info.fileName)) {
            return;
        }
        unloadSinglePlugin(info.id);
        new File(getPluginsDir(), info.fileName).delete();
    }

    public static boolean processOutgoingMessageParams(SendMessagesHelper.SendMessageParams sendMessageParams) {
        if (sendMessageParams == null) {
            return true;
        }
        if (TextUtils.isEmpty(sendMessageParams.message)) {
            return true;
        }
        String text = MintgramCrypto.transformTextCommand(sendMessageParams.message);
        String trimmed = text.trim();
        if (".shrug".equals(trimmed)) text = "¯\\_(ツ)_/¯";
        else if (".lenny".equals(trimmed)) text = "( ͡° ͜ʖ ͡°)";
        else if (".tableflip".equals(trimmed)) text = "(╯°□°）╯︵ ┻━┻";
        else if (".unflip".equals(trimmed)) text = "┬─┬ノ( º _ ºノ)";
        else if (trimmed.startsWith(".reverse ") && trimmed.length() > 9) {
            text = new StringBuilder(trimmed.substring(9)).reverse().toString();
        } else if (trimmed.startsWith(".mock ") && trimmed.length() > 6) {
            String src = trimmed.substring(6);
            StringBuilder sb = new StringBuilder(src.length());
            for (int i = 0; i < src.length(); i++) {
                char c = src.charAt(i);
                sb.append(i % 2 == 0 ? Character.toLowerCase(c) : Character.toUpperCase(c));
            }
            text = sb.toString();
        } else if (trimmed.startsWith(".owo ") && trimmed.length() > 5) {
            text = trimmed.substring(5).replace('r', 'w').replace('l', 'w').replace('R', 'W').replace('L', 'W') + " UwU";
        }
        for (PluginInfo info : getPlugins()) {
            if (!info.enabled) continue;
            File f = new File(getPluginsDir(), info.fileName);
            try (FileInputStream fis = new FileInputStream(f)) {
                byte[] buf = new byte[(int) Math.min(f.length(), 32768)];
                int n = fis.read(buf);
                if (n > 0) {
                    String content = new String(buf, 0, n, "UTF-8");
                    Matcher cmd = Pattern.compile("command\\(\\s*[\"']([^\"']+)[\"']\\s*,\\s*[\"']([^\"']*)[\"']\\s*\\)").matcher(content);
                    while (cmd.find()) {
                        if (trimmed.equals(cmd.group(1))) {
                            sendMessageParams.message = cmd.group(2);
                            return true;
                        }
                    }
                    Matcher rep = Pattern.compile("replace\\(\\s*[\"']([^\"']+)[\"']\\s*,\\s*[\"']([^\"']*)[\"']\\s*\\)").matcher(content);
                    while (rep.find()) {
                        text = text.replace(rep.group(1), rep.group(2));
                    }
                }
            } catch (Throwable ignore) {
            }
        }
        try {
            init();
            if (Python.isStarted()) {
                PyObject res = Python.getInstance().getModule("plugin_loader").callAttr("dispatch_send_message", UserConfig.selectedAccount, text, sendMessageParams.peer);
                if (res != null) {
                    String resStr = res.toString();
                    if ("__MINTGRAM_CANCEL__".equals(resStr)) {
                        return false;
                    }
                    text = resStr;
                }
            }
        } catch (Throwable e) {
            appendLog("dispatch_send_message error: " + e.toString());
            FileLog.e(e);
        }
        sendMessageParams.message = text;
        return true;
    }

    public static String processOutgoingMessage(String text) {
        if (TextUtils.isEmpty(text)) {
            return text;
        }
        text = MintgramCrypto.transformTextCommand(text);
        String trimmed = text.trim();
        if (".shrug".equals(trimmed)) return "¯\\_(ツ)_/¯";
        if (".lenny".equals(trimmed)) return "( ͡° ͜ʖ ͡°)";
        if (".tableflip".equals(trimmed)) return "(╯°□°）╯︵ ┻━┻";
        if (".unflip".equals(trimmed)) return "┬─┬ノ( º _ ºノ)";
        if (trimmed.startsWith(".reverse ") && trimmed.length() > 9) {
            return new StringBuilder(trimmed.substring(9)).reverse().toString();
        }
        if (trimmed.startsWith(".mock ") && trimmed.length() > 6) {
            String src = trimmed.substring(6);
            StringBuilder sb = new StringBuilder(src.length());
            for (int i = 0; i < src.length(); i++) {
                char c = src.charAt(i);
                sb.append(i % 2 == 0 ? Character.toLowerCase(c) : Character.toUpperCase(c));
            }
            return sb.toString();
        }
        if (trimmed.startsWith(".owo ") && trimmed.length() > 5) {
            return trimmed.substring(5).replace('r', 'w').replace('l', 'w').replace('R', 'W').replace('L', 'W') + " UwU";
        }
        for (PluginInfo info : getPlugins()) {
            if (!info.enabled) continue;
            File f = new File(getPluginsDir(), info.fileName);
            try (FileInputStream fis = new FileInputStream(f)) {
                byte[] buf = new byte[(int) Math.min(f.length(), 32768)];
                int n = fis.read(buf);
                if (n > 0) {
                    String content = new String(buf, 0, n, "UTF-8");
                    Matcher cmd = Pattern.compile("command\\(\\s*[\"']([^\"']+)[\"']\\s*,\\s*[\"']([^\"']*)[\"']\\s*\\)").matcher(content);
                    while (cmd.find()) {
                        if (trimmed.equals(cmd.group(1))) {
                            return cmd.group(2);
                        }
                    }
                    Matcher rep = Pattern.compile("replace\\(\\s*[\"']([^\"']+)[\"']\\s*,\\s*[\"']([^\"']*)[\"']\\s*\\)").matcher(content);
                    while (rep.find()) {
                        text = text.replace(rep.group(1), rep.group(2));
                    }
                }
            } catch (Throwable ignore) {
            }
        }
        try {
            if (Python.isStarted()) {
                PyObject res = Python.getInstance().getModule("plugin_loader").callAttr("dispatch_send_message", UserConfig.selectedAccount, text);
                if (res != null) {
                    text = res.toString();
                }
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return text;
    }

    public static List<String[]> getPluginCommands() {
        List<String[]> result = new ArrayList<>();
        for (PluginInfo info : getPlugins()) {
            if (!info.enabled) continue;
            File f = new File(getPluginsDir(), info.fileName);
            try (FileInputStream fis = new FileInputStream(f)) {
                byte[] buf = new byte[(int) Math.min(f.length(), 32768)];
                int n = fis.read(buf);
                if (n > 0) {
                    String content = new String(buf, 0, n, "UTF-8");
                    Matcher cmd = Pattern.compile("command\\(\\s*[\"']([^\"']+)[\"']\\s*,\\s*[\"']([^\"']*)[\"']\\s*\\)").matcher(content);
                    while (cmd.find()) {
                        result.add(new String[]{cmd.group(1), info.name + ": " + cmd.group(2)});
                    }
                }
            } catch (Throwable ignore) {
            }
        }
        return result;
    }

    public static boolean isPluginFile(String fileName, File f) {
        if (fileName != null) {
            String l = fileName.toLowerCase();
            if (l.endsWith(".plugin") || l.endsWith(".py")) {
                return true;
            }
        }
        if (f != null) {
            String l = f.getName().toLowerCase();
            return l.endsWith(".plugin") || l.endsWith(".py");
        }
        return false;
    }

    public static void openPluginInstallDialog(File f, String fileName, Activity activity, Theme.ResourcesProvider resourcesProvider) {
        if (f == null || !f.exists() || activity == null) {
            return;
        }
        String targetName = !TextUtils.isEmpty(fileName) ? new File(fileName).getName() : f.getName();
        if (!targetName.toLowerCase().endsWith(".plugin")) {
            targetName += ".plugin";
        }
        PluginInfo info = parsePluginFile(f);
        String baseName = targetName.toLowerCase().endsWith(".plugin") ? targetName.substring(0, targetName.length() - 7) : targetName;
        String rawBase = f.getName().replace(".plugin", "");
        if (TextUtils.isEmpty(info.id) || info.id.equals(rawBase)) {
            info.id = baseName;
        }
        if (TextUtils.isEmpty(info.name) || info.name.equals(rawBase)) {
            info.name = baseName;
        }
        info.fileName = targetName;
        String codePreview = "";
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] buf = new byte[(int) Math.min(f.length(), 4096)];
            int n = fis.read(buf);
            if (n > 0) {
                String raw = new String(buf, 0, n, "UTF-8");
                String[] lines = raw.split("\n");
                StringBuilder pb = new StringBuilder();
                int lim = Math.min(lines.length, 28);
                for (int i = 0; i < lim; i++) {
                    pb.append(lines[i]).append("\n");
                }
                if (lines.length > 28) pb.append("...");
                codePreview = pb.toString().trim();
            }
        } catch (Throwable ignore) {
        }
        String finalTargetName = targetName;
        String finalPreview = codePreview;
        AndroidUtilities.runOnUIThread(() -> {
            BottomSheet.Builder builder = new BottomSheet.Builder(activity, false, resourcesProvider);
            LinearLayout root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(16), AndroidUtilities.dp(20), AndroidUtilities.dp(16));

            android.widget.TextView titleTv = new android.widget.TextView(activity);
            titleTv.setText(info.name + " v" + info.version);
            titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
            titleTv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 19);
            titleTv.setTypeface(AndroidUtilities.bold());
            root.addView(titleTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            android.widget.TextView subTv = new android.widget.TextView(activity);
            subTv.setText("Автор: " + info.author + (info.hasSettings() ? " • Настроек: " + info.settings.size() : ""));
            subTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourcesProvider));
            subTv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13);
            root.addView(subTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 10));

            if (!TextUtils.isEmpty(info.description)) {
                android.widget.TextView descTv = new android.widget.TextView(activity);
                descTv.setText(info.description);
                descTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
                descTv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14);
                root.addView(descTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));
            }

            if (!TextUtils.isEmpty(finalPreview)) {
                ScrollView codeScroll = new ScrollView(activity);
                android.graphics.drawable.GradientDrawable codeBg = new android.graphics.drawable.GradientDrawable();
                codeBg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider), 0.05f));
                codeBg.setCornerRadius(AndroidUtilities.dp(12));
                codeScroll.setBackground(codeBg);

                android.widget.TextView codeTv = new android.widget.TextView(activity);
                codeTv.setText(finalPreview);
                codeTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourcesProvider));
                codeTv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 11);
                codeTv.setTypeface(android.graphics.Typeface.MONOSPACE);
                codeTv.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
                codeScroll.addView(codeTv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                root.addView(codeScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 150, 0, 0, 0, 16));
            }

            final boolean[] permStates = {true, true, true, true};
            HeaderCell permHdr = new HeaderCell(activity, resourcesProvider);
            permHdr.setText("Разрешения (Безопасность)");
            root.addView(permHdr, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            for (int pi = 0; pi < PERMISSION_KEYS.length; pi++) {
                final int idx = pi;
                TextCheckCell pc = new TextCheckCell(activity, resourcesProvider);
                pc.setTextAndCheck(PERMISSION_NAMES[pi], permStates[pi], pi < PERMISSION_KEYS.length - 1);
                pc.setOnClickListener(v -> {
                    permStates[idx] = !permStates[idx];
                    pc.setChecked(permStates[idx]);
                });
                root.addView(pc, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            }

            ScrollView outerScroll = new ScrollView(activity);
            outerScroll.addView(root, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            BottomSheet sheet = builder.setCustomView(outerScroll).create();

            android.widget.TextView installBtn = new android.widget.TextView(activity);
            installBtn.setText("Установить плагин");
            installBtn.setGravity(android.view.Gravity.CENTER);
            installBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText, resourcesProvider));
            installBtn.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15);
            installBtn.setTypeface(AndroidUtilities.bold());
            installBtn.setBackground(Theme.AdaptiveRipple.filledRect(Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider), 12));
            installBtn.setOnClickListener(v -> {
                sheet.dismiss();
                try (FileInputStream fis = new FileInputStream(f);
                     ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = fis.read(buf)) != -1) {
                        bos.write(buf, 0, n);
                    }
                    for (int pi = 0; pi < PERMISSION_KEYS.length; pi++) {
                        setPermission(info.id, PERMISSION_KEYS[pi], permStates[pi]);
                    }
                    if (importPlugin(finalTargetName, bos.toByteArray())) {
                        setPluginEnabled(info.id, true);
                        Toast.makeText(activity, "Плагин установлен: " + info.name, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(activity, "Не удалось установить плагин", Toast.LENGTH_SHORT).show();
                    }
                } catch (Throwable e) {
                    FileLog.e(e);
                    Toast.makeText(activity, "Ошибка чтения плагина", Toast.LENGTH_SHORT).show();
                }
            });
            root.addView(installBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 0, 0, 0, 8));

            android.widget.TextView cancelBtn = new android.widget.TextView(activity);
            cancelBtn.setText("Отмена");
            cancelBtn.setGravity(android.view.Gravity.CENTER);
            cancelBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourcesProvider));
            cancelBtn.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14);
            cancelBtn.setOnClickListener(v -> sheet.dismiss());
            root.addView(cancelBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 40));

            sheet.show();
        });
    }
}
