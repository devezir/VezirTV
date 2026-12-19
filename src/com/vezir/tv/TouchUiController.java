package com.vezir.tv;

import android.app.Activity;
import android.graphics.Color;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

/**
 * VezirTV - Dokunmatik Kontroller ve Jest Yöneticisi (TouchUiController)
 * Ekran dokunmatik barı, ses/kanal swipe jestleri, tek/çift tıklama ve yan ok butonlarını yönetir (DRY).
 */
public class TouchUiController {

    public interface TouchUiListener {
        void onToggleOverlay();
        void onToggleAspectRatio();
        void onToggleFavorite();
        void onTogglePlayPause();
        void onNextChannel();
        void onPrevChannel();
        void onOpenDrawer();
        void onCloseDrawer();
        void onOpenEpgDrawer();
        void onCloseEpgDrawer();
        void onOpenSettings();
        void onCloseSettings();
        void onOpenQuickQuality();
        void onCloseQuickQuality();
        void onShowExitDialog();
        void onEnterPip();
        void onResetOsdTimer();
        boolean isDrawerOpen();
        boolean isSettingsOpen();
        boolean isQuickQualityOpen();
        boolean isEpgDrawerOpen();
    }

    private final Activity activity;
    private final PanelManager panelManager;
    private final TouchUiListener listener;

    private View viewScrim;
    private View layoutTouchActions;
    private View layoutOsd;
    private View layoutOsdEpg;
    private Button btnTouchQuality;
    private Button btnTouchAspect;
    private Button btnTouchPip;
    private Button btnTouchSettings;
    private Button btnTouchExit;
    private Button btnTouchEpg;
    private TextView btnTouchPrev;
    private TextView btnTouchNext;
    private View btnTouchPlayPause;
    private TextView tvPlayPauseIcon;

    private GestureDetector gestureDetector;
    private boolean isTouchDevice = false;

    public TouchUiController(Activity activity, PanelManager panelManager, TouchUiListener listener) {
        this.activity = activity;
        this.panelManager = panelManager;
        this.listener = listener;
        setupGestureDetector();
    }

    public void initViews(View root, View surfaceView, View layoutOverlay) {
        if (root == null) return;

        viewScrim = root.findViewById(R.id.view_scrim);
        layoutTouchActions = root.findViewById(R.id.layout_touch_actions);
        layoutOsd = root.findViewById(R.id.layout_osd);
        layoutOsdEpg = root.findViewById(R.id.layout_osd_epg);

        btnTouchQuality = root.findViewById(R.id.btn_touch_quality);
        btnTouchAspect = root.findViewById(R.id.btn_touch_aspect);
        btnTouchPip = root.findViewById(R.id.btn_touch_pip);
        btnTouchSettings = root.findViewById(R.id.btn_touch_settings);
        btnTouchExit = root.findViewById(R.id.btn_touch_exit);
        btnTouchEpg = root.findViewById(R.id.btn_touch_epg);

        btnTouchPrev = root.findViewById(R.id.btn_touch_prev);
        btnTouchNext = root.findViewById(R.id.btn_touch_next);
        btnTouchPlayPause = root.findViewById(R.id.btn_touch_play_pause);
        tvPlayPauseIcon = root.findViewById(R.id.tv_play_pause_icon);

        setupTouchListeners(surfaceView, layoutOverlay);
    }

    private void setupGestureDetector() {
        final float density = activity.getResources().getDisplayMetrics().density;
        final int swipeThreshold = (int) (50 * density);
        final int swipeVelocityThreshold = (int) (80 * density);

        gestureDetector = new GestureDetector(activity, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                if (!isTouchDevice) {
                    isTouchDevice = true;
                    updateTouchUiVisibility();
                }
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (listener != null) {
                    listener.onToggleOverlay();
                }
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (listener != null && !listener.isDrawerOpen() && !listener.isSettingsOpen() && !listener.isQuickQualityOpen()) {
                    listener.onToggleAspectRatio();
                    return true;
                }
                return false;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null || listener == null) return false;
                float diffX = e2.getX() - e1.getX();
                float diffY = e2.getY() - e1.getY();

                // Yatay kaydırma
                if (Math.abs(diffX) > Math.abs(diffY)) {
                    if (Math.abs(diffX) > swipeThreshold && Math.abs(velocityX) > swipeVelocityThreshold) {
                        if (diffX > 0) {
                            if (listener.isEpgDrawerOpen()) {
                                listener.onCloseEpgDrawer();
                                return true;
                            } else if (!listener.isDrawerOpen() && !listener.isSettingsOpen() && !listener.isQuickQualityOpen()) {
                                listener.onOpenDrawer();
                                return true;
                            }
                        } else {
                            if (listener.isDrawerOpen()) {
                                listener.onCloseDrawer();
                                return true;
                            } else if (listener.isSettingsOpen()) {
                                listener.onCloseSettings();
                                return true;
                            } else if (listener.isQuickQualityOpen()) {
                                listener.onCloseQuickQuality();
                                return true;
                            } else if (!listener.isEpgDrawerOpen()) {
                                listener.onOpenEpgDrawer();
                                return true;
                            }
                        }
                    }
                } else {
                    // Dikey kaydırma
                    if (Math.abs(diffY) > swipeThreshold && Math.abs(velocityY) > swipeVelocityThreshold) {
                        if (!listener.isDrawerOpen() && !listener.isSettingsOpen() && !listener.isQuickQualityOpen() && !listener.isEpgDrawerOpen()) {
                            if (diffY < 0) {
                                listener.onNextChannel();
                            } else {
                                listener.onPrevChannel();
                            }
                            return true;
                        }
                    }
                }
                return false;
            }
        });
    }

    private void setupTouchListeners(View surfaceView, View layoutOverlay) {
        View.OnTouchListener gestureTouchListener = new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (!isTouchDevice) {
                    isTouchDevice = true;
                    updateTouchUiVisibility();
                }
                return gestureDetector.onTouchEvent(event);
            }
        };

        if (surfaceView != null) surfaceView.setOnTouchListener(gestureTouchListener);
        if (layoutOverlay != null) layoutOverlay.setOnTouchListener(gestureTouchListener);

        if (layoutOsd != null) {
            layoutOsd.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onOpenDrawer();
                }
            });
        }

        if (btnTouchQuality != null) {
            btnTouchQuality.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onOpenQuickQuality();
                }
            });
        }
        if (btnTouchAspect != null) {
            btnTouchAspect.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onToggleAspectRatio();
                        listener.onResetOsdTimer();
                    }
                }
            });
        }
        if (btnTouchPip != null) {
            btnTouchPip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onEnterPip();
                }
            });
        }
        if (btnTouchSettings != null) {
            btnTouchSettings.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onOpenSettings();
                }
            });
        }
        if (btnTouchExit != null) {
            btnTouchExit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onShowExitDialog();
                }
            });
        }
        if (btnTouchEpg != null) {
            btnTouchEpg.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onOpenEpgDrawer();
                }
            });
        }
        if (layoutOsdEpg != null) {
            layoutOsdEpg.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onOpenEpgDrawer();
                }
            });
        }
        if (btnTouchPrev != null) {
            btnTouchPrev.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onPrevChannel();
                }
            });
        }
        if (btnTouchNext != null) {
            btnTouchNext.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onNextChannel();
                }
            });
        }
        if (btnTouchPlayPause != null) {
            btnTouchPlayPause.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onTogglePlayPause();
                }
            });
        }
    }

    public void updateTouchUiVisibility() {
        int vis = isTouchDevice ? View.VISIBLE : View.GONE;
        if (layoutTouchActions != null) layoutTouchActions.setVisibility(vis);
        if (btnTouchPrev != null) btnTouchPrev.setVisibility(vis);
        if (btnTouchNext != null) btnTouchNext.setVisibility(vis);
        if (btnTouchPlayPause != null) btnTouchPlayPause.setVisibility(vis);
    }

    public void updatePlayPauseIcon(boolean isPaused) {
        if (tvPlayPauseIcon != null) {
            tvPlayPauseIcon.setText(isPaused ? "▶" : "⏸");
        }
    }

    public boolean onTouchEvent(MotionEvent event) {
        if (!isTouchDevice) {
            isTouchDevice = true;
            updateTouchUiVisibility();
        }
        return gestureDetector != null && gestureDetector.onTouchEvent(event);
    }

    public boolean isTouchDevice() {
        return isTouchDevice;
    }
}
