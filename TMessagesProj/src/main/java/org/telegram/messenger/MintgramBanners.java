package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class MintgramBanners {

    private static final String PREFS = "mintgram_banners";
    private static final String BANNERS_JSON_URL = "https://raw.githubusercontent.com/SomeoneStoleMyFood/Mintgram/main/banners.json";

    private static final Map<String, String> REMOTE_BANNERS = new ConcurrentHashMap<>();
    private static final Map<String, Bitmap> MEMORY_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> LOADING_KEYS = ConcurrentHashMap.newKeySet();
    private static final Paint DRAW_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint SCRIM_PAINT = new Paint();
    private static volatile boolean fetchedRemote = false;

    static {
        SCRIM_PAINT.setColor(0x55000000);
    }

    public static void fetchRemoteBannersAsync(Runnable onLoaded) {
        if (fetchedRemote) {
            return;
        }
        fetchedRemote = true;
        Utilities.globalQueue.postRunnable(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(BANNERS_JSON_URL).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                c.setRequestProperty("User-Agent", "Mintgram");
                if (c.getResponseCode() == 200) {
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = br.readLine()) != null) sb.append(line);
                    }
                    JSONObject obj = new JSONObject(sb.toString());
                    Iterator<String> keys = obj.keys();
                    while (keys.hasNext()) {
                        String k = keys.next();
                        String v = obj.optString(k, "");
                        if (!TextUtils.isEmpty(v)) {
                            REMOTE_BANNERS.put(k, v);
                        }
                    }
                    if (onLoaded != null) {
                        AndroidUtilities.runOnUIThread(onLoaded);
                    }
                }
                c.disconnect();
            } catch (Throwable ignore) {
            }
        });
    }

    public static String getMyBannerUrl() {
        if (ApplicationLoader.applicationContext == null) {
            return "";
        }
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("my_banner_url", "");
    }

    public static String getMyLocalBannerPath() {
        if (ApplicationLoader.applicationContext == null) {
            return "";
        }
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("my_banner_local", "");
    }

    public static void clearMyBanner() {
        if (ApplicationLoader.applicationContext == null) {
            return;
        }
        ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove("my_banner_url").remove("my_banner_local").apply();
        MEMORY_CACHE.remove("local_self");
    }

    public static void uploadAndSetBanner(Activity activity, Uri imageUri, BaseFragment fragment, Runnable onDone) {
        if (activity == null || imageUri == null) {
            return;
        }
        Toast.makeText(activity, "Сохранение и загрузка фото-баннера...", Toast.LENGTH_SHORT).show();
        Utilities.globalQueue.postRunnable(() -> {
            try (InputStream is = activity.getContentResolver().openInputStream(imageUri)) {
                if (is == null) return;
                Bitmap raw = BitmapFactory.decodeStream(is);
                if (raw == null) return;
                int maxW = 1080;
                Bitmap scaled = raw;
                if (raw.getWidth() > maxW) {
                    int h = Math.max(1, (int) (raw.getHeight() * (maxW / (float) raw.getWidth())));
                    scaled = Bitmap.createScaledBitmap(raw, maxW, h, true);
                }
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, bos);
                byte[] jpgBytes = bos.toByteArray();

                File localFile = new File(ApplicationLoader.getFilesDirFixed(), "mintgram_my_banner.jpg");
                try (FileOutputStream fos = new FileOutputStream(localFile)) {
                    fos.write(jpgBytes);
                }
                ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit()
                        .putString("my_banner_local", localFile.getAbsolutePath())
                        .apply();
                MEMORY_CACHE.put("local_self", scaled);

                String uploadedUrl = "";
                try {
                    String boundary = "----MintgramBanner" + System.currentTimeMillis();
                    HttpURLConnection conn = (HttpURLConnection) new URL("https://catbox.moe/user/api.php").openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(30000);
                    conn.setRequestProperty("User-Agent", "Mintgram");
                    conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"reqtype\"\r\n\r\nfileupload\r\n").getBytes(StandardCharsets.UTF_8));
                        os.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"fileToUpload\"; filename=\"banner.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8));
                        os.write(jpgBytes);
                        os.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
                    }

                    if (conn.getResponseCode() == 200) {
                        StringBuilder resp = new StringBuilder();
                        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) resp.append(line);
                        }
                        String u = resp.toString().trim();
                        if (u.startsWith("https://")) {
                            uploadedUrl = u;
                            ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                    .edit().putString("my_banner_url", u).apply();
                            MintgramSync.publishBanner(UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId(), u);
                        }
                    }
                    conn.disconnect();
                } catch (Throwable ignore) {
                }

                String finalUrl = uploadedUrl;
                AndroidUtilities.runOnUIThread(() -> {
                    if (onDone != null) onDone.run();
                    if (fragment != null) {
                        BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check,
                                TextUtils.isEmpty(finalUrl) ? "Фото-баннер установлен!" : "Фото-баннер установлен! Ссылка сохранена.").show();
                    }
                });
            } catch (Throwable e) {
                FileLog.e(e);
                AndroidUtilities.runOnUIThread(() -> Toast.makeText(activity, "Не удалось загрузить фото-баннер", Toast.LENGTH_SHORT).show());
            }
        });
    }

    public static Bitmap resolveBannerBitmap(TLRPC.UserFull userInfo, boolean isSelf, View targetView) {
        if (isSelf) {
            String localPath = getMyLocalBannerPath();
            if (!TextUtils.isEmpty(localPath)) {
                Bitmap cached = MEMORY_CACHE.get("local_self");
                if (cached != null && !cached.isRecycled()) {
                    return cached;
                }
                File lf = new File(localPath);
                if (lf.exists()) {
                    Bitmap disk = BitmapFactory.decodeFile(lf.getAbsolutePath());
                    if (disk != null) {
                        MEMORY_CACHE.put("local_self", disk);
                        return disk;
                    }
                }
            }
        }
        fetchRemoteBannersAsync(targetView != null ? targetView::postInvalidate : null);
        MintgramSync.syncIfNeeded();
        if (userInfo != null) {
            String url = MintgramSync.getSyncedBanner(userInfo.id);
            if (TextUtils.isEmpty(url)) {
                url = REMOTE_BANNERS.get(String.valueOf(userInfo.id));
            }
            if (!TextUtils.isEmpty(url)) {
                String key = "u_" + userInfo.id;
                Bitmap cached = MEMORY_CACHE.get(key);
                if (cached != null && !cached.isRecycled()) {
                    return cached;
                }
                File cacheDir = new File(ApplicationLoader.getFilesDirFixed(), "mintgram_banner_cache");
                File cacheFile = new File(cacheDir, key + ".jpg");
                if (cacheFile.exists()) {
                    Bitmap disk = BitmapFactory.decodeFile(cacheFile.getAbsolutePath());
                    if (disk != null) {
                        MEMORY_CACHE.put(key, disk);
                        return disk;
                    }
                }
                if (LOADING_KEYS.add(key)) {
                    final String bannerUrl = url;
                    Utilities.globalQueue.postRunnable(() -> {
                        try {
                            if (!cacheDir.exists()) cacheDir.mkdirs();
                            HttpURLConnection c = (HttpURLConnection) new URL(bannerUrl).openConnection();
                            c.setConnectTimeout(15000);
                            c.setReadTimeout(20000);
                            c.setRequestProperty("User-Agent", "Mintgram");
                            if (c.getResponseCode() == 200) {
                                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                                byte[] buf = new byte[8192];
                                int n;
                                try (InputStream is = c.getInputStream()) {
                                    while ((n = is.read(buf)) != -1) bos.write(buf, 0, n);
                                }
                                byte[] bytes = bos.toByteArray();
                                try (FileOutputStream fos = new FileOutputStream(cacheFile)) {
                                    fos.write(bytes);
                                }
                                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                if (bmp != null) {
                                    MEMORY_CACHE.put(key, bmp);
                                    if (targetView != null) {
                                        targetView.postInvalidate();
                                    }
                                }
                            }
                            c.disconnect();
                        } catch (Throwable ignore) {
                        } finally {
                            LOADING_KEYS.remove(key);
                        }
                    });
                }
            }
        }
        return null;
    }

    public static void drawPhotoBanner(Canvas canvas, int width, int height, Bitmap bmp) {
        if (bmp == null || bmp.isRecycled() || width <= 0 || height <= 0) {
            return;
        }
        float bw = bmp.getWidth();
        float bh = bmp.getHeight();
        float scale = Math.max(width / bw, height / bh);
        float sw = width / scale;
        float sh = height / scale;
        int sx = (int) Math.max(0, (bw - sw) * 0.5f);
        int sy = (int) Math.max(0, (bh - sh) * 0.5f);
        Rect src = new Rect(sx, sy, (int) Math.min(bw, sx + sw), (int) Math.min(bh, sy + sh));
        Rect dst = new Rect(0, 0, width, height);
        canvas.drawBitmap(bmp, src, dst, DRAW_PAINT);
        canvas.drawRect(dst, SCRIM_PAINT);
    }

    public static void showBannerPicker(Activity activity, Theme.ResourcesProvider resourcesProvider, BaseFragment fragment, Runnable onPickPhoto, Runnable onCleared) {
        if (activity == null) {
            return;
        }
        BottomSheet.Builder builder = new BottomSheet.Builder(activity, false, resourcesProvider);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(16), AndroidUtilities.dp(20), AndroidUtilities.dp(16));

        TextView titleTv = new TextView(activity);
        titleTv.setText("Фото-баннер профиля");
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
        titleTv.setTypeface(AndroidUtilities.bold());
        root.addView(titleTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView subTv = new TextView(activity);
        subTv.setText("Выберите фото для шапки профиля (без изменения Bio). Ссылку на загруженный баннер можно добавить в banners.json в @mintgramforum, чтобы его видели все.");
        subTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourcesProvider));
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        root.addView(subTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 14));

        String localPath = getMyLocalBannerPath();
        if (!TextUtils.isEmpty(localPath) && new File(localPath).exists()) {
            Bitmap preview = BitmapFactory.decodeFile(localPath);
            if (preview != null) {
                ImageView iv = new ImageView(activity);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setImageBitmap(preview);
                iv.setClipToOutline(true);
                iv.setOutlineProvider(new android.view.ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, android.graphics.Outline outline) {
                        outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), AndroidUtilities.dp(14));
                    }
                });
                root.addView(iv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 140, 0, 0, 0, 14));
            }
        }

        BottomSheet sheet = builder.setCustomView(root).create();

        TextView pickBtn = new TextView(activity);
        pickBtn.setText("Выбрать фото из галереи");
        pickBtn.setGravity(Gravity.CENTER);
        pickBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText, resourcesProvider));
        pickBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        pickBtn.setTypeface(AndroidUtilities.bold());
        pickBtn.setBackground(Theme.AdaptiveRipple.filledRect(Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider), 12));
        pickBtn.setOnClickListener(v -> {
            sheet.dismiss();
            if (onPickPhoto != null) onPickPhoto.run();
        });
        root.addView(pickBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 0, 0, 0, 8));

        String myUrl = getMyBannerUrl();
        if (!TextUtils.isEmpty(myUrl)) {
            TextView copyBtn = new TextView(activity);
            copyBtn.setText("Скопировать ссылку баннера");
            copyBtn.setGravity(Gravity.CENTER);
            copyBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText, resourcesProvider));
            copyBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            copyBtn.setOnClickListener(v -> {
                AndroidUtilities.addToClipboard(myUrl);
                if (fragment != null) {
                    BulletinFactory.of(fragment).createCopyBulletin("Ссылка скопирована").show();
                }
            });
            root.addView(copyBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 40));
        }

        if (!TextUtils.isEmpty(myUrl) || !TextUtils.isEmpty(localPath)) {
            TextView clearBtn = new TextView(activity);
            clearBtn.setText("Убрать фото-баннер");
            clearBtn.setGravity(Gravity.CENTER);
            clearBtn.setTextColor(Theme.getColor(Theme.key_text_RedRegular, resourcesProvider));
            clearBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            clearBtn.setOnClickListener(v -> {
                clearMyBanner();
                sheet.dismiss();
                if (onCleared != null) onCleared.run();
                if (fragment != null) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, "Фото-баннер убран").show();
                }
            });
            root.addView(clearBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 40));
        }

        sheet.show();
    }
}
