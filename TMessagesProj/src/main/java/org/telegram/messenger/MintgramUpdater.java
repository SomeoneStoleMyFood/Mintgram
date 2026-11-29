package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MintgramUpdater {

    public static final String CURRENT_TAG = "v13.2.2-2";
    private static final String RELEASES_API = "https://api.github.com/repos/SomeoneStoleMyFood/Mintgram/releases/latest";
    private static final String PREFS = "mintgram_updater";
    private static boolean checkedThisSession = false;

    public static void checkOnStartup(Activity activity) {
        if (checkedThisSession || activity == null) {
            return;
        }
        checkedThisSession = true;
        SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long last = prefs.getLong("last_check", 0);
        if (System.currentTimeMillis() - last < 6 * 60 * 60 * 1000L) {
            return;
        }
        checkForUpdates(activity, null, true);
    }

    public static void checkForUpdates(Activity activity, Theme.ResourcesProvider resourcesProvider, boolean silent) {
        if (activity == null) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(RELEASES_API);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "Mintgram");

                int code = conn.getResponseCode();
                if (code != 200) {
                    if (!silent) {
                        AndroidUtilities.runOnUIThread(() -> Toast.makeText(activity, "Не удалось проверить обновления (" + code + ")", Toast.LENGTH_SHORT).show());
                    }
                    return;
                }

                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                }

                ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit().putLong("last_check", System.currentTimeMillis()).apply();

                JSONObject json = new JSONObject(sb.toString());
                String tagName = json.optString("tag_name", "");
                String body = json.optString("body", "");
                JSONArray assets = json.optJSONArray("assets");
                String apkUrl = null;
                long apkSize = 0;
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.optJSONObject(i);
                        if (a != null && a.optString("name", "").toLowerCase().endsWith(".apk")) {
                            apkUrl = a.optString("browser_download_url", "");
                            apkSize = a.optLong("size", 0);
                            break;
                        }
                    }
                }

                if (TextUtils.isEmpty(tagName) || TextUtils.isEmpty(apkUrl) || !isNewerVersion(tagName, CURRENT_TAG)) {
                    if (!silent) {
                        AndroidUtilities.runOnUIThread(() -> Toast.makeText(activity, "Установлена последняя версия (" + CURRENT_TAG + ")", Toast.LENGTH_SHORT).show());
                    }
                    return;
                }

                String finalApkUrl = apkUrl;
                long finalApkSize = apkSize;
                AndroidUtilities.runOnUIThread(() -> showUpdateDialog(activity, resourcesProvider, tagName, body, finalApkUrl, finalApkSize));
            } catch (Throwable e) {
                FileLog.e(e);
                if (!silent) {
                    AndroidUtilities.runOnUIThread(() -> Toast.makeText(activity, "Ошибка проверки обновлений", Toast.LENGTH_SHORT).show());
                }
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    private static boolean isNewerVersion(String remote, String current) {
        if (TextUtils.isEmpty(remote) || remote.equals(current)) {
            return false;
        }
        int[] r = parseParts(remote);
        int[] c = parseParts(current);
        int len = Math.max(r.length, c.length);
        for (int i = 0; i < len; i++) {
            int rv = i < r.length ? r[i] : 0;
            int cv = i < c.length ? c[i] : 0;
            if (rv != cv) {
                return rv > cv;
            }
        }
        return false;
    }

    private static int[] parseParts(String tag) {
        String clean = tag.replaceAll("^[^0-9]*", "");
        String[] segs = clean.split("[^0-9]+");
        int[] out = new int[segs.length];
        for (int i = 0; i < segs.length; i++) {
            try {
                out[i] = segs[i].isEmpty() ? 0 : Integer.parseInt(segs[i]);
            } catch (Throwable ignore) {
                out[i] = 0;
            }
        }
        return out;
    }

    private static void showUpdateDialog(Activity activity, Theme.ResourcesProvider resourcesProvider, String tagName, String body, String apkUrl, long apkSize) {
        if (activity.isFinishing()) {
            return;
        }
        StringBuilder msg = new StringBuilder();
        if (!TextUtils.isEmpty(body)) {
            msg.append(body.trim()).append("\n\n");
        }
        if (apkSize > 0) {
            msg.append("Размер: ").append(AndroidUtilities.formatFileSize(apkSize));
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, resourcesProvider);
        builder.setTitle("Доступно обновление " + tagName);
        builder.setMessage(msg.toString().trim());
        builder.setPositiveButton("Обновить", (d, w) -> downloadAndInstall(activity, resourcesProvider, tagName, apkUrl, apkSize));
        builder.setNegativeButton("Позже", null);
        builder.show();
    }

    private static void downloadAndInstall(Activity activity, Theme.ResourcesProvider resourcesProvider, String tagName, String apkUrl, long expectedSize) {
        AlertDialog progressDialog = new AlertDialog(activity, AlertDialog.ALERT_TYPE_LOADING, resourcesProvider);
        progressDialog.setTitle("Загрузка " + tagName);
        progressDialog.setMessage("Подготовка...");
        progressDialog.setCanCancel(false);
        progressDialog.show();

        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                File cacheDir = new File(ApplicationLoader.getFilesDirFixed(), "cache");
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs();
                }
                File outFile = new File(cacheDir, "mintgram_update.apk");
                if (outFile.exists()) {
                    outFile.delete();
                }

                URL url = new URL(apkUrl);
                for (int hops = 0; hops < 6; hops++) {
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setInstanceFollowRedirects(false);
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(60000);
                    conn.setRequestProperty("User-Agent", "Mintgram");
                    int code = conn.getResponseCode();
                    if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                        String loc = conn.getHeaderField("Location");
                        conn.disconnect();
                        if (TextUtils.isEmpty(loc)) {
                            break;
                        }
                        url = new URL(url, loc);
                        continue;
                    }
                    break;
                }

                int respCode = conn.getResponseCode();
                if (respCode != 200) {
                    AndroidUtilities.runOnUIThread(() -> {
                        progressDialog.dismiss();
                        Toast.makeText(activity, "Ошибка загрузки (" + respCode + ")", Toast.LENGTH_SHORT).show();
                    });
                    return;
                }

                long contentLen = android.os.Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                long total = contentLen > 0 ? contentLen : expectedSize;
                byte[] buf = new byte[16384];
                long downloaded = 0;
                int lastPct = -1;
                long lastUiUpdate = 0;
                try (InputStream is = conn.getInputStream();
                     FileOutputStream fos = new FileOutputStream(outFile)) {
                    int n;
                    while ((n = is.read(buf)) != -1) {
                        fos.write(buf, 0, n);
                        downloaded += n;
                        long now = System.currentTimeMillis();
                        if (total > 0) {
                            int pct = (int) Math.min(100, (downloaded * 100L) / total);
                            if (pct != lastPct || now - lastUiUpdate > 250) {
                                lastPct = pct;
                                lastUiUpdate = now;
                                long remaining = Math.max(0, total - downloaded);
                                long finalDownloaded = downloaded;
                                AndroidUtilities.runOnUIThread(() -> {
                                    progressDialog.setProgress(pct);
                                    progressDialog.setMessage(pct + "% • Осталось " + AndroidUtilities.formatFileSize(remaining) + " (" + AndroidUtilities.formatFileSize(finalDownloaded) + " / " + AndroidUtilities.formatFileSize(total) + ")");
                                });
                            }
                        } else if (now - lastUiUpdate > 250) {
                            lastUiUpdate = now;
                            long finalDownloaded = downloaded;
                            AndroidUtilities.runOnUIThread(() -> progressDialog.setMessage("Скачано: " + AndroidUtilities.formatFileSize(finalDownloaded)));
                        }
                    }
                }

                AndroidUtilities.runOnUIThread(() -> {
                    progressDialog.dismiss();
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.getPackageManager().canRequestPackageInstalls()) {
                        Intent permIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + activity.getPackageName()));
                        activity.startActivity(permIntent);
                        Toast.makeText(activity, "Разрешите установку из этого источника и повторите", Toast.LENGTH_LONG).show();
                        return;
                    }
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW);
                        Uri apkUri = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                                ? FileProvider.getUriForFile(activity, ApplicationLoader.getApplicationId() + ".provider", outFile)
                                : Uri.fromFile(outFile);
                        intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                        activity.startActivity(intent);
                    } catch (Throwable ex) {
                        FileLog.e(ex);
                        AndroidUtilities.openForView(outFile, "Mintgram-" + tagName + ".apk", "application/vnd.android.package-archive", activity, resourcesProvider, false);
                    }
                });
            } catch (Throwable e) {
                FileLog.e(e);
                AndroidUtilities.runOnUIThread(() -> {
                    progressDialog.dismiss();
                    Toast.makeText(activity, "Ошибка загрузки обновления", Toast.LENGTH_SHORT).show();
                });
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }
}
