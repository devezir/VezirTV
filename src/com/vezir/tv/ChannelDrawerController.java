package com.vezir.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * VezirTV - Sol Kanal Çekmecesi Kontrolcüsü (ChannelDrawerController)
 * Sol çekmece, canlı arama, kategori filtreleme ve kanal sıralama diyaloglarını yönetir (DRY).
 */
public class ChannelDrawerController {

    public interface ChannelDrawerListener {
        void onChannelSelected(Channel channel);
        void onToggleFavorite(Channel channel);
        void onChannelsModified();
        void onCloseRequested();
    }

    private final Activity activity;
    private final ChannelManager channelManager;
    private final ChannelAdapter channelAdapter;
    private final ChannelDrawerListener listener;

    private ListView lvChannels;
    private TextView tvDrawerFooterHint;
    private EditText etChannelSearch;
    private Button btnClearSearch;
    private Button btnCloseDrawer;

    public ChannelDrawerController(Activity activity, ChannelManager channelManager,
                                   ChannelAdapter channelAdapter, ChannelDrawerListener listener) {
        this.activity = activity;
        this.channelManager = channelManager;
        this.channelAdapter = channelAdapter;
        this.listener = listener;
    }

    public void initViews(View root) {
        if (root == null) return;

        lvChannels = root.findViewById(R.id.lv_channels);
        tvDrawerFooterHint = root.findViewById(R.id.tv_drawer_footer_hint);
        etChannelSearch = root.findViewById(R.id.et_channel_search);
        btnClearSearch = root.findViewById(R.id.btn_clear_search);
        btnCloseDrawer = root.findViewById(R.id.btn_close_drawer);

        if (lvChannels != null) {
            lvChannels.setAdapter(channelAdapter);
            lvChannels.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    if (position >= 0 && position < channelAdapter.getCount()) {
                        Channel ch = channelAdapter.getItem(position);
                        if (listener != null) {
                            listener.onChannelSelected(ch);
                        }
                    }
                }
            });
            lvChannels.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
                @Override
                public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                    if (position >= 0 && position < channelAdapter.getCount()) {
                        Channel ch = channelAdapter.getItem(position);
                        if (listener != null) {
                            listener.onToggleFavorite(ch);
                        }
                        return true;
                    }
                    return false;
                }
            });
        }

        if (btnCloseDrawer != null) {
            btnCloseDrawer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onCloseRequested();
                    }
                }
            });
        }

        setupCategories(root);
        setupChannelSearch();
    }

    public void onDrawerOpened(int currentChannelIndex) {
        if (etChannelSearch != null && etChannelSearch.getText().length() > 0) {
            etChannelSearch.setText("");
        }

        List<Channel> activeList = channelManager.getActiveChannels();
        channelAdapter.updateList(activeList);

        if (lvChannels != null) {
            lvChannels.requestFocus();
            Channel current = channelManager.getChannelByIndex(currentChannelIndex);
            if (current != null) {
                int selectPos = -1;
                for (int i = 0; i < channelAdapter.getCount(); i++) {
                    Channel c = channelAdapter.getItem(i);
                    if (c != null && c.getId() == current.getId()) {
                        selectPos = i;
                        break;
                    }
                }
                if (selectPos >= 0) {
                    lvChannels.setSelection(selectPos);
                }
            }
        }
    }

    private void setupCategories(View root) {
        int[] buttonIds = {
                R.id.btn_cat_all,
                R.id.btn_cat_fav,
                R.id.btn_cat_national,
                R.id.btn_cat_news,
                R.id.btn_cat_sports,
                R.id.btn_cat_doc,
                R.id.btn_cat_kids,
                R.id.btn_cat_music,
                R.id.btn_cat_culture
        };

        final String[] categories = {
                "Tümü",
                "Favoriler",
                "Ulusal",
                "Haber",
                "Spor",
                "Belgesel",
                "Çocuk",
                "Müzik",
                "Kültür"
        };

        for (int i = 0; i < buttonIds.length; i++) {
            Button btn = root.findViewById(buttonIds[i]);
            if (btn == null) continue;
            final String cat = categories[i];
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    List<Channel> filtered = channelManager.getChannelsByCategory(cat, activity);
                    channelAdapter.updateList(filtered);
                }
            });
        }
    }

    private void setupChannelSearch() {
        if (etChannelSearch == null) return;

        etChannelSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString();
                if (query.trim().isEmpty()) {
                    if (btnClearSearch != null) btnClearSearch.setVisibility(View.GONE);
                    List<Channel> active = channelManager.getActiveChannels();
                    channelAdapter.updateList(active);
                } else {
                    if (btnClearSearch != null) btnClearSearch.setVisibility(View.VISIBLE);
                    List<Channel> results = channelManager.searchChannels(query);
                    channelAdapter.updateList(results);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        if (btnClearSearch != null) {
            btnClearSearch.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    etChannelSearch.setText("");
                    hideKeyboard();
                }
            });
        }
    }

    public void showChannelSortMenu(final int position) {
        if (position < 0 || position >= channelManager.getAllChannels().size()) return;
        final Channel ch = channelManager.getAllChannels().get(position);

        String[] options = {
                activity.getString(R.string.ch_sort_opt_num),
                activity.getString(R.string.ch_sort_opt_top),
                activity.getString(R.string.ch_sort_opt_bottom)
        };

        new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.ch_sort_title, ch.getName(), ch.getId()))
                .setItems(options, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0:
                                promptTargetPosition(position, ch);
                                break;
                            case 1:
                                channelManager.moveChannel(position, 0, activity);
                                refreshAfterSort(activity.getString(R.string.ch_moved_top, ch.getName()));
                                break;
                            case 2:
                                int lastIdx = channelManager.getAllChannels().size() - 1;
                                channelManager.moveChannel(position, lastIdx, activity);
                                refreshAfterSort(activity.getString(R.string.ch_moved_bottom, ch.getName()));
                                break;
                        }
                    }
                })
                .setNegativeButton(activity.getString(R.string.msg_metered_cancel), null)
                .show();
    }

    private void promptTargetPosition(final int fromPosition, final Channel ch) {
        final int totalCount = channelManager.getAllChannels().size();
        promptTextInput(activity.getString(R.string.ch_move_title),
                activity.getString(R.string.ch_move_msg, ch.getName(), totalCount),
                activity.getString(R.string.ch_move_hint),
                InputType.TYPE_CLASS_NUMBER,
                activity.getString(R.string.ch_move_btn),
                new TextInputCallback() {
                    @Override
                    public void onInput(String text) {
                        if (text.isEmpty()) return;
                        try {
                            int targetNum = Integer.parseInt(text);
                            if (targetNum < 1) targetNum = 1;
                            if (targetNum > totalCount) targetNum = totalCount;
                            int targetIndex = targetNum - 1;

                            channelManager.moveChannel(fromPosition, targetIndex, activity);
                            refreshAfterSort(activity.getString(R.string.ch_moved_to, ch.getName(), targetNum));
                        } catch (NumberFormatException ignored) {}
                    }
                });
    }

    private void refreshAfterSort(String toastMsg) {
        channelAdapter.updateList(channelManager.getActiveChannels());
        if (listener != null) {
            listener.onChannelsModified();
        }
        if (toastMsg != null && !toastMsg.isEmpty()) {
            Toast.makeText(activity, toastMsg, Toast.LENGTH_SHORT).show();
        }
    }

    public interface TextInputCallback {
        void onInput(String text);
    }

    public void promptTextInput(String title, String message, String hint, int inputType, String positiveBtn, final TextInputCallback callback) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle(title);
        if (message != null && !message.isEmpty()) builder.setMessage(message);

        final EditText input = new EditText(activity);
        if (inputType != 0) input.setInputType(inputType);
        input.setSingleLine(true);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(AppColors.TEXT_MUTED);
        if (hint != null) input.setHint(hint);

        FrameLayout container = new FrameLayout(activity);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        int margin = (int) (18 * activity.getResources().getDisplayMetrics().density);
        params.leftMargin = margin;
        params.rightMargin = margin;
        params.topMargin = margin / 2;
        params.bottomMargin = margin / 2;
        input.setLayoutParams(params);
        container.addView(input);
        builder.setView(container);

        builder.setPositiveButton(positiveBtn != null ? positiveBtn : activity.getString(R.string.msg_btn_ok), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String text = input.getText().toString().trim();
                if (callback != null) callback.onInput(text);
            }
        });
        builder.setNegativeButton(activity.getString(R.string.msg_metered_cancel), null);
        builder.show();
    }

    public void hideKeyboard() {
        if (etChannelSearch != null) {
            InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(etChannelSearch.getWindowToken(), 0);
            }
        }
    }

    public ListView getListView() {
        return lvChannels;
    }
}
