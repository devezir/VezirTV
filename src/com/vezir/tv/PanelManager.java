package com.vezir.tv;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.inputmethod.InputMethodManager;

/**
 * VezirTV - Merkezi Panel ve Çekmece Yöneticisi (Panel Manager)
 * 5 ana panelin (Kanal Çekmecesi, EPG Çekmecesi, Ayarlar, Hızlı Kalite, Çıkış Diyaloğu)
 * açılma, kapanma, karartma (Scrim) ve odak durumlarını tek merkezden yönetir (DRY).
 */
public class PanelManager {

    public static final int PANEL_NONE = 0;
    public static final int PANEL_DRAWER = 1;
    public static final int PANEL_SETTINGS = 2;
    public static final int PANEL_QUICK_QUALITY = 3;
    public static final int PANEL_EPG_DRAWER = 4;
    public static final int PANEL_EXIT_DIALOG = 5;

    public interface PanelListener {
        void onPanelOpened(int panelId);
        void onPanelClosed(int panelId);
    }

    private final Activity activity;
    private final View viewScrim;
    private final View layoutOverlay;
    private final View surfaceView;
    private PanelListener listener;

    private View layoutDrawer;
    private View layoutSettings;
    private View layoutQuickQuality;
    private View layoutEpgDrawer;
    private View layoutExitDialog;

    private int activePanel = PANEL_NONE;

    public PanelManager(Activity activity, View viewScrim, View layoutOverlay, View surfaceView) {
        this.activity = activity;
        this.viewScrim = viewScrim;
        this.layoutOverlay = layoutOverlay;
        this.surfaceView = surfaceView;
    }

    public void registerPanels(View layoutDrawer, View layoutSettings, View layoutQuickQuality,
                               View layoutEpgDrawer, View layoutExitDialog) {
        this.layoutDrawer = layoutDrawer;
        this.layoutSettings = layoutSettings;
        this.layoutQuickQuality = layoutQuickQuality;
        this.layoutEpgDrawer = layoutEpgDrawer;
        this.layoutExitDialog = layoutExitDialog;
    }

    public void setPanelListener(PanelListener listener) {
        this.listener = listener;
    }

    public void openPanel(int panelId) {
        closeAllPanels(false);

        if (viewScrim != null) {
            viewScrim.setVisibility(View.VISIBLE);
        }
        if (layoutOverlay != null) {
            layoutOverlay.setVisibility(View.GONE);
        }

        View targetView = getPanelView(panelId);
        if (targetView != null) {
            targetView.setVisibility(View.VISIBLE);
        }

        activePanel = panelId;
        if (listener != null) {
            listener.onPanelOpened(panelId);
        }
    }

    public void closePanel(int panelId) {
        View targetView = getPanelView(panelId);
        if (targetView != null) {
            targetView.setVisibility(View.GONE);
        }

        if (activePanel == panelId) {
            activePanel = PANEL_NONE;
        }

        hideKeyboard();
        checkAndRestoreFocus();

        if (listener != null) {
            listener.onPanelClosed(panelId);
        }
    }

    public void closeAllPanels() {
        closeAllPanels(true);
    }

    public void closeAllPanels(boolean restoreFocus) {
        int previousPanel = activePanel;

        if (layoutDrawer != null) layoutDrawer.setVisibility(View.GONE);
        if (layoutSettings != null) layoutSettings.setVisibility(View.GONE);
        if (layoutQuickQuality != null) layoutQuickQuality.setVisibility(View.GONE);
        if (layoutEpgDrawer != null) layoutEpgDrawer.setVisibility(View.GONE);
        if (layoutExitDialog != null) layoutExitDialog.setVisibility(View.GONE);

        activePanel = PANEL_NONE;
        hideKeyboard();

        if (restoreFocus) {
            checkAndRestoreFocus();
        }

        if (previousPanel != PANEL_NONE && listener != null) {
            listener.onPanelClosed(previousPanel);
        }
    }

    public boolean isAnyPanelOpen() {
        return activePanel != PANEL_NONE;
    }

    public boolean isPanelOpen(int panelId) {
        return activePanel == panelId;
    }

    public int getActivePanel() {
        return activePanel;
    }

    private void checkAndRestoreFocus() {
        if (!isAnyPanelOpen()) {
            if (viewScrim != null) {
                viewScrim.setVisibility(View.GONE);
            }
            if (surfaceView != null) {
                surfaceView.requestFocus();
            }
        }
    }

    public void hideKeyboard() {
        try {
            View view = activity.getCurrentFocus();
            if (view != null) {
                InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
                }
            }
        } catch (Exception ignored) {}
    }

    public View getPanelView(int panelId) {
        switch (panelId) {
            case PANEL_DRAWER: return layoutDrawer;
            case PANEL_SETTINGS: return layoutSettings;
            case PANEL_QUICK_QUALITY: return layoutQuickQuality;
            case PANEL_EPG_DRAWER: return layoutEpgDrawer;
            case PANEL_EXIT_DIALOG: return layoutExitDialog;
            default: return null;
        }
    }
}
