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
        int maxW = AndroidUtilities.displaySize.x - (int) startX - AndroidUtilities.dp(16);
        return drawBadges(canvas, user, startX, centerY, sizePx, spacingPx, maxW, invalidateTarget);
    }

    public static int drawBadges(Canvas canvas, TLRPC.User user, float startX, float centerY, int sizePx, int spacingPx, int maxWidthPx, View invalidateTarget) {
        List<Badge> list = getBadgesForUser(user);
        if (list.isEmpty()) {
            return 0;
        }
        int step = sizePx + spacingPx;
        int maxFit = step > 0 ? Math.max(1, (maxWidthPx + spacingPx) / step) : list.size();
        boolean overflow = list.size() > maxFit;
        int drawCount = overflow ? Math.max(1, maxFit - 1) : list.size();
        float x = startX;
        float half = sizePx / 2f;
        for (int i = 0; i < drawCount; i++) {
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
            x += step;
        }
        if (overflow) {
            int hidden = list.size() - drawCount;
            bitmapPaint.setColor(0xFFFFFFFF);
            canvas.drawCircle(x + half, centerY, half, bitmapPaint);
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setColor(0xFF191C1A);
            tp.setTextSize(sizePx * 0.45f);
            tp.setTypeface(AndroidUtilities.bold());
            tp.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics fm = tp.getFontMetrics();
            float ty = centerY - (fm.ascent + fm.descent) / 2f;
            canvas.drawText("+" + hidden, x + half, ty, tp);
            x += step;
        }
        return (int) (x - startX);
    }

    public static LinearLayout createProfileBadgesRow(Context context, TLRPC.User user, Theme.ResourcesProvider rp) {
        return createProfileBadgesRow(context, user, rp, AndroidUtilities.displaySize.x / 2);
    }

    public static LinearLayout createProfileBadgesRow(Context context, TLRPC.User user, Theme.ResourcesProvider rp, int maxWidthPx) {
        List<Badge> list = getBadgesForUser(user);
        if (list.isEmpty()) {
            return null;
        }
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int sizePx = AndroidUtilities.dp(22);
        int gapPx = AndroidUtilities.dp(6);
        int step = sizePx + gapPx;
        int maxFit = Math.max(2, (maxWidthPx + gapPx) / step);
        boolean overflow = list.size() > maxFit;
        int drawCount = overflow ? maxFit - 1 : list.size();
        for (int i = 0; i < drawCount; i++) {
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
            iv.setOnLongClickListener(v -> {
                showBadgesGallerySheet(context, list, rp);
                return true;
            });
            int rightMargin = (i < drawCount - 1 || overflow) ? 6 : 0;
            row.addView(iv, LayoutHelper.createLinear(22, 22, 0, 0, rightMargin, 0));
        }
        if (overflow) {
            int hidden = list.size() - drawCount;
            TextView moreView = new TextView(context);
            moreView.setText("+" + hidden);
            moreView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10);
            moreView.setTypeface(AndroidUtilities.bold());
            moreView.setTextColor(0xFF191C1A);
            moreView.setGravity(Gravity.CENTER);
            moreView.setBackground(Theme.createCircleDrawable(AndroidUtilities.dp(22), 0xFFFFFFFF));
            moreView.setOnClickListener(v -> showBadgesGallerySheet(context, list, rp));
            row.addView(moreView, LayoutHelper.createLinear(22, 22));
        }
        return row;
    }

    public static void showBadgesGallerySheet(Context context, List<Badge> list, Theme.ResourcesProvider rp) {
        if (context == null || list == null || list.isEmpty()) {
            return;
        }
        BottomSheet.Builder builder = new BottomSheet.Builder(context, false, rp);
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(12), AndroidUtilities.dp(16), AndroidUtilities.dp(20));

        TextView header = new TextView(context);
        header.setText("Галерея бейджей (" + list.size() + ")");
        header.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        header.setTypeface(AndroidUtilities.bold());
        header.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, rp));
        header.setPadding(AndroidUtilities.dp(8), 0, AndroidUtilities.dp(8), AndroidUtilities.dp(12));
        root.addView(header);

        android.widget.ScrollView scroll = new android.widget.ScrollView(context);
        LinearLayout grid = new LinearLayout(context);
        grid.setOrientation(LinearLayout.VERTICAL);
        int cols = 3;
        LinearLayout currentRow = null;
        for (int i = 0; i < list.size(); i++) {
            if (i % cols == 0) {
                currentRow = new LinearLayout(context);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                currentRow.setWeightSum(cols);
                grid.addView(currentRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
            }
            final Badge b = list.get(i);
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12));
            card.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(16), Theme.getColor(Theme.key_dialogBackgroundGray, rp)));

            ImageView iv = new ImageView(context);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Bitmap bmp = getBitmap(b.imageUrl, () -> {
                Bitmap loaded = bitmapCache.get(b.imageUrl);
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
            card.addView(iv, LayoutHelper.createLinear(52, 52, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 8));

            TextView nameTv = new TextView(context);
            nameTv.setText(b.name);
            nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            nameTv.setTypeface(AndroidUtilities.bold());
            nameTv.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, rp));
            nameTv.setGravity(Gravity.CENTER);
            nameTv.setMaxLines(1);
            nameTv.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(nameTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            card.setOnClickListener(v -> showBadgeBottomSheet(context, b, rp));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f);
            lp.setMargins(AndroidUtilities.dp(4), 0, AndroidUtilities.dp(4), 0);
            currentRow.addView(card, lp);
        }
        scroll.addView(grid);
        root.addView(scroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        builder.setCustomView(root);
        builder.create().show();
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

        final Bitmap[] badgeBmpRef = new Bitmap[1];
        final android.graphics.Camera camera3D = new android.graphics.Camera();
        final android.graphics.Matrix matrix3D = new android.graphics.Matrix();
        final Paint coinPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint shinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float[] angleY = new float[]{0f};
        final float[] lastTouchX = new float[]{0f};
        final boolean[] dragging = new boolean[]{false};

        View badge3D = new View(context) {
            @Override
            protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                float w = getWidth();
                float h = getHeight();
                float cx = w / 2f;
                float cy = h / 2f;
                float radius = Math.min(w, h) * 0.42f;
                if (radius <= 0) return;

                if (!dragging[0]) {
                    angleY[0] = (angleY[0] + 1.8f) % 360f;
                }
                float rad = (float) Math.toRadians(angleY[0]);
                float cos = (float) Math.cos(rad);
                float sin = (float) Math.sin(rad);
                float depthPx = AndroidUtilities.dp(10);
                int layers = 12;

                rimPaint.setColor(Theme.isCurrentThemeDark() ? 0xFF3C4043 : 0xFFE0E2E5);
                int start = cos >= 0 ? layers - 1 : 0;
                int stepDir = cos >= 0 ? -1 : 1;
                for (int k = 0; k < layers; k++) {
                    int i = start + k * stepDir;
                    float t = (i / (float) (layers - 1)) - 0.5f;
                    float z = t * depthPx;
                    canvas.save();
                    camera3D.save();
                    camera3D.setLocation(0, 0, -16);
                    camera3D.rotateY(angleY[0]);
                    camera3D.translate(0, 0, z);
                    camera3D.getMatrix(matrix3D);
                    camera3D.restore();
                    matrix3D.preTranslate(-cx, -cy);
                    matrix3D.postTranslate(cx, cy);
                    canvas.concat(matrix3D);

                    if (i == 0 || i == layers - 1) {
                        boolean isFront = (i == 0 && cos >= 0) || (i == layers - 1 && cos < 0);
                        if (isFront && badgeBmpRef[0] != null) {
                            drawRect.set(cx - radius, cy - radius, cx + radius, cy + radius);
                            canvas.drawBitmap(badgeBmpRef[0], null, drawRect, coinPaint);
                        } else {
                            coinPaint.setColor(Theme.getColor(Theme.key_dialogBackgroundGray, rp));
                            canvas.drawCircle(cx, cy, radius, coinPaint);
                            if (badgeBmpRef[0] != null) {
                                drawRect.set(cx - radius * 0.86f, cy - radius * 0.86f, cx + radius * 0.86f, cy + radius * 0.86f);
                                canvas.drawBitmap(badgeBmpRef[0], null, drawRect, coinPaint);
                            }
                        }
                        shinePaint.setColor(0x28FFFFFF);
                        float shineX = cx + sin * radius * 0.35f;
                        canvas.drawCircle(shineX, cy - radius * 0.2f, radius * 0.3f, shinePaint);
                    } else {
                        int shade = (int) (200 + 55 * (1f - Math.abs(t * 2f)));
                        rimPaint.setAlpha(shade);
                        canvas.drawCircle(cx, cy, radius, rimPaint);
                    }
                    canvas.restore();
                }
                invalidate();
            }

            @Override
            public boolean onTouchEvent(android.view.MotionEvent event) {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    dragging[0] = true;
                    lastTouchX[0] = event.getX();
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                } else if (event.getAction() == android.view.MotionEvent.ACTION_MOVE) {
                    float dx = event.getX() - lastTouchX[0];
                    lastTouchX[0] = event.getX();
                    angleY[0] = (angleY[0] + dx * 0.8f) % 360f;
                    invalidate();
                    return true;
                } else if (event.getAction() == android.view.MotionEvent.ACTION_UP || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    dragging[0] = false;
                    invalidate();
                    return true;
                }
                return super.onTouchEvent(event);
            }
        };

        Bitmap bmp = getBitmap(badge.imageUrl, () -> {
            Bitmap loaded = bitmapCache.get(badge.imageUrl);
            if (loaded != null) {
                badgeBmpRef[0] = getCircleBitmap(loaded);
                badge3D.invalidate();
            }
        });
        if (bmp != null) {
            badgeBmpRef[0] = getCircleBitmap(bmp);
        }
        container.addView(badge3D, LayoutHelper.createLinear(120, 120, Gravity.CENTER_HORIZONTAL, 0, 8, 0, 16));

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
        okBtn.setOnClickListener(v -> sheet.dismiss());
        sheet.show();
    }
}
