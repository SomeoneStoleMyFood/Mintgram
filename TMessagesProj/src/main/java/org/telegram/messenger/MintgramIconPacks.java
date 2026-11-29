package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.widget.Toast;

import org.json.JSONObject;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class MintgramIconPacks {

    public static class IconPackInfo {
        public String id;
        public String name;
        public String author;
        public String version;
        public int iconCount;
    }

    private static final String PREFS = "mintgram_icons";
    private static final Map<Integer, String> RES_NAME_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, File> ACTIVE_ICONS = new ConcurrentHashMap<>();
    private static volatile String activePackId = null;
    private static volatile boolean loaded = false;

    public static File getPacksDir() {
        File dir = new File(ApplicationLoader.getFilesDirFixed(), "mintgram_icons");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static void ensureLoaded() {
        if (loaded || ApplicationLoader.applicationContext == null) {
            return;
        }
        loaded = true;
        SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        activePackId = prefs.getString("active_pack", "");
        reloadActiveIcons();
    }

    public static String getActivePackId() {
        ensureLoaded();
        return activePackId == null ? "" : activePackId;
    }

    public static void setActivePack(String id) {
        ensureLoaded();
        activePackId = id == null ? "" : id;
        ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString("active_pack", activePackId).apply();
        reloadActiveIcons();
    }

    private static void reloadActiveIcons() {
        ACTIVE_ICONS.clear();
        if (TextUtils.isEmpty(activePackId)) {
            return;
        }
        File packDir = new File(getPacksDir(), activePackId);
        if (!packDir.exists() || !packDir.isDirectory()) {
            return;
        }
        scanIconsDir(packDir);
    }

    private static void scanIconsDir(File dir) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            if (f.isDirectory()) {
                scanIconsDir(f);
            } else {
                String n = f.getName().toLowerCase();
                if (n.endsWith(".png") || n.endsWith(".webp")) {
                    String base = n.substring(0, n.lastIndexOf('.'));
                    ACTIVE_ICONS.put(base, f);
                }
            }
        }
    }

    public static List<IconPackInfo> getPacks() {
        List<IconPackInfo> list = new ArrayList<>();
        File[] dirs = getPacksDir().listFiles();
        if (dirs == null) {
            return list;
        }
        for (File d : dirs) {
            if (!d.isDirectory()) {
                continue;
            }
            IconPackInfo info = new IconPackInfo();
            info.id = d.getName();
            info.name = d.getName();
            info.author = "Unknown";
            info.version = "1.0";
            File manifest = new File(d, "manifest.json");
            if (manifest.exists()) {
                try (FileInputStream fis = new FileInputStream(manifest)) {
                    byte[] buf = new byte[(int) Math.min(manifest.length(), 32768)];
                    int n = fis.read(buf);
                    if (n > 0) {
                        JSONObject j = new JSONObject(new String(buf, 0, n, "UTF-8"));
                        if (!TextUtils.isEmpty(j.optString("name"))) info.name = j.optString("name");
                        if (!TextUtils.isEmpty(j.optString("author"))) info.author = j.optString("author");
                        if (!TextUtils.isEmpty(j.optString("version"))) info.version = j.optString("version");
                    }
                } catch (Throwable ignore) {
                }
            }
            info.iconCount = countIcons(d);
            list.add(info);
        }
        return list;
    }

    private static int countIcons(File dir) {
        int c = 0;
        File[] files = dir.listFiles();
        if (files == null) return 0;
        for (File f : files) {
            if (f.isDirectory()) {
                c += countIcons(f);
            } else {
                String n = f.getName().toLowerCase();
                if (n.endsWith(".png") || n.endsWith(".webp")) c++;
            }
        }
        return c;
    }

    public static void deletePack(String id) {
        if (TextUtils.isEmpty(id)) return;
        if (id.equals(getActivePackId())) {
            setActivePack("");
        }
        deleteRecursive(new File(getPacksDir(), id));
    }

    private static void deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] c = f.listFiles();
            if (c != null) {
                for (File child : c) {
                    deleteRecursive(child);
                }
            }
        }
        f.delete();
    }

    public static boolean importIconPack(String fileName, byte[] data) {
        if (TextUtils.isEmpty(fileName) || data == null || data.length == 0) {
            return false;
        }
        String baseId = new File(fileName).getName().replaceAll("(?i)\\.icons$", "").replaceAll("[^a-zA-Z0-9._-]", "_");
        if (TextUtils.isEmpty(baseId)) {
            baseId = "pack_" + System.currentTimeMillis();
        }
        File outDir = new File(getPacksDir(), baseId);
        deleteRecursive(outDir);
        outDir.mkdirs();

        int count = 0;
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(data))) {
            ZipEntry entry;
            byte[] buf = new byte[8192];
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String entryName = new File(entry.getName()).getName();
                if (TextUtils.isEmpty(entryName)) {
                    continue;
                }
                String lower = entryName.toLowerCase();
                if (!lower.equals("manifest.json") && !lower.endsWith(".png") && !lower.endsWith(".webp")) {
                    continue;
                }
                File target = new File(outDir, entryName);
                try (FileOutputStream fos = new FileOutputStream(target)) {
                    int n;
                    while ((n = zis.read(buf)) != -1) {
                        fos.write(buf, 0, n);
                    }
                }
                if (lower.endsWith(".png") || lower.endsWith(".webp")) {
                    count++;
                }
            }
            if (count == 0) {
                deleteRecursive(outDir);
                return false;
            }
            setActivePack(baseId);
            return true;
        } catch (Throwable e) {
            FileLog.e(e);
            deleteRecursive(outDir);
            return false;
        }
    }

    public static boolean isIconPackFile(String fileName, File f) {
        if (fileName != null && fileName.toLowerCase().endsWith(".icons")) {
            return true;
        }
        return f != null && f.getName().toLowerCase().endsWith(".icons");
    }

    public static void openIconPackInstallDialog(File f, String fileName, Activity activity, Theme.ResourcesProvider resourcesProvider) {
        if (f == null || !f.exists() || activity == null) {
            return;
        }
        String targetName = !TextUtils.isEmpty(fileName) ? new File(fileName).getName() : f.getName();
        AndroidUtilities.runOnUIThread(() -> {
            new AlertDialog.Builder(activity, resourcesProvider)
                    .setTitle("Установить пакет иконок?")
                    .setMessage("Пакет: " + targetName + "\nВсе иконки интерфейса будут заменены на иконки из этого пакета.")
                    .setPositiveButton("Установить", (d, w) -> {
                        try (FileInputStream fis = new FileInputStream(f);
                             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                            byte[] buf = new byte[8192];
                            int n;
                            while ((n = fis.read(buf)) != -1) {
                                bos.write(buf, 0, n);
                            }
                            if (importIconPack(targetName, bos.toByteArray())) {
                                Toast.makeText(activity, "Пакет иконок установлен! Перезапустите клиент для полного применения.", Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(activity, "Не удалось прочитать .icons пакет", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Throwable e) {
                            FileLog.e(e);
                            Toast.makeText(activity, "Ошибка чтения .icons", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Отмена", null)
                    .show();
        });
    }

    public static Drawable getOverrideDrawable(Resources res, int resId) {
        ensureLoaded();
        if (ACTIVE_ICONS.isEmpty() || resId == 0) {
            return null;
        }
        String name = RES_NAME_CACHE.get(resId);
        if (name == null) {
            try {
                name = res.getResourceEntryName(resId);
                if (name != null) {
                    RES_NAME_CACHE.put(resId, name.toLowerCase());
                    name = name.toLowerCase();
                }
            } catch (Throwable ignore) {
                return null;
            }
        }
        if (name == null) {
            return null;
        }
        File f = ACTIVE_ICONS.get(name);
        if (f == null || !f.exists()) {
            return null;
        }
        try {
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bmp != null) {
                bmp.setDensity(android.util.DisplayMetrics.DENSITY_XXHIGH);
                return new BitmapDrawable(res, bmp);
            }
        } catch (Throwable ignore) {
        }
        return null;
    }
}
