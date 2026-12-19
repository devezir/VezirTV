package com.vezir.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkInfo;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

/**
 * VezirTV - Ağ Durumu, Kota ve Veri Tüketimi Arayüz Kontrolcüsü (NetworkUiController)
 * Canlı hız sayacı, kotalı ağ uyarıları, veri limitleri ve ağ ayarları sekmesini tek merkezden yönetir (DRY).
 */
public class NetworkUiController {

    public interface NetworkUiListener {
        void onPausePlayback();
        void onResumePlayback(int channelIndex);
        void onNetworkAvailable();
        void onNetworkLost();
        boolean isCurrentAudioOnly();
    }

    private final Activity activity;
    private final DataUsageManager dataUsageManager;
    private final NetworkUiListener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private BroadcastReceiver legacyNetworkReceiver;
    private boolean isNetworkAvailable = true;

    // OSD & Network Alert Views
    private TextView tvOsdNetworkMeter;
    private View layoutNetworkAlert;
    private TextView tvNetworkAlert;

    // Settings Network Tab Views
    private TextView tvNetCurrentStatus;
    private Button btnNetPolicyAllow;
    private Button btnNetPolicyWarn;
    private Button btnNetPolicyBlock;
    private Button btnResetDataStats;
    private TextView tvStatSpeed;
    private TextView tvStatSession;
    private TextView tvStatToday;
    private TextView tvStatMonthly;
    private TextView tvQuotaSessionVal;
    private Button btnSetQuotaSession;
    private TextView tvQuotaDailyVal;
    private Button btnSetQuotaDaily;
    private TextView tvQuotaMonthlyVal;
    private Button btnSetQuotaMonthly;

    // Dialogs
    private AlertDialog quotaExceededDialog;
    private AlertDialog meteredWarningDialog;

    public NetworkUiController(Activity activity, DataUsageManager dataUsageManager, NetworkUiListener listener) {
        this.activity = activity;
        this.dataUsageManager = dataUsageManager;
        this.listener = listener;
    }

    public void initViews(View tabRoot, TextView tvOsdNetworkMeter, View layoutNetworkAlert, TextView tvNetworkAlert) {
        this.tvOsdNetworkMeter = tvOsdNetworkMeter;
        this.layoutNetworkAlert = layoutNetworkAlert;
        this.tvNetworkAlert = tvNetworkAlert;

        if (tabRoot != null) {
            tvNetCurrentStatus = tabRoot.findViewById(R.id.tv_net_current_status);
            btnNetPolicyAllow = tabRoot.findViewById(R.id.btn_net_policy_allow);
            btnNetPolicyWarn = tabRoot.findViewById(R.id.btn_net_policy_warn);
            btnNetPolicyBlock = tabRoot.findViewById(R.id.btn_net_policy_block);
            btnResetDataStats = tabRoot.findViewById(R.id.btn_reset_data_stats);
            tvStatSpeed = tabRoot.findViewById(R.id.tv_stat_speed);
            tvStatSession = tabRoot.findViewById(R.id.tv_stat_session);
            tvStatToday = tabRoot.findViewById(R.id.tv_stat_today);
            tvStatMonthly = tabRoot.findViewById(R.id.tv_stat_monthly);
            tvQuotaSessionVal = tabRoot.findViewById(R.id.tv_quota_session_val);
            btnSetQuotaSession = tabRoot.findViewById(R.id.btn_set_quota_session);
            tvQuotaDailyVal = tabRoot.findViewById(R.id.tv_quota_daily_val);
            btnSetQuotaDaily = tabRoot.findViewById(R.id.btn_set_quota_daily);
            tvQuotaMonthlyVal = tabRoot.findViewById(R.id.tv_quota_monthly_val);
            btnSetQuotaMonthly = tabRoot.findViewById(R.id.btn_set_quota_monthly);

            setupNetworkSettingsControls();
        }

        setupNetworkMonitoring();
    }

    public void setupNetworkMonitoring() {
        connectivityManager = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager == null) return;

        try {
            NetworkInfo activeInfo = connectivityManager.getActiveNetworkInfo();
            isNetworkAvailable = (activeInfo != null && activeInfo.isConnectedOrConnecting());
            if (!isNetworkAvailable && layoutNetworkAlert != null) {
                layoutNetworkAlert.setVisibility(View.VISIBLE);
            }
        } catch (Exception ignored) {}

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            networkCallback = new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(Network network) {
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!isNetworkAvailable) {
                                isNetworkAvailable = true;
                                if (layoutNetworkAlert != null) layoutNetworkAlert.setVisibility(View.GONE);
                                Toast.makeText(activity, activity.getString(R.string.msg_net_connected), Toast.LENGTH_SHORT).show();
                                if (listener != null) listener.onNetworkAvailable();
                            }
                            updateOsdNetworkMeter();
                            updateSettingsNetworkTab();
                        }
                    });
                }

                @Override
                public void onLost(Network network) {
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            isNetworkAvailable = false;
                            if (layoutNetworkAlert != null) layoutNetworkAlert.setVisibility(View.VISIBLE);
                            if (tvNetworkAlert != null) {
                                tvNetworkAlert.setText(activity.getString(R.string.net_alert_reconnecting));
                            }
                            Toast.makeText(activity, activity.getString(R.string.msg_net_lost), Toast.LENGTH_SHORT).show();
                            if (listener != null) listener.onNetworkLost();
                            updateOsdNetworkMeter();
                            updateSettingsNetworkTab();
                        }
                    });
                }
            };
            try {
                connectivityManager.registerNetworkCallback(new NetworkRequest.Builder().build(), networkCallback);
            } catch (Exception e) {
                try {
                    connectivityManager.registerDefaultNetworkCallback(networkCallback);
                } catch (Exception ignored) {}
            }
        } else {
            legacyNetworkReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    updateOsdNetworkMeter();
                    updateSettingsNetworkTab();
                }
            };
            IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
            activity.registerReceiver(legacyNetworkReceiver, filter);
        }
    }

    public void unregisterNetworkCallback() {
        try {
            if (connectivityManager != null && networkCallback != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                connectivityManager.unregisterNetworkCallback(networkCallback);
                networkCallback = null;
            }
            if (legacyNetworkReceiver != null) {
                activity.unregisterReceiver(legacyNetworkReceiver);
                legacyNetworkReceiver = null;
            }
        } catch (Exception ignored) {}
    }

    public boolean isNetworkAvailable() {
        return isNetworkAvailable;
    }

    public void updateOsdNetworkMeter() {
        if (tvOsdNetworkMeter == null || dataUsageManager == null) return;
        boolean isAudioOnly = (listener != null && listener.isCurrentAudioOnly());

        boolean isMetered = dataUsageManager.isNetworkMetered();
        double speed = dataUsageManager.getCurrentSpeedMbps();
        long sessionBytes = dataUsageManager.getSessionBytes();

        String speedStr = DataUsageManager.formatSpeed(speed);
        String sessionStr = DataUsageManager.formatBytes(sessionBytes);

        if (isAudioOnly) {
            if (isMetered) {
                tvOsdNetworkMeter.setText(activity.getString(R.string.net_osd_audio_metered, speedStr, sessionStr));
                tvOsdNetworkMeter.setTextColor(AppColors.WARNING_AMBER);
            } else {
                tvOsdNetworkMeter.setText(activity.getString(R.string.net_osd_audio, speedStr, sessionStr));
                tvOsdNetworkMeter.setTextColor(AppColors.ACCENT_PURPLE);
            }
        } else if (isMetered) {
            tvOsdNetworkMeter.setText(activity.getString(R.string.net_osd_metered, speedStr, sessionStr));
            tvOsdNetworkMeter.setTextColor(AppColors.WARNING_AMBER);
        } else {
            tvOsdNetworkMeter.setText("📶 " + speedStr + " • " + sessionStr);
            tvOsdNetworkMeter.setTextColor(AppColors.ACCENT_BLUE_LIGHT);
        }
        tvOsdNetworkMeter.setVisibility(View.VISIBLE);
    }

    public void updateSettingsNetworkTab() {
        if (dataUsageManager == null) return;

        if (tvNetCurrentStatus != null) {
            String typeName = dataUsageManager.getNetworkTypeName();
            boolean isMetered = dataUsageManager.isNetworkMetered();
            String icon = dataUsageManager.getNetworkIcon();
            String status = icon + " " + typeName + " " + (isMetered ? activity.getString(R.string.net_tag_metered).trim() : activity.getString(R.string.net_tag_unmetered).trim());
            tvNetCurrentStatus.setText(status);
            tvNetCurrentStatus.setTextColor(isMetered ? AppColors.WARNING_AMBER : Color.WHITE);
        }

        updateNetPolicyButtons(dataUsageManager.getMeteredPolicy());

        if (tvStatSpeed != null) {
            tvStatSpeed.setText(DataUsageManager.formatSpeed(dataUsageManager.getCurrentSpeedMbps()));
        }
        if (tvStatSession != null) {
            tvStatSession.setText(DataUsageManager.formatBytes(dataUsageManager.getSessionBytes()));
        }
        if (tvStatToday != null) {
            tvStatToday.setText(DataUsageManager.formatBytes(dataUsageManager.getTodayBytes()));
        }
        if (tvStatMonthly != null) {
            tvStatMonthly.setText(DataUsageManager.formatBytes(dataUsageManager.getRolling30DaysBytes()));
        }

        if (tvQuotaSessionVal != null) {
            long qSession = dataUsageManager.getSessionQuotaBytes();
            tvQuotaSessionVal.setText(qSession > 0 ? DataUsageManager.formatBytes(qSession) : activity.getString(R.string.net_off));
            tvQuotaSessionVal.setTextColor(qSession > 0 ? AppColors.ACCENT_BLUE_LIGHT : AppColors.TEXT_MUTED);
        }
        if (tvQuotaDailyVal != null) {
            long qDaily = dataUsageManager.getDailyQuotaBytes();
            tvQuotaDailyVal.setText(qDaily > 0 ? DataUsageManager.formatBytes(qDaily) : activity.getString(R.string.net_off));
            tvQuotaDailyVal.setTextColor(qDaily > 0 ? AppColors.ACCENT_BLUE_LIGHT : AppColors.TEXT_MUTED);
        }
        if (tvQuotaMonthlyVal != null) {
            long qMonthly = dataUsageManager.getMonthlyQuotaBytes();
            tvQuotaMonthlyVal.setText(qMonthly > 0 ? DataUsageManager.formatBytes(qMonthly) : activity.getString(R.string.net_off));
            tvQuotaMonthlyVal.setTextColor(qMonthly > 0 ? AppColors.ACCENT_BLUE_LIGHT : AppColors.TEXT_MUTED);
        }
    }

    private void updateNetPolicyButtons(int policy) {
        if (btnNetPolicyAllow != null) {
            boolean sel = (policy == DataUsageManager.POLICY_ALLOW);
            btnNetPolicyAllow.setTextColor(sel ? Color.WHITE : AppColors.TEXT_MUTED);
            btnNetPolicyAllow.setTypeface(null, sel ? Typeface.BOLD : Typeface.NORMAL);
            btnNetPolicyAllow.setSelected(sel);
        }
        if (btnNetPolicyWarn != null) {
            boolean sel = (policy == DataUsageManager.POLICY_WARN);
            btnNetPolicyWarn.setTextColor(sel ? AppColors.WARNING_AMBER : AppColors.TEXT_MUTED);
            btnNetPolicyWarn.setTypeface(null, sel ? Typeface.BOLD : Typeface.NORMAL);
            btnNetPolicyWarn.setSelected(sel);
        }
        if (btnNetPolicyBlock != null) {
            boolean sel = (policy == DataUsageManager.POLICY_BLOCK);
            btnNetPolicyBlock.setTextColor(sel ? AppColors.ERROR_RED_ALT : AppColors.TEXT_MUTED);
            btnNetPolicyBlock.setTypeface(null, sel ? Typeface.BOLD : Typeface.NORMAL);
            btnNetPolicyBlock.setSelected(sel);
        }
    }

    private void setupNetworkSettingsControls() {
        if (btnNetPolicyAllow != null) {
            btnNetPolicyAllow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (dataUsageManager != null) {
                        dataUsageManager.setMeteredPolicy(DataUsageManager.POLICY_ALLOW);
                        updateNetPolicyButtons(DataUsageManager.POLICY_ALLOW);
                        Toast.makeText(activity, activity.getString(R.string.msg_net_allow), Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }
        if (btnNetPolicyWarn != null) {
            btnNetPolicyWarn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (dataUsageManager != null) {
                        dataUsageManager.setMeteredPolicy(DataUsageManager.POLICY_WARN);
                        updateNetPolicyButtons(DataUsageManager.POLICY_WARN);
                        Toast.makeText(activity, activity.getString(R.string.msg_net_warn), Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }
        if (btnNetPolicyBlock != null) {
            btnNetPolicyBlock.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (dataUsageManager != null) {
                        dataUsageManager.setMeteredPolicy(DataUsageManager.POLICY_BLOCK);
                        updateNetPolicyButtons(DataUsageManager.POLICY_BLOCK);
                        Toast.makeText(activity, activity.getString(R.string.msg_net_block), Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        if (btnResetDataStats != null) {
            btnResetDataStats.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    new AlertDialog.Builder(activity)
                            .setTitle(activity.getString(R.string.msg_reset_stats_title))
                            .setMessage(activity.getString(R.string.msg_reset_stats_msg))
                            .setPositiveButton(activity.getString(R.string.msg_btn_reset_yes), new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    if (dataUsageManager != null) {
                                        dataUsageManager.resetAllStats();
                                        updateSettingsNetworkTab();
                                        Toast.makeText(activity, activity.getString(R.string.msg_reset_stats_done), Toast.LENGTH_SHORT).show();
                                    }
                                }
                            })
                            .setNegativeButton(activity.getString(R.string.msg_metered_cancel), null)
                            .show();
                }
            });
        }

        if (btnSetQuotaSession != null) {
            btnSetQuotaSession.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showQuotaPickerDialog(1);
                }
            });
        }
        if (btnSetQuotaDaily != null) {
            btnSetQuotaDaily.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showQuotaPickerDialog(2);
                }
            });
        }
        if (btnSetQuotaMonthly != null) {
            btnSetQuotaMonthly.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showQuotaPickerDialog(3);
                }
            });
        }

        updateSettingsNetworkTab();
    }

    public void showQuotaPickerDialog(final int quotaType) {
        if (activity.isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && activity.isDestroyed())) return;

        String title = (quotaType == 1) ? activity.getString(R.string.net_q_session_title) : ((quotaType == 2) ? activity.getString(R.string.net_q_daily_title) : activity.getString(R.string.net_q_monthly_title));

        final String[] labels = new String[] {
                activity.getString(R.string.net_q_unlimited),
                "500 MB",
                "1 GB",
                "2 GB",
                "5 GB",
                "10 GB",
                "25 GB",
                "50 GB",
                activity.getString(R.string.net_q_custom)
        };
        final long[] values = new long[] {
                0L,
                500L * 1024L * 1024L,
                1L * 1024L * 1024L * 1024L,
                2L * 1024L * 1024L * 1024L,
                5L * 1024L * 1024L * 1024L,
                10L * 1024L * 1024L * 1024L,
                25L * 1024L * 1024L * 1024L,
                50L * 1024L * 1024L * 1024L,
                -1L
        };

        new AlertDialog.Builder(activity)
                .setTitle("📶 " + title)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (values[which] == -1L) {
                            showCustomQuotaDialog(quotaType);
                        } else {
                            applyQuotaValue(quotaType, values[which]);
                        }
                    }
                })
                .setNegativeButton(activity.getString(R.string.msg_metered_cancel), null)
                .show();
    }

    private void applyQuotaValue(int quotaType, long bytes) {
        if (dataUsageManager == null) return;
        if (quotaType == 1) {
            dataUsageManager.setSessionQuotaBytes(bytes);
        } else if (quotaType == 2) {
            dataUsageManager.setDailyQuotaBytes(bytes);
        } else if (quotaType == 3) {
            dataUsageManager.setMonthlyQuotaBytes(bytes);
        }
        updateSettingsNetworkTab();
        String limitStr = (bytes > 0) ? DataUsageManager.formatBytes(bytes) : activity.getString(R.string.net_off);
        Toast.makeText(activity, activity.getString(R.string.msg_quota_saved, limitStr), Toast.LENGTH_SHORT).show();
    }

    private void showCustomQuotaDialog(final int quotaType) {
        if (activity.isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && activity.isDestroyed())) return;

        String typeName = (quotaType == 1) ? "Oturum Limiti" : ((quotaType == 2) ? activity.getString(R.string.net_q_daily_short) : activity.getString(R.string.net_q_monthly_short));

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * activity.getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        final EditText etValue = new EditText(activity);
        etValue.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etValue.setHint(activity.getString(R.string.net_quota_hint));
        etValue.setTextColor(Color.WHITE);
        etValue.setHintTextColor(AppColors.TEXT_MUTED);
        container.addView(etValue);

        final RadioGroup rgUnit = new RadioGroup(activity);
        rgUnit.setOrientation(RadioGroup.HORIZONTAL);
        rgUnit.setPadding(0, pad / 2, 0, 0);

        final RadioButton rbGb = new RadioButton(activity);
        rbGb.setText("GB");
        rbGb.setTextColor(Color.WHITE);
        rbGb.setChecked(true);
        rgUnit.addView(rbGb);

        final RadioButton rbMb = new RadioButton(activity);
        rbMb.setText("MB");
        rbMb.setTextColor(Color.WHITE);
        rgUnit.addView(rbMb);

        container.addView(rgUnit);

        new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.net_quota_custom_title, typeName))
                .setView(container)
                .setPositiveButton(activity.getString(R.string.msg_btn_save), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String str = etValue.getText().toString().trim().replace(',', '.');
                        if (str.isEmpty()) return;
                        try {
                            double val = Double.parseDouble(str);
                            if (val <= 0) {
                                applyQuotaValue(quotaType, 0);
                                return;
                            }
                            long bytes;
                            if (rbGb.isChecked()) {
                                bytes = (long) (val * 1024L * 1024L * 1024L);
                            } else {
                                bytes = (long) (val * 1024L * 1024L);
                            }
                            applyQuotaValue(quotaType, bytes);
                        } catch (NumberFormatException e) {
                            Toast.makeText(activity, activity.getString(R.string.msg_invalid_number), Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton(activity.getString(R.string.msg_metered_cancel), null)
                .show();
    }

    public void checkQuotaLimits() {
        if (dataUsageManager == null) return;
        int status = dataUsageManager.checkQuotaExceeded();
        if (status > 0) {
            showQuotaExceededDialog(status);
        }
    }

    public void showQuotaExceededDialog(final int quotaType) {
        if (activity.isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && activity.isDestroyed())) return;
        if (quotaExceededDialog != null && quotaExceededDialog.isShowing()) return;

        if (listener != null) {
            listener.onPausePlayback();
        }

        String period = dataUsageManager.getQuotaPeriodName(quotaType);
        long limit = dataUsageManager.getQuotaLimit(quotaType);
        long usage = dataUsageManager.getQuotaUsage(quotaType);

        String msg = activity.getString(R.string.net_q_exceeded_msg, period,
                DataUsageManager.formatBytes(limit), DataUsageManager.formatBytes(usage));

        quotaExceededDialog = new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.msg_quota_title))
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton(activity.getString(R.string.msg_quota_ignore), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dataUsageManager.dismissQuota(quotaType);
                        if (listener != null) {
                            listener.onResumePlayback(-1);
                        }
                        Toast.makeText(activity, activity.getString(R.string.net_quota_dismissed), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(activity.getString(R.string.msg_quota_change), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        showQuotaPickerDialog(quotaType);
                    }
                })
                .setNeutralButton(activity.getString(R.string.msg_quota_exit), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        activity.finish();
                    }
                })
                .show();
    }

    public void showMeteredNetworkWarningDialog(final int channelIndex, final boolean isRetry) {
        if (activity.isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && activity.isDestroyed())) return;
        if (meteredWarningDialog != null && meteredWarningDialog.isShowing()) return;

        final DataUsageManager dum = dataUsageManager;
        if (dum == null) return;

        String netType = dum.getNetworkTypeName();
        String msg = activity.getString(R.string.net_metered_warn_msg, netType);

        meteredWarningDialog = new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.msg_metered_title))
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton(activity.getString(R.string.msg_metered_continue), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dum.setMeteredWarningDismissed(true);
                        if (listener != null) {
                            listener.onResumePlayback(channelIndex);
                        }
                    }
                })
                .setNegativeButton(activity.getString(R.string.msg_metered_audio), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dum.setMeteredWarningDismissed(true);
                        AppPreferences.getInstance(activity).setStreamQuality("audio_only");
                        if (listener != null) {
                            listener.onResumePlayback(channelIndex);
                        }
                        Toast.makeText(activity, activity.getString(R.string.net_audio_switched), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton(activity.getString(R.string.msg_metered_cancel), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (layoutNetworkAlert != null) {
                            layoutNetworkAlert.setVisibility(View.VISIBLE);
                        }
                        if (tvNetworkAlert != null) {
                            tvNetworkAlert.setText(activity.getString(R.string.net_metered_stopped, dum.getNetworkTypeName()));
                        }
                    }
                })
                .show();
    }

    public void onDestroy() {
        unregisterNetworkCallback();
        if (quotaExceededDialog != null && quotaExceededDialog.isShowing()) {
            try { quotaExceededDialog.dismiss(); } catch (Exception ignored) {}
            quotaExceededDialog = null;
        }
        if (meteredWarningDialog != null && meteredWarningDialog.isShowing()) {
            try { meteredWarningDialog.dismiss(); } catch (Exception ignored) {}
            meteredWarningDialog = null;
        }
        handler.removeCallbacksAndMessages(null);
    }
}
