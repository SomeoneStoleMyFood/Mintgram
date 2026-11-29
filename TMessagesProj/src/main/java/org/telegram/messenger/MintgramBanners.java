package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

public class MintgramBanners {

    private static final String PREFS = "mintgram_banners";
    private static final char MARK_START = '\u2061';
    private static final char MARK_END = '\u2062';
    private static final char[] ZW = {'\u200B', '\u200C', '\u200D', '\uFEFF'};

    public static final String[] NAMES = {
            "Без баннера",
            "Мятный неон",
            "Киберпанк",
            "Закат",
            "Северное сияние",
            "Полночь",
            "Сакура",
            "Огонь",
            "Океан",
            "Изумруд",
            "Космос",
            "Золото",
            "Кровавая луна"
    };

    public static final int[][] COLORS = {
            {0x00000000, 0x00000000},
            {0xFF3DE8A8, 0xFF0D9488},
            {0xFFFF2A85, 0xFF7B2CBF},
            {0xFFFF7E5F, 0xFFFEB47B},
            {0xFF00F5A0, 0xFF00D9F5},
            {0xFF0F2027, 0xFF2C5364},
            {0xFFFF758C, 0xFFFF7EB3},
            {0xFFF12711, 0xFFF5AF19},
            {0xFF2193B0, 0xFF6DD5ED},
            {0xFF11998E, 0xFF38EF7D},
            {0xFF4776E6, 0xFF8E54E9},
            {0xFFD4AF37, 0xFFF5D061},
            {0xFF870000, 0xFF2C0703}
    };

    private static final Paint gradPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static int cachedId = -1;
    private static int cachedW = -1;
    private static int cachedH = -1;
    private static LinearGradient cachedShader = null;

    public static int getMyBannerId() {
        if (ApplicationLoader.applicationContext == null) {
            return 0;
        }
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("my_banner_id", 0);
    }

    public static void setMyBannerId(int id) {
        if (ApplicationLoader.applicationContext == null) {
            return;
        }
        int clamped = (id < 0 || id >= NAMES.length) ? 0 : id;
        ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt("my_banner_id", clamped).apply();
        syncBannerToBio(UserConfig.selectedAccount, clamped);
    }

    public static int extractBannerId(CharSequence bio) {
        if (TextUtils.isEmpty(bio)) {
            return 0;
        }
        String s = bio.toString();
        int a = s.indexOf(MARK_START);
        int b = s.indexOf(MARK_END, a + 1);
        if (a == -1 || b != a + 3) {
            return 0;
        }
        int hi = -1;
        int lo = -1;
        for (int i = 0; i < 4; i++) {
            if (ZW[i] == s.charAt(a + 1)) hi = i;
            if (ZW[i] == s.charAt(a + 2)) lo = i;
        }
        if (hi < 0 || lo < 0) {
            return 0;
        }
        int id = (hi << 2) | lo;
        return (id > 0 && id < NAMES.length) ? id : 0;
    }

    public static String stripBannerFromBio(String bio) {
        if (TextUtils.isEmpty(bio)) {
            return "";
        }
        int a = bio.indexOf(MARK_START);
        int b = bio.indexOf(MARK_END, a + 1);
        if (a != -1 && b == a + 3) {
            return bio.substring(0, a) + bio.substring(b + 1);
        }
        return bio;
    }

    public static String encodeBannerInBio(String currentBio, int bannerId) {
        String clean = stripBannerFromBio(currentBio).trim();
        if (bannerId <= 0 || bannerId >= NAMES.length) {
            return clean;
        }
        String tag = "" + MARK_START + ZW[(bannerId >> 2) & 3] + ZW[bannerId & 3] + MARK_END;
        if (clean.length() >= 2) {
            String candidate = clean.substring(0, 1) + tag + clean.substring(1);
            return candidate.length() <= 70 ? candidate : (clean.substring(0, 1) + tag + clean.substring(1, Math.min(clean.length(), 66)));
        }
        String base = clean.isEmpty() ? "🌿" : clean;
        return base + tag + ".";
    }

    public static void syncBannerToBio(int account, int bannerId) {
        long selfId = UserConfig.getInstance(account).getClientUserId();
        TLRPC.UserFull full = MessagesController.getInstance(account).getUserFull(selfId);
        String curBio = full != null && full.about != null ? full.about : "";
        String nextBio = encodeBannerInBio(curBio, bannerId);
        TL_account.updateProfile req = new TL_account.updateProfile();
        req.flags |= 4;
        req.about = nextBio;
        ConnectionsManager.getInstance(account).sendRequest(req, (resp, err) -> {
            if (err == null && full != null) {
                full.about = nextBio;
            }
        });
    }

    public static int resolveBannerId(TLRPC.UserFull userInfo, boolean isSelf) {
        if (userInfo != null && !TextUtils.isEmpty(userInfo.about)) {
            int fromBio = extractBannerId(userInfo.about);
            if (fromBio > 0) {
                return fromBio;
            }
        }
        return isSelf ? getMyBannerId() : 0;
    }

    public static void drawBanner(Canvas canvas, int width, int height, int bannerId) {
        if (bannerId <= 0 || bannerId >= COLORS.length || width <= 0 || height <= 0) {
            return;
        }
        if (cachedShader == null || cachedId != bannerId || cachedW != width || cachedH != height) {
            cachedId = bannerId;
            cachedW = width;
            cachedH = height;
            cachedShader = new LinearGradient(0, 0, width, height, COLORS[bannerId][0], COLORS[bannerId][1], Shader.TileMode.CLAMP);
            gradPaint.setShader(cachedShader);
        }
        canvas.drawRect(0, 0, width, height, gradPaint);
        glowPaint.setColor(0x22FFFFFF);
        canvas.drawCircle(width * 0.85f, height * 0.25f, height * 0.36f, glowPaint);
        glowPaint.setColor(0x16FFFFFF);
        canvas.drawCircle(width * 0.18f, height * 0.78f, height * 0.28f, glowPaint);
    }

    public static void showBannerPicker(Activity activity, Theme.ResourcesProvider resourcesProvider, org.telegram.ui.ActionBar.BaseFragment fragment, Runnable onSelected) {
        if (activity == null) {
            return;
        }
        int current = getMyBannerId();
        BottomSheet.Builder builder = new BottomSheet.Builder(activity, false, resourcesProvider);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16));

        TextView titleTv = new TextView(activity);
        titleTv.setText("Баннер профиля (видят другие)");
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        titleTv.setTypeface(AndroidUtilities.bold());
        root.addView(titleTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView subTv = new TextView(activity);
        subTv.setText("Синхронизируется через профиль Telegram — другие пользователи Mintgram сразу увидят ваш баннер.");
        subTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourcesProvider));
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        root.addView(subTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 12));

        BottomSheet sheet = builder.create();
        for (int i = 0; i < NAMES.length; i++) {
            final int id = i;
            TextView card = new TextView(activity);
            String label = NAMES[i] + (i == current ? "  ✓" : "");
            card.setText(label);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14), AndroidUtilities.dp(16), AndroidUtilities.dp(14));
            card.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            card.setTypeface(AndroidUtilities.bold());
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(AndroidUtilities.dp(14));
            if (i == 0) {
                bg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider), 0.08f));
                card.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
            } else {
                bg.setColors(COLORS[i]);
                bg.setOrientation(GradientDrawable.Orientation.TL_BR);
                card.setTextColor(0xFFFFFFFF);
            }
            card.setBackground(bg);
            card.setOnClickListener(v -> {
                setMyBannerId(id);
                sheet.dismiss();
                if (onSelected != null) onSelected.run();
                if (fragment != null) {
                    String msg = id == 0 ? "Баннер профиля убран" : ("Баннер «" + NAMES[id] + "» установлен и виден другим!");
                    BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, msg).show();
                }
            });
            root.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        }

        ScrollView sv = new ScrollView(activity);
        sv.addView(root, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        builder.setCustomView(sv);
        sheet.show();
    }
}
