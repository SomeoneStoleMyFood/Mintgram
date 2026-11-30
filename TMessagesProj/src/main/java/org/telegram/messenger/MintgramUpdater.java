package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.Html;
import android.text.Spanned;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

public class MintgramUpdater {

    public static final String CURRENT_TAG = "v15.1.0";
    private static final String RELEASES_API = "https://api.github.com/repos/SomeoneStoleMyFood/Mintgram/releases/latest";
    private static final String PREFS = "mintgram_updater";
    private static final int UPDATE_NOTIF_ID = 94810;
    private static boolean checkedThisSession = false;
    private static boolean periodicScheduled = false;
    private static volatile boolean isDownloading = false;
    private static volatile boolean dialogShowing = false;
    private static String dismissedTagThisSession = "";

    private static long getCheckIntervalMs() {
        MintgramConfig.ensureLoaded();
        if (!MintgramConfig.autoCheckUpdates10m || MintgramConfig.updateCheckIntervalMinutes <= 0) {
            return 0L;
        }
        return MintgramConfig.updateCheckIntervalMinutes * 60_000L;
    }

    public static void checkOnStartup(Activity activity) {
        if (activity == null) {
            return;
        }
        long interval = getCheckIntervalMs();
        if (!periodicScheduled && interval > 0) {
            periodicScheduled = true;
            java.lang.ref.WeakReference<Activity> ref = new java.lang.ref.WeakReference<>(activity);
            Runnable periodic = new Runnable() {
                @Override
                public void run() {
                    Activity a = ref.get();
                    long curInterval = getCheckIntervalMs();
                    if (a != null && !a.isFinishing() && curInterval > 0) {
                        checkForUpdates(a, null, true);
                        AndroidUtilities.runOnUIThread(this, curInterval);
                    } else {
                        periodicScheduled = false;
                    }
                }
            };
            AndroidUtilities.runOnUIThread(periodic, interval);
        }
        if (checkedThisSession || interval <= 0) {
            return;
        }
        checkedThisSession = true;
        SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long last = prefs.getLong("last_check", 0);
        if (System.currentTimeMillis() - last < interval) {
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
                String apkName = "";
                long apkSize = 0;
                if (assets != null) {
                    boolean wantLite = BuildConfig.LITE_VERSION;
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.optJSONObject(i);
                        if (a != null) {
                            String n = a.optString("name", "");
                            String nl = n.toLowerCase();
                            if (nl.endsWith(".apk")) {
                                boolean isLiteAsset = nl.contains("lite");
                                if (isLiteAsset == wantLite) {
                                    apkName = n;
                                    apkUrl = a.optString("browser_download_url", "");
                                    apkSize = a.optLong("size", 0);
                                    break;
                                } else if (apkUrl == null) {
                                    apkName = n;
                                    apkUrl = a.optString("browser_download_url", "");
                                    apkSize = a.optLong("size", 0);
                                }
                            }
                        }
                    }
                }

                String remoteVersion = extractVersionFromAsset(apkName, tagName);
                if (TextUtils.isEmpty(remoteVersion) || TextUtils.isEmpty(apkUrl) || !isNewerVersion(remoteVersion, CURRENT_TAG)) {
                    if (!silent) {
                        AndroidUtilities.runOnUIThread(() -> Toast.makeText(activity, "Установлена последняя версия (" + CURRENT_TAG + ")", Toast.LENGTH_SHORT).show());
                    }
                    return;
                }

                String finalApkUrl = apkUrl;
                long finalApkSize = apkSize;
                String displayVersion = remoteVersion.startsWith("v") ? remoteVersion : "v" + remoteVersion;
                if (silent && (isDownloading || dialogShowing || displayVersion.equals(dismissedTagThisSession))) {
                    return;
                }
                AndroidUtilities.runOnUIThread(() -> showUpdateDialog(activity, resourcesProvider, displayVersion, body, finalApkUrl, finalApkSize));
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

    private static String extractVersionFromAsset(String assetName, String fallbackTag) {
        if (!TextUtils.isEmpty(assetName)) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)+(?:[-_]\\d+)?)").matcher(assetName);
            if (m.find()) {
                return m.group(1);
            }
        }
        return fallbackTag;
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

    private static CharSequence formatChangelog(String raw) {
        if (TextUtils.isEmpty(raw)) {
            return "";
        }
        String s = raw.trim()
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
        s = s.replaceAll("(?m)^#{1,6}\\s*(.+)$", "<b>$1</b>");
        s = s.replaceAll("\\*\\*(.+?)\\*\\*", "<b>$1</b>");
        s = s.replaceAll("`([^`]+)`", "<tt>$1</tt>");
        s = s.replaceAll("(?m)^[-*]\\s+", "• ");
        s = s.replace("\r\n", "\n").replace("\n", "<br>");
        return Build.VERSION.SDK_INT >= 24
                ? Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY)
                : Html.fromHtml(s);
    }

    private static void showUpdateDialog(Activity activity, Theme.ResourcesProvider resourcesProvider, String tagName, String body, String apkUrl, long apkSize) {
        if (activity.isFinishing() || dialogShowing) {
            return;
        }
        dialogShowing = true;
        StringBuilder rawMsg = new StringBuilder();
        if (!TextUtils.isEmpty(body)) {
            rawMsg.append(body.trim()).append("\n\n");
        }
        if (apkSize > 0) {
            rawMsg.append("**Размер:** ").append(AndroidUtilities.formatFileSize(apkSize));
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, resourcesProvider);
        builder.setTitle("Доступно обновление " + tagName);
        builder.setMessage(formatChangelog(rawMsg.toString()));
        builder.setPositiveButton("Обновить", (d, w) -> {
            dialogShowing = false;
            downloadAndInstall(activity, resourcesProvider, tagName, apkUrl, apkSize, false);
        });
        builder.setNeutralButton("В фоне", (d, w) -> {
            dialogShowing = false;
            dismissedTagThisSession = tagName;
            downloadAndInstall(activity, resourcesProvider, tagName, apkUrl, apkSize, true);
        });
        builder.setNegativeButton("Позже", (d, w) -> {
            dialogShowing = false;
            dismissedTagThisSession = tagName;
        });
        AlertDialog dlg = builder.create();
        dlg.setOnDismissListener(d -> dialogShowing = false);
        dlg.show();
    }

    private static class WavyProgressBarView extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path wavePath = new Path();
        private float progress = 0f;
        private float phase = 0f;
        private long lastTime = 0L;

        WavyProgressBarView(Context context, Theme.ResourcesProvider resourcesProvider) {
            super(context);
            trackPaint.setStyle(Paint.Style.STROKE);
            trackPaint.setStrokeCap(Paint.Cap.ROUND);
            trackPaint.setStrokeWidth(AndroidUtilities.dp(4));
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
            trackPaint.setColor(Theme.multAlpha(accent, 0.22f));

            activePaint.setStyle(Paint.Style.STROKE);
            activePaint.setStrokeCap(Paint.Cap.ROUND);
            activePaint.setStrokeWidth(AndroidUtilities.dp(4));
            activePaint.setColor(accent);
        }

        public void setProgress(float value) {
            progress = Math.max(0f, Math.min(1f, value));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            long now = System.currentTimeMillis();
            if (lastTime != 0L) {
                float dt = Math.min(0.05f, (now - lastTime) / 1000f);
                phase += dt * 4.5f;
            }
            lastTime = now;

            float pad = AndroidUtilities.dp(4);
            float cy = h * 0.5f;
            float usableW = Math.max(1f, w - pad * 2f);
            float activeEnd = pad + usableW * progress;

            if (activeEnd < w - pad) {
                canvas.drawLine(Math.max(pad, activeEnd + AndroidUtilities.dp(4)), cy, w - pad, cy, trackPaint);
            }

            if (progress > 0.002f) {
                wavePath.reset();
                float amp = AndroidUtilities.dp(2.4f);
                float freq = (float) (2.0 * Math.PI / AndroidUtilities.dp(26));
                int steps = Math.max(12, (int) ((activeEnd - pad) / AndroidUtilities.dp(2)));
                for (int i = 0; i <= steps; i++) {
                    float t = i / (float) steps;
                    float x = pad + (activeEnd - pad) * t;
                    float y = cy + (float) Math.sin(x * freq - phase) * amp;
                    if (i == 0) {
                        wavePath.moveTo(x, y);
                    } else {
                        wavePath.lineTo(x, y);
                    }
                }
                canvas.drawPath(wavePath, activePaint);
            }
            if (progress < 1f) {
                postInvalidateOnAnimation();
            }
        }
    }

    private static URL resolveFinalUrl(String rawUrl) throws Exception {
        URL url = new URL(rawUrl);
        for (int hops = 0; hops < 6; hops++) {
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Range", "bytes=0-0");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("User-Agent", "Mintgram");
            int code = conn.getResponseCode();
            String loc = conn.getHeaderField("Location");
            conn.disconnect();
            if ((code == 301 || code == 302 || code == 303 || code == 307 || code == 308) && !TextUtils.isEmpty(loc)) {
                url = new URL(url, loc);
                continue;
            }
            break;
        }
        return url;
    }

    private static void updateProgressNotification(Context ctx, String tagName, int pct, boolean finished) {
        if (ctx == null) return;
        try {
            android.app.NotificationManager nm = (android.app.NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (finished) {
                nm.cancel(UPDATE_NOTIF_ID);
                return;
            }
            android.app.Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                    ? new android.app.Notification.Builder(ctx, NotificationsController.OTHER_NOTIFICATIONS_CHANNEL)
                    : new android.app.Notification.Builder(ctx);
            nb.setSmallIcon(R.drawable.msg_download)
                    .setContentTitle("Загрузка Mintgram " + tagName)
                    .setContentText(pct + "%")
                    .setOnlyAlertOnce(true)
                    .setOngoing(true)
                    .setProgress(100, Math.max(0, Math.min(100, pct)), false);
            nm.notify(UPDATE_NOTIF_ID, nb.build());
        } catch (Throwable ignore) {
        }
    }

    private static void installApk(Activity activity, Theme.ResourcesProvider resourcesProvider, String tagName, File outFile) {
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
    }

    private static void downloadAndInstall(Activity activity, Theme.ResourcesProvider resourcesProvider, String tagName, String apkUrl, long expectedSize, boolean startInBackground) {
        if (isDownloading) {
            Toast.makeText(activity, "Обновление уже загружается...", Toast.LENGTH_SHORT).show();
            return;
        }
        File cacheDir = new File(ApplicationLoader.getFilesDirFixed(), "cache");
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }
        File outFile = new File(cacheDir, "mintgram_update.apk");
        SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (outFile.exists() && tagName.equals(prefs.getString("downloaded_tag", "")) && outFile.length() > 1_000_000L && (expectedSize <= 0 || outFile.length() == expectedSize)) {
            if (!activity.isFinishing()) {
                new AlertDialog.Builder(activity, resourcesProvider)
                        .setTitle("Обновление уже скачано")
                        .setMessage("Обновление Mintgram " + tagName + " уже скачано (" + AndroidUtilities.formatFileSize(outFile.length()) + "). Установить сейчас?")
                        .setPositiveButton("Установить", (d, w) -> installApk(activity, resourcesProvider, tagName, outFile))
                        .setNeutralButton("Скачать заново", (d, w) -> {
                            prefs.edit().remove("downloaded_tag").apply();
                            downloadAndInstall(activity, resourcesProvider, tagName, apkUrl, expectedSize, startInBackground);
                        })
                        .setNegativeButton("Позже", null)
                        .show();
            }
            return;
        }

        isDownloading = true;
        final boolean[] inBackground = new boolean[]{startInBackground};
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(8), AndroidUtilities.dp(24), AndroidUtilities.dp(16));

        TextView statusView = new TextView(activity);
        statusView.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, resourcesProvider));
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        statusView.setText("Подготовка (16 потоков)...");
        box.addView(statusView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        android.widget.ProgressBar nativeBar = new android.widget.ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        nativeBar.setMax(100);
        nativeBar.setProgress(0);
        box.addView(nativeBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        WavyProgressBarView progressView = new WavyProgressBarView(activity, resourcesProvider);
        box.addView(progressView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 24));

        AlertDialog progressDialog = new AlertDialog.Builder(activity, resourcesProvider)
                .setTitle("Загрузка " + tagName)
                .setView(box)
                .setNegativeButton("Свернуть в фон", (d, w) -> {
                    inBackground[0] = true;
                    Toast.makeText(activity, "Загрузка " + tagName + " продолжается в фоне", Toast.LENGTH_SHORT).show();
                })
                .create();
        progressDialog.setCanCancel(true);
        if (startInBackground) {
            updateProgressNotification(activity, tagName, 0, false);
            Toast.makeText(activity, "Загрузка " + tagName + " в фоне...", Toast.LENGTH_SHORT).show();
        } else {
            progressDialog.show();
            if (progressDialog.getWindow() != null) {
                progressDialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
        }

        Utilities.globalQueue.postRunnable(() -> {
            try {
                if (outFile.exists()) {
                    outFile.delete();
                }

                URL finalUrl = resolveFinalUrl(apkUrl);
                HttpURLConnection probe = (HttpURLConnection) finalUrl.openConnection();
                probe.setRequestMethod("GET");
                probe.setRequestProperty("Range", "bytes=0-0");
                probe.setConnectTimeout(15000);
                probe.setReadTimeout(15000);
                probe.setRequestProperty("User-Agent", "Mintgram");
                int probeCode = probe.getResponseCode();
                String contentRange = probe.getHeaderField("Content-Range");
                long total = expectedSize;
                if (probeCode == 206 && !TextUtils.isEmpty(contentRange) && contentRange.contains("/")) {
                    try {
                        total = Long.parseLong(contentRange.substring(contentRange.indexOf('/') + 1).trim());
                    } catch (Throwable ignore) {
                    }
                } else {
                    long cl = Build.VERSION.SDK_INT >= 24 ? probe.getContentLengthLong() : probe.getContentLength();
                    if (cl > 0) {
                        total = cl;
                    }
                }
                probe.disconnect();

                long startTimeMs = System.currentTimeMillis();
                if (probeCode == 206 && total > 2 * 1024 * 1024) {
                    try (RandomAccessFile raf = new RandomAccessFile(outFile, "rw")) {
                        raf.setLength(total);
                    }
                    int threads = 16;
                    long chunkSize = total / threads;
                    AtomicLong downloaded = new AtomicLong(0);
                    AtomicLong lastUiUpdate = new AtomicLong(0);
                    long finalTotal = total;
                    ExecutorService pool = Executors.newFixedThreadPool(threads);
                    List<Future<?>> futures = new ArrayList<>();
                    for (int t = 0; t < threads; t++) {
                        long start = t * chunkSize;
                        long end = (t == threads - 1) ? (total - 1) : ((t + 1) * chunkSize - 1);
                        futures.add(pool.submit(() -> {
                            HttpURLConnection c = (HttpURLConnection) finalUrl.openConnection();
                            c.setRequestProperty("Range", "bytes=" + start + "-" + end);
                            c.setConnectTimeout(15000);
                            c.setReadTimeout(60000);
                            c.setRequestProperty("User-Agent", "Mintgram");
                            int code = c.getResponseCode();
                            if (code != 206 && code != 200) {
                                c.disconnect();
                                throw new RuntimeException("HTTP " + code);
                            }
                            byte[] buf = new byte[16384];
                            try (InputStream is = c.getInputStream();
                                 RandomAccessFile raf = new RandomAccessFile(outFile, "rw")) {
                                raf.seek(start);
                                int n;
                                while ((n = is.read(buf)) != -1) {
                                    raf.write(buf, 0, n);
                                    long cur = downloaded.addAndGet(n);
                                    long now = System.currentTimeMillis();
                                    long prev = lastUiUpdate.get();
                                    if (now - prev > 150 && lastUiUpdate.compareAndSet(prev, now)) {
                                        int pct = (int) Math.min(100, (cur * 100L) / finalTotal);
                                        long remaining = Math.max(0, finalTotal - cur);
                                        double elapsedSec = Math.max(0.1, (now - startTimeMs) / 1000.0);
                                        long bytesPerSec = (long) (cur / elapsedSec);
                                        String speedStr = AndroidUtilities.formatFileSize(bytesPerSec) + "/с";
                                        long etaSec = bytesPerSec > 0 ? remaining / bytesPerSec : 0;
                                        String etaStr = etaSec >= 60 ? (etaSec / 60) + " мин " + (etaSec % 60) + " сек" : etaSec + " сек";
                                        AndroidUtilities.runOnUIThread(() -> {
                                            nativeBar.setProgress(pct);
                                            progressView.setProgress(cur / (float) finalTotal);
                                            statusView.setText(pct + "% • " + speedStr + " • ~" + etaStr + "\nОсталось " + AndroidUtilities.formatFileSize(remaining) + " (" + AndroidUtilities.formatFileSize(cur) + " / " + AndroidUtilities.formatFileSize(finalTotal) + ")");
                                            if (inBackground[0]) {
                                                updateProgressNotification(activity, tagName, pct, false);
                                            }
                                        });
                                    }
                                }
                            } finally {
                                c.disconnect();
                            }
                            return null;
                        }));
                    }
                    pool.shutdown();
                    for (Future<?> f : futures) {
                        f.get();
                    }
                } else {
                    HttpURLConnection conn = (HttpURLConnection) finalUrl.openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(60000);
                    conn.setRequestProperty("User-Agent", "Mintgram");
                    int respCode = conn.getResponseCode();
                    if (respCode != 200) {
                        conn.disconnect();
                        AndroidUtilities.runOnUIThread(() -> {
                            isDownloading = false;
                            if (progressDialog.isShowing()) {
                                progressDialog.dismiss();
                            }
                            Toast.makeText(activity, "Ошибка загрузки (" + respCode + ")", Toast.LENGTH_SHORT).show();
                        });
                        return;
                    }
                    byte[] buf = new byte[16384];
                    long downloaded = 0;
                    long lastUiUpdate = 0;
                    try (InputStream is = conn.getInputStream();
                         FileOutputStream fos = new FileOutputStream(outFile)) {
                        int n;
                        while ((n = is.read(buf)) != -1) {
                            fos.write(buf, 0, n);
                            downloaded += n;
                            long now = System.currentTimeMillis();
                            if (total > 0 && now - lastUiUpdate > 150) {
                                lastUiUpdate = now;
                                int pct = (int) Math.min(100, (downloaded * 100L) / total);
                                long remaining = Math.max(0, total - downloaded);
                                double elapsedSec = Math.max(0.1, (now - startTimeMs) / 1000.0);
                                long bytesPerSec = (long) (downloaded / elapsedSec);
                                String speedStr = AndroidUtilities.formatFileSize(bytesPerSec) + "/с";
                                long etaSec = bytesPerSec > 0 ? remaining / bytesPerSec : 0;
                                String etaStr = etaSec >= 60 ? (etaSec / 60) + " мин " + (etaSec % 60) + " сек" : etaSec + " сек";
                                long finalDownloaded = downloaded;
                                long finalTotal = total;
                                AndroidUtilities.runOnUIThread(() -> {
                                    nativeBar.setProgress(pct);
                                    progressView.setProgress(finalDownloaded / (float) finalTotal);
                                    statusView.setText(pct + "% • " + speedStr + " • ~" + etaStr + "\nОсталось " + AndroidUtilities.formatFileSize(remaining) + " (" + AndroidUtilities.formatFileSize(finalDownloaded) + " / " + AndroidUtilities.formatFileSize(finalTotal) + ")");
                                    if (inBackground[0]) {
                                        updateProgressNotification(activity, tagName, pct, false);
                                    }
                                });
                            }
                        }
                    } finally {
                        conn.disconnect();
                    }
                }

                prefs.edit().putString("downloaded_tag", tagName).putLong("downloaded_size", outFile.length()).apply();
                AndroidUtilities.runOnUIThread(() -> {
                    isDownloading = false;
                    updateProgressNotification(activity, tagName, 100, true);
                    if (progressDialog.isShowing()) {
                        progressDialog.dismiss();
                    }
                    if (!activity.isFinishing()) {
                        new AlertDialog.Builder(activity, resourcesProvider)
                                .setTitle("Обновление скачано")
                                .setMessage("Обновление Mintgram " + tagName + " скачано. Обновить сейчас?")
                                .setPositiveButton("Обновить сейчас", (d, w) -> installApk(activity, resourcesProvider, tagName, outFile))
                                .setNegativeButton("Позже", null)
                                .show();
                    }
                });
            } catch (Throwable e) {
                FileLog.e(e);
                AndroidUtilities.runOnUIThread(() -> {
                    isDownloading = false;
                    updateProgressNotification(activity, tagName, 0, true);
                    if (progressDialog.isShowing()) {
                        progressDialog.dismiss();
                    }
                    Toast.makeText(activity, "Ошибка загрузки обновления", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
}
