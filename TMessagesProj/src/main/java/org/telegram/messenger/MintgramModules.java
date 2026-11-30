package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MintgramModules {

    private static final String PREFS = "mintgram_modules";

    public static final String ID_SHIZUKU = "shizuku_cmds";
    public static final String ID_LINUX = "linux_cli";
    public static final String ID_PLUGINS = "plugins_system";
    public static final String ID_PY_EXTRAS = "py_extras";
    public static final String ID_M3E_THEMES = "m3e_themes";

    private static final String GITHUB_PYTHON_RAW = "https://raw.githubusercontent.com/SomeoneStoleMyFood/Mintgram/main/TMessagesProj/src/main/python/";

    private static final String BUSYBOX_ARM64_URL = "https://raw.githubusercontent.com/EXALAB/Busybox-static/main/busybox_arm64";
    private static final String BUSYBOX_ARM32_URL = "https://raw.githubusercontent.com/EXALAB/Busybox-static/main/busybox_arm";

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static File getModulesDir() {
        File dir = new File(ApplicationLoader.getFilesDirFixed(), "mintgram_modules");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static File getBusyboxFile() {
        File bin = new File(getModulesDir(), "bin");
        if (!bin.exists()) {
            bin.mkdirs();
        }
        return new File(bin, "busybox");
    }

    public static boolean isInstalled(String id) {
        if (ID_LINUX.equals(id)) {
            File bb = getBusyboxFile();
            return bb.exists() && bb.length() > 100_000L;
        }
        if (ID_PLUGINS.equals(id)) {
            return prefs().getBoolean("installed_" + id, true);
        }
        return prefs().getBoolean("installed_" + id, false);
    }

    public static boolean isEnabled(String id) {
        if (ID_PLUGINS.equals(id)) {
            MintgramConfig.ensureLoaded();
            return isInstalled(id) && MintgramConfig.pluginsSystemEnabled;
        }
        return isInstalled(id) && prefs().getBoolean("enabled_" + id, true);
    }

    public static void setEnabled(String id, boolean enabled) {
        prefs().edit().putBoolean("enabled_" + id, enabled).apply();
        if (ID_PLUGINS.equals(id)) {
            MintgramPlugins.setPluginsSystemEnabled(enabled);
        }
    }

    public static String getModuleTitle(String id) {
        switch (id) {
            case ID_SHIZUKU: return "Shizuku & ADB Команды";
            case ID_LINUX: return "Ядро Linux & BusyBox CLI";
            case ID_PLUGINS: return "Система Python-плагинов";
            case ID_PY_EXTRAS: return "Расширенные Python-утилиты";
            case ID_M3E_THEMES: return "Пак M3E Тем и акцентов";
            default: return id;
        }
    }

    public static String getModuleDescription(String id) {
        switch (id) {
            case ID_SHIZUKU: return "Команды .adb, .sh, .ping, .info и доступ к ADB Shell через Shizuku.";
            case ID_LINUX: return "Скачивает статический BusyBox (ARM64/ARMv7) + команды .linux, .lx <cmd>, .neofetch и чтение ядра /proc.";
            case ID_PLUGINS: return "Движок .plugin и обновление Python API модулей с GitHub. При отключении экономит ОЗУ и ускоряет старт.";
            case ID_PY_EXTRAS: return "Дополнительные Python-хелперы (сеть, парсинг, авто-задачи) для плагинов.";
            case ID_M3E_THEMES: return "Дополнительные цветовые схемы Material 3 Expressive (Мята, Эмеральд, Океан).";
            default: return "";
        }
    }

    public static void openModulesDialog(Activity activity, BaseFragment fragment) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        final String[] ids = {ID_LINUX, ID_SHIZUKU, ID_PLUGINS, ID_PY_EXTRAS, ID_M3E_THEMES};
        final CharSequence[] items = new CharSequence[ids.length];
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            String status = isInstalled(id) ? (isEnabled(id) ? "✅ Вкл" : "⏸ Выкл") : "⬇️ Скачать";
            items[i] = getModuleTitle(id) + "  [" + status + "]";
        }
        new AlertDialog.Builder(activity)
                .setTitle("Модули Mintgram")
                .setItems(items, (d, which) -> showModuleDetail(activity, fragment, ids[which]))
                .setNegativeButton("Закрыть", null)
                .show();
    }

    private static void showModuleDetail(Activity activity, BaseFragment fragment, String id) {
        boolean installed = isInstalled(id);
        boolean enabled = isEnabled(id);
        AlertDialog.Builder b = new AlertDialog.Builder(activity)
                .setTitle(getModuleTitle(id))
                .setMessage(getModuleDescription(id) + "\n\nСтатус: " + (installed ? (enabled ? "Установлен и активен" : "Установлен (отключён)") : "Не установлен (экономит место в APK)"));
        if (!installed) {
            b.setPositiveButton("Скачать и установить", (d, w) -> installModule(activity, fragment, id));
        } else {
            b.setPositiveButton(enabled ? "Отключить" : "Включить", (d, w) -> {
                setEnabled(id, !enabled);
                if (fragment != null) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, getModuleTitle(id) + (!enabled ? " включён" : " отключён")).show();
                }
            });
            b.setNeutralButton("Удалить модуль", (d, w) -> {
                uninstallModule(id);
                if (fragment != null) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, "Модуль удалён").show();
                }
            });
        }
        b.setNegativeButton("Назад", (d, w) -> openModulesDialog(activity, fragment));
        b.show();
    }

    public static void uninstallModule(String id) {
        if (ID_LINUX.equals(id)) {
            File bb = getBusyboxFile();
            if (bb.exists()) {
                bb.delete();
            }
        } else if (ID_PY_EXTRAS.equals(id)) {
            File extra = new File(getModulesDir(), "py_extras_ok");
            if (extra.exists()) {
                extra.delete();
            }
        }
        prefs().edit().putBoolean("installed_" + id, false).putBoolean("enabled_" + id, false).apply();
    }

    public static void installModule(Activity activity, BaseFragment fragment, String id) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(10), AndroidUtilities.dp(24), AndroidUtilities.dp(16));

        TextView tv = new TextView(activity);
        tv.setText("Загрузка модуля " + getModuleTitle(id) + "...");
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        tv.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        box.addView(tv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        ProgressBar pb = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(0);
        box.addView(pb, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog dlg = new AlertDialog.Builder(activity)
                .setTitle("Установка модуля")
                .setView(box)
                .create();
        dlg.setCanCancel(false);
        dlg.show();

        Utilities.globalQueue.postRunnable(() -> {
            try {
                if (ID_LINUX.equals(id)) {
                    boolean is64 = Build.SUPPORTED_ABIS.length > 0 && Build.SUPPORTED_ABIS[0].contains("64");
                    String urlStr = is64 ? BUSYBOX_ARM64_URL : BUSYBOX_ARM32_URL;
                    File out = getBusyboxFile();
                    HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(30000);
                    c.setRequestProperty("User-Agent", "Mintgram");
                    int total = c.getContentLength();
                    byte[] buf = new byte[16384];
                    long read = 0;
                    try (InputStream is = c.getInputStream();
                         FileOutputStream fos = new FileOutputStream(out)) {
                        int n;
                        while ((n = is.read(buf)) != -1) {
                            fos.write(buf, 0, n);
                            read += n;
                            if (total > 0) {
                                int pct = (int) Math.min(100, (read * 100L) / total);
                                long finalRead = read;
                                AndroidUtilities.runOnUIThread(() -> {
                                    pb.setProgress(pct);
                                    tv.setText("Скачивание BusyBox (" + (is64 ? "ARM64" : "ARMv7") + "): " + pct + "% (" + AndroidUtilities.formatFileSize(finalRead) + ")");
                                });
                            }
                        }
                    } finally {
                        c.disconnect();
                    }
                    out.setExecutable(true, false);
                } else if (ID_PLUGINS.equals(id)) {
                    String[] pyFiles = {"base_plugin.py", "hook_utils.py", "client_utils.py", "android_utils.py", "file_utils.py", "shizuku_utils.py", "theme_utils.py", "ui/alert.py", "ui/bulletin.py", "ui/settings.py"};
                    File pyDir = new File(ApplicationLoader.getFilesDirFixed(), "mintgram_plugins/api");
                    for (int i = 0; i < pyFiles.length; i++) {
                        String rel = pyFiles[i];
                        File dst = new File(pyDir, rel);
                        if (dst.getParentFile() != null && !dst.getParentFile().exists()) dst.getParentFile().mkdirs();
                        HttpURLConnection c = (HttpURLConnection) new URL(GITHUB_PYTHON_RAW + rel).openConnection();
                        c.setConnectTimeout(10000);
                        c.setReadTimeout(15000);
                        if (c.getResponseCode() == 200) {
                            try (InputStream is = c.getInputStream(); FileOutputStream fos = new FileOutputStream(dst)) {
                                byte[] b = new byte[8192];
                                int len;
                                while ((len = is.read(b)) != -1) fos.write(b, 0, len);
                            }
                        }
                        c.disconnect();
                        int pct = ((i + 1) * 100) / pyFiles.length;
                        AndroidUtilities.runOnUIThread(() -> pb.setProgress(pct));
                    }
                    MintgramPlugins.setPluginsSystemEnabled(true);
                } else if (ID_PY_EXTRAS.equals(id)) {
                    File pyDir = new File(ApplicationLoader.getFilesDirFixed(), "mintgram_plugins");
                    if (!pyDir.exists()) pyDir.mkdirs();
                    File helper = new File(pyDir, "mint_extra_utils.py");
                    String code = "import time, json, math\n\ndef timestamp():\n    return int(time.time())\n\ndef pretty_json(obj):\n    return json.dumps(obj, ensure_ascii=False, indent=2)\n";
                    try (FileOutputStream fos = new FileOutputStream(helper)) {
                        fos.write(code.getBytes(StandardCharsets.UTF_8));
                    }
                    AndroidUtilities.runOnUIThread(() -> pb.setProgress(100));
                } else {
                    AndroidUtilities.runOnUIThread(() -> pb.setProgress(100));
                }

                prefs().edit().putBoolean("installed_" + id, true).putBoolean("enabled_" + id, true).apply();
                AndroidUtilities.runOnUIThread(() -> {
                    if (dlg.isShowing()) dlg.dismiss();
                    if (fragment != null) {
                        BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, "Модуль «" + getModuleTitle(id) + "» установлен!").show();
                    } else {
                        Toast.makeText(activity, "Модуль установлен!", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Throwable e) {
                FileLog.e(e);
                AndroidUtilities.runOnUIThread(() -> {
                    if (dlg.isShowing()) dlg.dismiss();
                    Toast.makeText(activity, "Ошибка установки модуля: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
