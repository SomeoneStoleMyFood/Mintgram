package org.telegram.ui.ActionBar;

import android.content.Context;
import android.content.res.Resources;
import android.os.Build;
import android.util.SparseIntArray;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.ApplicationLoader;

public class MaterialYouTheme {

    public static final String THEME_NAME_LIGHT = "Material You";
    public static final String THEME_NAME_DARK = "Material You Dark";
    public static final String THEME_NAME_AMOLED = "AMOLED";
    public static final String ASSET_LIGHT = "material_you_light.attheme";
    public static final String ASSET_DARK = "material_you_dark.attheme";
    public static final String ASSET_AMOLED = "material_you_amoled.attheme";

    public static class Palette {
        public int primary;
        public int onPrimary;
        public int primaryContainer;
        public int onPrimaryContainer;
        public int secondary;
        public int secondaryContainer;
        public int onSecondaryContainer;
        public int tertiary;
        public int tertiaryContainer;
        public int surface;
        public int surfaceContainerLowest;
        public int surfaceContainerLow;
        public int surfaceContainer;
        public int surfaceContainerHigh;
        public int surfaceContainerHighest;
        public int onSurface;
        public int onSurfaceVariant;
        public int outline;
        public int outlineVariant;
    }

    private static int sysColor(Resources res, int resId, int fallback) {
        if (res != null && Build.VERSION.SDK_INT >= 31) {
            try {
                return res.getColor(resId, null);
            } catch (Exception ignore) {
            }
        }
        return fallback;
    }

    public static Palette getPalette(boolean dark) {
        Context ctx = ApplicationLoader.applicationContext;
        Resources res = ctx != null ? ctx.getResources() : null;
        Palette p = new Palette();

        if (Build.VERSION.SDK_INT >= 31 && res != null) {
            if (!dark) {
                p.primary = sysColor(res, android.R.color.system_accent1_600, 0xFF006C51);
                p.onPrimary = 0xFFFFFFFF;
                p.primaryContainer = sysColor(res, android.R.color.system_accent1_100, 0xFF89F8D2);
                p.onPrimaryContainer = sysColor(res, android.R.color.system_accent1_900, 0xFF002117);
                p.secondary = sysColor(res, android.R.color.system_accent2_600, 0xFF4C635A);
                p.secondaryContainer = sysColor(res, android.R.color.system_accent2_100, 0xFFCEE9DD);
                p.onSecondaryContainer = sysColor(res, android.R.color.system_accent2_900, 0xFF092018);
                p.tertiary = sysColor(res, android.R.color.system_accent3_600, 0xFF3E6374);
                p.tertiaryContainer = sysColor(res, android.R.color.system_accent3_100, 0xFFC2E8FD);

                p.surfaceContainerLowest = sysColor(res, android.R.color.system_neutral1_0, 0xFFFFFFFF);
                p.surface = sysColor(res, android.R.color.system_neutral1_10, 0xFFFBFDF9);
                p.surfaceContainerLow = sysColor(res, android.R.color.system_neutral1_50, 0xFFF2F5F0);
                p.surfaceContainer = sysColor(res, android.R.color.system_neutral1_100, 0xFFECEFE9);
                p.surfaceContainerHigh = ColorUtils.blendARGB(p.surfaceContainer, sysColor(res, android.R.color.system_neutral1_200, 0xFFE1E4DE), 0.45f);
                p.surfaceContainerHighest = sysColor(res, android.R.color.system_neutral1_200, 0xFFE1E4DE);

                p.onSurface = sysColor(res, android.R.color.system_neutral1_900, 0xFF191C1A);
                p.onSurfaceVariant = sysColor(res, android.R.color.system_neutral2_700, 0xFF404944);
                p.outline = sysColor(res, android.R.color.system_neutral2_500, 0xFF707974);
                p.outlineVariant = sysColor(res, android.R.color.system_neutral2_200, 0xFFBFC9C3);
            } else {
                p.primary = sysColor(res, android.R.color.system_accent1_200, 0xFF6CDAB7);
                p.onPrimary = sysColor(res, android.R.color.system_accent1_800, 0xFF003829);
                p.primaryContainer = sysColor(res, android.R.color.system_accent1_700, 0xFF00513C);
                p.onPrimaryContainer = sysColor(res, android.R.color.system_accent1_100, 0xFF89F8D2);
                p.secondary = sysColor(res, android.R.color.system_accent2_200, 0xFFB2CCC1);
                p.secondaryContainer = sysColor(res, android.R.color.system_accent2_700, 0xFF354B43);
                p.onSecondaryContainer = sysColor(res, android.R.color.system_accent2_100, 0xFFCEE9DD);
                p.tertiary = sysColor(res, android.R.color.system_accent3_200, 0xFFA6CCE0);
                p.tertiaryContainer = sysColor(res, android.R.color.system_accent3_700, 0xFF264B5C);

                p.surfaceContainerLowest = sysColor(res, android.R.color.system_neutral1_1000, 0xFF0B0F0D);
                p.surface = sysColor(res, android.R.color.system_neutral1_900, 0xFF111412);
                p.surfaceContainerLow = ColorUtils.blendARGB(p.surface, sysColor(res, android.R.color.system_neutral1_800, 0xFF272B29), 0.35f);
                p.surfaceContainer = ColorUtils.blendARGB(p.surface, sysColor(res, android.R.color.system_neutral1_800, 0xFF272B29), 0.55f);
                p.surfaceContainerHigh = sysColor(res, android.R.color.system_neutral1_800, 0xFF272B29);
                p.surfaceContainerHighest = sysColor(res, android.R.color.system_neutral1_700, 0xFF323634);

                p.onSurface = sysColor(res, android.R.color.system_neutral1_100, 0xFFE1E3DF);
                p.onSurfaceVariant = sysColor(res, android.R.color.system_neutral2_200, 0xFFBFC9C3);
                p.outline = sysColor(res, android.R.color.system_neutral2_400, 0xFF89938E);
                p.outlineVariant = sysColor(res, android.R.color.system_neutral2_700, 0xFF404944);
            }
        } else {
            if (!dark) {
                p.primary = 0xFF006C51;
                p.onPrimary = 0xFFFFFFFF;
                p.primaryContainer = 0xFF89F8D2;
                p.onPrimaryContainer = 0xFF002117;
                p.secondary = 0xFF4C635A;
                p.secondaryContainer = 0xFFCEE9DD;
                p.onSecondaryContainer = 0xFF092018;
                p.tertiary = 0xFF3E6374;
                p.tertiaryContainer = 0xFFC2E8FD;
                p.surfaceContainerLowest = 0xFFFFFFFF;
                p.surface = 0xFFFBFDF9;
                p.surfaceContainerLow = 0xFFF2F5F0;
                p.surfaceContainer = 0xFFECEFE9;
                p.surfaceContainerHigh = 0xFFE6E9E3;
                p.surfaceContainerHighest = 0xFFE1E4DE;
                p.onSurface = 0xFF191C1A;
                p.onSurfaceVariant = 0xFF404944;
                p.outline = 0xFF707974;
                p.outlineVariant = 0xFFBFC9C3;
            } else {
                p.primary = 0xFF6CDAB7;
                p.onPrimary = 0xFF003829;
                p.primaryContainer = 0xFF00513C;
                p.onPrimaryContainer = 0xFF89F8D2;
                p.secondary = 0xFFB2CCC1;
                p.secondaryContainer = 0xFF354B43;
                p.onSecondaryContainer = 0xFFCEE9DD;
                p.tertiary = 0xFFA6CCE0;
                p.tertiaryContainer = 0xFF264B5C;
                p.surfaceContainerLowest = 0xFF0B0F0D;
                p.surface = 0xFF111412;
                p.surfaceContainerLow = 0xFF191D1A;
                p.surfaceContainer = 0xFF1D211E;
                p.surfaceContainerHigh = 0xFF272B29;
                p.surfaceContainerHighest = 0xFF323634;
                p.onSurface = 0xFFE1E3DF;
                p.onSurfaceVariant = 0xFFBFC9C3;
                p.outline = 0xFF89938E;
                p.outlineVariant = 0xFF404944;
            }
        }
        return p;
    }

    public static void applyColors(SparseIntArray colors, boolean dark) {
        applyColors(colors, dark, false);
    }

    public static void applyColors(SparseIntArray colors, boolean dark, boolean amoled) {
        if (colors == null) {
            return;
        }
        Palette p = getPalette(dark);
        if (amoled) {
            p.surfaceContainerLowest = 0xFF000000;
            p.surface = 0xFF0C0C0C;
            p.surfaceContainerLow = 0xFF060606;
            p.surfaceContainer = 0xFF000000;
            p.surfaceContainerHigh = 0xFF141414;
            p.surfaceContainerHighest = 0xFF1F1F1F;
            p.outlineVariant = 0xFF2A2A2A;
        } else if (!dark) {
            p.surface = 0xFFFFFFFF;
        }
        colors.put(Theme.key_windowBackgroundWhite, p.surface);
        colors.put(Theme.key_windowBackgroundGray, p.surfaceContainer);
        colors.put(Theme.key_windowBackgroundGrayShadow, p.outlineVariant);
        colors.put(Theme.key_divider, p.outlineVariant);
        colors.put(Theme.key_listSelector, ColorUtils.setAlphaComponent(p.onSurface, 20));
        colors.put(Theme.key_dialogBackground, p.surfaceContainerHigh);
        colors.put(Theme.key_dialogBackgroundGray, p.surfaceContainer);
        colors.put(Theme.key_dialogTextBlack, p.onSurface);
        colors.put(Theme.key_dialogTextGray, p.onSurfaceVariant);
        colors.put(Theme.key_dialogTextGray2, p.onSurfaceVariant);
        colors.put(Theme.key_dialogTextGray3, p.onSurfaceVariant);
        colors.put(Theme.key_dialogTextBlue, p.primary);
        colors.put(Theme.key_dialogTextBlue2, p.primary);
        colors.put(Theme.key_dialogButton, p.primary);
        colors.put(Theme.key_dialogButtonSelector, ColorUtils.setAlphaComponent(p.primary, 28));
        colors.put(Theme.key_sheet_scrollUp, p.outline);
        colors.put(Theme.key_windowBackgroundWhiteBlackText, p.onSurface);
        colors.put(Theme.key_windowBackgroundWhiteGrayText, p.onSurfaceVariant);
        colors.put(Theme.key_windowBackgroundWhiteGrayText2, p.onSurfaceVariant);
        colors.put(Theme.key_windowBackgroundWhiteGrayText3, p.onSurfaceVariant);
        colors.put(Theme.key_windowBackgroundWhiteGrayText4, p.onSurfaceVariant);
        colors.put(Theme.key_windowBackgroundWhiteBlueText, p.primary);
        colors.put(Theme.key_windowBackgroundWhiteBlueText2, p.primary);
        colors.put(Theme.key_windowBackgroundWhiteBlueText3, p.primary);
        colors.put(Theme.key_windowBackgroundWhiteBlueText4, p.primary);
        colors.put(Theme.key_windowBackgroundWhiteBlueText5, p.primary);
        colors.put(Theme.key_windowBackgroundWhiteBlueText6, p.primary);
        colors.put(Theme.key_windowBackgroundWhiteBlueText7, p.primary);
        colors.put(Theme.key_windowBackgroundWhiteBlueHeader, p.primary);
        colors.put(Theme.key_windowBackgroundWhiteValueText, p.primary);
        colors.put(Theme.key_actionBarDefault, p.surfaceContainer);
        colors.put(Theme.key_actionBarDefaultTitle, p.onSurface);
        colors.put(Theme.key_actionBarDefaultSubtitle, p.onSurfaceVariant);
        colors.put(Theme.key_actionBarDefaultIcon, p.onSurface);
        colors.put(Theme.key_actionBarDefaultSelector, ColorUtils.setAlphaComponent(p.onSurface, 25));
        colors.put(Theme.key_actionBarTabActiveText, p.primary);
        colors.put(Theme.key_actionBarTabUnactiveText, p.onSurfaceVariant);
        colors.put(Theme.key_actionBarTabLine, p.primary);
        colors.put(Theme.key_actionBarDefaultSubmenuBackground, p.surfaceContainerHigh);
        colors.put(Theme.key_actionBarDefaultSubmenuItem, p.onSurface);
        colors.put(Theme.key_actionBarDefaultSubmenuItemIcon, p.onSurfaceVariant);
        colors.put(Theme.key_switchTrack, p.surfaceContainerHighest);
        colors.put(Theme.key_switchTrackChecked, p.primary);
        colors.put(Theme.key_switchTrackBlue, p.surfaceContainerHighest);
        colors.put(Theme.key_switchTrackBlueChecked, p.primary);
        colors.put(Theme.key_switchTrackBlueThumb, p.outline);
        colors.put(Theme.key_switchTrackBlueThumbChecked, p.onPrimary);
        colors.put(Theme.key_switch2Track, p.surfaceContainerHighest);
        colors.put(Theme.key_switch2TrackChecked, p.primary);
        colors.put(Theme.key_featuredStickers_addButton, p.primary);
        colors.put(Theme.key_featuredStickers_addButtonPressed, ColorUtils.blendARGB(p.primary, p.onPrimary, 0.12f));
        colors.put(Theme.key_featuredStickers_buttonText, p.onPrimary);
        colors.put(Theme.key_chats_actionBackground, p.primaryContainer);
        colors.put(Theme.key_chats_actionPressedBackground, ColorUtils.blendARGB(p.primaryContainer, p.onPrimaryContainer, 0.12f));
        colors.put(Theme.key_chats_actionIcon, p.onPrimaryContainer);
        colors.put(Theme.key_chats_name, p.onSurface);
        colors.put(Theme.key_chats_secretName, p.primary);
        colors.put(Theme.key_chats_message, p.onSurfaceVariant);
        colors.put(Theme.key_chats_nameMessage, p.primary);
        colors.put(Theme.key_chats_date, p.onSurfaceVariant);
        colors.put(Theme.key_chats_unreadCounter, p.primary);
        colors.put(Theme.key_chats_unreadCounterText, p.onPrimary);
        colors.put(Theme.key_chats_unreadCounterMuted, p.surfaceContainerHighest);
        colors.put(Theme.key_chats_pinnedIcon, p.onSurfaceVariant);
        colors.put(Theme.key_chats_muteIcon, p.onSurfaceVariant);
        colors.put(Theme.key_chats_sentCheck, p.primary);
        colors.put(Theme.key_chats_sentReadCheck, p.primary);
        colors.put(Theme.key_chat_inBubble, p.surfaceContainerHigh);
        colors.put(Theme.key_chat_inBubbleSelected, ColorUtils.blendARGB(p.surfaceContainerHigh, p.primary, 0.18f));
        colors.put(Theme.key_chat_outBubble, p.primaryContainer);
        colors.put(Theme.key_chat_outBubbleSelected, ColorUtils.blendARGB(p.primaryContainer, p.primary, 0.18f));
        colors.put(Theme.key_chat_messageTextIn, p.onSurface);
        colors.put(Theme.key_chat_messageTextOut, p.onPrimaryContainer);
        colors.put(Theme.key_chat_inTimeText, p.onSurfaceVariant);
        colors.put(Theme.key_chat_outTimeText, ColorUtils.setAlphaComponent(p.onPrimaryContainer, 180));
        colors.put(Theme.key_chat_messagePanelBackground, p.surfaceContainer);
        colors.put(Theme.key_chat_messagePanelText, p.onSurface);
        colors.put(Theme.key_chat_messagePanelHint, p.onSurfaceVariant);
        colors.put(Theme.key_chat_messagePanelIcons, p.onSurfaceVariant);
        colors.put(Theme.key_chat_messagePanelSend, p.primary);
        colors.put(Theme.key_progressCircle, p.primary);
    }
}
