package com.vezir.tv;

import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

/**
 * VezirTV - Merkezi Arayüz Ölçekleme Yardımcısı (UI Scale Helper)
 * Metin boyutları, buton boyutları ve panel genişlik hesaplamalarındaki kod tekrarlarını önler (DRY).
 */
public final class UiScaleHelper {

    private UiScaleHelper() {}

    /**
     * TextView veya türevinin yazı boyutunu ölçek faktörüne göre ayarlar.
     */
    public static void scaleText(TextView tv, float baseSp, float scale) {
        if (tv != null) {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.round(baseSp * scale));
        }
    }

    /**
     * Birden fazla TextView bileşeninin yazı boyutunu tek seferde ayarlar.
     */
    public static void scaleTexts(float baseSp, float scale, TextView... textViews) {
        if (textViews == null) return;
        int size = Math.round(baseSp * scale);
        for (TextView tv : textViews) {
            if (tv != null) {
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
            }
        }
    }

    /**
     * Buton yazı boyutunu min/max sınırları dahilinde ölçeklendirir.
     */
    public static void scaleButtons(float scale, int minSp, int maxSp, float baseSp, Button... buttons) {
        if (buttons == null) return;
        int btnFontSz = Math.max(minSp, Math.min(maxSp, Math.round(baseSp * scale)));
        for (Button b : buttons) {
            if (b != null) {
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, btnFontSz);
            }
        }
    }

    /**
     * Yan çekmece ve ayarlar panellerinin genişliğini ekran oranına ve ölçeğe göre dinamik boyutlandırır.
     */
    public static void scalePanelWidth(View view, int baseWidthDp, int minWidthDp, float maxScreenRatio,
                                       float scale, float density, int screenWidth) {
        if (view == null) return;
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp != null) {
            int newWidth = (int) (baseWidthDp * scale * density);
            int maxWidth = (int) (screenWidth * maxScreenRatio);
            int minWidth = (int) (minWidthDp * density);
            if (newWidth > maxWidth && maxWidth > 0) newWidth = maxWidth;
            if (newWidth < minWidth && minWidth > 0) newWidth = minWidth;
            lp.width = newWidth;
            view.setLayoutParams(lp);
        }
    }

    /**
     * Verilen dp değerini ölçek ve yoğunlukla piksele dönüştürür.
     */
    public static int scaleDp(int baseDp, float scale, float density) {
        return (int) (baseDp * scale * density);
    }
}
