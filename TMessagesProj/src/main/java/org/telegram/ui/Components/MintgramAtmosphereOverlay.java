package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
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
        float x, y, vx, vy, size, angle, vAngle, alpha, phase, z, tilt;
    }

    private static class Ripple {
        float x, y, radius, maxRadius, alpha;
        boolean active;
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint softPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lightPaint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lightPaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path leafPath = new Path();
    private final Random rnd = new Random();
    private Particle[] particles = new Particle[0];
    private final Ripple[] ripples = new Ripple[8];
    private float meteorX = -1, meteorY = -1, meteorVx = 0, meteorVy = 0, meteorLife = 0;
    private int lastEffect = -1;
    private int lastIntensity = -1;
    private int lastLighting = -1;
    private float lastStrength = -1f;
    private int lastCustomColor = 0;
    private int lastW = 0;
    private int lastH = 0;
    private long lastFrameMs = 0;

    public MintgramAtmosphereOverlay(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        softPaint.setMaskFilter(new BlurMaskFilter(AndroidUtilities.dp(10), BlurMaskFilter.Blur.NORMAL));
        for (int i = 0; i < ripples.length; i++) {
            ripples[i] = new Ripple();
        }
        MintgramAtmosphere.setListener(this::refreshConfig);
        refreshConfig();
    }

    public void refreshConfig() {
        int effect = MintgramAtmosphere.getEffect();
        int intensity = MintgramAtmosphere.getIntensity();
        int lighting = MintgramAtmosphere.getLighting();
        float strength = MintgramAtmosphere.getLightingStrength();
        int customColor = MintgramAtmosphere.getCustomLightColor();
        if (effect != lastEffect || intensity != lastIntensity) {
            lastEffect = effect;
            lastIntensity = intensity;
            initParticles();
        }
        if (lighting != lastLighting || strength != lastStrength || customColor != lastCustomColor) {
            lastLighting = lighting;
            lastStrength = strength;
            lastCustomColor = customColor;
            updateLightingShader();
        }
        setVisibility((effect == MintgramAtmosphere.EFFECT_NONE && lighting == MintgramAtmosphere.LIGHT_NONE) ? GONE : VISIBLE);
        invalidate();
    }

    private int withAlpha(int rgb, float alpha01) {
        int a = Math.max(0, Math.min(255, Math.round(alpha01 * 255f)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    private void updateLightingShader() {
        if (lastW <= 0 || lastH <= 0 || lastLighting == MintgramAtmosphere.LIGHT_NONE) {
            lightPaint1.setShader(null);
            lightPaint2.setShader(null);
            return;
        }
        int c1 = 0x43E6A0;
        int c2 = 0x1B6E52;
        if (lastLighting == MintgramAtmosphere.LIGHT_SUNSET) {
            c1 = 0xFF9E64;
            c2 = 0xD94862;
        } else if (lastLighting == MintgramAtmosphere.LIGHT_NIGHT) {
            c1 = 0x6C8EFF;
            c2 = 0x10183B;
        } else if (lastLighting == MintgramAtmosphere.LIGHT_NEON) {
            c1 = 0x00E5FF;
            c2 = 0xE040FB;
        } else if (lastLighting == MintgramAtmosphere.LIGHT_GOLDEN) {
            c1 = 0xFFD166;
            c2 = 0xF4845F;
        } else if (lastLighting == MintgramAtmosphere.LIGHT_AURORA) {
            c1 = 0x56FFB2;
            c2 = 0x6A5ACD;
        } else if (lastLighting == MintgramAtmosphere.LIGHT_CUSTOM) {
            c1 = lastCustomColor;
            c2 = lastCustomColor;
        }
        float a1 = 0.22f * lastStrength;
        float a2 = 0.16f * lastStrength;
        float r1 = Math.max(lastW, lastH) * 0.72f;
        float r2 = Math.max(lastW, lastH) * 0.68f;
        lightPaint1.setShader(new RadialGradient(lastW * 0.22f, lastH * 0.18f, r1,
                new int[]{withAlpha(c1, a1), withAlpha(c1, a1 * 0.4f), 0x00000000},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        lightPaint2.setShader(new RadialGradient(lastW * 0.82f, lastH * 0.78f, r2,
                new int[]{withAlpha(c2, a2), withAlpha(c2, a2 * 0.35f), 0x00000000},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
    }

    private void initParticles() {
        if (lastEffect == MintgramAtmosphere.EFFECT_NONE || lastW <= 0 || lastH <= 0) {
            particles = new Particle[0];
            return;
        }
        int baseCount;
        switch (lastEffect) {
            case MintgramAtmosphere.EFFECT_RAIN: baseCount = 65; break;
            case MintgramAtmosphere.EFFECT_SNOW: baseCount = 46; break;
            case MintgramAtmosphere.EFFECT_LEAVES:
            case MintgramAtmosphere.EFFECT_SAKURA: baseCount = 24; break;
            case MintgramAtmosphere.EFFECT_SMOKE: baseCount = 16; break;
            case MintgramAtmosphere.EFFECT_FIREFLIES: baseCount = 30; break;
            case MintgramAtmosphere.EFFECT_STARS: baseCount = 55; break;
            default: baseCount = 0;
        }
        float mult = lastIntensity == 0 ? 0.55f : (lastIntensity == 2 ? 1.65f : 1f);
        int count = Math.max(4, Math.round(baseCount * mult));
        particles = new Particle[count];
        for (int i = 0; i < count; i++) {
            particles[i] = new Particle();
            resetParticle(particles[i], true);
        }
    }

    private void resetParticle(Particle p, boolean randomY) {
        p.z = 0.45f + rnd.nextFloat() * 0.85f;
        p.x = rnd.nextFloat() * Math.max(1, lastW);
        p.y = randomY ? rnd.nextFloat() * Math.max(1, lastH) : -AndroidUtilities.dp(28);
        p.phase = rnd.nextFloat() * 6.28f;
        p.angle = rnd.nextFloat() * 360f;
        p.tilt = rnd.nextFloat() * 6.28f;
        if (lastEffect == MintgramAtmosphere.EFFECT_RAIN) {
            p.vx = (AndroidUtilities.dp(36) + rnd.nextFloat() * AndroidUtilities.dp(18)) * p.z;
            p.vy = (AndroidUtilities.dp(560) + rnd.nextFloat() * AndroidUtilities.dp(220)) * p.z;
            p.size = (AndroidUtilities.dp(14) + rnd.nextFloat() * AndroidUtilities.dp(12)) * p.z;
            p.alpha = (0.18f + rnd.nextFloat() * 0.30f) * p.z;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_SNOW) {
            p.vx = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(16) * p.z;
            p.vy = (AndroidUtilities.dp(38) + rnd.nextFloat() * AndroidUtilities.dp(46)) * p.z;
            p.size = (AndroidUtilities.dp(2.0f) + rnd.nextFloat() * AndroidUtilities.dp(3.2f)) * p.z;
            p.alpha = (0.30f + rnd.nextFloat() * 0.45f) * Math.min(1f, p.z);
        } else if (lastEffect == MintgramAtmosphere.EFFECT_LEAVES || lastEffect == MintgramAtmosphere.EFFECT_SAKURA) {
            p.vx = (AndroidUtilities.dp(14) + rnd.nextFloat() * AndroidUtilities.dp(24)) * p.z;
            p.vy = (AndroidUtilities.dp(46) + rnd.nextFloat() * AndroidUtilities.dp(40)) * p.z;
            p.size = (AndroidUtilities.dp(5.5f) + rnd.nextFloat() * AndroidUtilities.dp(4.5f)) * p.z;
            p.vAngle = (rnd.nextFloat() - 0.5f) * 85f;
            p.alpha = (0.45f + rnd.nextFloat() * 0.35f) * Math.min(1f, p.z);
        } else if (lastEffect == MintgramAtmosphere.EFFECT_SMOKE) {
            p.y = randomY ? rnd.nextFloat() * lastH : lastH + AndroidUtilities.dp(70);
            p.vx = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(12);
            p.vy = -(AndroidUtilities.dp(14) + rnd.nextFloat() * AndroidUtilities.dp(18)) * p.z;
            p.size = (AndroidUtilities.dp(54) + rnd.nextFloat() * AndroidUtilities.dp(56)) * p.z;
            p.alpha = 0.04f + rnd.nextFloat() * 0.05f;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_FIREFLIES) {
            p.vx = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(20) * p.z;
            p.vy = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(20) * p.z;
            p.size = (AndroidUtilities.dp(2.6f) + rnd.nextFloat() * AndroidUtilities.dp(3.0f)) * p.z;
            p.alpha = 0.45f + rnd.nextFloat() * 0.45f;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_STARS) {
            p.vx = 0;
            p.vy = 0;
            p.size = (AndroidUtilities.dp(1.0f) + rnd.nextFloat() * AndroidUtilities.dp(1.6f)) * p.z;
            p.alpha = 0.25f + rnd.nextFloat() * 0.65f;
        }
    }

    private void spawnRipple(float x, float y) {
        for (Ripple r : ripples) {
            if (!r.active) {
                r.active = true;
                r.x = x;
                r.y = y;
                r.radius = AndroidUtilities.dp(2);
                r.maxRadius = AndroidUtilities.dp(12) + rnd.nextFloat() * AndroidUtilities.dp(10);
                r.alpha = 0.32f;
                return;
            }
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

        if (lastLighting != MintgramAtmosphere.LIGHT_NONE) {
            float breathe = 0.86f + 0.14f * (float) Math.sin(now / 2600.0);
            int alpha = Math.round(255f * breathe);
            if (lightPaint1.getShader() != null) {
                lightPaint1.setAlpha(alpha);
                canvas.drawRect(0, 0, lastW, lastH, lightPaint1);
            }
            if (lightPaint2.getShader() != null) {
                lightPaint2.setAlpha(alpha);
                canvas.drawRect(0, 0, lastW, lastH, lightPaint2);
            }
        }

        if (lastEffect == MintgramAtmosphere.EFFECT_NONE || particles.length == 0) {
            if (lastLighting != MintgramAtmosphere.LIGHT_NONE) {
                postInvalidateOnAnimation();
            }
            return;
        }

        float windGust = (float) Math.sin(now / 3200.0) * AndroidUtilities.dp(14);

        for (Particle p : particles) {
            p.phase += dt * 2.1f;
            if (lastEffect == MintgramAtmosphere.EFFECT_RAIN) {
                p.x += p.vx * dt;
                p.y += p.vy * dt;
                if (p.y > lastH - AndroidUtilities.dp(24) && rnd.nextFloat() < 0.06f) {
                    spawnRipple(p.x, lastH - AndroidUtilities.dp(8) - rnd.nextFloat() * AndroidUtilities.dp(40));
                }
                if (p.y > lastH + 30 || p.x > lastW + 30) resetParticle(p, false);
                float dx = p.vx * 0.028f;
                float dy = p.size;
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeWidth(AndroidUtilities.dp(1.1f) * p.z);
                paint.setShader(new LinearGradient(p.x, p.y, p.x + dx, p.y + dy, 0x00A6D8FF, withAlpha(0xB8E2FF, p.alpha), Shader.TileMode.CLAMP));
                canvas.drawLine(p.x, p.y, p.x + dx, p.y + dy, paint);
                paint.setShader(null);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_SNOW) {
                p.x += (p.vx + windGust * 0.4f + (float) Math.sin(p.phase) * AndroidUtilities.dp(14)) * dt;
                p.y += p.vy * dt;
                if (p.y > lastH + 20) resetParticle(p, false);
                if (p.x < -20) p.x = lastW + 10;
                if (p.x > lastW + 20) p.x = -10;
                softPaint.setColor(0xFFFFFFFF);
                softPaint.setAlpha((int) (p.alpha * 140));
                canvas.drawCircle(p.x, p.y, p.size * 1.6f, softPaint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFFFFF);
                paint.setAlpha((int) (p.alpha * 255));
                canvas.drawCircle(p.x, p.y, p.size * 0.85f, paint);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_LEAVES || lastEffect == MintgramAtmosphere.EFFECT_SAKURA) {
                p.x += (p.vx + windGust + (float) Math.sin(p.phase) * AndroidUtilities.dp(22)) * dt;
                p.y += p.vy * dt;
                p.angle += p.vAngle * dt;
                p.tilt += dt * 2.4f;
                if (p.y > lastH + 30 || p.x > lastW + 40) resetParticle(p, false);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(lastEffect == MintgramAtmosphere.EFFECT_SAKURA ? 0xFFFFB7C5 : (p.z > 0.9f ? 0xFFE67E22 : 0xFFD35400));
                paint.setAlpha((int) (p.alpha * 255));
                canvas.save();
                canvas.translate(p.x, p.y);
                canvas.rotate(p.angle);
                canvas.scale(1f, 0.45f + 0.55f * Math.abs((float) Math.cos(p.tilt)));
                leafPath.rewind();
                leafPath.moveTo(-p.size, 0);
                leafPath.quadTo(0, -p.size * 0.72f, p.size, 0);
                leafPath.quadTo(0, p.size * 0.72f, -p.size, 0);
                leafPath.close();
                canvas.drawPath(leafPath, paint);
                canvas.restore();
            } else if (lastEffect == MintgramAtmosphere.EFFECT_SMOKE) {
                p.x += (p.vx + windGust * 0.3f + (float) Math.sin(p.phase * 0.5f) * AndroidUtilities.dp(10)) * dt;
                p.y += p.vy * dt;
                p.size += dt * AndroidUtilities.dp(2.5f);
                if (p.y < -p.size * 2) resetParticle(p, false);
                softPaint.setColor(0xFFCFD8DC);
                softPaint.setAlpha((int) (p.alpha * 255));
                canvas.drawCircle(p.x, p.y, p.size, softPaint);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_FIREFLIES) {
                p.x += (p.vx + (float) Math.cos(p.phase) * AndroidUtilities.dp(12)) * dt;
                p.y += (p.vy + (float) Math.sin(p.phase) * AndroidUtilities.dp(12)) * dt;
                if (p.x < 0) p.x = lastW;
                if (p.x > lastW) p.x = 0;
                if (p.y < 0) p.y = lastH;
                if (p.y > lastH) p.y = 0;
                float pulse = 0.25f + 0.75f * (0.5f + 0.5f * (float) Math.sin(p.phase * 1.4f));
                softPaint.setColor(0xFFA7FF83);
                softPaint.setAlpha((int) (p.alpha * pulse * 170));
                canvas.drawCircle(p.x, p.y, p.size * 2.4f, softPaint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFE8FFD6);
                paint.setAlpha((int) (p.alpha * pulse * 255));
                canvas.drawCircle(p.x, p.y, p.size * 0.75f, paint);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_STARS) {
                float twinkle = 0.2f + 0.8f * (0.5f + 0.5f * (float) Math.sin(p.phase * 1.3f));
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFFFFF);
                paint.setAlpha((int) (p.alpha * twinkle * 255));
                canvas.drawCircle(p.x, p.y, p.size, paint);
            }
        }

        if (lastEffect == MintgramAtmosphere.EFFECT_RAIN) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(AndroidUtilities.dp(1f));
            for (Ripple r : ripples) {
                if (!r.active) continue;
                r.radius += dt * AndroidUtilities.dp(32);
                r.alpha -= dt * 0.55f;
                if (r.alpha <= 0f || r.radius >= r.maxRadius) {
                    r.active = false;
                } else {
                    paint.setColor(0xFFA6D8FF);
                    paint.setAlpha((int) (r.alpha * 255));
                    canvas.save();
                    canvas.scale(1f, 0.35f, r.x, r.y);
                    canvas.drawCircle(r.x, r.y, r.radius, paint);
                    canvas.restore();
                }
            }
        }

        if (lastEffect == MintgramAtmosphere.EFFECT_STARS) {
            if (meteorLife <= 0f && rnd.nextFloat() < 0.006f) {
                meteorX = rnd.nextFloat() * lastW * 0.8f;
                meteorY = rnd.nextFloat() * lastH * 0.35f;
                meteorVx = AndroidUtilities.dp(380);
                meteorVy = AndroidUtilities.dp(220);
                meteorLife = 1f;
            }
            if (meteorLife > 0f) {
                meteorX += meteorVx * dt;
                meteorY += meteorVy * dt;
                meteorLife -= dt * 1.6f;
                if (meteorLife > 0f) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    paint.setStrokeWidth(AndroidUtilities.dp(2));
                    paint.setShader(new LinearGradient(meteorX - meteorVx * 0.08f, meteorY - meteorVy * 0.08f, meteorX, meteorY, 0x00FFFFFF, withAlpha(0xFFFFFF, meteorLife * 0.85f), Shader.TileMode.CLAMP));
                    canvas.drawLine(meteorX - meteorVx * 0.08f, meteorY - meteorVy * 0.08f, meteorX, meteorY, paint);
                    paint.setShader(null);
                }
            }
        }

        postInvalidateOnAnimation();
    }
}
