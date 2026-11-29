package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

public class M3LoadingIndicatorDrawable extends Drawable {

    private final Paint containerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private boolean drawContainer = true;
    private float pullProgress = 1f;

    public M3LoadingIndicatorDrawable() {
        updateColors();
    }

    public void updateColors() {
        containerPaint.setColor(Theme.getColor(Theme.key_chats_actionBackground));
        shapePaint.setColor(Theme.getColor(Theme.key_chats_actionIcon));
    }

    public void setDrawContainer(boolean drawContainer) {
        this.drawContainer = drawContainer;
    }

    public void setPullProgress(float progress) {
        this.pullProgress = Math.max(0f, Math.min(1f, progress));
        invalidateSelf();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        android.graphics.Rect b = getBounds();
        float cx = b.exactCenterX();
        float cy = b.exactCenterY();
        float radius = Math.min(b.width(), b.height()) / 2f;
        if (radius <= 0) {
            return;
        }

        if (drawContainer) {
            canvas.drawCircle(cx, cy, radius, containerPaint);
        }

        long now = SystemClock.uptimeMillis();
        float cycle = (now % 2400L) / 2400f;
        float rotationDeg = cycle * 360f + pullProgress * 180f;
        float morph = (float) (0.5 + 0.5 * Math.sin(cycle * Math.PI * 4.0));
        int lobes = 6;
        float innerRadius = radius * 0.48f;
        float amp = innerRadius * (0.14f + 0.16f * morph) * (0.4f + 0.6f * pullProgress);

        path.rewind();
        int steps = 72;
        for (int i = 0; i <= steps; i++) {
            double theta = (i / (double) steps) * Math.PI * 2.0 + Math.toRadians(rotationDeg);
            double wave = Math.cos(theta * lobes);
            float r = innerRadius + amp * (float) wave;
            float px = cx + r * (float) Math.cos(theta);
            float py = cy + r * (float) Math.sin(theta);
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        path.close();
        canvas.drawPath(path, shapePaint);
    }

    @Override
    public void setAlpha(int alpha) {
        containerPaint.setAlpha(alpha);
        shapePaint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        containerPaint.setColorFilter(colorFilter);
        shapePaint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    @Override
    public int getIntrinsicWidth() {
        return AndroidUtilities.dp(44);
    }

    @Override
    public int getIntrinsicHeight() {
        return AndroidUtilities.dp(44);
    }
}
