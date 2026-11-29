/*
 * This is the source code of Telegram for Android v. 2.0.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.Log;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.voip.CellFlickerDrawable;

public class LineProgressView extends View {

    private long lastUpdateTime;
    private float currentProgress;
    private float animationProgressStart;
    private long currentProgressTime;
    private float animatedProgressValue;
    private float animatedAlphaValue = 1.0f;

    private int backColor;
    private int progressColor;

    private static DecelerateInterpolator decelerateInterpolator;
    private static Paint progressPaint;

    private RectF rect = new RectF();
    private final Path wavyPath = new Path();
    private float wavePhase = 0f;

    CellFlickerDrawable cellFlickerDrawable;

    public LineProgressView(Context context) {
        super(context);

        if (decelerateInterpolator == null) {
            decelerateInterpolator = new DecelerateInterpolator();
            progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            progressPaint.setStrokeCap(Paint.Cap.ROUND);
            progressPaint.setStrokeWidth(AndroidUtilities.dp(2));
        }
    }

    private void updateAnimation() {
        long newTime = System.currentTimeMillis();
        long dt = newTime - lastUpdateTime;
        lastUpdateTime = newTime;

        if (animatedProgressValue != 1 && animatedProgressValue != currentProgress) {
            float progressDiff = currentProgress - animationProgressStart;
            if (progressDiff > 0) {
                currentProgressTime += dt;
                if (currentProgressTime >= 300) {
                    animatedProgressValue = currentProgress;
                    animationProgressStart = currentProgress;
                    currentProgressTime = 0;
                } else {
                    animatedProgressValue = animationProgressStart + progressDiff * decelerateInterpolator.getInterpolation(currentProgressTime / 300.0f);
                }
            }
            invalidate();
        }
        if (animatedProgressValue >= 1 && animatedProgressValue == 1 && animatedAlphaValue != 0) {
            animatedAlphaValue -= dt / 200.0f;
            if (animatedAlphaValue <= 0) {
                animatedAlphaValue = 0.0f;
            }
            invalidate();
        }
    }

    public void setProgressColor(int color) {
        progressColor = color;
    }

    public void setBackColor(int color) {
        backColor = color;
    }

    public void setProgress(float value, boolean animated) {
        if (!animated) {
            animatedProgressValue = value;
            animationProgressStart = value;
        } else {
            animationProgressStart = animatedProgressValue;
        }
        if (value != 1) {
            animatedAlphaValue = 1;
        }
        currentProgress = value;
        currentProgressTime = 0;

        lastUpdateTime = System.currentTimeMillis();
        invalidate();
    }

    public float getCurrentProgress() {
        return currentProgress;
    }

    public void onDraw(Canvas canvas) {
        float cy = getHeight() / 2f;
        float activeEnd = getWidth() * animatedProgressValue;
        float stroke = Math.max(AndroidUtilities.dpf2(2.5f), getHeight() * 0.65f);

        if (backColor != 0 && animatedProgressValue != 1) {
            progressPaint.setStyle(Paint.Style.FILL);
            progressPaint.setColor(backColor);
            progressPaint.setAlpha((int) (255 * animatedAlphaValue));
            float trackStart = Math.min(getWidth(), activeEnd + AndroidUtilities.dp(4));
            rect.set(trackStart, 0, getWidth(), getHeight());
            canvas.drawRoundRect(rect, cy, cy, progressPaint);
        }

        if (activeEnd > 0) {
            progressPaint.setStyle(Paint.Style.STROKE);
            progressPaint.setStrokeWidth(stroke);
            progressPaint.setColor(progressColor);
            progressPaint.setAlpha((int) (255 * animatedAlphaValue));
            float amp = Math.min(AndroidUtilities.dpf2(2f), Math.max(AndroidUtilities.dpf2(0.8f), getHeight() * 0.35f));
            float wavelength = AndroidUtilities.dp(18);
            wavyPath.rewind();
            int steps = Math.max(8, (int) (activeEnd / AndroidUtilities.dp(2)));
            for (int i = 0; i <= steps; i++) {
                float x = activeEnd * i / steps;
                float y = cy + amp * (float) Math.sin((x / wavelength) * Math.PI * 2.0 + wavePhase);
                if (i == 0) {
                    wavyPath.moveTo(x, y);
                } else {
                    wavyPath.lineTo(x, y);
                }
            }
            canvas.drawPath(wavyPath, progressPaint);
            progressPaint.setStyle(Paint.Style.FILL);
        }

        if (animatedAlphaValue > 0) {
            wavePhase -= 0.22f;
            rect.set(0, 0, activeEnd, getHeight());
            if (cellFlickerDrawable == null) {
                cellFlickerDrawable = new CellFlickerDrawable(160, 0);
                cellFlickerDrawable.drawFrame = false;
                cellFlickerDrawable.animationSpeedScale = 0.8f;
                cellFlickerDrawable.repeatProgress = 1.2f;
            }
            cellFlickerDrawable.setParentWidth(getMeasuredWidth());
            cellFlickerDrawable.draw(canvas, rect, cy, null);
            invalidate();
        }

        updateAnimation();
    }
}
