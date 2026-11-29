package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MintgramAtmosphere {

    public static final int EFFECT_NONE = 0;
    public static final int EFFECT_RAIN = 1;
    public static final int EFFECT_SNOW = 2;
    public static final int EFFECT_LEAVES = 3;
    public static final int EFFECT_SMOKE = 4;
    public static final int EFFECT_FIREFLIES = 5;
    public static final int EFFECT_STARS = 6;
    public static final int EFFECT_SAKURA = 7;

    public static final int LIGHT_NONE = 0;
    public static final int LIGHT_MINT = 1;
    public static final int LIGHT_SUNSET = 2;
    public static final int LIGHT_NIGHT = 3;
    public static final int LIGHT_NEON = 4;
    public static final int LIGHT_GOLDEN = 5;
    public static final int LIGHT_AURORA = 6;
    public static final int LIGHT_CUSTOM = 7;

    private static final String PREFS = "mintgram_atmosphere";
    private static Runnable onUpdateListener;

    public static void setListener(Runnable listener) {
        onUpdateListener = listener;
    }

    public static void notifyChanged() {
        if (onUpdateListener != null) {
            AndroidUtilities.runOnUIThread(onUpdateListener);
        }
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int getEffect() {
        if (isAutoWeather()) {
            return prefs().getInt("weather_effect", EFFECT_NONE);
        }
        return prefs().getInt("effect", EFFECT_NONE);
    }

    public static void setEffect(int effect) {
        prefs().edit().putInt("effect", effect).apply();
        notifyChanged();
    }

    public static int getLighting() {
        return prefs().getInt("lighting", LIGHT_NONE);
    }

    public static void setLighting(int lighting) {
        prefs().edit().putInt("lighting", lighting).apply();
        notifyChanged();
    }

    public static float getLightingStrength() {
        return prefs().getFloat("lighting_strength", 0.55f);
    }

    public static void setLightingStrength(float strength) {
        prefs().edit().putFloat("lighting_strength", Math.max(0.15f, Math.min(1f, strength))).apply();
        notifyChanged();
    }

    public static String getCustomLightHex() {
        return prefs().getString("lighting_hex", "#43E6A0");
    }

    public static void setCustomLightHex(String hex) {
        prefs().edit().putString("lighting_hex", TextUtils.isEmpty(hex) ? "#43E6A0" : hex).apply();
        notifyChanged();
    }

    public static int getCustomLightColor() {
        try {
            String h = getCustomLightHex().trim();
            if (!h.startsWith("#")) h = "#" + h;
            return Color.parseColor(h);
        } catch (Throwable e) {
            return 0xFF43E6A0;
        }
    }

    public static int getIntensity() {
        return prefs().getInt("intensity", 1);
    }

    public static void setIntensity(int intensity) {
        prefs().edit().putInt("intensity", Math.max(0, Math.min(2, intensity))).apply();
        notifyChanged();
    }

    public static boolean isAutoWeather() {
        return prefs().getBoolean("auto_weather", false);
    }

    public static void setAutoWeather(boolean enabled) {
        prefs().edit().putBoolean("auto_weather", enabled).apply();
        if (enabled) {
            fetchWeatherAsync(null);
        } else {
            notifyChanged();
        }
    }

    public static String getWeatherSummary() {
        return prefs().getString("weather_summary", "Не определена");
    }

    public static String getEffectName(int effect) {
        switch (effect) {
            case EFFECT_RAIN: return "Дождь";
            case EFFECT_SNOW: return "Снег";
            case EFFECT_LEAVES: return "Листья";
            case EFFECT_SMOKE: return "Дым / Туман";
            case EFFECT_FIREFLIES: return "Светлячки";
            case EFFECT_STARS: return "Звёзды";
            case EFFECT_SAKURA: return "Сакура";
            default: return "Выкл";
        }
    }

    public static String getLightingName(int lighting) {
        switch (lighting) {
            case LIGHT_MINT: return "Мятное сияние";
            case LIGHT_SUNSET: return "Тёплый закат";
            case LIGHT_NIGHT: return "Холодная ночь";
            case LIGHT_NEON: return "Неон / Киберпанк";
            case LIGHT_GOLDEN: return "Золотой час";
            case LIGHT_AURORA: return "Северное сияние";
            case LIGHT_CUSTOM: return "Свой цвет (" + getCustomLightHex() + ")";
            default: return "Выкл";
        }
    }

    public static String getLightingStrengthName() {
        float s = getLightingStrength();
        if (s < 0.38f) return "Мягкое (" + Math.round(s * 100) + "%)";
        if (s > 0.72f) return "Насыщенное (" + Math.round(s * 100) + "%)";
        return "Комфортное (" + Math.round(s * 100) + "%)";
    }

    public static String getIntensityName(int intensity) {
        switch (intensity) {
            case 0: return "Лёгкая";
            case 2: return "Сильная";
            default: return "Средняя";
        }
    }

    public static void init() {
        if (isAutoWeather()) {
            long last = prefs().getLong("last_weather_fetch", 0);
            if (System.currentTimeMillis() - last > 30 * 60 * 1000L) {
                fetchWeatherAsync(null);
            }
        }
    }

    public static void fetchWeatherAsync(Runnable onDone) {
        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL("https://wttr.in/?format=j1");
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(12000);
                conn.setRequestProperty("User-Agent", "Mintgram");
                if (conn.getResponseCode() == 200) {
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            sb.append(line);
                        }
                    }
                    JSONObject root = new JSONObject(sb.toString());
                    JSONArray condArr = root.optJSONArray("current_condition");
                    if (condArr != null && condArr.length() > 0) {
                        JSONObject cond = condArr.getJSONObject(0);
                        int code = Integer.parseInt(cond.optString("weatherCode", "113"));
                        String tempC = cond.optString("temp_C", "?");
                        String desc = "";
                        JSONArray descArr = cond.optJSONArray("weatherDesc");
                        if (descArr != null && descArr.length() > 0) {
                            desc = descArr.getJSONObject(0).optString("value", "");
                        }
                        int mapped = mapWeatherCode(code);
                        String summary = tempC + "°C" + (TextUtils.isEmpty(desc) ? "" : " • " + desc) + " (" + getEffectName(mapped) + ")";
                        prefs().edit()
                                .putInt("weather_effect", mapped)
                                .putString("weather_summary", summary)
                                .putLong("last_weather_fetch", System.currentTimeMillis())
                                .apply();
                        notifyChanged();
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
                if (onDone != null) {
                    AndroidUtilities.runOnUIThread(onDone);
                }
            }
        });
    }

    private static int mapWeatherCode(int code) {
        if (code == 143 || code == 248 || code == 260) {
            return EFFECT_SMOKE;
        }
        if ((code >= 176 && code <= 200) || (code >= 263 && code <= 314) || (code >= 353 && code <= 359) || code == 386 || code == 389) {
            return EFFECT_RAIN;
        }
        if (code == 179 || code == 182 || code == 185 || (code >= 227 && code <= 230) || (code >= 317 && code <= 338) || (code >= 362 && code <= 377) || code == 392 || code == 395) {
            return EFFECT_SNOW;
        }
        if (code == 116 || code == 119 || code == 122) {
            return EFFECT_LEAVES;
        }
        return EFFECT_FIREFLIES;
    }
}
