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

import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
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
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class MintgramBanners {

    private static final String PREFS = "mintgram_banners";
    private static final char MARK_START = '\u2061';
    private static final char MARK_END = '\u2062';
    private static final char[] ZW = {'\u200B', '\u200C', '\u200D', '\uFEFF'};

    private static final Map<String, Bitmap> MEMORY_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> LOADING_KEYS = ConcurrentHashMap.newKeySet();
    private static final Paint DRAW_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint SCRIM_PAINT = new Paint();

    static {
        SCRIM_PAINT.setColor(0x55000000);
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
        syncBannerKeyToBio(UserConfig.selectedAccount, "");
    }

    private static final String BASE62 = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    public static String extractBannerKey(CharSequence bio) {
        if (TextUtils.isEmpty(bio)) {
            return "";
        }
        String s = bio.toString();
        int a = s.indexOf(MARK_START);
        int b = s.indexOf(MARK_END, a + 1);
        if (a == -1 || b <= a + 4) {
            return "";
        }
        String body = s.substring(a + 1, b);
        if (body.length() == 18) {
            StringBuilder key = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                int val = 0;
                for (int j = 0; j < 3; j++) {
                    char c = body.charAt(i * 3 + j);
                    int idx = -1;
                    for (int k = 0; k < 4; k++) {
                        if (ZW[k] == c) {
                            idx = k;
                            break;
                        }
                    }
                    if (idx == -1) return "";
                    val = (val << 2) | idx;
                }
                if (val >= BASE62.length()) return "";
                key.append(BASE62.charAt(val));
            }
            return key.toString() + ".jpg";
        }
        if (body.length() % 4 != 0) {
            return "";
        }
        byte[] out = new byte[body.length() / 4];
        for (int i = 0; i < out.length; i++) {
            int val = 0;
            for (int j = 0; j < 4; j++) {
                char c = body.charAt(i * 4 + j);
                int idx = -1;
                for (int k = 0; k < 4; k++) {
                    if (ZW[k] == c) {
                        idx = k;
                        break;
                    }
                }
                if (idx == -1) {
                    return "";
                }
                val = (val << 2) | idx;
            }
            out[i] = (byte) val;
        }
        return new String(out, StandardCharsets.UTF_8);
    }

    public static String stripBannerFromBio(String bio) {
        if (TextUtils.isEmpty(bio)) {
            return "";
        }
        int a = bio.indexOf(MARK_START);
        int b = bio.indexOf(MARK_END, a + 1);
        if (a != -1 && b > a) {
            return bio.substring(0, a) + bio.substring(b + 1);
        }
        return bio;
    }

    private static String encodeKey(String key) {
        if (key != null && key.endsWith(".jpg") && key.length() == 10) {
            String stem = key.substring(0, 6);
            boolean ok = true;
            StringBuilder compact = new StringBuilder();
            compact.append(MARK_START);
            for (int i = 0; i < 6; i++) {
                int idx = BASE62.indexOf(stem.charAt(i));
                if (idx < 0) {
                    ok = false;
                    break;
                }
                compact.append(ZW[(idx >> 4) & 3]);
                compact.append(ZW[(idx >> 2) & 3]);
                compact.append(ZW[idx & 3]);
            }
            if (ok) {
                compact.append(MARK_END);
                return compact.toString();
            }
        }
        byte[] data = key.getBytes(StandardCharsets.UTF_8);
        StringBuilder sb = new StringBuilder();
        sb.append(MARK_START);
        for (byte b : data) {
            int v = b & 0xFF;
            sb.append(ZW[(v >> 6) & 3]);
            sb.append(ZW[(v >> 4) & 3]);
            sb.append(ZW[(v >> 2) & 3]);
            sb.append(ZW[v & 3]);
        }
        sb.append(MARK_END);
        return sb.toString();
    }

    public static void syncBannerKeyToBio(int account, String shortKey) {
        syncBannerKeyToBio(null, account, shortKey, true);
    }

    public static void syncBannerKeyToBio(Activity activity, int account, String shortKey, boolean allowTrimIfAsked) {
        long selfId = UserConfig.getInstance(account).getClientUserId();
        TLRPC.UserFull full = MessagesController.getInstance(account).getUserFull(selfId);
        String clean = stripBannerFromBio(full != null && full.about != null ? full.about : "").trim();
        if (TextUtils.isEmpty(shortKey)) {
            sendBioUpdate(account, full, clean);
            return;
        }
        String tag = encodeKey(shortKey);
        int maxVis = Math.max(2, 70 - tag.length());
        if (clean.length() > maxVis && !allowTrimIfAsked && activity != null) {
            AndroidUtilities.runOnUIThread(() -> {
                new org.telegram.ui.ActionBar.AlertDialog.Builder(activity)
                        .setTitle("Мало места в Bio")
                        .setMessage("Для публичного баннера нужно " + tag.length() + " скрытых символов в «О себе» (сейчас занято " + clean.length() + "/70). Обрезать конец Bio или оставить баннер только для себя?")
                        .setPositiveButton("Обрезать и опубликовать", (d, w) -> {
                            String trimmed = clean.substring(0, maxVis);
                            String nextBio = trimmed.length() >= 2 ? (trimmed.substring(0, 1) + tag + trimmed.substring(1)) : (trimmed + tag + ".");
                            sendBioUpdate(account, full, nextBio);
                        })
                        .setNegativeButton("Только для себя", null)
                        .show();
            });
            return;
        }
        String vis = clean.length() > maxVis ? clean.substring(0, maxVis) : clean;
        String nextBio;
        if (vis.length() >= 2) {
            nextBio = vis.substring(0, 1) + tag + vis.substring(1);
        } else {
            String base = vis.isEmpty() ? "🌿" : vis;
            nextBio = base + tag + ".";
        }
        sendBioUpdate(account, full, nextBio);
    }

    private static void sendBioUpdate(int account, TLRPC.UserFull full, String nextBio) {
        TL_account.updateProfile req = new TL_account.updateProfile();
        req.flags |= 4;
        req.about = nextBio;
        ConnectionsManager.getInstance(account).sendRequest(req, (resp, err) -> {
            if (err == null && full != null) {
                full.about = nextBio;
            }
        });
    }

    public static void uploadAndSetBanner(Activity activity, Uri imageUri, BaseFragment fragment, Runnable onDone) {
        if (activity == null || imageUri == null) {
            return;
        }
        Toast.makeText(activity, "Загрузка фото-баннера...", Toast.LENGTH_SHORT).show();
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
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, bos);
                byte[] jpgBytes = bos.toByteArray();

                File localFile = new File(ApplicationLoader.getFilesDirFixed(), "mintgram_my_banner.jpg");
                try (FileOutputStream fos = new FileOutputStream(localFile)) {
                    fos.write(jpgBytes);
                }
                MEMORY_CACHE.put("local_self", scaled);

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

                int code = conn.getResponseCode();
                StringBuilder resp = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        resp.append(line);
                    }
                }
                conn.disconnect();

                String url = resp.toString().trim();
                if (code == 200 && url.startsWith("https://")) {
                    String shortKey = url.substring(url.lastIndexOf('/') + 1);
                    ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                            .edit()
                            .putString("my_banner_url", url)
                            .putString("my_banner_local", localFile.getAbsolutePath())
                            .apply();
                    MEMORY_CACHE.put(shortKey, scaled);
                    syncBannerKeyToBio(activity, UserConfig.selectedAccount, shortKey, false);
                    AndroidUtilities.runOnUIThread(() -> {
                        if (onDone != null) onDone.run();
                        if (fragment != null) {
                            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, "Фото-баннер установлен и виден другим!").show();
                        }
                    });
                } else {
                    AndroidUtilities.runOnUIThread(() -> Toast.makeText(activity, "Ошибка загрузки фото (" + code + ")", Toast.LENGTH_SHORT).show());
                }
            } catch (Throwable e) {
                FileLog.e(e);
                AndroidUtilities.runOnUIThread(() -> Toast.makeText(activity, "Не удалось загрузить фото-баннер", Toast.LENGTH_SHORT).show());
            }
        });
    }

    public static Bitmap resolveBannerBitmap(TLRPC.UserFull userInfo, boolean isSelf, View targetView) {
        String key = userInfo != null ? extractBannerKey(userInfo.about) : "";
        if (!TextUtils.isEmpty(key)) {
            Bitmap cached = MEMORY_CACHE.get(key);
            if (cached != null && !cached.isRecycled()) {
                return cached;
            }
            File cacheDir = new File(ApplicationLoader.getFilesDirFixed(), "mintgram_banner_cache");
            File cacheFile = new File(cacheDir, key);
            if (cacheFile.exists()) {
                Bitmap disk = BitmapFactory.decodeFile(cacheFile.getAbsolutePath());
                if (disk != null) {
                    MEMORY_CACHE.put(key, disk);
                    return disk;
                }
            }
            if (LOADING_KEYS.add(key)) {
                Utilities.globalQueue.postRunnable(() -> {
                    try {
                        if (!cacheDir.exists()) cacheDir.mkdirs();
                        String fullUrl = key.startsWith("http") ? key : ("https://files.catbox.moe/" + key);
                        HttpURLConnection c = (HttpURLConnection) new URL(fullUrl).openConnection();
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
        subTv.setText("Фото загружается и привязывается к профилю — другие пользователи Mintgram сразу увидят ваш баннер.");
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

        if (!TextUtils.isEmpty(getMyBannerUrl()) || !TextUtils.isEmpty(localPath)) {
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
