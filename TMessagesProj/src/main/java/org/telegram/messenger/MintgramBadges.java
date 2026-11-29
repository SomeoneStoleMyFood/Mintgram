package org.telegram.messenger;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextUtils;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class MintgramBadges {

    public static final String BADGES_URL = "https://raw.githubusercontent.com/SomeoneStoleMyFood/Mintgram/refs/heads/main/bdgs.json";

    public static class Badge {
        public final int id;
        public final String name;
        public final String description;
        public final String owner;
        public final String imageUrl;

        public Badge(int id, String name, String description, String owner, String imageUrl) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.owner = owner;
            this.imageUrl = imageUrl;
        }

        public boolean matchesUser(TLRPC.User user) {
            if (user == null || TextUtils.isEmpty(owner)) {
                return false;
            }
            String norm = owner.trim();
            if (norm.startsWith("@")) {
                norm = norm.substring(1);
            }
            if (norm.equals(String.valueOf(user.id))) {
                return true;
            }
            if (!TextUtils.isEmpty(user.username) && user.username.equalsIgnoreCase(norm)) {
                return true;
            }
            if (user.usernames != null) {
                for (TLRPC.TL_username u : user.usernames) {
                    if (u != null && u.active && !TextUtils.isEmpty(u.username) && u.username.equalsIgnoreCase(norm)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    private static volatile List<Badge> badges = Collections.emptyList();
    private static volatile boolean loading = false;
    private static volatile boolean loadedOnce = false;
    private static final LruCache<String, Bitmap> bitmapCache = new LruCache<>(64);
    private static final Set<String> loadingUrls = ConcurrentHashMap.newKeySet();
    private static final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final RectF drawRect = new RectF();

    public static void ensureLoaded() {
        if (!loadedOnce) {
            loadedOnce = true;
            loadFromCache();
            fetchAsync(null);
        }
    }

    public static void loadFromCache() {
        try {
            SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences("mintgram_badges", Context.MODE_PRIVATE);
            String json = prefs.getString("json", null);
            if (!TextUtils.isEmpty(json)) {
                parseJson(json);
            }
        } catch (Throwable ignore) {
        }
    }

    private static final List<Runnable> pendingCallbacks = Collections.synchronizedList(new ArrayList<>());

    public static void fetchAsync(Runnable onDone) {
        if (onDone != null) {
            pendingCallbacks.add(onDone);
        }
        if (loading) {
            return;
        }
        loading = true;
        Utilities.globalQueue.postRunnable(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(BADGES_URL).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestMethod("GET");
                if (conn.getResponseCode() == 200) {
                    InputStream is = conn.getInputStream();
                    byte[] buf = new byte[4096];
                    StringBuilder sb = new StringBuilder();
                    int n;
                    while ((n = is.read(buf)) != -1) {
                        sb.append(new String(buf, 0, n, "UTF-8"));
                    }
                    is.close();
                    String json = sb.toString();
                    parseJson(json);
                    ApplicationLoader.applicationContext.getSharedPreferences("mintgram_badges", Context.MODE_PRIVATE)
                            .edit().putString("json", json).apply();
                    AndroidUtilities.runOnUIThread(() -> {
                        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.dialogsNeedReload, true);
                        List<Runnable> cbs;
                        synchronized (pendingCallbacks) {
                            cbs = new ArrayList<>(pendingCallbacks);
                            pendingCallbacks.clear();
                        }
                        for (Runnable r : cbs) {
                            r.run();
                        }
                    });
                }
            } catch (Throwable e) {
                FileLog.e(e);
            } finally {
                loading = false;
            }
        });
    }

    private static void parseJson(String raw) {
        try {
            String trimmed = raw.trim();
            JSONArray arr;
            if (trimmed.startsWith("[")) {
                arr = new JSONArray(trimmed);
            } else {
                JSONObject obj = new JSONObject(trimmed);
                arr = obj.optJSONArray("badges");
                if (arr == null) {
                    arr = obj.optJSONArray("Badges");
                }
            }
            if (arr == null) {
                return;
            }
            List<Badge> list = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item == null) continue;
                int id = item.optInt("Id", item.optInt("id", i + 1));
                String name = item.optString("Name", item.optString("name", "Badge"));
                String desc = item.optString("Description", item.optString("description", ""));
                String owner = item.optString("Owner", item.optString("owner", ""));
                String image = item.optString("Image", item.optString("image", ""));
                if (!TextUtils.isEmpty(owner)) {
                    list.add(new Badge(id, name, desc, owner, image));
                }
            }
            badges = list;
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public static List<Badge> getBadgesForUser(TLRPC.User user) {
        ensureLoaded();
        if (user == null || badges.isEmpty()) {
            return Collections.emptyList();
        }
        List<Badge> result = null;
        for (int i = 0; i < badges.size(); i++) {
            Badge b = badges.get(i);
            if (b.matchesUser(user)) {
                if (result == null) {
                    result = new ArrayList<>(2);
                }
                result.add(b);
            }
        }
        return result != null ? result : Collections.emptyList();
    }

    public static int getBadgeCount() {
        ensureLoaded();
        return badges.size();
    }

    public static Bitmap getBitmap(String url, Runnable onLoaded) {
        if (TextUtils.isEmpty(url)) {
            return null;
        }
        Bitmap cached = bitmapCache.get(url);
        if (cached != null && !cached.isRecycled()) {
            return cached;
        }
        if (loadingUrls.add(url)) {
            Utilities.globalQueue.postRunnable(() -> {
                try {
                    HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    InputStream is = conn.getInputStream();
                    Bitmap bmp = BitmapFactory.decodeStream(is);
                    is.close();
                    if (bmp != null) {
                        bitmapCache.put(url, bmp);
                        if (onLoaded != null) {
                            AndroidUtilities.runOnUIThread(onLoaded);
                        }
                    }
                } catch (Throwable ignore) {
                } finally {
                    loadingUrls.remove(url);
                }
            });
        }
        return null;
    }

    public static Bitmap getCircleBitmap(Bitmap src) {
        if (src == null || src.isRecycled()) return null;
        int size = Math.min(src.getWidth(), src.getHeight());
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        android.graphics.BitmapShader shader = new android.graphics.BitmapShader(src, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP);
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.setTranslate(-(src.getWidth() - size) / 2f, -(src.getHeight() - size) / 2f);
        shader.setLocalMatrix(m);
        p.setShader(shader);
        c.drawCircle(size / 2f, size / 2f, size / 2f, p);
        return out;
    }

    public static int drawBadges(Canvas canvas, TLRPC.User user, float startX, float centerY, int sizePx, int spacingPx, View invalidateTarget) {
        List<Badge> list = getBadgesForUser(user);
        if (list.isEmpty()) {
            return 0;
        }
        float x = startX;
        float half = sizePx / 2f;
        for (int i = 0; i < list.size(); i++) {
            Badge b = list.get(i);
            Bitmap bmp = getBitmap(b.imageUrl, invalidateTarget != null ? invalidateTarget::invalidate : null);
            drawRect.set(x, centerY - half, x + sizePx, centerY + half);
            if (bmp != null) {
                Bitmap circ = getCircleBitmap(bmp);
                canvas.drawBitmap(circ != null ? circ : bmp, null, drawRect, bitmapPaint);
            } else {
                bitmapPaint.setColor(Theme.getColor(Theme.key_chats_actionBackground));
                canvas.drawCircle(x + half, centerY, half * 0.85f, bitmapPaint);
            }
            x += sizePx + spacingPx;
        }
        return (int) (x - startX);
    }

    public static LinearLayout createProfileBadgesRow(Context context, TLRPC.User user, Theme.ResourcesProvider rp) {
        List<Badge> list = getBadgesForUser(user);
        if (list.isEmpty()) {
            return null;
        }
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < list.size(); i++) {
            final Badge badge = list.get(i);
            ImageView iv = new ImageView(context);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Bitmap bmp = getBitmap(badge.imageUrl, () -> {
                Bitmap loaded = bitmapCache.get(badge.imageUrl);
                if (loaded != null) {
                    Bitmap circ = getCircleBitmap(loaded);
                    iv.setImageBitmap(circ != null ? circ : loaded);
                }
            });
            if (bmp != null) {
                Bitmap circ = getCircleBitmap(bmp);
                iv.setImageBitmap(circ != null ? circ : bmp);
            } else {
                iv.setImageResource(R.drawable.msg_info);
            }
            iv.setOnClickListener(v -> showBadgeBottomSheet(context, badge, rp));
            int rightMargin = (i < list.size() - 1) ? 6 : 0;
            row.addView(iv, LayoutHelper.createLinear(22, 22, 0, 0, rightMargin, 0));
        }
        return row;
    }

    public static void showBadgeBottomSheet(Context context, Badge badge, Theme.ResourcesProvider rp) {
        if (context == null || badge == null) {
            return;
        }
        BottomSheet.Builder builder = new BottomSheet.Builder(context, false, rp);
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(16), AndroidUtilities.dp(24), AndroidUtilities.dp(20));

        ImageView badge3D = new ImageView(context);
        badge3D.setScaleType(ImageView.ScaleType.FIT_CENTER);
        badge3D.setCameraDistance(context.getResources().getDisplayMetrics().density * 8000f);
        Bitmap bmp = getBitmap(badge.imageUrl, () -> {
            Bitmap loaded = bitmapCache.get(badge.imageUrl);
            if (loaded != null) {
                Bitmap circ = getCircleBitmap(loaded);
                badge3D.setImageBitmap(circ != null ? circ : loaded);
            }
        });
        if (bmp != null) {
            Bitmap circ = getCircleBitmap(bmp);
            badge3D.setImageBitmap(circ != null ? circ : bmp);
        } else {
            badge3D.setImageResource(R.drawable.msg_info);
        }
        container.addView(badge3D, LayoutHelper.createLinear(96, 96, Gravity.CENTER_HORIZONTAL, 0, 8, 0, 16));

        ObjectAnimator spin = ObjectAnimator.ofFloat(badge3D, View.ROTATION_Y, 0f, 360f);
        spin.setDuration(4200);
        spin.setRepeatCount(ValueAnimator.INFINITE);
        spin.setInterpolator(new LinearInterpolator());
        spin.start();

        TextView titleView = new TextView(context);
        titleView.setText(badge.name);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, rp));
        titleView.setGravity(Gravity.CENTER);
        container.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        if (!TextUtils.isEmpty(badge.description)) {
            TextView descView = new TextView(context);
            descView.setText(badge.description);
            descView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            descView.setTextColor(Theme.getColor(Theme.key_dialogTextGray, rp));
            descView.setGravity(Gravity.CENTER);
            container.addView(descView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 16));
        }

        TextView metaView = new TextView(context);
        metaView.setText(String.format(Locale.US, "ID: #%d  •  Owner: %s", badge.id, badge.owner));
        metaView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        metaView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText, rp));
        metaView.setGravity(Gravity.CENTER);
        metaView.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
        metaView.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(12), Theme.getColor(Theme.key_dialogBackgroundGray, rp)));
        container.addView(metaView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 20));

        TextView okBtn = new TextView(context);
        okBtn.setText(LocaleController.getString(R.string.OK));
        okBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        okBtn.setTypeface(AndroidUtilities.bold());
        okBtn.setGravity(Gravity.CENTER);
        okBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText, rp));
        okBtn.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                AndroidUtilities.dp(24),
                Theme.getColor(Theme.key_featuredStickers_addButton, rp),
                Theme.getColor(Theme.key_featuredStickers_addButtonPressed, rp)
        ));
        container.addView(okBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));

        builder.setCustomView(container);
        BottomSheet sheet = builder.create();
        sheet.setOnDismissListener(d -> spin.cancel());
        okBtn.setOnClickListener(v -> sheet.dismiss());
        sheet.show();
    }
}
