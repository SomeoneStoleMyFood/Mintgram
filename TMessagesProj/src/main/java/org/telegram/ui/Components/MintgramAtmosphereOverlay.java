package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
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
        float x, y, vx, vy, size, angle, vAngle, alpha, phase, z, tilt, vTilt, life, maxLife;
    }

    private static class Ripple {
        float x, y, radius, maxRadius, alpha;
        boolean active;
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint softPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lightPaint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lightPaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shapePath = new Path();
    private final Random rnd = new Random();
    private Particle[] particles = new Particle[0];
    private final Ripple[] ripples = new Ripple[12];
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
        softPaint.setMaskFilter(new BlurMaskFilter(AndroidUtilities.dp(12), BlurMaskFilter.Blur.NORMAL));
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

    private float curlNoiseX(float x, float y, float t) {
        return (float) (Math.sin(y * 0.008f + t * 0.7f) * 0.6f + Math.cos((x + y) * 0.005f - t * 0.5f) * 0.4f);
    }

    private float curlNoiseY(float x, float y, float t) {
        return (float) (Math.cos(x * 0.008f - t * 0.6f) * 0.6f + Math.sin((x - y) * 0.005f + t * 0.4f) * 0.4f);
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
            case MintgramAtmosphere.EFFECT_RAIN: baseCount = 70; break;
            case MintgramAtmosphere.EFFECT_SNOW: baseCount = 48; break;
            case MintgramAtmosphere.EFFECT_LEAVES:
            case MintgramAtmosphere.EFFECT_SAKURA: baseCount = 24; break;
            case MintgramAtmosphere.EFFECT_SMOKE: baseCount = 18; break;
            case MintgramAtmosphere.EFFECT_FIREFLIES: baseCount = 28; break;
            case MintgramAtmosphere.EFFECT_STARS: baseCount = 60; break;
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
        p.z = 0.4f + rnd.nextFloat() * 0.9f;
        p.x = rnd.nextFloat() * Math.max(1, lastW);
        p.y = randomY ? rnd.nextFloat() * Math.max(1, lastH) : -AndroidUtilities.dp(32);
        p.phase = rnd.nextFloat() * 6.28f;
        p.angle = rnd.nextFloat() * 360f;
        p.tilt = rnd.nextFloat() * 6.28f;
        p.vTilt = 1.4f + rnd.nextFloat() * 2.2f;
        p.life = randomY ? rnd.nextFloat() : 0f;
        p.maxLife = 4f + rnd.nextFloat() * 4f;
        if (lastEffect == MintgramAtmosphere.EFFECT_RAIN) {
            p.vx = (AndroidUtilities.dp(34) + rnd.nextFloat() * AndroidUtilities.dp(18)) * p.z;
            p.vy = (AndroidUtilities.dp(620) + rnd.nextFloat() * AndroidUtilities.dp(240)) * p.z;
            p.size = (AndroidUtilities.dp(16) + rnd.nextFloat() * AndroidUtilities.dp(14)) * p.z;
            p.alpha = (0.16f + rnd.nextFloat() * 0.28f) * p.z;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_SNOW) {
            p.vx = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(14) * p.z;
            p.vy = (AndroidUtilities.dp(34) + rnd.nextFloat() * AndroidUtilities.dp(42)) * p.z;
            p.size = (AndroidUtilities.dp(3.2f) + rnd.nextFloat() * AndroidUtilities.dp(4.0f)) * p.z;
            p.vAngle = (rnd.nextFloat() - 0.5f) * 45f;
            p.alpha = (0.35f + rnd.nextFloat() * 0.45f) * Math.min(1f, p.z);
        } else if (lastEffect == MintgramAtmosphere.EFFECT_LEAVES || lastEffect == MintgramAtmosphere.EFFECT_SAKURA) {
            p.vx = (AndroidUtilities.dp(16) + rnd.nextFloat() * AndroidUtilities.dp(22)) * p.z;
            p.vy = (AndroidUtilities.dp(42) + rnd.nextFloat() * AndroidUtilities.dp(36)) * p.z;
            p.size = (AndroidUtilities.dp(6.5f) + rnd.nextFloat() * AndroidUtilities.dp(5.0f)) * p.z;
            p.vAngle = (rnd.nextFloat() - 0.5f) * 90f;
            p.alpha = (0.50f + rnd.nextFloat() * 0.35f) * Math.min(1f, p.z);
        } else if (lastEffect == MintgramAtmosphere.EFFECT_SMOKE) {
            p.y = randomY ? rnd.nextFloat() * lastH : lastH + AndroidUtilities.dp(60);
            p.vx = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(12);
            p.vy = -(AndroidUtilities.dp(16) + rnd.nextFloat() * AndroidUtilities.dp(20)) * p.z;
            p.size = (AndroidUtilities.dp(44) + rnd.nextFloat() * AndroidUtilities.dp(56)) * p.z;
            p.alpha = 0.055f + rnd.nextFloat() * 0.05f;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_FIREFLIES) {
            p.vx = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(18) * p.z;
            p.vy = (rnd.nextFloat() - 0.5f) * AndroidUtilities.dp(18) * p.z;
            p.size = (AndroidUtilities.dp(2.6f) + rnd.nextFloat() * AndroidUtilities.dp(3.2f)) * p.z;
            p.alpha = 0.55f + rnd.nextFloat() * 0.4f;
        } else if (lastEffect == MintgramAtmosphere.EFFECT_STARS) {
            p.vx = 0;
            p.vy = 0;
            p.size = (AndroidUtilities.dp(1.2f) + rnd.nextFloat() * AndroidUtilities.dp(2.0f)) * p.z;
            p.alpha = 0.25f + rnd.nextFloat() * 0.7f;
        }
    }

    private void spawnRipple(float x, float y) {
        for (Ripple r : ripples) {
            if (!r.active) {
                r.active = true;
                r.x = x;
                r.y = y;
                r.radius = AndroidUtilities.dp(2);
                r.maxRadius = AndroidUtilities.dp(14) + rnd.nextFloat() * AndroidUtilities.dp(12);
                r.alpha = 0.35f;
                return;
            }
        }
    }

    private void drawDendriticSnowflake(Canvas canvas, float cx, float cy, float r, float rotDeg, float alpha) {
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(1.1f, r * 0.11f));
        paint.setColor(0xFFFFFFFF);
        paint.setAlpha((int) (alpha * 255));
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(rotDeg);
        for (int i = 0; i < 6; i++) {
            canvas.rotate(60f);
            canvas.drawLine(0, 0, 0, -r, paint);
            float b1 = -r * 0.42f;
            float b2 = -r * 0.70f;
            canvas.drawLine(0, b1, r * 0.30f, b1 - r * 0.25f, paint);
            canvas.drawLine(0, b1, -r * 0.30f, b1 - r * 0.25f, paint);
            canvas.drawLine(0, b2, r * 0.20f, b2 - r * 0.17f, paint);
            canvas.drawLine(0, b2, -r * 0.20f, b2 - r * 0.17f, paint);
        }
        canvas.restore();
    }

    private void drawRadialGlow(Canvas canvas, float cx, float cy, float r, int rgb, float alpha01) {
        if (r <= 1f || alpha01 <= 0.01f) return;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(cx, cy, r,
                new int[]{withAlpha(rgb, alpha01), withAlpha(rgb, alpha01 * 0.42f), 0x00000000},
                new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, paint);
        paint.setShader(null);
    }

    private void drawStarFlare(Canvas canvas, float cx, float cy, float radius, int rgb, float alpha01) {
        drawRadialGlow(canvas, cx, cy, radius * 2.2f, rgb, alpha01 * 0.7f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(rgb);
        paint.setAlpha((int) (alpha01 * 255));
        float arm = radius * 3.2f;
        float waist = radius * 0.32f;
        shapePath.rewind();
        shapePath.moveTo(cx, cy - arm);
        shapePath.lineTo(cx + waist, cy - waist);
        shapePath.lineTo(cx + arm, cy);
        shapePath.lineTo(cx + waist, cy + waist);
        shapePath.lineTo(cx, cy + arm);
        shapePath.lineTo(cx - waist, cy + waist);
        shapePath.lineTo(cx - arm, cy);
        shapePath.lineTo(cx - waist, cy - waist);
        shapePath.close();
        canvas.drawPath(shapePath, paint);
    }

    private void drawOrganicLeafOrPetal(Canvas canvas, Particle p, boolean sakura) {
        paint.setStyle(Paint.Style.FILL);
        canvas.save();
        canvas.translate(p.x, p.y);
        canvas.rotate(p.angle);
        float flipY = 0.35f + 0.65f * Math.abs((float) Math.cos(p.tilt));
        float flipX = 0.75f + 0.25f * Math.abs((float) Math.sin(p.tilt * 0.7f));
        canvas.scale(flipX, flipY);
        shapePath.rewind();
        float s = p.size;
        if (sakura) {
            shapePath.moveTo(0, s * 0.85f);
            shapePath.cubicTo(-s * 0.92f, s * 0.32f, -s * 0.85f, -s * 0.82f, -s * 0.22f, -s * 0.76f);
            shapePath.lineTo(0, -s * 0.44f);
            shapePath.lineTo(s * 0.22f, -s * 0.76f);
            shapePath.cubicTo(s * 0.85f, -s * 0.82f, s * 0.92f, s * 0.32f, 0, s * 0.85f);
            shapePath.close();
            int tipCol = p.z > 0.85f ? 0xFFFFB3C6 : 0xFFFF8FAB;
            paint.setShader(new LinearGradient(0, s * 0.85f, 0, -s * 0.8f,
                    withAlpha(0xFFF0F5, p.alpha), withAlpha(tipCol, p.alpha), Shader.TileMode.CLAMP));
            canvas.drawPath(shapePath, paint);
            paint.setShader(null);
        } else {
            int baseColor = p.z > 0.9f ? 0xFFE67E22 : 0xFFD35400;
            paint.setColor(baseColor);
            paint.setAlpha((int) (p.alpha * 255));
            shapePath.moveTo(-s, 0);
            shapePath.cubicTo(-s * 0.5f, -s * 0.9f, s * 0.2f, -s * 0.85f, s, 0);
            shapePath.cubicTo(s * 0.2f, s * 0.85f, -s * 0.5f, s * 0.9f, -s, 0);
            shapePath.close();
            canvas.drawPath(shapePath, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, s * 0.08f));
            paint.setColor(0xFFA04000);
            paint.setAlpha((int) (p.alpha * 180));
            canvas.drawLine(-s * 0.85f, 0, s * 0.8f, 0, paint);
        }
        canvas.restore();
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
        float timeSec = now / 1000f;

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

        for (Particle p : particles) {
            p.phase += dt * 2.0f;
            float cxNoise = curlNoiseX(p.x, p.y, timeSec);
            float cyNoise = curlNoiseY(p.x, p.y, timeSec);

            if (lastEffect == MintgramAtmosphere.EFFECT_RAIN) {
                p.x += (p.vx + cxNoise * AndroidUtilities.dp(14)) * dt;
                p.y += p.vy * dt;
                if (p.y > lastH - AndroidUtilities.dp(24) && rnd.nextFloat() < 0.07f) {
                    spawnRipple(p.x, lastH - AndroidUtilities.dp(6) - rnd.nextFloat() * AndroidUtilities.dp(42));
                }
                if (p.y > lastH + 30 || p.x > lastW + 30) resetParticle(p, false);
                float dx = p.vx * 0.028f;
                float dy = p.size;
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeWidth(AndroidUtilities.dp(1.2f) * p.z);
                paint.setShader(new LinearGradient(p.x, p.y, p.x + dx, p.y + dy, 0x00A6D8FF, withAlpha(0xC8EAFF, p.alpha), Shader.TileMode.CLAMP));
                canvas.drawLine(p.x, p.y, p.x + dx, p.y + dy, paint);
                paint.setShader(null);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFFFFF);
                paint.setAlpha((int) (p.alpha * 190));
                canvas.drawCircle(p.x + dx, p.y + dy, AndroidUtilities.dp(0.9f) * p.z, paint);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_SNOW) {
                p.x += (p.vx + cxNoise * AndroidUtilities.dp(24)) * dt;
                p.y += (p.vy + cyNoise * AndroidUtilities.dp(10)) * dt;
                p.angle += p.vAngle * dt;
                if (p.y > lastH + 20) resetParticle(p, false);
                if (p.x < -20) p.x = lastW + 10;
                if (p.x > lastW + 20) p.x = -10;
                if (p.z > 0.92f) {
                    drawDendriticSnowflake(canvas, p.x, p.y, p.size, p.angle, p.alpha);
                } else {
                    drawRadialGlow(canvas, p.x, p.y, p.size * 1.45f, 0xFFFFFF, p.alpha * 0.85f);
                }
            } else if (lastEffect == MintgramAtmosphere.EFFECT_LEAVES || lastEffect == MintgramAtmosphere.EFFECT_SAKURA) {
                p.x += (p.vx + cxNoise * AndroidUtilities.dp(28)) * dt;
                p.y += (p.vy + cyNoise * AndroidUtilities.dp(10)) * dt;
                p.angle += p.vAngle * dt;
                p.tilt += dt * p.vTilt;
                if (p.y > lastH + 30 || p.x > lastW + 40) resetParticle(p, false);
                drawOrganicLeafOrPetal(canvas, p, lastEffect == MintgramAtmosphere.EFFECT_SAKURA);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_SMOKE) {
                p.life += dt / p.maxLife;
                p.x += (p.vx + cxNoise * AndroidUtilities.dp(18)) * dt;
                p.y += p.vy * dt;
                p.size += dt * AndroidUtilities.dp(4f);
                if (p.life >= 1f || p.y < -p.size * 2) resetParticle(p, false);
                float fade = (float) Math.sin(Math.PI * Math.max(0f, Math.min(1f, p.life)));
                drawRadialGlow(canvas, p.x, p.y, p.size * 1.35f, 0xCFD8DC, p.alpha * fade);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_FIREFLIES) {
                float ax = cxNoise * AndroidUtilities.dp(28);
                float ay = cyNoise * AndroidUtilities.dp(28);
                p.vx = p.vx * 0.96f + ax * 0.04f;
                p.vy = p.vy * 0.96f + ay * 0.04f;
                p.x += p.vx * dt;
                p.y += p.vy * dt;
                if (p.x < 0) p.x = lastW;
                if (p.x > lastW) p.x = 0;
                if (p.y < 0) p.y = lastH;
                if (p.y > lastH) p.y = 0;
                float pulse = (float) Math.pow(0.5 + 0.5 * Math.sin(p.phase * 1.25f), 2.5);
                float glowA = p.alpha * (0.15f + 0.85f * pulse);
                drawRadialGlow(canvas, p.x, p.y, p.size * 4.5f, 0xC8FF57, glowA * 0.45f);
                drawRadialGlow(canvas, p.x, p.y, p.size * 1.8f, 0xFFF3A1, glowA * 0.95f);
            } else if (lastEffect == MintgramAtmosphere.EFFECT_STARS) {
                float twinkle = 0.2f + 0.8f * (float) Math.pow(0.5 + 0.5 * Math.sin(p.phase * 1.4f), 1.8);
                int starRgb = p.z > 1.05f ? 0xCFE4FF : (p.z < 0.65f ? 0xFFE8C2 : 0xFFFFFF);
                if (p.z > 0.98f) {
                    drawStarFlare(canvas, p.x, p.y, p.size * 0.85f, starRgb, p.alpha * twinkle);
                } else {
                    drawRadialGlow(canvas, p.x, p.y, p.size * 1.3f, starRgb, p.alpha * twinkle);
                }
            }
        }

        if (lastEffect == MintgramAtmosphere.EFFECT_RAIN) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(AndroidUtilities.dp(1.1f));
            for (Ripple r : ripples) {
                if (!r.active) continue;
                r.radius += dt * AndroidUtilities.dp(34);
                r.alpha -= dt * 0.52f;
                if (r.alpha <= 0f || r.radius >= r.maxRadius) {
                    r.active = false;
                } else {
                    paint.setColor(0xFFA6D8FF);
                    paint.setAlpha((int) (r.alpha * 255));
                    canvas.save();
                    canvas.scale(1f, 0.34f, r.x, r.y);
                    canvas.drawCircle(r.x, r.y, r.radius, paint);
                    if (r.radius > AndroidUtilities.dp(5)) {
                        paint.setAlpha((int) (r.alpha * 130));
                        canvas.drawCircle(r.x, r.y, r.radius * 0.55f, paint);
                    }
                    canvas.restore();
                }
            }
        }

        if (lastEffect == MintgramAtmosphere.EFFECT_STARS) {
            if (meteorLife <= 0f && rnd.nextFloat() < 0.008f) {
                meteorX = rnd.nextFloat() * lastW * 0.75f;
                meteorY = rnd.nextFloat() * lastH * 0.35f;
                meteorVx = AndroidUtilities.dp(420);
                meteorVy = AndroidUtilities.dp(240);
                meteorLife = 1f;
            }
            if (meteorLife > 0f) {
                meteorX += meteorVx * dt;
                meteorY += meteorVy * dt;
                meteorLife -= dt * 1.5f;
                if (meteorLife > 0f) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    paint.setStrokeWidth(AndroidUtilities.dp(2.2f));
                    paint.setShader(new LinearGradient(meteorX - meteorVx * 0.09f, meteorY - meteorVy * 0.09f, meteorX, meteorY, 0x00FFFFFF, withAlpha(0xFFFFFF, meteorLife * 0.9f), Shader.TileMode.CLAMP));
                    canvas.drawLine(meteorX - meteorVx * 0.09f, meteorY - meteorVy * 0.09f, meteorX, meteorY, paint);
                    paint.setShader(null);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(0xFFFFFFFF);
                    paint.setAlpha((int) (meteorLife * 255));
                    canvas.drawCircle(meteorX, meteorY, AndroidUtilities.dp(2.2f), paint);
                }
            }
        }

        postInvalidateOnAnimation();
    }
}
