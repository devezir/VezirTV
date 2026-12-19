package com.vezir.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PictureInPictureParams;
import android.app.UiModeManager;
import android.content.BroadcastReceiver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkInfo;
import android.net.NetworkRequest;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Rational;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.text.InputType;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity implements SurfaceHolder.Callback,
        MediaPlayer.OnPreparedListener, MediaPlayer.OnErrorListener,
        MediaPlayer.OnVideoSizeChangedListener, MediaPlayer.OnInfoListener {

    private UpdateManager updateManager;
    private ThemeManager themeManager;
    private BackupManager backupManager;
    private SleepTimerManager sleepTimerManager;
    private NetworkUiController networkUiController;
    private SettingsTabController settingsTabController;
    private PlayerController playerController;
    private PanelManager panelManager;
    private TvInputController tvInputController;
    private ChannelDrawerController channelDrawerController;
    private EpgDrawerController epgDrawerController;
    private TouchUiController touchUiController;
    private QualityController qualityController;

    private SurfaceView surfaceView;
    private SurfaceHolder surfaceHolder;
    private MediaPlayer mediaPlayer;

    private ProgressBar loadingSpinner;
    private TextView tvStatus;

    // Overlay & OSD Views
    private FrameLayout layoutOverlay;
    private LinearLayout layoutOsd;
    private TextView tvOsdNum;
    private TextView tvOsdName;
    private TextView tvOsdCat;
    private TextView tvOsdFav;
    private TextView tvOsdQuality;
    private TextView tvOsdTime;
    private TextView tvOsdHint;
    private TextView tvOsdNetworkMeter;

    // Mini EPG in OSD
    private LinearLayout layoutOsdEpg;
    private TextView tvEpgNowTime;
    private TextView tvEpgNowTitle;
    private ProgressBar pbEpgProgress;
    private TextView tvEpgRemaining;
    private LinearLayout layoutEpgNextRow;
    private TextView tvEpgNextTitle;

    // Audio-Only / Radio Mode Views
    private FrameLayout layoutAudioOnlyOverlay;
    private View cardAudioOnly;
    private TextView tvAudioOnlyChannelName;
    private TextView tvAudioOnlySavings;
    private boolean isAudioOnlyMode = false;

    // Touch & Scrim
    private View viewScrim;
    private Button btnSetQAuto, btnSetQ1080, btnSetQ720, btnSetQ480, btnSetQ360, btnSetQAudioOnly;

    // UI Scale Views & State (%60 - %200)
    private static final String KEY_UI_SCALE = "pref_ui_scale";
    private TextView tvScaleStatus;
    private Button btnScaleAuto;
    private Button btnScale60;
    private Button btnScale80;
    private Button btnScale100;
    private Button btnScale125;
    private Button btnScale150;
    private Button btnScale175;
    private Button btnScale200;
    private String currentUiScale = "auto";

    // OSD Timeout Views & State (2, 3, 5, 10, 0 = Süresiz)
    private static final String KEY_OSD_TIMEOUT = "pref_osd_timeout";
    private TextView tvOsdTimeoutStatus;
    private Button btnOsdTimeout2;
    private Button btnOsdTimeout3;
    private Button btnOsdTimeout5;
    private Button btnOsdTimeout10;
    private Button btnOsdTimeout0;
    private String currentOsdTimeout = "3";

    // Selectors
    private SelectorGroupHelper<String> uiScaleGroup;
    private SelectorGroupHelper<String> osdTimeoutGroup;

    // Background Audio Mode Views & State
    private static final String KEY_BG_AUDIO = "pref_bg_audio";
    private Button btnBgAudioToggle;
    private boolean isBackgroundAudioEnabled = false;
    private boolean isScreenOff = false;
    private BroadcastReceiver screenReceiver;

    // Play/Pause Touch Control (Option 2A)
    private View btnTouchPlayPause;
    private TextView tvPlayPauseIcon;
    private boolean isPaused = false;

    // Exit Confirmation Dialog (Option 1B)
    private View layoutExitDialog;
    private Button btnExitSettings;
    private Button btnExitCancel;
    private Button btnExitConfirm;
    private boolean isExitDialogOpen = false;

    // Drawer Views
    private LinearLayout layoutDrawer;
    private TextView tvDrawerSubtitle;
    private TextView tvDrawerFooterHint;
    private ListView lvChannels;
    private ChannelAdapter channelAdapter;

    // 24-Hour EPG Drawer Views
    private LinearLayout layoutEpgDrawer;
    private TextView tvEpgDrawerTitle;
    private TextView tvEpgDrawerInfo;
    private ListView lvEpgPrograms;
    private EpgProgramAdapter epgProgramAdapter;
    private boolean isEpgDrawerOpen = false;
    private EpgManager epgManager;

    // Quick Quality Views
    private LinearLayout layoutQuickQuality;

    // Settings Views
    private LinearLayout layoutSettings;
    private ListView lvSettingsChannels;
    private SettingsChannelAdapter settingsChannelAdapter;
    private Button btnSortAz;
    private Button btnSortCategory;
    private Button btnSortReset;

    // Settings Tab 9 (EPG) Views

    private Button btnEpgToggleOn;
    private Button btnEpgToggleOff;
    private TextView tvEpgUpdateStatus;
    private Button btnEpgManualRefresh;
    private Button btnEpgMeteredBlockOn;
    private Button btnEpgMeteredBlockOff;
    private SelectorGroupHelper<Boolean> epgToggleGroup;
    private SelectorGroupHelper<Boolean> epgMeteredGroup;

    // Network Alert Views
    private View layoutNetworkAlert;

    private ChannelManager channelManager;
    private int currentChannelIndex = 0;
    private boolean isSurfaceCreated = false;

    // Network & Data Usage Views
    private DataUsageManager dataUsageManager;

    private boolean isTouchDevice = false;
    private String currentQualityPref = "auto";
    private int aspectRatioMode = 0; // 0: Stretch, 1: Fit 16:9
    private int videoWidth = 0;
    private int videoHeight = 0;
    private String activeStreamQualityLabel = "Otomatik";
    private int playbackRetryCount = 0;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hideOsdRunnable = new Runnable() {
        @Override
        public void run() {
            if (layoutOverlay != null) {
                layoutOverlay.setVisibility(View.GONE);
            }
        }
    };

    private final Runnable burnInProtectRunnable = new Runnable() {
        @Override
        public void run() {
            if (layoutAudioOnlyOverlay != null && layoutAudioOnlyOverlay.getVisibility() == View.VISIBLE && cardAudioOnly != null) {
                float density = getResources().getDisplayMetrics().density;
                int maxOffset = (int) (20 * density);
                int offsetX = (int) ((Math.random() * (maxOffset * 2)) - maxOffset);
                int offsetY = (int) ((Math.random() * (maxOffset * 2)) - maxOffset);
                cardAudioOnly.setTranslationX(offsetX);
                cardAudioOnly.setTranslationY(offsetY);
                handler.postDelayed(this, 60000);
            }
        }
    };

    private final Runnable dataUsageRunnable = new Runnable() {
        @Override
        public void run() {
            if (dataUsageManager != null) {
                dataUsageManager.updateUsage();
                updateOsdNetworkMeter();
                updateSettingsNetworkTabIfVisible();
                updateQualityLiveBadgeIfVisible();
                checkQuotaLimits();
            }
            if (layoutOverlay != null && layoutOverlay.getVisibility() == View.VISIBLE) {
                Channel cur = (channelManager != null && currentChannelIndex >= 0 && currentChannelIndex < channelManager.getChannelCount())
                        ? channelManager.getChannelByIndex(currentChannelIndex) : null;
                if (cur != null) {
                    updateOsdEpg(cur);
                }
            }
            handler.postDelayed(this, 1000);
        }
    };

    private long lastBackPressTime = 0;
    @Override
    protected void attachBaseContext(Context newBase) {
        if (newBase != null) {
            Configuration config = new Configuration(newBase.getResources().getConfiguration());
            if (config.fontScale > 1.20f) {
                config.fontScale = 1.20f;
                Context context = newBase.createConfigurationContext(config);
                super.attachBaseContext(context);
                return;
            }
        }
        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        // Dokunmatik ekran tespiti
        isTouchDevice = getPackageManager().hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN);

        channelManager = ChannelManager.getInstance();
        channelManager.init(this);
        channelManager.syncChannelSettings(this); // İlk kuruluşta hepsi aktif

        AppPreferences appPrefs = AppPreferences.getInstance(this);
        currentChannelIndex = appPrefs.getLastChannelIndex();
        aspectRatioMode = appPrefs.getAspectRatioMode();
        currentQualityPref = appPrefs.getStreamQuality();

        if (currentChannelIndex < 0 || currentChannelIndex >= channelManager.getChannelCount()) {
            currentChannelIndex = 0;
        }

        initViews();
        updateManager = new UpdateManager(this);
        backupManager = new BackupManager(this, channelManager, new BackupManager.BackupListener() {
            @Override
            public void onChannelsReloaded() {
                if (channelAdapter != null) channelAdapter.updateList(channelManager.getActiveChannels());
                if (settingsChannelAdapter != null) settingsChannelAdapter.notifyDataSetChanged();
                if (tvDrawerSubtitle != null) {
                    tvDrawerSubtitle.setText(getString(R.string.ch_active_count, channelManager.getChannelCount()));
                }
                if (channelManager.getChannelCount() > 0) {
                    currentChannelIndex = 0;
                    playChannel(0);
                }
            }

            @Override
            public void onPreferencesRestored() {
                AppPreferences ap = AppPreferences.getInstance(MainActivity.this);
                currentQualityPref = ap.getStreamQuality();
                aspectRatioMode = ap.getAspectRatioMode();
                currentUiScale = ap.getUiScale();
                currentOsdTimeout = ap.getOsdTimeout();
                isBackgroundAudioEnabled = ap.isBackgroundAudioEnabled();

                applyAspectRatio();
                updateUiScaleButtons();
                applyUiScale();
                updateOsdTimeoutButtons();
                updateBgAudioButton();
                updateQualityUi();
            }
        });
        dataUsageManager = DataUsageManager.getInstance(this);
        playerController = new PlayerController(this, surfaceView, null);
        sleepTimerManager = new SleepTimerManager(this, new SleepTimerManager.OnSleepTimeoutListener() {
            @Override
            public void onSleepTimeout() {
                if (mediaPlayer != null) {
                    try {
                        mediaPlayer.stop();
                        mediaPlayer.release();
                    } catch (Exception ignored) {}
                    mediaPlayer = null;
                }
                finishAffinity();
            }
        });
        networkUiController = new NetworkUiController(this, dataUsageManager, new NetworkUiController.NetworkUiListener() {
            @Override
            public void onPausePlayback() {
                if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                    mediaPlayer.pause();
                    isPaused = true;
                    updatePlayPauseUi();
                }
            }

            @Override
            public void onResumePlayback(int channelIndex) {
                if (channelIndex >= 0) {
                    playChannel(channelIndex);
                } else if (mediaPlayer != null) {
                    mediaPlayer.start();
                    isPaused = false;
                    updatePlayPauseUi();
                }
            }

            @Override
            public void onNetworkAvailable() {
                if (tvStatus != null) tvStatus.setVisibility(View.GONE);
                if (isSurfaceCreated && (mediaPlayer == null || !mediaPlayer.isPlaying())) {
                    playbackRetryCount = 0;
                    playChannel(currentChannelIndex);
                }
            }

            @Override
            public void onNetworkLost() {
                if (tvStatus != null) {
                    tvStatus.setText(getString(R.string.msg_net_status_lost));
                    tvStatus.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public boolean isCurrentAudioOnly() {
                return "audio_only".equalsIgnoreCase(currentQualityPref);
            }
        });
        settingsTabController = new SettingsTabController(findViewById(R.id.layout_settings), new SettingsTabController.OnTabSelectedListener() {
            @Override
            public void onTabSelected(int index) {
                if (index == 1) {
                    updateQualityUi();
                } else if (index == 5 && networkUiController != null) {
                    networkUiController.updateSettingsNetworkTab();
                } else if (index == 6) {
                    updateSettingsEpgTab();
                }
            }
        });
        sleepTimerManager.initViews(findViewById(R.id.tab_content_sleep));
        TextView tvNetworkAlert = findViewById(R.id.tv_network_alert);
        networkUiController.initViews(findViewById(R.id.tab_content_network), tvOsdNetworkMeter, layoutNetworkAlert, tvNetworkAlert);
        handler.post(dataUsageRunnable);

        epgManager = EpgManager.getInstance(this);
        epgManager.initializeAsync(new EpgManager.OnEpgUpdateListener() {
            @Override
            public void onEpgUpdateStarted() {}

            @Override
            public void onEpgUpdateFinished(boolean success, int channelCount, int programCount) {
                if (channelAdapter != null) {
                    channelAdapter.notifyDataSetChanged();
                }
                if (layoutOverlay != null && layoutOverlay.getVisibility() == View.VISIBLE) {
                    Channel cur = (channelManager != null && currentChannelIndex >= 0 && currentChannelIndex < channelManager.getChannelCount())
                            ? channelManager.getChannelByIndex(currentChannelIndex) : null;
                    if (cur != null) {
                        updateOsdEpg(cur);
                    }
                }
                if (isEpgDrawerOpen) {
                    openEpgDrawer();
                }
                updateSettingsEpgTab();
            }
        });

        panelManager = new PanelManager(this, viewScrim, layoutOverlay, surfaceView);
        panelManager.registerPanels(layoutDrawer, layoutSettings, layoutQuickQuality, layoutEpgDrawer, layoutExitDialog);

        qualityController = new QualityController(this, new QualityController.QualityListener() {
            @Override
            public void onQualityChanged(String qualityPref) {
                updateQualityUi();
                playChannel(currentChannelIndex);
            }

            @Override
            public void onCloseQuickQualityRequested() {
                closeQuickQuality();
            }
        });
        qualityController.initQuickQualityViews(layoutQuickQuality);
        qualityController.initSettingsQualityViews(findViewById(R.id.tab_content_quality));

        channelDrawerController = new ChannelDrawerController(this, channelManager, channelAdapter, new ChannelDrawerController.ChannelDrawerListener() {
            @Override
            public void onChannelSelected(Channel channel) {
                selectAndPlayChannel(channel);
                closeDrawer();
            }

            @Override
            public void onToggleFavorite(Channel channel) {
                toggleFavoriteChannel(channel);
            }

            @Override
            public void onChannelsModified() {
                if (settingsChannelAdapter != null) settingsChannelAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCloseRequested() {
                closeDrawer();
            }
        });
        channelDrawerController.initViews(layoutDrawer);

        epgDrawerController = new EpgDrawerController(this, epgManager, epgProgramAdapter, new EpgDrawerController.EpgDrawerListener() {
            @Override
            public void onCloseRequested() {
                closeEpgDrawer();
            }
        });
        epgDrawerController.initViews(layoutEpgDrawer);

        touchUiController = new TouchUiController(this, panelManager, new TouchUiController.TouchUiListener() {
            @Override public void onToggleOverlay() { toggleOverlay(); }
            @Override public void onToggleAspectRatio() { toggleAspectRatio(); }
            @Override public void onToggleFavorite() { toggleFavoriteChannel(channelManager.getChannelByIndex(currentChannelIndex)); }
            @Override public void onTogglePlayPause() { togglePlayPause(); }
            @Override public void onNextChannel() { nextChannel(); }
            @Override public void onPrevChannel() { prevChannel(); }
            @Override public void onOpenDrawer() { openDrawer(); }
            @Override public void onCloseDrawer() { closeDrawer(); }
            @Override public void onOpenEpgDrawer() { openEpgDrawer(); }
            @Override public void onCloseEpgDrawer() { closeEpgDrawer(); }
            @Override public void onOpenSettings() { openSettings(); }
            @Override public void onCloseSettings() { closeSettings(); }
            @Override public void onOpenQuickQuality() { openQuickQuality(); }
            @Override public void onCloseQuickQuality() { closeQuickQuality(); }
            @Override public void onShowExitDialog() { showExitDialog(); }
            @Override public void onEnterPip() { enterPipMode(); }
            @Override public void onResetOsdTimer() { resetOsdTimer(); }
            @Override public boolean isDrawerOpen() { return panelManager.isPanelOpen(PanelManager.PANEL_DRAWER); }
            @Override public boolean isSettingsOpen() { return panelManager.isPanelOpen(PanelManager.PANEL_SETTINGS); }
            @Override public boolean isQuickQualityOpen() { return panelManager.isPanelOpen(PanelManager.PANEL_QUICK_QUALITY); }
            @Override public boolean isEpgDrawerOpen() { return panelManager.isPanelOpen(PanelManager.PANEL_EPG_DRAWER); }
        });
        touchUiController.initViews(findViewById(R.id.root_view), surfaceView, layoutOverlay);

        tvInputController = new TvInputController(this, panelManager, tvStatus, new TvInputController.TvInputListener() {
            @Override public void onTogglePlayPause() { togglePlayPause(); }
            @Override public void onToggleAspectRatio() { toggleAspectRatio(); }
            @Override public void onToggleFavorite() { toggleFavoriteChannel(channelManager.getChannelByIndex(currentChannelIndex)); }
            @Override public void onNextChannel() { nextChannel(); }
            @Override public void onPrevChannel() { prevChannel(); }
            @Override public void onJumpChannels(int delta) { jumpChannels(delta); }
            @Override public void onChannelNumberEntered(int channelNumber) {
                for (int i = 0; i < channelManager.getChannelCount(); i++) {
                    Channel c = channelManager.getChannelByIndex(i);
                    if (c != null && c.getId() == channelNumber) {
                        playChannel(i);
                        return;
                    }
                }
                Toast.makeText(MainActivity.this, getString(R.string.msg_channel_not_found, channelNumber), Toast.LENGTH_SHORT).show();
            }
            @Override public void onShowOsd() {
                Channel cur = channelManager.getChannelByIndex(currentChannelIndex);
                if (cur != null) showOsd(cur);
            }
            @Override public void onHideOsd() {
                if (layoutOverlay != null) layoutOverlay.setVisibility(View.GONE);
                handler.removeCallbacks(hideOsdRunnable);
            }
            @Override public boolean isOsdVisible() {
                return layoutOverlay != null && layoutOverlay.getVisibility() == View.VISIBLE;
            }
            @Override public void onOpenDrawer() { openDrawer(); }
            @Override public void onOpenEpgDrawer() { openEpgDrawer(); }
            @Override public void onOpenSettings() { openSettings(); }
            @Override public void onOpenQuickQuality() { openQuickQuality(); }
            @Override public void onShowExitDialog() { showExitDialog(); }
            @Override public void onToggleChannelSettingAt(int position) { toggleChannelSettingAt(position); }
            @Override public void onSelectAndPlayChannelFromDrawer(int position) {
                if (channelAdapter != null && position >= 0 && position < channelAdapter.getCount()) {
                    selectAndPlayChannel(channelAdapter.getItem(position));
                }
            }
        });

        updateHeaderLayoutOrientation();
        setupSettingsControls();
        setupEpgSettingsControls();
        themeManager = new ThemeManager(this);
        themeManager.initViews(findViewById(R.id.tab_content_scale), layoutSettings, layoutDrawer, layoutEpgDrawer, layoutQuickQuality);

        hideSystemUI();
    }

    private void updatePlayPauseUi() {
        if (touchUiController != null) {
            touchUiController.updatePlayPauseIcon(isPaused);
        }
    }

    private void hideSystemUI() {
        try {
            View decorView = getWindow().getDecorView();
            decorView.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        } catch (Exception ignored) {}
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUI();
        }
    }

    private void initViews() {
        surfaceView = findViewById(R.id.surface_view);
        surfaceHolder = surfaceView.getHolder();
        surfaceHolder.addCallback(this);

        loadingSpinner = findViewById(R.id.loading_spinner);
        tvStatus = findViewById(R.id.tv_status);

        layoutOverlay = findViewById(R.id.layout_overlay);
        layoutOsd = findViewById(R.id.layout_osd);
        tvOsdNum = findViewById(R.id.tv_osd_num);
        tvOsdName = findViewById(R.id.tv_osd_name);
        tvOsdCat = findViewById(R.id.tv_osd_cat);
        tvOsdFav = findViewById(R.id.tv_osd_fav);
        tvOsdQuality = findViewById(R.id.tv_osd_quality);
        tvOsdTime = findViewById(R.id.tv_osd_time);
        tvOsdHint = findViewById(R.id.tv_osd_hint);
        tvOsdNetworkMeter = findViewById(R.id.tv_osd_network_meter);

        layoutOsdEpg = findViewById(R.id.layout_osd_epg);
        tvEpgNowTime = findViewById(R.id.tv_epg_now_time);
        tvEpgNowTitle = findViewById(R.id.tv_epg_now_title);
        pbEpgProgress = findViewById(R.id.pb_epg_progress);
        tvEpgRemaining = findViewById(R.id.tv_epg_remaining);
        layoutEpgNextRow = findViewById(R.id.layout_epg_next_row);
        tvEpgNextTitle = findViewById(R.id.tv_epg_next_title);

        layoutAudioOnlyOverlay = findViewById(R.id.layout_audio_only_overlay);
        cardAudioOnly = findViewById(R.id.card_audio_only);
        tvAudioOnlyChannelName = findViewById(R.id.tv_audio_only_channel_name);
        tvAudioOnlySavings = findViewById(R.id.tv_audio_only_savings);
        if (layoutAudioOnlyOverlay != null) {
            layoutAudioOnlyOverlay.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggleOverlay();
                }
            });
        }

        viewScrim = findViewById(R.id.view_scrim);

        btnSetQAuto = findViewById(R.id.btn_set_q_auto);
        btnSetQ1080 = findViewById(R.id.btn_set_q_1080);
        btnSetQ720 = findViewById(R.id.btn_set_q_720);
        btnSetQ480 = findViewById(R.id.btn_set_q_480);
        btnSetQ360 = findViewById(R.id.btn_set_q_360);
        btnSetQAudioOnly = findViewById(R.id.btn_set_q_audio_only);

        tvScaleStatus = findViewById(R.id.tv_scale_status);
        btnScaleAuto = findViewById(R.id.btn_scale_auto);
        btnScale60 = findViewById(R.id.btn_scale_60);
        btnScale80 = findViewById(R.id.btn_scale_80);
        btnScale100 = findViewById(R.id.btn_scale_100);
        btnScale125 = findViewById(R.id.btn_scale_125);
        btnScale150 = findViewById(R.id.btn_scale_150);
        btnScale175 = findViewById(R.id.btn_scale_175);
        btnScale200 = findViewById(R.id.btn_scale_200);

        tvOsdTimeoutStatus = findViewById(R.id.tv_osd_timeout_status);
        btnOsdTimeout2 = findViewById(R.id.btn_osd_timeout_2);
        btnOsdTimeout3 = findViewById(R.id.btn_osd_timeout_3);
        btnOsdTimeout5 = findViewById(R.id.btn_osd_timeout_5);
        btnOsdTimeout10 = findViewById(R.id.btn_osd_timeout_10);
        btnOsdTimeout0 = findViewById(R.id.btn_osd_timeout_0);



        btnBgAudioToggle = findViewById(R.id.btn_bg_audio_toggle);

        btnTouchPlayPause = findViewById(R.id.btn_touch_play_pause);
        tvPlayPauseIcon = findViewById(R.id.tv_play_pause_icon);

        layoutExitDialog = findViewById(R.id.layout_exit_dialog);
        btnExitSettings = findViewById(R.id.btn_exit_settings);
        btnExitCancel = findViewById(R.id.btn_exit_cancel);
        btnExitConfirm = findViewById(R.id.btn_exit_confirm);

        if (btnExitSettings != null) {
            btnExitSettings.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    closeExitDialog();
                    openSettings();
                }
            });
        }

        if (btnExitCancel != null) {
            btnExitCancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    closeExitDialog();
                }
            });
        }

        if (btnExitConfirm != null) {
            btnExitConfirm.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finishAffinity();
                }
            });
        }

        if (layoutExitDialog != null) {
            layoutExitDialog.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    closeExitDialog();
                }
            });
        }

        layoutNetworkAlert = findViewById(R.id.layout_network_alert);


        layoutDrawer = findViewById(R.id.layout_drawer);
        tvDrawerSubtitle = null;
        lvChannels = findViewById(R.id.lv_channels);

        layoutEpgDrawer = findViewById(R.id.layout_epg_drawer);
        tvEpgDrawerTitle = findViewById(R.id.tv_epg_drawer_title);
        tvEpgDrawerInfo = findViewById(R.id.tv_epg_drawer_info);
        lvEpgPrograms = findViewById(R.id.lv_epg_programs);
        epgProgramAdapter = new EpgProgramAdapter(this);
        if (lvEpgPrograms != null) {
            lvEpgPrograms.setAdapter(epgProgramAdapter);
        }

        layoutQuickQuality = findViewById(R.id.layout_quick_quality);

        layoutSettings = findViewById(R.id.layout_settings);
        lvSettingsChannels = findViewById(R.id.lv_settings_channels);

        channelAdapter = new ChannelAdapter(this, channelManager.getActiveChannels());
        lvChannels.setAdapter(channelAdapter);

        settingsChannelAdapter = new SettingsChannelAdapter(this, channelManager.getAllChannels());
        lvSettingsChannels.setAdapter(settingsChannelAdapter);

        tvDrawerFooterHint = findViewById(R.id.tv_drawer_footer_hint);
        btnSortAz = findViewById(R.id.btn_sort_az);
        btnSortCategory = findViewById(R.id.btn_sort_category);
        btnSortReset = findViewById(R.id.btn_sort_reset);

        // 1. Kanal listesinde tıklama
        lvChannels.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < channelAdapter.getCount()) {
                    Channel selected = channelAdapter.getItem(position);
                    selectAndPlayChannel(selected);
                    closeDrawer();
                }
            }
        });

        // 2. Kanal listesinde uzun tıklama (Favori)
        lvChannels.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < channelAdapter.getCount()) {
                    Channel selected = channelAdapter.getItem(position);
                    toggleFavoriteChannel(selected);
                    return true;
                }
                return false;
            }
        });

        // 3. Ayarlar ekranında kanal tıklama (Aktif/Pasif veya Taşıma sabitleme)
        lvSettingsChannels.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (settingsChannelAdapter.getMovingPosition() != -1) {
                    settingsChannelAdapter.setMovingPosition(-1);
                    refreshChannelsAfterSort(getString(R.string.ch_order_saved));
                    return;
                }
                toggleChannelSettingAt(position);
            }
        });

        // 4. Ayarlar ekranında kanal uzun tıklama (Sıralama / Taşıma Menüsü - A+B Hibrit)
        lvSettingsChannels.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                showChannelSortMenu(position);
                return true;
            }
        });

        // 5. Ayarlar kanal listesinde kumanda tuşları (Canlı taşıma esnasında YUKARI / AŞAĞI ile yer değiştirme)
        lvSettingsChannels.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View v, int keyCode, KeyEvent event) {
                if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
                int movingPos = settingsChannelAdapter.getMovingPosition();
                if (movingPos == -1) return false;

                if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    if (movingPos > 0) {
                        channelManager.swapChannels(movingPos, movingPos - 1, MainActivity.this);
                        settingsChannelAdapter.setMovingPosition(movingPos - 1);
                        lvSettingsChannels.setSelection(movingPos - 1);
                        refreshListsSilent();
                    }
                    return true;
                } else if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    if (movingPos < channelManager.getAllChannels().size() - 1) {
                        channelManager.swapChannels(movingPos, movingPos + 1, MainActivity.this);
                        settingsChannelAdapter.setMovingPosition(movingPos + 1);
                        lvSettingsChannels.setSelection(movingPos + 1);
                        refreshListsSilent();
                    }
                    return true;
                } else if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_BACK) {
                    settingsChannelAdapter.setMovingPosition(-1);
                    refreshChannelsAfterSort(getString(R.string.ch_order_saved));
                    return true;
                }
                return false;
            }
        });

        updateTouchUiVisibility();
    }

    private void refreshListsSilent() {
        channelAdapter.updateList(channelManager.getActiveChannels());
        if (settingsChannelAdapter != null) settingsChannelAdapter.notifyDataSetChanged();
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    public interface TextInputCallback {
        void onInput(String text);
    }

    private void promptTextInput(String title, String message, String hint, int inputType, String positiveBtn, final TextInputCallback callback) {
        if (channelDrawerController != null) {
            channelDrawerController.promptTextInput(title, message, hint, inputType, positiveBtn, new ChannelDrawerController.TextInputCallback() {
                @Override
                public void onInput(String text) {
                    if (callback != null) callback.onInput(text);
                }
            });
        }
    }

    private void updateTouchUiVisibility() {
        if (touchUiController != null) {
            touchUiController.updateTouchUiVisibility();
        }
        if (tvOsdHint != null) {
            if (isTouchDevice) {
                tvOsdHint.setText(getString(R.string.osd_hint_touch));
            } else {
                tvOsdHint.setText(getString(R.string.osd_hint_remote));
            }
        }
    }

    private void togglePlayPause() {
        if (mediaPlayer == null) return;
        try {
            if (isPaused) {
                mediaPlayer.start();
                isPaused = false;
                if (tvPlayPauseIcon != null) tvPlayPauseIcon.setText("⏸");
                Toast.makeText(this, getString(R.string.msg_resumed), Toast.LENGTH_SHORT).show();
            } else {
                mediaPlayer.pause();
                isPaused = true;
                if (tvPlayPauseIcon != null) tvPlayPauseIcon.setText("▶");
                Toast.makeText(this, getString(R.string.msg_paused), Toast.LENGTH_SHORT).show();
            }
            resetOsdTimer();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showExitDialog() {
        if (panelManager != null) {
            panelManager.openPanel(PanelManager.PANEL_EXIT_DIALOG);
            if (btnExitCancel != null) btnExitCancel.requestFocus();
        }
    }

    private void closeExitDialog() {
        if (panelManager != null) {
            panelManager.closePanel(PanelManager.PANEL_EXIT_DIALOG);
        }
    }

    private void toggleOverlay() {
        if (panelManager != null && panelManager.isAnyPanelOpen()) {
            panelManager.closeAllPanels();
            return;
        }
        if (layoutOverlay != null && layoutOverlay.getVisibility() == View.VISIBLE) {
            layoutOverlay.setVisibility(View.GONE);
            handler.removeCallbacks(hideOsdRunnable);
        } else {
            Channel cur = channelManager.getChannelByIndex(currentChannelIndex);
            if (cur != null) {
                showOsd(cur);
            }
        }
    }

    private void resetOsdTimer() {
        handler.removeCallbacks(hideOsdRunnable);
        int timeoutMs = getOsdTimeoutMs();
        if (timeoutMs > 0) {
            handler.postDelayed(hideOsdRunnable, timeoutMs);
        }
    }

    private void selectAndPlayChannel(Channel selected) {
        if (selected == null) return;
        List<Channel> all = channelManager.getActiveChannels();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId() == selected.getId()) {
                playChannel(i);
                break;
            }
        }
    }

    private void toggleChannelSettingAt(int position) {
        if (position < 0 || position >= settingsChannelAdapter.getCount()) return;
        Channel ch = settingsChannelAdapter.getItem(position);
        boolean active = channelManager.toggleChannelActive(ch.getId(), MainActivity.this);
        settingsChannelAdapter.notifyDataSetChanged();
        channelAdapter.updateList(channelManager.getActiveChannels());
        if (tvDrawerSubtitle != null) {
            tvDrawerSubtitle.setText(getString(R.string.ch_active_count, channelManager.getChannelCount()));
        }
        String statusStr = active ? getString(R.string.ch_state_enabled) : getString(R.string.ch_state_disabled);
        Toast.makeText(MainActivity.this, ch.getName() + " " + statusStr, Toast.LENGTH_SHORT).show();
    }

    private void showChannelSortMenu(final int position) {
        if (channelDrawerController != null) {
            channelDrawerController.showChannelSortMenu(position);
        }
    }

    private void refreshChannelsAfterSort(String toastMsg) {
        channelAdapter.updateList(channelManager.getActiveChannels());
        if (settingsChannelAdapter != null) settingsChannelAdapter.notifyDataSetChanged();
        if (toastMsg != null && !toastMsg.isEmpty()) {
            Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show();
        }
    }

    public void promptTextInput(String title, String message, String hint, int inputType, String positiveBtn, final ChannelDrawerController.TextInputCallback callback) {
        if (channelDrawerController != null) {
            channelDrawerController.promptTextInput(title, message, hint, inputType, positiveBtn, callback);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateHeaderLayoutOrientation();
    }

    private void updateHeaderLayoutOrientation() {
        View headerRow = findViewById(R.id.layout_header_row);
        View scrollTouch = findViewById(R.id.scroll_touch_actions);
        if (headerRow instanceof LinearLayout) {
            LinearLayout row = (LinearLayout) headerRow;
            int orientation = getResources().getConfiguration().orientation;
            if (orientation == Configuration.ORIENTATION_PORTRAIT) {
                // Dar dikey ekran: Sıkışma olmaması için alt alta
                row.setOrientation(LinearLayout.VERTICAL);
                if (scrollTouch != null) {
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) scrollTouch.getLayoutParams();
                    lp.leftMargin = 0;
                    lp.topMargin = (int) (6 * getResources().getDisplayMetrics().density);
                    scrollTouch.setLayoutParams(lp);
                }
            } else {
                // TV, Tablet ve Yatay Telefon: Geniş alan var, yan yana
                row.setOrientation(LinearLayout.HORIZONTAL);
                if (scrollTouch != null) {
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) scrollTouch.getLayoutParams();
                    lp.leftMargin = (int) (10 * getResources().getDisplayMetrics().density);
                    lp.topMargin = 0;
                    scrollTouch.setLayoutParams(lp);
                }
            }
        }
    }

    private void setupSettingsControls() {
        // Kapatma Butonları (Üst ve Alt)
        View btnCloseTop = findViewById(R.id.btn_close_settings_top);
        if (btnCloseTop != null) {
            btnCloseTop.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    closeSettings();
                }
            });
        }

        findViewById(R.id.btn_settings_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeSettings();
            }
        });

        // Tümünü Aktif Et Butonu
        findViewById(R.id.btn_settings_reset_all).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                channelManager.resetAllChannelsActive(MainActivity.this);
                settingsChannelAdapter.notifyDataSetChanged();
                channelAdapter.updateList(channelManager.getActiveChannels());
                if (tvDrawerSubtitle != null) {
                    tvDrawerSubtitle.setText(getString(R.string.ch_active_count, channelManager.getActiveChannels().size()));
                }
                Toast.makeText(MainActivity.this, getString(R.string.msg_all_enabled), Toast.LENGTH_SHORT).show();
            }
        });

        // Tümünü Kapat / Devre Dışı Bırak Butonu (Yeni)
        Button btnDisableAll = findViewById(R.id.btn_settings_disable_all);
        if (btnDisableAll != null) {
            btnDisableAll.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    channelManager.disableAllChannels(MainActivity.this);
                    settingsChannelAdapter.notifyDataSetChanged();
                    channelAdapter.updateList(channelManager.getActiveChannels());
                    if (tvDrawerSubtitle != null) {
                        tvDrawerSubtitle.setText(getString(R.string.ch_active_count, channelManager.getActiveChannels().size()));
                    }
                    Toast.makeText(MainActivity.this, getString(R.string.msg_all_disabled), Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Hızlı Sıralama Butonları (Sekme 1: A-Z, Kategori, Orijinal Sıra)
        if (btnSortAz != null) {
            btnSortAz.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    channelManager.sortAlphabetical(MainActivity.this);
                    refreshChannelsAfterSort(getString(R.string.msg_sorted_az));
                }
            });
        }

        if (btnSortCategory != null) {
            btnSortCategory.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    channelManager.sortByCategory(MainActivity.this);
                    refreshChannelsAfterSort(getString(R.string.msg_sorted_cat));
                }
            });
        }

        if (btnSortReset != null) {
            btnSortReset.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean ok = channelManager.resetToOriginalOrder(MainActivity.this);
                    if (ok) {
                        refreshChannelsAfterSort(getString(R.string.msg_sorted_reset));
                    } else {
                        Toast.makeText(MainActivity.this, getString(R.string.msg_no_original_order), Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        // Kalite Butonları (Sekme 2 - SelectorGroupHelper tarafından yönetilir)
        updateQualityUi();

        // Ayarları & Kanalları Dışa Aktar (Yedekle - Sekme 3)
        View btnExport = findViewById(R.id.btn_settings_export);
        if (btnExport != null) {
            btnExport.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    exportSettings();
                }
            });
        }

        // Dosyadan İçe Aktar (M3U / JSON - Sekme 3)
        View btnImport = findViewById(R.id.btn_settings_import);
        if (btnImport != null) {
            btnImport.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    importSettings();
                }
            });
        }

        // Web Bağlantısından İndir (M3U / URL - Sekme 3)
        View btnImportUrl = findViewById(R.id.btn_settings_import_url);
        if (btnImportUrl != null) {
            btnImportUrl.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showImportUrlDialog();
                }
            });
        }

        // Çalma Listesini Temizle (Sekme 3)
        View btnClearChannels = findViewById(R.id.btn_settings_clear_channels);
        if (btnClearChannels != null) {
            btnClearChannels.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showClearChannelsDialog();
                }
            });
        }

        // Güncellemeleri Denetle (Sekme 4)
        View btnCheckUpdate = findViewById(R.id.btn_check_updates);
        if (btnCheckUpdate != null) {
            btnCheckUpdate.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    checkUpdatesOnline();
                }
            });
        }

        // Sürüm metnini güncelle (Sekme 4)
        TextView tvAboutVer = findViewById(R.id.tv_about_version);
        if (tvAboutVer != null) {
            tvAboutVer.setText(getString(R.string.about_ver_fmt, getAppVersionName()));
        }

        // GitHub web sayfasını aç butonu (Sekme 4)
        Button btnOpenArchiveOrg = findViewById(R.id.btn_open_archive_org);
        if (btnOpenArchiveOrg != null) {
            btnOpenArchiveOrg.setText(getString(R.string.about_github));
            btnOpenArchiveOrg.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/devezir/VezirTV"));
                        startActivity(browserIntent);
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, getString(R.string.msg_browser_error, e.getMessage()), Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        setupUiScaleControls();
        setupOsdTimeoutControls();
        setupBackgroundAudio();
    }

    private boolean isTvHardware() {
        try {
            UiModeManager uiModeManager = (UiModeManager) getSystemService(Context.UI_MODE_SERVICE);
            if (uiModeManager != null && uiModeManager.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION) {
                return true;
            }
        } catch (Exception ignored) {}
        try {
            if (getPackageManager().hasSystemFeature(PackageManager.FEATURE_LEANBACK)) {
                return true;
            }
        } catch (Exception ignored) {}
        try {
            Configuration config = getResources().getConfiguration();
            if ((config.uiMode & Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION) {
                return true;
            }
        } catch (Exception ignored) {}
        return false;
    }

    private float getScaleFactor() {
        try {
            if ("auto".equals(currentUiScale) || currentUiScale == null) {
                return isTvHardware() ? 1.30f : 1.00f;
            }
            if ("normal".equals(currentUiScale)) return 1.00f;
            if ("tv".equals(currentUiScale)) return 1.30f;
            float val = Float.parseFloat(currentUiScale);
            return Math.max(0.60f, Math.min(2.00f, val / 100f));
        } catch (Exception ignored) {
            return isTvHardware() ? 1.30f : 1.00f;
        }
    }

    private void setupUiScaleControls() {
        currentUiScale = AppPreferences.getInstance(this).getUiScale();

        uiScaleGroup = new SelectorGroupHelper<String>()
                .setOnSelectedListener(new SelectorGroupHelper.OnSelectedListener<String>() {
                    @Override public void onSelected(String val) { setUiScale(val); }
                })
                .addOption(btnScaleAuto, "auto", getString(R.string.scale_opt_auto))
                .addOption(btnScale60, "60", "%60 (Ultra Mikro)")
                .addOption(btnScale80, "80", "%80 (Kompakt)")
                .addOption(btnScale100, "100", "%100 (Standart Mobil)")
                .addOption(btnScale125, "125", getString(R.string.scale_125))
                .addOption(btnScale150, "150", getString(R.string.scale_150))
                .addOption(btnScale175, "175", "%175 (Dev / 75\"+ TV)")
                .addOption(btnScale200, "200", "%200 (Maksimum / 4m+ Salon TV)");

        updateUiScaleButtons();
        applyUiScale();
    }

    private void setUiScale(String scale) {
        currentUiScale = scale;
        AppPreferences.getInstance(this).setUiScale(scale);
        updateUiScaleButtons();
        applyUiScale();
        String label = "auto".equals(scale)
                ? "Otomatik (" + (isTvHardware() ? "TV %130" : "Mobil %100") + ")"
                : "%" + scale;
        Toast.makeText(this, getString(R.string.scale_toast_fmt, label), Toast.LENGTH_SHORT).show();
    }

    private void updateUiScaleButtons() {
        if (tvScaleStatus != null) {
            String label = "auto".equals(currentUiScale)
                    ? "● Otomatik (" + (isTvHardware() ? "TV %130" : "Mobil %100") + ")"
                    : "● %" + currentUiScale;
            tvScaleStatus.setText(label);
            tvScaleStatus.setTextColor(AppColors.ACTIVE_GREEN);
        }
        if (uiScaleGroup != null) {
            uiScaleGroup.updateSelection(currentUiScale);
        }
    }

    private void setupOsdTimeoutControls() {
        currentOsdTimeout = AppPreferences.getInstance(this).getOsdTimeout();

        osdTimeoutGroup = new SelectorGroupHelper<String>()
                .setOnSelectedListener(new SelectorGroupHelper.OnSelectedListener<String>() {
                    @Override public void onSelected(String val) { setOsdTimeout(val); }
                })
                .addOption(btnOsdTimeout2, "2", getString(R.string.osd_opt_2s))
                .addOption(btnOsdTimeout3, "3", "3 sn (Standart)")
                .addOption(btnOsdTimeout5, "5", getString(R.string.osd_opt_5s))
                .addOption(btnOsdTimeout10, "10", "10 sn (Uzun)")
                .addOption(btnOsdTimeout0, "0", getString(R.string.osd_opt_manual));

        updateOsdTimeoutButtons();
    }

    private void setOsdTimeout(String timeout) {
        currentOsdTimeout = timeout;
        AppPreferences.getInstance(this).setOsdTimeout(timeout);
        updateOsdTimeoutButtons();
        String label = "0".equals(timeout) ? getString(R.string.osd_opt_manual) : timeout + " Saniye";
        Toast.makeText(this, getString(R.string.osd_toast_fmt, label), Toast.LENGTH_SHORT).show();
    }

    private void updateOsdTimeoutButtons() {
        if (tvOsdTimeoutStatus != null) {
            String label = "0".equals(currentOsdTimeout) ? getString(R.string.osd_manual_dot) : "● " + currentOsdTimeout + " Saniye";
            tvOsdTimeoutStatus.setText(label);
            tvOsdTimeoutStatus.setTextColor(AppColors.ACTIVE_GREEN);
        }
        if (osdTimeoutGroup != null) {
            osdTimeoutGroup.updateSelection(currentOsdTimeout);
        }
    }

    private int getOsdTimeoutMs() {
        return AppPreferences.getInstance(this).getOsdTimeoutMs();
    }

    private void applyUiScale() {
        float scale = getScaleFactor();
        float density = getResources().getDisplayMetrics().density;
        int screenWidth = getResources().getDisplayMetrics().widthPixels;

        if (channelAdapter != null) channelAdapter.setUiScale(scale);
        if (settingsChannelAdapter != null) settingsChannelAdapter.setUiScale(scale);
        if (epgProgramAdapter != null) epgProgramAdapter.setUiScale(scale);

        // 1. OSD Metin Boyutları
        UiScaleHelper.scaleText(tvOsdNum, 15, scale);
        UiScaleHelper.scaleText(tvOsdName, 17, scale);
        UiScaleHelper.scaleText(tvOsdCat, 11, scale);
        UiScaleHelper.scaleText(tvOsdQuality, 11, scale);
        UiScaleHelper.scaleText(tvOsdTime, 13, scale);
        UiScaleHelper.scaleText(tvOsdHint, 11, scale);
        UiScaleHelper.scaleText(tvOsdNetworkMeter, 12, scale);

        // 2. OSD Mini EPG Kartı
        UiScaleHelper.scaleText(tvEpgNowTime, 11, scale);
        UiScaleHelper.scaleText(tvEpgNowTitle, 13, scale);
        UiScaleHelper.scaleText(tvEpgRemaining, 11, scale);
        UiScaleHelper.scaleText(tvEpgNextTitle, 11, scale);

        // 3. Ses / Radyo Modu
        UiScaleHelper.scaleText(tvAudioOnlyChannelName, 20, scale);
        UiScaleHelper.scaleText(tvAudioOnlySavings, 11, scale);

        // 4. Panel Genişlikleri
        UiScaleHelper.scalePanelWidth(layoutDrawer, 270, 180, 0.52f, scale, density, screenWidth);
        UiScaleHelper.scalePanelWidth(layoutEpgDrawer, 330, 220, 0.58f, scale, density, screenWidth);
        UiScaleHelper.scalePanelWidth(layoutSettings, 500, 300, 0.70f, scale, density, screenWidth);

        if (settingsTabController != null) {
            settingsTabController.applyFontScale(scale);
        }
    }

    // --- UYKU ZAMANLAYICISI (DELEGE METOTLARI) ---
    private void setSleepTimer(int minutes) {
        if (sleepTimerManager != null) {
            sleepTimerManager.setSleepTimer(minutes);
        }
    }

    private void updateSleepTimerDisplay() {
        if (sleepTimerManager != null) {
            sleepTimerManager.updateSleepTimerDisplay();
        }
    }

    private void setupBackgroundAudio() {
        isBackgroundAudioEnabled = AppPreferences.getInstance(this).isBackgroundAudioEnabled();
        updateBgAudioButton();

        if (btnBgAudioToggle != null) {
            btnBgAudioToggle.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    isBackgroundAudioEnabled = !isBackgroundAudioEnabled;
                    AppPreferences.getInstance(MainActivity.this).setBackgroundAudioEnabled(isBackgroundAudioEnabled);
                    updateBgAudioButton();
                    String msg = isBackgroundAudioEnabled 
                            ? getString(R.string.audio_enabled_toast)
                            : "✕ Arka planda ses KAPALI (Standart)";
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
                }
            });
        }

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        screenReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null || intent.getAction() == null) return;
                if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                    isScreenOff = true;
                } else if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
                    isScreenOff = false;
                }
            }
        };
        registerReceiver(screenReceiver, filter);
    }

    private void updateBgAudioButton() {
        if (btnBgAudioToggle == null) return;
        if (isBackgroundAudioEnabled) {
            btnBgAudioToggle.setText(getString(R.string.audio_toggle_on));
            btnBgAudioToggle.setTextColor(AppColors.ACTIVE_GREEN);
            btnBgAudioToggle.setTypeface(null, Typeface.BOLD);
        } else {
            btnBgAudioToggle.setText(getString(R.string.audio_toggle_off));
            btnBgAudioToggle.setTextColor(Color.WHITE);
            btnBgAudioToggle.setTypeface(null, Typeface.NORMAL);
        }
    }

    public void enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                closeDrawer();
                closeSettings();
                closeQuickQuality();
                closeExitDialog();
                if (layoutOverlay != null) {
                    layoutOverlay.setVisibility(View.GONE);
                }

                Rational rational;
                if (videoWidth > 0 && videoHeight > 0) {
                    float ratio = (float) videoWidth / (float) videoHeight;
                    if (ratio < 0.4184f) ratio = 0.4184f;
                    if (ratio > 2.39f) ratio = 2.39f;
                    rational = new Rational((int) (ratio * 1000), 1000);
                } else {
                    rational = new Rational(16, 9);
                }

                PictureInPictureParams params = new PictureInPictureParams.Builder()
                        .setAspectRatio(rational)
                        .build();
                enterPictureInPictureMode(params);
            } catch (Exception e) {
                Toast.makeText(this, getString(R.string.pip_err, e.getMessage()), Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, getString(R.string.pip_req), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mediaPlayer != null && mediaPlayer.isPlaying()) {
            enterPipMode();
        }
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode, Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        if (isInPictureInPictureMode) {
            if (panelManager != null) panelManager.closeAllPanels();
            if (layoutOverlay != null) layoutOverlay.setVisibility(View.GONE);
        } else {
            updateTouchUiVisibility();
            Channel cur = channelManager.getChannelByIndex(currentChannelIndex);
            if (cur != null) {
                showOsd(cur);
            }
        }
    }

    private void updateQualityUi() {
        if (qualityController != null) {
            double speed = (dataUsageManager != null) ? dataUsageManager.getCurrentSpeedMbps() : 0.0;
            qualityController.updateQualityUi(speed, videoWidth, videoHeight, activeStreamQualityLabel, isAudioOnlyMode);
        }
    }

    private void updateQualityLiveBadgeIfVisible() {
        if (panelManager != null && (panelManager.isPanelOpen(PanelManager.PANEL_QUICK_QUALITY) || panelManager.isPanelOpen(PanelManager.PANEL_SETTINGS))) {
            updateQualityUi();
        }
    }

    private void playChannel(int index) {
        playChannel(index, false);
    }

    private void playChannel(int index, boolean isRetry) {
        isPaused = false;
        if (tvPlayPauseIcon != null) {
            tvPlayPauseIcon.setText("⏸");
        }
        if (!isRetry) {
            playbackRetryCount = 0;
        }
        if (channelManager.getChannelCount() == 0) {
            if (mediaPlayer != null) {
                try {
                    mediaPlayer.stop();
                    mediaPlayer.reset();
                } catch (Exception ignored) {}
            }
            if (loadingSpinner != null) loadingSpinner.setVisibility(View.GONE);
            if (tvStatus != null) {
                tvStatus.setText(getString(R.string.msg_no_channels));
                tvStatus.setVisibility(View.VISIBLE);
            }
            return;
        }
        if (index < 0 || index >= channelManager.getChannelCount()) {
            index = 0;
        }
        currentChannelIndex = index;
        final Channel channel = channelManager.getChannelByIndex(index);
        if (channel == null) return;

        AppPreferences.getInstance(this).setLastChannelIndex(currentChannelIndex);

        channelAdapter.setCurrentPlayingId(channel.getId());

        showOsd(channel);

        if (dataUsageManager != null && dataUsageManager.isNetworkMetered()) {
            int policy = dataUsageManager.getMeteredPolicy();
            if (policy == DataUsageManager.POLICY_BLOCK) {
                if (loadingSpinner != null) loadingSpinner.setVisibility(View.GONE);
                if (tvStatus != null) {
                    tvStatus.setText(getString(R.string.net_blocked_msg));
                    tvStatus.setVisibility(View.VISIBLE);
                }
                return;
            } else if (policy == DataUsageManager.POLICY_WARN && !dataUsageManager.isMeteredWarningDismissed()) {
                if (loadingSpinner != null) loadingSpinner.setVisibility(View.GONE);
                showMeteredNetworkWarningDialog(index, isRetry);
                return;
            }
        }

        loadingSpinner.setVisibility(View.VISIBLE);
        tvStatus.setVisibility(View.GONE);

        if (!isSurfaceCreated) {
            return;
        }

        final Map<String, String> headers = new HashMap<>();
        if (channel.getUserAgent() != null) {
            headers.put("User-Agent", channel.getUserAgent());
        }
        if (channel.getReferer() != null) {
            headers.put("Referer", channel.getReferer());
        }

        if (qualityController != null) {
            qualityController.resolveStreamQuality(channel.getUrl(), headers, new HlsParser.QualityCallback() {
                @Override
                public void onResolved(String targetUrl, String resolvedQuality) {
                    activeStreamQualityLabel = resolvedQuality;
                    tvOsdQuality.setText(getString(R.string.osd_live_fmt, activeStreamQualityLabel));
                    startMediaPlayer(targetUrl, headers);
                }
            });
        }
    }

    private void startMediaPlayer(String streamUrl, Map<String, String> headers) {
        try {
            if (mediaPlayer != null) {
                try {
                    mediaPlayer.stop();
                } catch (Exception ignored) {}
                mediaPlayer.reset();
            } else {
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build());
                mediaPlayer.setOnPreparedListener(this);
                mediaPlayer.setOnErrorListener(this);
                mediaPlayer.setOnVideoSizeChangedListener(this);
                mediaPlayer.setOnInfoListener(this);
            }

            if (qualityController != null && "audio_only".equalsIgnoreCase(qualityController.getCurrentQualityPref())) {
                mediaPlayer.setDisplay(null);
                showAudioOnlyOverlay();
            } else {
                mediaPlayer.setDisplay(surfaceHolder);
                hideAudioOnlyOverlay();
            }
            mediaPlayer.setDataSource(this, Uri.parse(streamUrl), headers);
            mediaPlayer.prepareAsync();

        } catch (Exception e) {
            e.printStackTrace();
            handlePlaybackError(getString(R.string.err_retrying));
        }
    }

    private void showOsd(Channel channel) {
        if (channel == null) return;
        tvOsdNum.setText(String.valueOf(channel.getId()));
        tvOsdName.setText(channel.getName());
        tvOsdCat.setText(channel.getCategory().toUpperCase());
        String qLabel = "audio_only".equalsIgnoreCase(currentQualityPref) ? "📻 Sadece Ses" : activeStreamQualityLabel;
        tvOsdQuality.setText(getString(R.string.osd_live_fmt, qLabel));

        boolean isFav = channelManager.isFavorite(channel.getId(), this);
        tvOsdFav.setVisibility(isFav ? View.VISIBLE : View.GONE);

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
            tvOsdTime.setText(sdf.format(new Date()));
        } catch (Exception ignored) {}

        updateOsdNetworkMeter();
        updateOsdEpg(channel);

        updateTouchUiVisibility();

        layoutOverlay.setVisibility(View.VISIBLE);

        handler.removeCallbacks(hideOsdRunnable);
        int timeoutMs = getOsdTimeoutMs();
        if (timeoutMs > 0) {
            handler.postDelayed(hideOsdRunnable, timeoutMs);
        }
    }

    private void updateOsdEpg(Channel channel) {
        if (layoutOsdEpg == null) return;
        AppPreferences ap = AppPreferences.getInstance(this);
        if (!ap.isEpgEnabled() || epgManager == null || channel == null) {
            layoutOsdEpg.setVisibility(View.GONE);

            return;
        }



        EpgProgram now = epgManager.getCurrentProgram(channel);
        EpgProgram next = epgManager.getNextProgram(channel);

        if (now != null) {
            layoutOsdEpg.setVisibility(View.VISIBLE);
            if (tvEpgNowTime != null) {
                tvEpgNowTime.setText(now.getTimeRangeStr());
            }
            if (tvEpgNowTitle != null) {
                tvEpgNowTitle.setText(now.getTitle());
            }
            if (pbEpgProgress != null) {
                pbEpgProgress.setProgress(now.getProgressPercentage());
            }
            if (tvEpgRemaining != null) {
                int rem = now.getRemainingMinutes();
                tvEpgRemaining.setText(rem > 0 ? getString(R.string.epg_min_left, rem) : getString(R.string.epg_ending));
            }
            if (next != null) {
                if (layoutEpgNextRow != null) layoutEpgNextRow.setVisibility(View.VISIBLE);
                if (tvEpgNextTitle != null) {
                    tvEpgNextTitle.setText(next.getStartTimeStr() + "  " + next.getTitle());
                }
            } else {
                if (layoutEpgNextRow != null) layoutEpgNextRow.setVisibility(View.GONE);
            }
        } else if (next != null) {
            layoutOsdEpg.setVisibility(View.VISIBLE);
            if (tvEpgNowTime != null) {
                tvEpgNowTime.setText(getString(R.string.epg_next_word));
            }
            if (tvEpgNowTitle != null) {
                tvEpgNowTitle.setText(next.getTitle());
            }
            if (pbEpgProgress != null) {
                pbEpgProgress.setProgress(0);
            }
            if (tvEpgRemaining != null) {
                tvEpgRemaining.setText(next.getStartTimeStr());
            }
            if (layoutEpgNextRow != null) {
                layoutEpgNextRow.setVisibility(View.GONE);
            }
        } else {
            layoutOsdEpg.setVisibility(View.GONE);
        }
    }

    private void showAudioOnlyOverlay() {
        isAudioOnlyMode = true;
        if (layoutAudioOnlyOverlay != null) {
            layoutAudioOnlyOverlay.setVisibility(View.VISIBLE);
            Channel ch = (channelManager != null && currentChannelIndex >= 0 && currentChannelIndex < channelManager.getChannelCount())
                    ? channelManager.getChannelByIndex(currentChannelIndex) : null;
            if (ch != null && tvAudioOnlyChannelName != null) {
                tvAudioOnlyChannelName.setText(ch.getName());
            }
        }
        handler.removeCallbacks(burnInProtectRunnable);
        handler.postDelayed(burnInProtectRunnable, 60000);
    }

    private void hideAudioOnlyOverlay() {
        isAudioOnlyMode = false;
        if (layoutAudioOnlyOverlay != null) {
            layoutAudioOnlyOverlay.setVisibility(View.GONE);
        }
        handler.removeCallbacks(burnInProtectRunnable);
        if (cardAudioOnly != null) {
            cardAudioOnly.setTranslationX(0);
            cardAudioOnly.setTranslationY(0);
        }
    }

    private void toggleFavoriteChannel(Channel channel) {
        if (channel == null) return;
        boolean added = channelManager.toggleFavorite(channel.getId(), this);
        channelAdapter.notifyDataSetChanged();
        if (currentChannelIndex < channelManager.getChannelCount()) {
            Channel cur = channelManager.getChannelByIndex(currentChannelIndex);
            if (cur != null && cur.getId() == channel.getId()) {
                tvOsdFav.setVisibility(added ? View.VISIBLE : View.GONE);
            }
        }
        String msg = added
                ? getString(R.string.msg_fav_added, channel.getName())
                : getString(R.string.msg_fav_removed, channel.getName());
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    // --- GÖRÜNTÜ ORANI (DELEGE METOTLARI) ---
    private void toggleAspectRatio() {
        if (playerController != null) {
            int mode = playerController.toggleAspectRatio(findViewById(R.id.root_view));
            aspectRatioMode = mode;
            String label = (mode == 0) ? getString(R.string.msg_aspect_stretch) : getString(R.string.msg_aspect_fit);
            Toast.makeText(this, getString(R.string.aspect_toast_fmt, label), Toast.LENGTH_SHORT).show();
        }
    }

    private void applyAspectRatio() {
        if (playerController != null) {
            playerController.applyAspectRatio(findViewById(R.id.root_view));
        }
    }

    private void openDrawer() {
        if (panelManager != null) {
            panelManager.openPanel(PanelManager.PANEL_DRAWER);
        }
        if (channelDrawerController != null) {
            channelDrawerController.onDrawerOpened(currentChannelIndex);
        }
    }

    private void closeDrawer() {
        if (panelManager != null) {
            panelManager.closePanel(PanelManager.PANEL_DRAWER);
        }
    }

    private void selectSettingsTab(int index) {
        if (settingsTabController != null) {
            settingsTabController.selectTab(index);
        }
    }

    private void openSettings() {
        if (panelManager != null) {
            panelManager.openPanel(PanelManager.PANEL_SETTINGS);
        }
        if (settingsTabController != null) {
            settingsTabController.selectTab(0);
        }
        settingsChannelAdapter.notifyDataSetChanged();
        lvSettingsChannels.requestFocus();
    }

    private void closeSettings() {
        if (panelManager != null) {
            panelManager.closePanel(PanelManager.PANEL_SETTINGS);
        }
    }

    private void openQuickQuality() {
        if (panelManager != null) {
            panelManager.openPanel(PanelManager.PANEL_QUICK_QUALITY);
        }
        if (qualityController != null) {
            qualityController.onQuickQualityOpened();
        }
    }

    private void closeQuickQuality() {
        if (panelManager != null) {
            panelManager.closePanel(PanelManager.PANEL_QUICK_QUALITY);
        }
        if (qualityController != null) {
            qualityController.onQuickQualityClosed();
        }
    }

    private void openEpgDrawer() {
        if (channelManager == null || currentChannelIndex < 0 || currentChannelIndex >= channelManager.getChannelCount()) return;
        Channel current = channelManager.getChannelByIndex(currentChannelIndex);
        if (current == null) return;

        if (panelManager != null) {
            panelManager.openPanel(PanelManager.PANEL_EPG_DRAWER);
        }
        if (epgDrawerController != null) {
            epgDrawerController.openEpgDrawer(current, getScaleFactor());
        }
    }

    private void closeEpgDrawer() {
        if (panelManager != null) {
            panelManager.closePanel(PanelManager.PANEL_EPG_DRAWER);
        }
    }

    private void nextChannel() {
        int count = channelManager.getChannelCount();
        if (count == 0) return;
        int next = (currentChannelIndex + 1) % count;
        playChannel(next);
    }

    private void prevChannel() {
        int count = channelManager.getChannelCount();
        if (count == 0) return;
        int prev = (currentChannelIndex - 1 + count) % count;
        playChannel(prev);
    }

    private void jumpChannels(int delta) {
        int count = channelManager.getChannelCount();
        if (count == 0) return;
        int target = (currentChannelIndex + delta) % count;
        if (target < 0) target += count;
        playChannel(target);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (!isTouchDevice) {
            isTouchDevice = true;
            updateTouchUiVisibility();
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public void onBackPressed() {
        if (panelManager != null && panelManager.isAnyPanelOpen()) {
            panelManager.closeAllPanels();
            return;
        }
        if (layoutOverlay != null && layoutOverlay.getVisibility() == View.VISIBLE) {
            layoutOverlay.setVisibility(View.GONE);
            handler.removeCallbacks(hideOsdRunnable);
            return;
        }
        showExitDialog();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (tvInputController != null && tvInputController.handleKeyDown(keyCode, event,
                channelDrawerController != null ? channelDrawerController.getListView() : null,
                lvSettingsChannels)) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (touchUiController != null && touchUiController.onTouchEvent(event)) {
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public void onPrepared(MediaPlayer mp) {
        playbackRetryCount = 0;
        isPaused = false;
        if (tvPlayPauseIcon != null) {
            tvPlayPauseIcon.setText("⏸");
        }
        loadingSpinner.setVisibility(View.GONE);
        tvStatus.setVisibility(View.GONE);
        if (qualityController != null && "audio_only".equalsIgnoreCase(qualityController.getCurrentQualityPref())) {
            try {
                mp.setDisplay(null);
            } catch (Exception ignored) {}
            showAudioOnlyOverlay();
        } else {
            hideAudioOnlyOverlay();
            if (isSurfaceCreated) {
                try {
                    mp.setDisplay(surfaceHolder);
                } catch (Exception ignored) {}
            }
        }
        mp.start();
        applyAspectRatio();
    }

    @Override
    public boolean onError(MediaPlayer mp, int what, int extra) {
        loadingSpinner.setVisibility(View.VISIBLE);
        handlePlaybackError(getString(R.string.err_conn_lost_retry));
        return true;
    }

    private void handlePlaybackError(String msg) {
        playbackRetryCount++;
        if (playbackRetryCount > 5) {
            loadingSpinner.setVisibility(View.GONE);
            tvStatus.setText(getString(R.string.err_stream_failed));
            tvStatus.setVisibility(View.VISIBLE);
            return;
        }

        tvStatus.setText(msg + " (" + playbackRetryCount + "/5)");
        tvStatus.setVisibility(View.VISIBLE);
        long delayMs = 1500 + (playbackRetryCount * 800); // 2.3s, 3.1s, 3.9s...
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!isFinishing()) {
                    playChannel(currentChannelIndex, true);
                }
            }
        }, delayMs);
    }

    @Override
    public boolean onInfo(MediaPlayer mp, int what, int extra) {
        if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START) {
            loadingSpinner.setVisibility(View.VISIBLE);
        } else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END) {
            loadingSpinner.setVisibility(View.GONE);
        }
        return false;
    }

    @Override
    public void onVideoSizeChanged(MediaPlayer mp, int width, int height) {
        this.videoWidth = width;
        this.videoHeight = height;
        if (playerController != null) {
            playerController.setVideoSize(width, height);
        }
        applyAspectRatio();
        updateQualityLiveBadgeIfVisible();
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        isSurfaceCreated = true;
        if (mediaPlayer != null) {
            try {
                if (!"audio_only".equalsIgnoreCase(currentQualityPref)) {
                    mediaPlayer.setDisplay(holder);
                    applyAspectRatio();
                }
                return;
            } catch (Exception ignored) {}
        }
        playChannel(currentChannelIndex);
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        isSurfaceCreated = false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode()) {
            return;
        }
        if (isBackgroundAudioEnabled && isScreenOff && mediaPlayer != null) {
            try {
                mediaPlayer.setDisplay(null);
            } catch (Exception ignored) {}
            return;
        }
        if (mediaPlayer != null) {
            try {
                mediaPlayer.stop();
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUI();

        if (updateManager != null) {
            updateManager.onResume();
        }

        if (dataUsageRunnable != null) {
            handler.removeCallbacks(dataUsageRunnable);
            handler.post(dataUsageRunnable);
        }
        if (isSurfaceCreated) {
            if (mediaPlayer == null) {
                playbackRetryCount = 0;
                playChannel(currentChannelIndex);
            } else {
                try {
                    if (!mediaPlayer.isPlaying()) {
                        playbackRetryCount = 0;
                        playChannel(currentChannelIndex);
                    }
                } catch (Exception e) {
                    playbackRetryCount = 0;
                    playChannel(currentChannelIndex);
                }
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(hideOsdRunnable);
        if (qualityController != null) {
            qualityController.onQuickQualityClosed();
        }
        if (dataUsageRunnable != null) {
            handler.removeCallbacks(dataUsageRunnable);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode()) {
            return;
        }

        if (isBackgroundAudioEnabled && isScreenOff) {
            return;
        }

        if (mediaPlayer != null) {
            try {
                mediaPlayer.stop();
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
    }

    // --- AĞ VE KOTA ARAYÜZ YÖNETİMİ (DELEGE METOTLARI) ---
    private void updateOsdNetworkMeter() {
        if (networkUiController != null) {
            networkUiController.updateOsdNetworkMeter();
        }
    }

    private void updateSettingsNetworkTabIfVisible() {
        if (panelManager == null || !panelManager.isPanelOpen(PanelManager.PANEL_SETTINGS) || layoutSettings == null || layoutSettings.getVisibility() != View.VISIBLE) return;
        if (settingsTabController != null && settingsTabController.getCurrentTabIndex() == 5 && networkUiController != null) {
            networkUiController.updateSettingsNetworkTab();
        }
    }

    private void updateSettingsNetworkTab() {
        if (networkUiController != null) {
            networkUiController.updateSettingsNetworkTab();
        }
    }

    private void setupEpgSettingsControls() {
        btnEpgToggleOn = findViewById(R.id.btn_epg_toggle_on);
        btnEpgToggleOff = findViewById(R.id.btn_epg_toggle_off);
        tvEpgUpdateStatus = findViewById(R.id.tv_epg_update_status);
        btnEpgManualRefresh = findViewById(R.id.btn_epg_manual_refresh);
        btnEpgMeteredBlockOn = findViewById(R.id.btn_epg_metered_block_on);
        btnEpgMeteredBlockOff = findViewById(R.id.btn_epg_metered_block_off);

        final AppPreferences ap = AppPreferences.getInstance(this);

        epgToggleGroup = new SelectorGroupHelper<Boolean>()
                .setOnSelectedListener(new SelectorGroupHelper.OnSelectedListener<Boolean>() {
                    @Override
                    public void onSelected(Boolean enabled) {
                        ap.setEpgEnabled(enabled);
                        updateSettingsEpgTab();
                        if (enabled && epgManager != null) {
                            epgManager.initializeAsync();
                        }
                        if (channelAdapter != null) {
                            channelAdapter.notifyDataSetChanged();
                        }
                        Toast.makeText(MainActivity.this, enabled ? getString(R.string.msg_epg_enabled) : getString(R.string.msg_epg_disabled), Toast.LENGTH_SHORT).show();
                    }
                })
                .addOption(btnEpgToggleOn, true, getString(R.string.epg_opt_on))
                .addOption(btnEpgToggleOff, false, getString(R.string.epg_opt_off));

        epgToggleGroup.updateSelection(ap.isEpgEnabled());

        epgMeteredGroup = new SelectorGroupHelper<Boolean>()
                .setOnSelectedListener(new SelectorGroupHelper.OnSelectedListener<Boolean>() {
                    @Override
                    public void onSelected(Boolean block) {
                        ap.setEpgMeteredBlockEnabled(block);
                        Toast.makeText(MainActivity.this, block ? getString(R.string.msg_epg_metered_block) : getString(R.string.msg_epg_metered_allow), Toast.LENGTH_SHORT).show();
                    }
                })
                .addOption(btnEpgMeteredBlockOn, true, getString(R.string.epg_opt_protect))
                .addOption(btnEpgMeteredBlockOff, false, getString(R.string.epg_opt_always));

        epgMeteredGroup.updateSelection(ap.isEpgMeteredBlockEnabled());

        if (btnEpgManualRefresh != null) {
            btnEpgManualRefresh.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (epgManager == null) return;
                    if (epgManager.isUpdating()) {
                        Toast.makeText(MainActivity.this, getString(R.string.msg_epg_updating), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Toast.makeText(MainActivity.this, getString(R.string.msg_epg_downloading), Toast.LENGTH_SHORT).show();
                    if (tvEpgUpdateStatus != null) {
                        tvEpgUpdateStatus.setText(getString(R.string.epg_fetching));
                    }
                    epgManager.refreshAsync(true, new EpgManager.OnEpgUpdateListener() {
                        @Override
                        public void onEpgUpdateStarted() {
                            if (tvEpgUpdateStatus != null) {
                                tvEpgUpdateStatus.setText(getString(R.string.epg_fetching));
                            }
                        }

                        @Override
                        public void onEpgUpdateFinished(boolean success, int channelCount, int programCount) {
                            updateSettingsEpgTab();
                            if (channelAdapter != null) {
                                channelAdapter.notifyDataSetChanged();
                            }
                            if (success) {
                                Toast.makeText(MainActivity.this, getString(R.string.msg_epg_ok, channelCount, programCount), Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(MainActivity.this, getString(R.string.msg_epg_fail), Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                }
            });
        }

        updateSettingsEpgTab();
    }

    private void updateSettingsEpgTab() {
        if (tvEpgUpdateStatus == null) return;
        AppPreferences ap = AppPreferences.getInstance(this);
        long lastTime = ap.getEpgLastUpdateTime();
        int loadedCh = (epgManager != null) ? epgManager.getLoadedChannelCount() : 0;
        String timeStr;
        if (lastTime > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
            timeStr = sdf.format(new Date(lastTime));
        } else {
            timeStr = getString(R.string.epg_not_updated);
        }
        boolean isEnabled = ap.isEpgEnabled();
        String status = "● Durum: " + (isEnabled ? "Aktif ✓" : getString(R.string.epg_state_off)) + "\n"
                + getString(R.string.epg_last_update_fmt, timeStr) + "\n"
                + getString(R.string.epg_loaded_fmt, loadedCh);
        tvEpgUpdateStatus.setText(status);
        if (epgToggleGroup != null) {
            epgToggleGroup.updateSelection(isEnabled);
        }
        if (epgMeteredGroup != null) {
            epgMeteredGroup.updateSelection(ap.isEpgMeteredBlockEnabled());
        }
    }

    private void checkQuotaLimits() {
        if (networkUiController != null) {
            networkUiController.checkQuotaLimits();
        }
    }

    private void showMeteredNetworkWarningDialog(final int channelIndex, final boolean isRetry) {
        if (networkUiController != null) {
            networkUiController.showMeteredNetworkWarningDialog(channelIndex, isRetry);
        }
    }

    private void hideKeyboard(View view) {
        if (view == null) return;
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        } catch (Exception ignored) {}
    }

    private int getAppVersionCode() {
        return updateManager != null ? updateManager.getAppVersionCode() : 1;
    }

    private String getAppVersionName() {
        return updateManager != null ? updateManager.getAppVersionName() : "1.0.0";
    }

    private void exportSettings() {
        if (backupManager != null) backupManager.exportSettings();
    }

    private void importSettings() {
        if (backupManager != null) backupManager.importSettings();
    }

    private void showImportUrlDialog() {
        promptTextInput(getString(R.string.bkp_url_title),
                null,
                "https://ornek.com/liste.m3u veya JSON linki",
                0,
                getString(R.string.bkp_url_btn),
                new TextInputCallback() {
                    @Override
                    public void onInput(String urlStr) {
                        if (urlStr.isEmpty()) {
                            showToast(getString(R.string.msg_enter_url));
                            return;
                        }
                        downloadPlaylistFromUrl(urlStr);
                    }
                });
    }

    private void downloadPlaylistFromUrl(final String urlStr) {
        if (backupManager != null) backupManager.downloadPlaylistFromUrl(urlStr);
    }

    private void showClearChannelsDialog() {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.msg_clear_title))
                .setMessage(getString(R.string.msg_clear_msg))
                .setPositiveButton(getString(R.string.msg_btn_clear), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        channelManager.clearChannels(MainActivity.this);
                        if (mediaPlayer != null) {
                            try {
                                mediaPlayer.stop();
                                mediaPlayer.reset();
                            } catch (Exception ignored) {}
                        }
                        channelAdapter.updateList(channelManager.getActiveChannels());
                        settingsChannelAdapter.notifyDataSetChanged();
                        if (tvDrawerSubtitle != null) {
                            tvDrawerSubtitle.setText(getString(R.string.ch_active_count, 0));
                        }
                        if (loadingSpinner != null) loadingSpinner.setVisibility(View.GONE);
                        if (tvStatus != null) {
                            tvStatus.setText(getString(R.string.msg_no_channels));
                            tvStatus.setVisibility(View.VISIBLE);
                        }
                        showToast(getString(R.string.msg_playlist_cleared));
                    }
                })
                .setNegativeButton(getString(R.string.msg_metered_cancel), null)
                .show();
    }

    private void checkUpdatesOnline() {
        if (updateManager != null) updateManager.checkUpdatesOnline();
    }

    private void openInBrowser(String url) {
        if (updateManager != null) updateManager.openInBrowser(url);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tvInputController != null) tvInputController.onDestroy();
        if (qualityController != null) qualityController.onDestroy();
        if (burnInProtectRunnable != null) {
            handler.removeCallbacks(burnInProtectRunnable);
        }
        if (networkUiController != null) {
            networkUiController.onDestroy();
        }
        if (sleepTimerManager != null) {
            sleepTimerManager.onDestroy();
        }
        if (screenReceiver != null) {
            try {
                unregisterReceiver(screenReceiver);
            } catch (Exception ignored) {}
            screenReceiver = null;
        }
        handler.removeCallbacksAndMessages(null);
        if (mediaPlayer != null) {
            try {
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
    }
}
