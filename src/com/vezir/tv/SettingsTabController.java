package com.vezir.tv;

import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;

/**
 * VezirTV - Ayarlar Menüsü Sekme Yöneticisi (Settings Tab Controller)
 * 9 sekmeli ayarlar menüsünün butonlarını, içerik panellerini ve yatay kaydırma animasyonunu tek merkezden yönetir (DRY).
 */
public class SettingsTabController {

    public interface OnTabSelectedListener {
        void onTabSelected(int index);
    }

    private final HorizontalScrollView hsvSettingsTabs;
    private final Button[] tabButtons;
    private final View[] tabContents;
    private final OnTabSelectedListener listener;
    private int currentTabIndex = 0;

    public SettingsTabController(View root, OnTabSelectedListener listener) {
        this.listener = listener;
        this.hsvSettingsTabs = root.findViewById(R.id.hsv_settings_tabs);

        Button btnTabChannels = root.findViewById(R.id.btn_tab_channels);
        Button btnTabQuality = root.findViewById(R.id.btn_tab_quality);
        Button btnTabScale = root.findViewById(R.id.btn_tab_scale);
        Button btnTabSleep = root.findViewById(R.id.btn_tab_sleep);
        Button btnTabAudio = root.findViewById(R.id.btn_tab_audio);
        Button btnTabNetwork = root.findViewById(R.id.btn_tab_network);
        Button btnTabEpg = root.findViewById(R.id.btn_tab_epg);
        Button btnTabBackup = root.findViewById(R.id.btn_tab_backup);
        Button btnTabAbout = root.findViewById(R.id.btn_tab_about);

        View contentChannels = root.findViewById(R.id.tab_content_channels);
        View contentQuality = root.findViewById(R.id.tab_content_quality);
        View contentScale = root.findViewById(R.id.tab_content_scale);
        View contentSleep = root.findViewById(R.id.tab_content_sleep);
        View contentAudio = root.findViewById(R.id.tab_content_audio);
        View contentNetwork = root.findViewById(R.id.tab_content_network);
        View contentEpg = root.findViewById(R.id.tab_content_epg);
        View contentBackup = root.findViewById(R.id.tab_content_backup);
        View contentAbout = root.findViewById(R.id.tab_content_about);

        this.tabButtons = new Button[] {
            btnTabChannels, btnTabQuality, btnTabScale, btnTabSleep,
            btnTabAudio, btnTabNetwork, btnTabEpg, btnTabBackup, btnTabAbout
        };

        this.tabContents = new View[] {
            contentChannels, contentQuality, contentScale, contentSleep,
            contentAudio, contentNetwork, contentEpg, contentBackup, contentAbout
        };

        setupTabListeners();
    }

    private void setupTabListeners() {
        for (int i = 0; i < tabButtons.length; i++) {
            final int tabIndex = i;
            Button b = tabButtons[i];
            if (b != null) {
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        selectTab(tabIndex);
                    }
                });
                b.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                    @Override
                    public void onFocusChange(final View v, boolean hasFocus) {
                        if (hasFocus && hsvSettingsTabs != null) {
                            hsvSettingsTabs.post(new Runnable() {
                                @Override
                                public void run() {
                                    int scrollX = (v.getLeft() - (hsvSettingsTabs.getWidth() / 2)) + (v.getWidth() / 2);
                                    hsvSettingsTabs.smoothScrollTo(Math.max(0, scrollX), 0);
                                }
                            });
                        }
                    }
                });
            }
        }
    }

    public void selectTab(int index) {
        if (index < 0 || index >= tabButtons.length) return;
        currentTabIndex = index;

        for (int i = 0; i < tabButtons.length; i++) {
            Button b = tabButtons[i];
            View c = tabContents[i];
            if (b == null || c == null) continue;

            if (i == index) {
                c.setVisibility(View.VISIBLE);
                b.setTextColor(Color.WHITE);
                b.setTypeface(null, Typeface.BOLD);
            } else {
                c.setVisibility(View.GONE);
                b.setTextColor(AppColors.TEXT_MUTED);
                b.setTypeface(null, Typeface.NORMAL);
            }
        }

        if (listener != null) {
            listener.onTabSelected(index);
        }

        final View activeTab = tabButtons[index];
        if (hsvSettingsTabs != null && activeTab != null) {
            hsvSettingsTabs.post(new Runnable() {
                @Override
                public void run() {
                    int scrollX = (activeTab.getLeft() - (hsvSettingsTabs.getWidth() / 2)) + (activeTab.getWidth() / 2);
                    hsvSettingsTabs.smoothScrollTo(Math.max(0, scrollX), 0);
                }
            });
        }
    }

    public void applyFontScale(float scale) {
        int tabFontSz = Math.max(9, Math.min(15, Math.round(12 * scale)));
        for (Button b : tabButtons) {
            if (b != null) b.setTextSize(TypedValue.COMPLEX_UNIT_SP, tabFontSz);
        }
    }

    public int getCurrentTabIndex() {
        return currentTabIndex;
    }

    public Button getTabButton(int index) {
        if (index >= 0 && index < tabButtons.length) {
            return tabButtons[index];
        }
        return null;
    }

    public View getTabContent(int index) {
        if (index >= 0 && index < tabContents.length) {
            return tabContents[index];
        }
        return null;
    }

    public void setTabButtonText(int index, String text) {
        Button b = getTabButton(index);
        if (b != null) {
            b.setText(text);
        }
    }
}
