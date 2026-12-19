package com.vezir.tv;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Vezir TV - Merkezi Tema Yöneticisi (ThemeManager)
 * Kontrastı garanti edilmiş 5 hazır tema paleti sunar; kullanıcı arayüzü okunmaz hale getiremez.
 */
public class ThemeManager {

    public static final String PREF_THEME = "pref_ui_theme";
    public static final String THEME_BLUE = "blue";
    public static final String THEME_GREEN = "green";
    public static final String THEME_GOLD = "gold";
    public static final String THEME_RED = "red";
    public static final String THEME_OLED = "oled";

    public static class Palette {
        public final String id;
        public final int panelBg;
        public final int cardBg;
        public final int cardStroke;
        public final int accent;
        public final int accentLight;

        public Palette(String id, int panelBg, int cardBg, int cardStroke, int accent, int accentLight) {
            this.id = id;
            this.panelBg = panelBg;
            this.cardBg = cardBg;
            this.cardStroke = cardStroke;
            this.accent = accent;
            this.accentLight = accentLight;
        }
    }

    public static final Palette[] PALETTES = new Palette[] {
            new Palette(THEME_BLUE,  Color.parseColor("#F00B1120"), Color.parseColor("#D9111827"), Color.parseColor("#334155"), Color.parseColor("#2563EB"), Color.parseColor("#60A5FA")),
            new Palette(THEME_GREEN, Color.parseColor("#F0051F14"), Color.parseColor("#D90A2E1F"), Color.parseColor("#10B981"), Color.parseColor("#059669"), Color.parseColor("#34D399")),
            new Palette(THEME_GOLD,  Color.parseColor("#F0181205"), Color.parseColor("#D9241B08"), Color.parseColor("#B45309"), Color.parseColor("#D97706"), Color.parseColor("#FBBF24")),
            new Palette(THEME_RED,   Color.parseColor("#F01F0909"), Color.parseColor("#D92D1111"), Color.parseColor("#991B1B"), Color.parseColor("#DC2626"), Color.parseColor("#F87171")),
            new Palette(THEME_OLED,  Color.parseColor("#FF000000"), Color.parseColor("#FF0A0A0A"), Color.parseColor("#27272A"), Color.parseColor("#0891B2"), Color.parseColor("#22D3EE")),
    };

    private final Activity activity;
    private SelectorGroupHelper<String> themeGroup;
    private TextView tvThemeStatus;

    public ThemeManager(Activity activity) {
        this.activity = activity;
    }

    public static Palette getPalette(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(AppPreferences.PREFS_NAME, Context.MODE_PRIVATE);
        String id = sp.getString(PREF_THEME, THEME_BLUE);
        for (Palette p : PALETTES) {
            if (p.id.equals(id)) return p;
        }
        return PALETTES[0];
    }

    public static void saveTheme(Context ctx, String themeId) {
        SharedPreferences sp = ctx.getSharedPreferences(AppPreferences.PREFS_NAME, Context.MODE_PRIVATE);
        sp.edit().putString(PREF_THEME, themeId).apply();
    }

    public void initViews(View root, final View... panelViews) {
        if (root == null) return;
        tvThemeStatus = root.findViewById(R.id.tv_theme_status);

        Button bBlue = root.findViewById(R.id.btn_theme_blue);
        Button bGreen = root.findViewById(R.id.btn_theme_green);
        Button bGold = root.findViewById(R.id.btn_theme_gold);
        Button bRed = root.findViewById(R.id.btn_theme_red);
        Button bOled = root.findViewById(R.id.btn_theme_oled);

        themeGroup = new SelectorGroupHelper<String>()
                .setOnSelectedListener(new SelectorGroupHelper.OnSelectedListener<String>() {
                    @Override
                    public void onSelected(String val) {
                        saveTheme(activity, val);
                        applyTheme(panelViews);
                        updateStatus();
                        Toast.makeText(activity, activity.getString(R.string.theme_applied_toast, getThemeLabel(val)), Toast.LENGTH_SHORT).show();
                    }
                })
                .addOption(bBlue, THEME_BLUE, activity.getString(R.string.theme_blue))
                .addOption(bGreen, THEME_GREEN, activity.getString(R.string.theme_green))
                .addOption(bGold, THEME_GOLD, activity.getString(R.string.theme_gold))
                .addOption(bRed, THEME_RED, activity.getString(R.string.theme_red))
                .addOption(bOled, THEME_OLED, activity.getString(R.string.theme_oled));

        updateStatus();
        applyTheme(panelViews);
    }

    public void applyTheme(View... panelViews) {
        Palette p = getPalette(activity);
        if (panelViews == null) return;
        for (View v : panelViews) {
            if (v == null) continue;
            v.setBackgroundColor(p.panelBg);
        }
    }

    private void updateStatus() {
        Palette p = getPalette(activity);
        if (themeGroup != null) {
            themeGroup.updateSelection(p.id);
        }
        if (tvThemeStatus != null) {
            tvThemeStatus.setText("● " + getThemeLabel(p.id));
            tvThemeStatus.setTextColor(p.accentLight);
        }
    }

    private String getThemeLabel(String id) {
        if (THEME_GREEN.equals(id)) return activity.getString(R.string.theme_green);
        if (THEME_GOLD.equals(id)) return activity.getString(R.string.theme_gold);
        if (THEME_RED.equals(id)) return activity.getString(R.string.theme_red);
        if (THEME_OLED.equals(id)) return activity.getString(R.string.theme_oled);
        return activity.getString(R.string.theme_blue);
    }
}
