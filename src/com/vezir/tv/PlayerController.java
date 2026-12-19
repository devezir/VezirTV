package com.vezir.tv;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.Map;

/**
 * VezirTV - Medya Oynatıcı ve Görüntü Oranı Kontrolcüsü (Player Controller)
 * Android MediaPlayer, video boyutları, oynat/duraklat ve ekran en/boy oranını tek merkezden yönetir (DRY).
 */
public class PlayerController implements MediaPlayer.OnPreparedListener,
        MediaPlayer.OnErrorListener, MediaPlayer.OnVideoSizeChangedListener, MediaPlayer.OnInfoListener {

    public interface PlayerEventListener {
        void onPrepared();
        void onError(int what, int extra);
        void onVideoSizeChanged(int width, int height);
        void onInfo(int what, int extra);
    }

    private final Context context;
    private final SurfaceView surfaceView;
    private SurfaceHolder surfaceHolder;
    private final PlayerEventListener listener;

    private MediaPlayer mediaPlayer;
    private int aspectRatioMode = 0; // 0: Stretch (Tam Ekran), 1: Fit (16:9 Orantılı)
    private int videoWidth = 0;
    private int videoHeight = 0;

    public PlayerController(Context context, SurfaceView surfaceView, PlayerEventListener listener) {
        this.context = context;
        this.surfaceView = surfaceView;
        this.listener = listener;

        AppPreferences ap = AppPreferences.getInstance(context);
        this.aspectRatioMode = ap.getAspectRatioMode();

        if (surfaceView != null) {
            this.surfaceHolder = surfaceView.getHolder();
        }
    }

    public void setSurfaceHolder(SurfaceHolder holder) {
        this.surfaceHolder = holder;
        if (mediaPlayer != null && holder != null) {
            try {
                mediaPlayer.setDisplay(holder);
            } catch (Exception ignored) {}
        }
    }

    public void startStream(String streamUrl, Map<String, String> headers, boolean isAudioOnly) throws Exception {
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

        if (isAudioOnly) {
            mediaPlayer.setDisplay(null);
        } else {
            mediaPlayer.setDisplay(surfaceHolder);
        }

        mediaPlayer.setDataSource(context, Uri.parse(streamUrl), headers);
        mediaPlayer.prepareAsync();
    }

    @Override
    public void onPrepared(MediaPlayer mp) {
        if (listener != null) listener.onPrepared();
    }

    @Override
    public boolean onError(MediaPlayer mp, int what, int extra) {
        if (listener != null) {
            listener.onError(what, extra);
            return true;
        }
        return false;
    }

    @Override
    public void onVideoSizeChanged(MediaPlayer mp, int width, int height) {
        this.videoWidth = width;
        this.videoHeight = height;
        if (listener != null) listener.onVideoSizeChanged(width, height);
    }

    @Override
    public boolean onInfo(MediaPlayer mp, int what, int extra) {
        if (listener != null) {
            listener.onInfo(what, extra);
            return true;
        }
        return false;
    }

    public boolean togglePlayPause() {
        if (mediaPlayer == null) return false;
        try {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
                return false;
            } else {
                mediaPlayer.start();
                return true;
            }
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isPlaying() {
        if (mediaPlayer == null) return false;
        try {
            return mediaPlayer.isPlaying();
        } catch (Exception e) {
            return false;
        }
    }

    public void start() {
        if (mediaPlayer != null) {
            try {
                mediaPlayer.start();
            } catch (Exception ignored) {}
        }
    }

    public void pause() {
        if (mediaPlayer != null) {
            try {
                mediaPlayer.pause();
            } catch (Exception ignored) {}
        }
    }

    public void stop() {
        if (mediaPlayer != null) {
            try {
                mediaPlayer.stop();
            } catch (Exception ignored) {}
        }
    }

    public void reset() {
        if (mediaPlayer != null) {
            try {
                mediaPlayer.reset();
            } catch (Exception ignored) {}
        }
    }

    public void release() {
        if (mediaPlayer != null) {
            try {
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
    }

    public MediaPlayer getMediaPlayer() {
        return mediaPlayer;
    }

    public int getAspectRatioMode() {
        return aspectRatioMode;
    }

    public void setAspectRatioMode(int mode) {
        this.aspectRatioMode = mode;
        AppPreferences.getInstance(context).setAspectRatioMode(mode);
    }

    public int toggleAspectRatio(View rootView) {
        aspectRatioMode = (aspectRatioMode + 1) % 2;
        AppPreferences.getInstance(context).setAspectRatioMode(aspectRatioMode);
        applyAspectRatio(rootView);
        return aspectRatioMode;
    }

    public void applyAspectRatio(View rootView) {
        if (surfaceView == null) return;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) surfaceView.getLayoutParams();
        if (aspectRatioMode == 0 || videoWidth == 0 || videoHeight == 0) {
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.gravity = Gravity.CENTER;
        } else {
            int viewWidth = (rootView != null) ? rootView.getWidth() : surfaceView.getWidth();
            int viewHeight = (rootView != null) ? rootView.getHeight() : surfaceView.getHeight();
            if (viewWidth > 0 && viewHeight > 0) {
                float videoRatio = (float) videoWidth / (float) videoHeight;
                float screenRatio = (float) viewWidth / (float) viewHeight;

                if (videoRatio > screenRatio) {
                    lp.width = viewWidth;
                    lp.height = (int) (viewWidth / videoRatio);
                } else {
                    lp.height = viewHeight;
                    lp.width = (int) (viewHeight * videoRatio);
                }
                lp.gravity = Gravity.CENTER;
            }
        }
        surfaceView.setLayoutParams(lp);
    }

    public void setVideoSize(int width, int height) {
        this.videoWidth = width;
        this.videoHeight = height;
    }

    public int getVideoWidth() {
        return videoWidth;
    }

    public int getVideoHeight() {
        return videoHeight;
    }

    public String getLiveResolutionText() {
        if (videoWidth > 0 && videoHeight > 0) {
            String resLabel = videoHeight + "p";
            if (videoHeight >= 1080) resLabel = "1080p FHD";
            else if (videoHeight >= 720) resLabel = "720p HD";
            else if (videoHeight >= 576) resLabel = "576p SD";
            else if (videoHeight >= 480) resLabel = "480p SD";
            else if (videoHeight >= 360) resLabel = "360p";
            return videoWidth + "x" + videoHeight + " (" + resLabel + ")";
        }
        return "Bilinmiyor";
    }
}
