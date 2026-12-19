package com.vezir.tv;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

/**
 * VezirTV - TV Kumandası ve D-Pad Giriş Yöneticisi (TvInputController)
 * Android TV kumandası, D-Pad yön tuşları, renkli tuşlar (Kırmızı, Yeşil, Sarı, Mavi),
 * sayı tuşları (0-9 kanal zıplama tamponu) ve medya tuşlarını tek merkezden yönetir (DRY).
 */
public class TvInputController {

    public interface TvInputListener {
        void onTogglePlayPause();
        void onToggleAspectRatio();
        void onToggleFavorite();
        void onNextChannel();
        void onPrevChannel();
        void onJumpChannels(int delta);
        void onChannelNumberEntered(int channelNumber);
        void onShowOsd();
        void onHideOsd();
        boolean isOsdVisible();
        void onOpenDrawer();
        void onOpenEpgDrawer();
        void onOpenSettings();
        void onOpenQuickQuality();
        void onShowExitDialog();
        void onToggleChannelSettingAt(int position);
        void onSelectAndPlayChannelFromDrawer(int position);
    }

    private final Activity activity;
    private final PanelManager panelManager;
    private final TvInputListener listener;
    private final TextView tvStatus;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private String numKeyBuffer = "";

    private final Runnable jumpChannelRunnable = new Runnable() {
        @Override
        public void run() {
            if (numKeyBuffer.isEmpty()) return;
            try {
                int targetNum = Integer.parseInt(numKeyBuffer);
                numKeyBuffer = "";
                if (tvStatus != null) {
                    tvStatus.setVisibility(View.GONE);
                }
                if (listener != null) {
                    listener.onChannelNumberEntered(targetNum);
                }
            } catch (NumberFormatException ignored) {
                numKeyBuffer = "";
            }
        }
    };

    public TvInputController(Activity activity, PanelManager panelManager, TextView tvStatus, TvInputListener listener) {
        this.activity = activity;
        this.panelManager = panelManager;
        this.tvStatus = tvStatus;
        this.listener = listener;
    }

    public boolean handleKeyDown(int keyCode, KeyEvent event, ListView lvChannels, ListView lvSettingsChannels) {
        int activePanel = panelManager != null ? panelManager.getActivePanel() : PanelManager.PANEL_NONE;

        // 1. Çıkış Diyaloğu Açıkken:
        if (activePanel == PanelManager.PANEL_EXIT_DIALOG) {
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                panelManager.closePanel(PanelManager.PANEL_EXIT_DIALOG);
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_M) {
                panelManager.closePanel(PanelManager.PANEL_EXIT_DIALOG);
                if (listener != null) listener.onOpenSettings();
                return true;
            }
            return false;
        }

        // 2. Medya Oynat / Duraklat Tuşları:
        if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
            keyCode == KeyEvent.KEYCODE_MEDIA_PLAY ||
            keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE) {
            if (listener != null) listener.onTogglePlayPause();
            return true;
        }

        boolean isEnterKey = (keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                              keyCode == KeyEvent.KEYCODE_ENTER ||
                              keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER);

        // 3. Ayarlar Paneli Açıkken:
        if (activePanel == PanelManager.PANEL_SETTINGS) {
            if (isEnterKey) {
                View focused = activity.getCurrentFocus();
                if (!(focused instanceof Button)) {
                    int pos = getSelectedOrFocusedPosition(lvSettingsChannels);
                    if (pos >= 0 && listener != null) {
                        listener.onToggleChannelSettingAt(pos);
                        return true;
                    }
                }
            }
            if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_M) {
                panelManager.closePanel(PanelManager.PANEL_SETTINGS);
                return true;
            }
            return false;
        }

        // 4. Hızlı Kalite Paneli Açıkken:
        if (activePanel == PanelManager.PANEL_QUICK_QUALITY) {
            if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_PROG_GREEN || keyCode == KeyEvent.KEYCODE_G) {
                panelManager.closePanel(PanelManager.PANEL_QUICK_QUALITY);
                return true;
            }
            return false;
        }

        // 5. Kanal Listesi Çekmecesi Açıkken:
        if (activePanel == PanelManager.PANEL_DRAWER) {
            if (isEnterKey) {
                View focused = activity.getCurrentFocus();
                if (!(focused instanceof Button)) {
                    int pos = getSelectedOrFocusedPosition(lvChannels);
                    if (pos >= 0 && listener != null) {
                        listener.onSelectAndPlayChannelFromDrawer(pos);
                        panelManager.closePanel(PanelManager.PANEL_DRAWER);
                        return true;
                    }
                }
            }
            if (keyCode == KeyEvent.KEYCODE_PROG_YELLOW || keyCode == KeyEvent.KEYCODE_Y || keyCode == KeyEvent.KEYCODE_F) {
                if (listener != null) {
                    listener.onToggleFavorite();
                    return true;
                }
            }
            if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_M) {
                panelManager.closePanel(PanelManager.PANEL_DRAWER);
                if (listener != null) listener.onOpenSettings();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                panelManager.closePanel(PanelManager.PANEL_DRAWER);
                return true;
            }
            return false;
        }

        // 6. EPG Çekmecesi Açıkken:
        if (activePanel == PanelManager.PANEL_EPG_DRAWER) {
            if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                panelManager.closePanel(PanelManager.PANEL_EPG_DRAWER);
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_M) {
                panelManager.closePanel(PanelManager.PANEL_EPG_DRAWER);
                if (listener != null) listener.onOpenSettings();
                return true;
            }
            return false;
        }

        // 7. Canlı Yayın İzlenirken Normal Kumanda Kontrolleri:
        if (isEnterKey) {
            if (listener != null) {
                if (listener.isOsdVisible()) {
                    listener.onOpenDrawer();
                } else {
                    listener.onShowOsd();
                }
            }
            return true;
        }

        // Yeşil Tuş (Hızlı Kalite)
        if (keyCode == KeyEvent.KEYCODE_PROG_GREEN || keyCode == KeyEvent.KEYCODE_G) {
            if (listener != null) listener.onOpenQuickQuality();
            return true;
        }

        // Sarı Tuş (Favori Ekle / Çıkar)
        if (keyCode == KeyEvent.KEYCODE_PROG_YELLOW || keyCode == KeyEvent.KEYCODE_Y || keyCode == KeyEvent.KEYCODE_F) {
            if (listener != null) listener.onToggleFavorite();
            return true;
        }

        // Mavi Tuş (En/Boy Oranı: Tam Ekran / 16:9)
        if (keyCode == KeyEvent.KEYCODE_PROG_BLUE || keyCode == KeyEvent.KEYCODE_B) {
            if (listener != null) listener.onToggleAspectRatio();
            return true;
        }

        // Menü Tuşu (Ayarlar)
        if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_M) {
            if (listener != null) listener.onOpenSettings();
            return true;
        }

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                if (listener != null) listener.onNextChannel();
                return true;

            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (listener != null) listener.onPrevChannel();
                return true;

            case KeyEvent.KEYCODE_CHANNEL_UP:
            case KeyEvent.KEYCODE_PAGE_UP:
                if (listener != null) listener.onJumpChannels(5);
                return true;

            case KeyEvent.KEYCODE_CHANNEL_DOWN:
            case KeyEvent.KEYCODE_PAGE_DOWN:
                if (listener != null) listener.onJumpChannels(-5);
                return true;

            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_INFO:
                if (listener != null) {
                    if (listener.isOsdVisible()) {
                        listener.onOpenEpgDrawer();
                    } else {
                        listener.onShowOsd();
                    }
                }
                return true;

            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (listener != null) listener.onOpenDrawer();
                return true;

            case KeyEvent.KEYCODE_BACK:
                if (listener != null) {
                    if (listener.isOsdVisible()) {
                        listener.onHideOsd();
                        return true;
                    }
                    listener.onShowExitDialog();
                }
                return true;

            default:
                if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
                    int digit = keyCode - KeyEvent.KEYCODE_0;
                    numKeyBuffer += digit;
                    if (tvStatus != null) {
                        tvStatus.setText(activity.getString(R.string.ch_num_prefix, numKeyBuffer));
                        tvStatus.setVisibility(View.VISIBLE);
                    }
                    handler.removeCallbacks(jumpChannelRunnable);
                    handler.postDelayed(jumpChannelRunnable, 1200);
                    return true;
                }
                break;
        }

        return false;
    }

    private int getSelectedOrFocusedPosition(ListView lv) {
        if (lv == null) return -1;
        int pos = lv.getSelectedItemPosition();
        if (pos < 0) {
            View focusedChild = lv.getFocusedChild();
            if (focusedChild != null) {
                pos = lv.getPositionForView(focusedChild);
            }
        }
        return pos;
    }

    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
    }
}
