package com.vezir.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import java.util.Collections;
import java.util.List;

/**
 * VezirTV - 24 Saatlik EPG Program Rehberi Çekmecesi Kontrolcüsü (EpgDrawerController)
 * Sağ çekmece, yayın akışı listesi, canlı yayın imleci ve program detaylarını yönetir (DRY).
 */
public class EpgDrawerController {

    public interface EpgDrawerListener {
        void onCloseRequested();
    }

    private final Activity activity;
    private final EpgManager epgManager;
    private final EpgProgramAdapter epgProgramAdapter;
    private final EpgDrawerListener listener;

    private TextView tvEpgDrawerTitle;
    private TextView tvEpgDrawerInfo;
    private ListView lvEpgPrograms;
    private Button btnCloseEpgDrawer;

    public EpgDrawerController(Activity activity, EpgManager epgManager,
                               EpgProgramAdapter epgProgramAdapter, EpgDrawerListener listener) {
        this.activity = activity;
        this.epgManager = epgManager;
        this.epgProgramAdapter = epgProgramAdapter;
        this.listener = listener;
    }

    public void initViews(View root) {
        if (root == null) return;

        tvEpgDrawerTitle = root.findViewById(R.id.tv_epg_drawer_title);
        tvEpgDrawerInfo = root.findViewById(R.id.tv_epg_drawer_info);
        lvEpgPrograms = root.findViewById(R.id.lv_epg_programs);
        btnCloseEpgDrawer = root.findViewById(R.id.btn_close_epg_drawer);

        if (lvEpgPrograms != null) {
            lvEpgPrograms.setAdapter(epgProgramAdapter);
            lvEpgPrograms.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    if (position >= 0 && position < epgProgramAdapter.getCount()) {
                        EpgProgram p = epgProgramAdapter.getItem(position);
                        showProgramDetailDialog(p);
                    }
                }
            });
        }

        if (btnCloseEpgDrawer != null) {
            btnCloseEpgDrawer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onCloseRequested();
                    }
                }
            });
        }
    }

    public void openEpgDrawer(Channel currentChannel, float scaleFactor) {
        if (currentChannel == null) return;

        if (tvEpgDrawerTitle != null) {
            tvEpgDrawerTitle.setText(activity.getString(R.string.epg_title_fmt, currentChannel.getName()));
        }

        boolean isEpgEnabled = AppPreferences.getInstance(activity).isEpgEnabled();
        List<EpgProgram> programs = (epgManager != null && isEpgEnabled)
                ? epgManager.getProgramsForChannel(currentChannel)
                : Collections.<EpgProgram>emptyList();

        if (epgProgramAdapter != null) {
            epgProgramAdapter.setUiScale(scaleFactor);
            epgProgramAdapter.setPrograms(programs);
        }

        if (tvEpgDrawerInfo != null) {
            if (!isEpgEnabled) {
                tvEpgDrawerInfo.setText(activity.getString(R.string.msg_epg_disabled_info));
                tvEpgDrawerInfo.setVisibility(View.VISIBLE);
            } else if (programs.isEmpty()) {
                if (epgManager != null && epgManager.isUpdating()) {
                    tvEpgDrawerInfo.setText(activity.getString(R.string.epg_updating_info));
                } else {
                    tvEpgDrawerInfo.setText(activity.getString(R.string.msg_epg_no_data));
                }
                tvEpgDrawerInfo.setVisibility(View.VISIBLE);
            } else {
                tvEpgDrawerInfo.setVisibility(View.GONE);
            }
        }

        if (lvEpgPrograms != null) {
            lvEpgPrograms.requestFocus();
            int liveIndex = -1;
            for (int i = 0; i < programs.size(); i++) {
                if (programs.get(i).isCurrentlyAiring()) {
                    liveIndex = i;
                    break;
                }
            }
            if (liveIndex >= 0) {
                final int pos = liveIndex;
                lvEpgPrograms.setSelection(pos);
                lvEpgPrograms.post(new Runnable() {
                    @Override
                    public void run() {
                        lvEpgPrograms.setSelection(pos);
                    }
                });
            }
        }
    }

    private void showProgramDetailDialog(EpgProgram program) {
        if (program == null || activity.isFinishing()) return;

        String desc = program.getDescription();
        if (desc == null || desc.trim().isEmpty()) {
            desc = activity.getString(R.string.epg_no_desc);
        }

        new AlertDialog.Builder(activity)
                .setTitle("📺 " + program.getTitle())
                .setMessage(activity.getString(R.string.epg_time_fmt, program.getFormattedTimeRange(), desc))
                .setPositiveButton(activity.getString(R.string.msg_btn_close), null)
                .show();
    }

    public ListView getListView() {
        return lvEpgPrograms;
    }
}
