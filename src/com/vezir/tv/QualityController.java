package com.vezir.tv;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;
import java.util.Map;

/**
 * VezirTV - Yayın Kalitesi ve Çözünürlük Kontrolcüsü (QualityController)
 * Hızlı kalite seçim paneli, ayarlar sekmesi 2 kalite kontrolleri, canlı çözünürlük
 * rozetleri ve HLS kalite çözümlemesini yönetir (DRY).
 */
public class QualityController {

    public interface QualityListener {
        void onQualityChanged(String qualityPref);
        void onCloseQuickQualityRequested();
    }

    private final Activity activity;
    private final QualityListener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private String currentQualityPref = "auto";

    // Quick Quality Views
    private TextView tvQuickQualityLiveRes;
    private TextView tvQuickQualityPrefBadge;
    private Button btnCloseQuickQuality;
    private SelectorGroupHelper<String> quickQualityGroup;

    // Settings Quality Views
    private TextView tvSettingsQualityLiveRes;
    private TextView tvSettingsQualityPrefBadge;
    private SelectorGroupHelper<String> settingsQualityGroup;

    private final Runnable hideQuickQualityRunnable = new Runnable() {
        @Override
        public void run() {
            if (listener != null) {
                listener.onCloseQuickQualityRequested();
            }
        }
    };

    public QualityController(Activity activity, QualityListener listener) {
        this.activity = activity;
        this.listener = listener;
        this.currentQualityPref = AppPreferences.getInstance(activity).getStreamQuality();
    }

    public void initQuickQualityViews(View root) {
        if (root == null) return;

        tvQuickQualityLiveRes = root.findViewById(R.id.tv_quick_quality_live_res);
        tvQuickQualityPrefBadge = root.findViewById(R.id.tv_quick_quality_pref_badge);
        btnCloseQuickQuality = root.findViewById(R.id.btn_close_quick_quality);

        Button btnQuickQAuto = root.findViewById(R.id.btn_quick_q_auto);
        Button btnQuickQ1080 = root.findViewById(R.id.btn_quick_q_1080);
        Button btnQuickQ720 = root.findViewById(R.id.btn_quick_q_720);
        Button btnQuickQ480 = root.findViewById(R.id.btn_quick_q_480);
        Button btnQuickQ360 = root.findViewById(R.id.btn_quick_q_360);
        Button btnQuickQAudioOnly = root.findViewById(R.id.btn_quick_q_audio_only);

        quickQualityGroup = new SelectorGroupHelper<String>()
                .setOnSelectedListener(new SelectorGroupHelper.OnSelectedListener<String>() {
                    @Override
                    public void onSelected(String val) {
                        setStreamQuality(val);
                        handler.removeCallbacks(hideQuickQualityRunnable);
                        handler.postDelayed(hideQuickQualityRunnable, 1500);
                    }
                })
                .addOption(btnQuickQAuto, "auto", activity.getString(R.string.q_opt_auto))
                .addOption(btnQuickQ1080, "1080p", "1080p Full HD")
                .addOption(btnQuickQ720, "720p", "720p HD")
                .addOption(btnQuickQ480, "480p", "480p SD")
                .addOption(btnQuickQ360, "360p", "360p Tasarruf")
                .addOption(btnQuickQAudioOnly, "audio_only", "📻 Sadece Ses (Radyo)", AppColors.WARNING_AMBER);

        if (btnCloseQuickQuality != null) {
            btnCloseQuickQuality.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onCloseQuickQualityRequested();
                    }
                }
            });
        }
    }

    public void initSettingsQualityViews(View tabQualityRoot) {
        if (tabQualityRoot == null) return;

        tvSettingsQualityLiveRes = tabQualityRoot.findViewById(R.id.tv_settings_quality_live_res);
        tvSettingsQualityPrefBadge = tabQualityRoot.findViewById(R.id.tv_settings_quality_pref_badge);

        Button btnSetQAuto = tabQualityRoot.findViewById(R.id.btn_set_q_auto);
        Button btnSetQ1080 = tabQualityRoot.findViewById(R.id.btn_set_q_1080);
        Button btnSetQ720 = tabQualityRoot.findViewById(R.id.btn_set_q_720);
        Button btnSetQ480 = tabQualityRoot.findViewById(R.id.btn_set_q_480);
        Button btnSetQ360 = tabQualityRoot.findViewById(R.id.btn_set_q_360);
        Button btnSetQAudioOnly = tabQualityRoot.findViewById(R.id.btn_set_q_audio_only);

        settingsQualityGroup = new SelectorGroupHelper<String>()
                .setOnSelectedListener(new SelectorGroupHelper.OnSelectedListener<String>() {
                    @Override
                    public void onSelected(String val) {
                        setStreamQuality(val);
                    }
                })
                .addOption(btnSetQAuto, "auto", activity.getString(R.string.q_opt_auto_full))
                .addOption(btnSetQ1080, "1080p", activity.getString(R.string.q_opt_1080))
                .addOption(btnSetQ720, "720p", activity.getString(R.string.q_opt_720))
                .addOption(btnSetQ480, "480p", activity.getString(R.string.q_opt_480))
                .addOption(btnSetQ360, "360p", "360p Tasarruf (Mobil Veri Dostu)")
                .addOption(btnSetQAudioOnly, "audio_only", "📻 Sadece Ses (Radyo / %95+ Veri Tasarrufu)", AppColors.WARNING_AMBER);
    }

    public void onQuickQualityOpened() {
        handler.removeCallbacks(hideQuickQualityRunnable);
        handler.postDelayed(hideQuickQualityRunnable, 6000);
    }

    public void onQuickQualityClosed() {
        handler.removeCallbacks(hideQuickQualityRunnable);
    }

    public void setStreamQuality(String quality) {
        this.currentQualityPref = quality;
        AppPreferences.getInstance(activity).setStreamQuality(quality);

        String label;
        if ("auto".equals(quality)) {
            label = "Otomatik";
        } else if ("audio_only".equals(quality)) {
            label = "📻 Sadece Ses (Radyo Modu)";
        } else {
            label = quality.toUpperCase(Locale.ROOT);
        }
        Toast.makeText(activity, activity.getString(R.string.msg_quality_changed, label), Toast.LENGTH_SHORT).show();

        if (listener != null) {
            listener.onQualityChanged(quality);
        }
    }

    public void updateQualityUi(double speedMbps, int videoWidth, int videoHeight, String activeStreamQualityLabel, boolean isAudioOnly) {
        String speedStr = DataUsageManager.formatSpeed(speedMbps);
        String liveRes = getLiveResolutionText(videoWidth, videoHeight, activeStreamQualityLabel, isAudioOnly);
        String prefName = getQualityPrefDisplayName(currentQualityPref);

        String liveText;
        if ("audio_only".equalsIgnoreCase(currentQualityPref) || isAudioOnly) {
            liveText = activity.getString(R.string.q_live_audio_fmt, speedStr);
        } else {
            liveText = activity.getString(R.string.q_live_video_fmt, liveRes, speedStr);
        }
        String prefText = "⚙️ Tercih: " + prefName;

        if (tvQuickQualityLiveRes != null) tvQuickQualityLiveRes.setText(liveText);
        if (tvQuickQualityPrefBadge != null) tvQuickQualityPrefBadge.setText(prefText);
        if (tvSettingsQualityLiveRes != null) tvSettingsQualityLiveRes.setText(liveText);
        if (tvSettingsQualityPrefBadge != null) tvSettingsQualityPrefBadge.setText(prefText);

        String currentPref = currentQualityPref != null ? currentQualityPref.toLowerCase(Locale.ROOT) : "auto";
        if (quickQualityGroup != null) {
            quickQualityGroup.updateSelection(currentPref);
        }
        if (settingsQualityGroup != null) {
            settingsQualityGroup.updateSelection(currentPref);
        }
    }

    public String getLiveResolutionText(int videoWidth, int videoHeight, String activeStreamQualityLabel, boolean isAudioOnly) {
        if ("audio_only".equalsIgnoreCase(currentQualityPref) || isAudioOnly) {
            return activity.getString(R.string.q_audio_only_desc);
        }
        if (videoHeight > 0) {
            String tag = (videoHeight >= 1080) ? " (Full HD)" :
                         (videoHeight >= 720) ? " (HD)" :
                         (videoHeight >= 480) ? " (SD)" : "";
            return videoWidth + "x" + videoHeight + tag;
        }
        if (activeStreamQualityLabel != null && !activeStreamQualityLabel.isEmpty() && !"Otomatik".equalsIgnoreCase(activeStreamQualityLabel)) {
            return activeStreamQualityLabel;
        }
        return "Otomatik";
    }

    public String getQualityPrefDisplayName(String pref) {
        if ("1080p".equalsIgnoreCase(pref)) return "1080p Full HD";
        if ("720p".equalsIgnoreCase(pref)) return "720p HD";
        if ("480p".equalsIgnoreCase(pref)) return "480p SD";
        if ("360p".equalsIgnoreCase(pref)) return "360p Tasarruf";
        if ("audio_only".equalsIgnoreCase(pref)) return "Sadece Ses (Radyo Modu)";
        return activity.getString(R.string.q_opt_auto_full);
    }

    public void resolveStreamQuality(String originalUrl, Map<String, String> headers, HlsParser.QualityCallback callback) {
        HlsParser.resolveQualityUrl(originalUrl, currentQualityPref, headers, callback);
    }

    public String getCurrentQualityPref() {
        return currentQualityPref;
    }

    public void setCurrentQualityPref(String pref) {
        this.currentQualityPref = pref;
    }

    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
    }
}
