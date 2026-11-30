package org.telegram.messenger;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import org.telegram.ui.ActionBar.Theme;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class MintgramTheme {

    public static final int MINT_PRIMARY_LIGHT = 0xFF006B58;
    public static final int MINT_CONTAINER_LIGHT = 0xFFD6F5EA;
    public static final int MINT_SURFACE_LIGHT = 0xFFF4FBF8;

    public static final int MINT_PRIMARY_DARK = 0xFF6CDAB7;
    public static final int MINT_CONTAINER_DARK = 0xFF132E26;
    public static final int MINT_SURFACE_DARK = 0xFF0B1411;

    public static GradientDrawable createExpressiveCard(boolean dark, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(AndroidUtilities.dp(radiusDp));
        gd.setColor(dark ? MINT_CONTAINER_DARK : MINT_CONTAINER_LIGHT);
        gd.setStroke(AndroidUtilities.dp(1), dark ? 0x336CDAB7 : 0x33006B58);
        return gd;
    }

    public static void applyExpressiveEntrance(View view) {
        if (view == null || !MintgramConfig.expressiveAnimations) {
            return;
        }
        view.setAlpha(0f);
        view.setScaleX(0.94f);
        view.setScaleY(0.94f);
        view.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(260)
                .setInterpolator(new OvershootInterpolator(1.1f))
                .start();
    }

    public static boolean applyMintTheme(Context context, boolean dark) {
        if (context == null) {
            return false;
        }
        try {
            File dir = new File(context.getFilesDir(), "mintgram_themes");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String fileName = dark ? "Mintgram_Dark_Mint.attheme" : "Mintgram_Light_Mint.attheme";
            File file = new File(dir, fileName);
            StringBuilder sb = new StringBuilder();
            if (dark) {
                sb.append("windowBackgroundWhite=").append(MINT_SURFACE_DARK).append("\n");
                sb.append("windowBackgroundGray=").append(0xFF080F0C).append("\n");
                sb.append("actionBarDefault=").append(0xFF0E1D18).append("\n");
                sb.append("actionBarDefaultIcon=").append(MINT_PRIMARY_DARK).append("\n");
                sb.append("actionBarDefaultTitle=").append(0xFFE6F4EF).append("\n");
                sb.append("chats_actionBackground=").append(MINT_PRIMARY_DARK).append("\n");
                sb.append("chats_actionIcon=").append(0xFF062019).append("\n");
                sb.append("chat_outBubble=").append(MINT_CONTAINER_DARK).append("\n");
                sb.append("chat_inBubble=").append(0xFF101D18).append("\n");
                sb.append("switchTrackChecked=").append(MINT_PRIMARY_DARK).append("\n");
                sb.append("windowBackgroundWhiteBlueText4=").append(MINT_PRIMARY_DARK).append("\n");
                sb.append("windowBackgroundWhiteValueText=").append(MINT_PRIMARY_DARK).append("\n");
            } else {
                sb.append("windowBackgroundWhite=").append(MINT_SURFACE_LIGHT).append("\n");
                sb.append("windowBackgroundGray=").append(0xFFE8F5F0).append("\n");
                sb.append("actionBarDefault=").append(MINT_PRIMARY_LIGHT).append("\n");
                sb.append("actionBarDefaultIcon=").append(0xFFFFFFFF).append("\n");
                sb.append("actionBarDefaultTitle=").append(0xFFFFFFFF).append("\n");
                sb.append("chats_actionBackground=").append(MINT_PRIMARY_LIGHT).append("\n");
                sb.append("chats_actionIcon=").append(0xFFFFFFFF).append("\n");
                sb.append("chat_outBubble=").append(MINT_CONTAINER_LIGHT).append("\n");
                sb.append("chat_inBubble=").append(0xFFFFFFFF).append("\n");
                sb.append("switchTrackChecked=").append(MINT_PRIMARY_LIGHT).append("\n");
                sb.append("windowBackgroundWhiteBlueText4=").append(MINT_PRIMARY_LIGHT).append("\n");
                sb.append("windowBackgroundWhiteValueText=").append(MINT_PRIMARY_LIGHT).append("\n");
            }
            try (FileOutputStream fos = new FileOutputStream(file)) {
                fos.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            }
            Theme.ThemeInfo base = Theme.getTheme(dark ? "Dark Blue" : "Blue");
            if (base != null) {
                Theme.applyThemeFile(file, fileName, base, true);
            }
            MintgramConfig.setBool("mintThemeEnabled", true);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
