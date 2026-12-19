package com.vezir.tv;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * VezirTV - Uyku Zamanlayıcısı Yöneticisi
 * Belirlenen süre sonunda uygulamayı kapatma ve geri sayım arayüzünü tek merkezden yönetir (DRY).
 */
public class SleepTimerManager {

    public interface OnSleepTimeoutListener {
        void onSleepTimeout();
    }

    private final Activity activity;
    private final OnSleepTimeoutListener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView tvSleepStatus;
    private SelectorGroupHelper<Integer> sleepTimerGroup;
    private long sleepTimerEndTime = 0;
    private Runnable sleepTimerRunnable;

    private final Runnable sleepTimerTickRunnable = new Runnable() {
        @Override
        public void run() {
            updateSleepTimerDisplay();
            if (sleepTimerEndTime > System.currentTimeMillis()) {
                handler.postDelayed(this, 1000);
            }
        }
    };

    public SleepTimerManager(Activity activity, OnSleepTimeoutListener listener) {
        this.activity = activity;
        this.listener = listener;
    }

    public void initViews(View root) {
        if (root == null) return;
        tvSleepStatus = root.findViewById(R.id.tv_sleep_status);
        Button btnSleepOff = root.findViewById(R.id.btn_sleep_off);
        Button btnSleep15 = root.findViewById(R.id.btn_sleep_15);
        Button btnSleep30 = root.findViewById(R.id.btn_sleep_30);
        Button btnSleep60 = root.findViewById(R.id.btn_sleep_60);
        Button btnSleep90 = root.findViewById(R.id.btn_sleep_90);
        Button btnSleep120 = root.findViewById(R.id.btn_sleep_120);

        sleepTimerGroup = new SelectorGroupHelper<Integer>()
                .setActiveColor(AppColors.ACTIVE_GREEN)
                .setOnSelectedListener(new SelectorGroupHelper.OnSelectedListener<Integer>() {
                    @Override
                    public void onSelected(Integer minutes) {
                        setSleepTimer(minutes);
                    }
                })
                .addOption(btnSleepOff, 0, activity.getString(R.string.sleep_lbl_off))
                .addOption(btnSleep15, 15, activity.getString(R.string.sleep_lbl_15))
                .addOption(btnSleep30, 30, activity.getString(R.string.sleep_lbl_30))
                .addOption(btnSleep60, 60, activity.getString(R.string.sleep_lbl_60))
                .addOption(btnSleep90, 90, activity.getString(R.string.sleep_lbl_90))
                .addOption(btnSleep120, 120, activity.getString(R.string.sleep_lbl_120));

        updateSleepTimerButtons(0);
        updateSleepTimerDisplay();
    }

    public void setSleepTimer(int minutes) {
        handler.removeCallbacks(sleepTimerTickRunnable);
        if (sleepTimerRunnable != null) {
            handler.removeCallbacks(sleepTimerRunnable);
            sleepTimerRunnable = null;
        }

        if (minutes <= 0) {
            sleepTimerEndTime = 0;
            updateSleepTimerButtons(0);
            updateSleepTimerDisplay();
            Toast.makeText(activity, activity.getString(R.string.msg_sleep_off), Toast.LENGTH_SHORT).show();
            return;
        }

        sleepTimerEndTime = System.currentTimeMillis() + (minutes * 60 * 1000L);
        sleepTimerRunnable = new Runnable() {
            @Override
            public void run() {
                Toast.makeText(activity, activity.getString(R.string.msg_exit_goodnight), Toast.LENGTH_LONG).show();
                if (listener != null) {
                    listener.onSleepTimeout();
                } else {
                    activity.finish();
                }
            }
        };

        handler.postDelayed(sleepTimerRunnable, minutes * 60 * 1000L);
        handler.post(sleepTimerTickRunnable);
        updateSleepTimerButtons(minutes);
        Toast.makeText(activity, activity.getString(R.string.msg_sleep_set, minutes), Toast.LENGTH_SHORT).show();
    }

    public void updateSleepTimerDisplay() {
        if (tvSleepStatus == null) return;
        if (sleepTimerEndTime <= System.currentTimeMillis()) {
            tvSleepStatus.setText(activity.getString(R.string.sleep_off));
            tvSleepStatus.setTextColor(AppColors.TEXT_MUTED);
        } else {
            long remainingSec = (sleepTimerEndTime - System.currentTimeMillis()) / 1000;
            if (remainingSec < 0) remainingSec = 0;
            long mins = remainingSec / 60;
            long secs = remainingSec % 60;
            tvSleepStatus.setText(activity.getString(R.string.msg_sleep_remaining, mins, secs));
            tvSleepStatus.setTextColor(AppColors.AMBER_GOLD);
        }
    }

    public void updateSleepTimerButtons(int activeMinutes) {
        if (sleepTimerGroup != null) {
            sleepTimerGroup.updateSelection(activeMinutes);
        }
    }

    public boolean isTimerActive() {
        return sleepTimerEndTime > System.currentTimeMillis();
    }

    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (sleepTimerRunnable != null) {
            handler.removeCallbacks(sleepTimerRunnable);
            sleepTimerRunnable = null;
        }
    }
}
