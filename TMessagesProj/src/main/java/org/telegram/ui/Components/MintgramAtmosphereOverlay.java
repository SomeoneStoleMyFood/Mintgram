package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MintgramAtmosphere;

import java.util.Random;

public class MintgramAtmosphereOverlay extends View {

    private static class Particle {
        float x, y, vx, vy, size, angle, vAngle, alpha, phase;
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path leafPath = new Path();
    private final Random rnd = new Random();
    private Particle[] particles = new Particle[0];
    private int lastEffect = -1;
    private int lastIntensity = -1;
    private int lastLighting = -1;
    private int lastW = 0;
    private int lastH = 0;
    private long lastFrameMs = 0;

    public MintgramAtmosphereOverlay(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        MintgramAtmosphere.setListener(this::refreshConfig);
        refreshConfig();
    }

    public void refreshConfig() {
        int effect = MintgramAtmosphere.getEffect();
        int intensity = MintgramAtmosphere.getIntensity();
        int lighting = MintgramAtmosphere.getLighting();
        if (effect != lastEffect || intensity != lastIntensity) {
            lastEffect = effect;
            lastIntensity = intensity;
            initParticles();
        }
        if (lighting != lastLighting) {
            lastLighting = lighting;
            updateLightingShader();
        }
        setVisibility((effect == MintgramAtmosphere.EFFECT_NONE && lighting == MintgramAtmosphere.LIGHT_NONE) ? GONE : VISIBLE);
        invalidate();
    }

    private void updateLightingShader() {
        if (lastW <= 0 || lastH <= 0 || lastLighting == MintgramAtmosphere.LIGHT_NONE) {
            lightPaint.setShader(null);
            return;
        }
        int c1 = 0;
        int c2 = 0;
        if (lastLighting == MintgramAtmosphere.LIGHT_MINT) {
            c1 = 0x2643E6A0;
            c2 = 0x080F5C43;
        } else if (lastLighting == MintgramAtmosphere.LIGHT_SUNSET) {
            c1 = 0x2AFF8A47;
            c2 = 0x0AD94862;
        } else if (lastLighting == MintgramAtmosphere.LIGHT_NIGHT) {
            c1 = 0x185C7CFA;
            c2 = 0x330B1026;
        } else if (lastLighting == MintgramAtmosphere.LIGHT_NEON) {
            c1 = 0x2400E5FF;
            c2 = 0x1AE040FB;
        }
        float r = Math.max(lastW, lastH) * 0.75f;
        lightPaint.setShader(new RadialGradient(lastW * 0.5f, lastH * 0.25f, r, new int[]{c1, c2, 0x00000000}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
    }

    private void initParticles() {
        if (lastEffect == MintgramAtmosphere.EFFECT_NONE || lastW <= 0 || lastH <= 0) {
            particles = new Particle[0];
            return;
        }
        int baseCount;
        switch (lastEffect) {
            case MintgramAtmosphere.EFFECT_RAIN: baseCount = 55; break;
            case MintgramAtmosphere.EFFECT_SNOW: baseCount = 40; break;
            case MintgramAtmosphere.EFFECT_LEAVES:
            case MintgramAtmosphere.EFFECT_SAKURA: baseCount = 22; break;
            case MintgramAtmosphere.EFFECT_SMOKE: baseCount = 14; break;
            case MintgramAtmosphere.EFFECT_FIREFLIES: baseCount = 28; break;
            case MintgramAtmosphere.EFFECT_STARS: baseCount = 45; break;
            default: baseCount = 0;
        }
        float mult = lastIntensity == 0 ? 0.55f : (lastIntensity == 2 ? 1.7f : 1f);
        int count = Math.max(4, Math.round(baseCount * mult));
        particles = new Particle[count];
        for (int i = 0; i < count; i++) {
            particles[i] = new Particle();
            resetParticle(particles[i], true);
        }
    }

    private void resetParticle(Particle p, boolean randomY) {
        p.x = rnd.nextFloat() * Math.max(1, lastW);
        p.y = randomY ? rnd.nextFloat() * Math.max(1, lastH) : -AndroidUtilities.dp(24);
        p.phase = rnd.nextFloat() * 6.28f;
        p.angle = rnd.nextFloat() * 360f;
        if (lastEffect == MintgramAtmosphere.EFFECT_RAIN) {
            p.vx = AndroidUtilities.dp(40) + rnd.nextFloat() * AndroidUtilities.dp(20);
            p.vy = AndroidUtilities.dp(520) + rnd.nextFloat() * AndroidUtilities.dp(240);
            p.size = AndroidUtilities.dp(12) + rnd.nextFloat() * AndroidUtilities.dp(10);
            p.alpha = 0.25f + rnd.nextFloat() * 0.35f;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_SNOW) {
            p.vx = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(18);
            p.vy = AndroidUtilities.dp(45) + rnd.nextFloat() * AndroidUtilities.dp(55);
            p.size = AndroidUtilities.dp(2.2f) + rnd.nextFloat() * AndroidUtilities.dp(3.5f);
            p.alpha = 0.35f + rnd.nextFloat() * 0.45f;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_LEAVES || lastEffect == MintgramAtmosphere.EFFECT_SAKURA) {
            p.vx = AndroidUtilities.dp(15) + rnd.nextFloat() * AndroidUtilities.dp(25);
            p.vy = AndroidUtilities.dp(55) + rnd.nextFloat() * AndroidUtilities.dp(45);
            p.size = AndroidUtilities.dp(5) + rnd.nextFloat() * AndroidUtilities.dp(5);
            p.vAngle = (rnd.nextFloat() - 0.5f) * 90f;
            p.alpha = 0.5f + rnd.nextFloat() * 0.35f;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_SMOKE) {
            p.y = randomY ? rnd.nextFloat() * lastH : lastH + AndroidUtilities.dp(60);
            p.vx = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(14);
            p.vy = -(AndroidUtilities.dp(18) + rnd.nextFloat() * AndroidUtilities.dp(20));
            p.size = AndroidUtilities.dp(48) + rnd.nextFloat() * AndroidUtilities.dp(54);
            p.alpha = 0.05f + rnd.nextFloat() * 0.06f;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_FIREFLIES) {
            p.vx = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(24);
            p.vy = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(24);
            p.size = AndroidUtilities.dp(3) + rnd.nextFloat() * AndroidUtilities.dp(3.5f);
            p.alpha = 0.4f + rnd.nextFloat() * 0.5f;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_STARS) {
            p.vx = 0;
            p.vy = 0;
            p.size = AndroidUtilities.dp(1.2f) + rnd.nextFloat() * AndroidUtilities.dp(1.8f);
            p.alpha = 0.3f + rnd.nextFloat() * 0.65f;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        lastW = w;
        lastH = h;
        updateLightingShader();
        initParticles();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (lastW <= 0 || lastH <= 0) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        float dt = lastFrameMs == 0 ? 0.016f : Math.min(0.05f, (now - lastFrameMs) / 1000f);
        lastFrameMs = now;

        if (lastLighting != MintgramAtmosphere.LIGHT_NONE && lightPaint.getShader() != null) {
            canvas.drawRect(0, 0, lastW, lastH, lightPaint);
        }

        if (lastEffect == MintgramAtmosphere.EFFECT_NONE || particles.length == 0) {
            return;
        }

        for (Particle p : particles) {
            p.phase += dt * 2.2f;
            if (lastEffect == MintgramAtmosphere.EFFECT_RAIN) {
                p.x += p.vx * dt;
                p.y += p.vy * dt;
                if (p.y > lastH + 30 || p.x > lastW + 30) resetParticle(p, false);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(AndroidUtilities.dp(1.3f));
                paint.setColor(0xFFA6D8FF);
                paint.setAlpha((int) (p.alpha * 255));
                canvas.drawLine(p.x, p.y, p.x + p.vx * 0.03f, p.y + p.size, paint);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_SNOW) {
                p.x += (p.vx + (float) Math.sin(p.phase) * AndroidUtilities.dp(14)) * dt;
                p.y += p.vy * dt;
                if (p.y > lastH + 20) resetParticle(p, false);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFFFFF);
                paint.setAlpha((int) (p.alpha * 255));
                canvas.drawCircle(p.x, p.y, p.size, paint);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_LEAVES || lastEffect == MintgramAtmosphere.EFFECT_SAKURA) {
                p.x += (p.vx + (float) Math.sin(p.phase) * AndroidUtilities.dp(20)) * dt;
                p.y += p.vy * dt;
                p.angle += p.vAngle * dt;
                if (p.y > lastH + 30 || p.x > lastW + 30) resetParticle(p, false);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(lastEffect == MintgramAtmosphere.EFFECT_SAKURA ? 0xFFFFB7C5 : 0xFFE67E22);
                paint.setAlpha((int) (p.alpha * 255));
                canvas.save();
                canvas.translate(p.x, p.y);
                canvas.rotate(p.angle);
                leafPath.rewind();
                leafPath.moveTo(-p.size, 0);
                leafPath.quadTo(0, -p.size * 0.7f, p.size, 0);
                leafPath.quadTo(0, p.size * 0.7f, -p.size, 0);
                leafPath.close();
                canvas.drawPath(leafPath, paint);
                canvas.restore();
            } else if (lastEffect == MintgramAtmosphere.EFFECT_SMOKE) {
                p.x += (p.vx + (float) Math.sin(p.phase * 0.5f) * AndroidUtilities.dp(8)) * dt;
                p.y += p.vy * dt;
                if (p.y < -p.size * 2) resetParticle(p, false);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFCFD8DC);
                paint.setAlpha((int) (p.alpha * 255));
                canvas.drawCircle(p.x, p.y, p.size, paint);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_FIREFLIES) {
                p.x += (p.vx + (float) Math.cos(p.phase) * AndroidUtilities.dp(10)) * dt;
                p.y += (p.vy + (float) Math.sin(p.phase) * AndroidUtilities.dp(10)) * dt;
                if (p.x < 0) p.x = lastW;
                if (p.x > lastW) p.x = 0;
                if (p.y < 0) p.y = lastH;
                if (p.y > lastH) p.y = 0;
                float pulse = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(p.phase * 1.5f));
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFA7FF83);
                paint.setAlpha((int) (p.alpha * pulse * 255));
                canvas.drawCircle(p.x, p.y, p.size, paint);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_STARS) {
                float twinkle = 0.25f + 0.75f * (0.5f + 0.5f * (float) Math.sin(p.phase));
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFFFFF);
                paint.setAlpha((int) (p.alpha * twinkle * 255));
                canvas.drawCircle(p.x, p.y, p.size, paint);
            }
        }
        postInvalidateOnAnimation();
    }
}
