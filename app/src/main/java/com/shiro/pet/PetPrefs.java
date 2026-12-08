package com.shiro.pet;

import android.content.Context;
import android.content.SharedPreferences;

public class PetPrefs {
    private static final String PREF = "shiro_pet_prefs";

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static boolean isOverlayWanted(Context ctx) {
        return sp(ctx).getBoolean("overlay_wanted", true);
    }

    public static void setOverlayWanted(Context ctx, boolean v) {
        sp(ctx).edit().putBoolean("overlay_wanted", v).apply();
    }

    public static boolean isAutoStart(Context ctx) {
        return sp(ctx).getBoolean("auto_start", true);
    }

    public static void setAutoStart(Context ctx, boolean v) {
        sp(ctx).edit().putBoolean("auto_start", v).apply();
    }

    public static int getSizePercent(Context ctx) {
        return Math.max(0, Math.min(100, sp(ctx).getInt("size_percent", 50)));
    }

    public static void setSizePercent(Context ctx, int pct) {
        sp(ctx).edit().putInt("size_percent", Math.max(0, Math.min(100, pct))).apply();
    }

    public static String getTheme(Context ctx) {
        return sp(ctx).getString("pet_theme", "tv");
    }

    public static void setTheme(Context ctx, String theme) {
        sp(ctx).edit().putString("pet_theme", "crayon".equals(theme) ? "crayon" : "tv").apply();
    }

    public static boolean isSoundEnabled(Context ctx) {
        return sp(ctx).getBoolean("sound_enabled", true);
    }

    public static void setSoundEnabled(Context ctx, boolean v) {
        sp(ctx).edit().putBoolean("sound_enabled", v).apply();
    }

    public static boolean isMaskOn(Context ctx) {
        return sp(ctx).getBoolean("mask_on", false);
    }

    public static void setMaskOn(Context ctx, boolean v) {
        sp(ctx).edit().putBoolean("mask_on", v).apply();
    }

    public static boolean isCrownOn(Context ctx) {
        return sp(ctx).getBoolean("crown_on", false);
    }

    public static void setCrownOn(Context ctx, boolean v) {
        sp(ctx).edit().putBoolean("crown_on", v).apply();
    }

    public static boolean isWeChatEnabled(Context ctx) {
        return sp(ctx).getBoolean("notify_wechat", true);
    }

    public static void setWeChatEnabled(Context ctx, boolean v) {
        sp(ctx).edit().putBoolean("notify_wechat", v).apply();
    }

    public static boolean isQQEnabled(Context ctx) {
        return sp(ctx).getBoolean("notify_qq", true);
    }

    public static void setQQEnabled(Context ctx, boolean v) {
        sp(ctx).edit().putBoolean("notify_qq", v).apply();
    }

    public static boolean isMailEnabled(Context ctx) {
        return sp(ctx).getBoolean("notify_mail", true);
    }

    public static void setMailEnabled(Context ctx, boolean v) {
        sp(ctx).edit().putBoolean("notify_mail", v).apply();
    }

    public static String getSpecialCareNames(Context ctx) {
        return sp(ctx).getString("special_care", "");
    }

    public static void setSpecialCareNames(Context ctx, String names) {
        sp(ctx).edit().putString("special_care", names == null ? "" : names.trim()).apply();
    }

    public static int getPosX(Context ctx, int defVal) {
        return sp(ctx).getInt("pos_x", defVal);
    }

    public static int getPosY(Context ctx, int defVal) {
        return sp(ctx).getInt("pos_y", defVal);
    }

    public static void savePos(Context ctx, int x, int y) {
        sp(ctx).edit().putInt("pos_x", x).putInt("pos_y", y).apply();
    }

    public static String getWeatherCityName(Context ctx) {
        return sp(ctx).getString("weather_city_name", "");
    }

    public static double getWeatherLat(Context ctx) {
        return Double.longBitsToDouble(sp(ctx).getLong("weather_lat", Double.doubleToRawLongBits(Double.NaN)));
    }

    public static double getWeatherLon(Context ctx) {
        return Double.longBitsToDouble(sp(ctx).getLong("weather_lon", Double.doubleToRawLongBits(Double.NaN)));
    }

    public static void saveWeatherCity(Context ctx, String name, double lat, double lon) {
        if (name == null || name.isEmpty() || Double.isNaN(lat) || Double.isNaN(lon)) {
            sp(ctx).edit()
                .remove("weather_city_name")
                .remove("weather_lat")
                .remove("weather_lon")
                .apply();
        } else {
            sp(ctx).edit()
                .putString("weather_city_name", name)
                .putLong("weather_lat", Double.doubleToRawLongBits(lat))
                .putLong("weather_lon", Double.doubleToRawLongBits(lon))
                .apply();
        }
    }
}
