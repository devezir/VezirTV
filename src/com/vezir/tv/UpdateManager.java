package com.vezir.tv;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

/**
 * VezirTV - Google Play Store Güncelleme Yönlendiricisi
 * Play Store politikalarına tam uyumluluk için uygulama içi APK indirme içermez;
 * kullanıcıyı doğrudan Google Play Store uygulama sayfasına yönlendirir.
 */
public class UpdateManager {

    private final Activity activity;

    public UpdateManager(Activity activity) {
        this.activity = activity;
    }

    public void onResume() {
        // Play Store sürümünde uygulama içi APK kurulumu yapılmaz.
    }

    public int getAppVersionCode() {
        try {
            return activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 1;
        }
    }

    public String getAppVersionName() {
        try {
            return activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "1.0.0";
        }
    }

    public void checkUpdatesOnline() {
        openPlayStore();
    }

    public void openPlayStore() {
        String pkg = activity.getPackageName();
        try {
            Intent marketIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + pkg));
            marketIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(marketIntent);
        } catch (Exception e) {
            try {
                Intent webIntent = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=" + pkg));
                activity.startActivity(webIntent);
            } catch (Exception ex) {
                Toast.makeText(activity, activity.getString(R.string.msg_store_error), Toast.LENGTH_SHORT).show();
            }
        }
    }

    public void openInBrowser(String url) {
        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            activity.startActivity(browserIntent);
        } catch (Exception e) {
            Toast.makeText(activity, activity.getString(R.string.msg_browser_error, e.getMessage()), Toast.LENGTH_SHORT).show();
        }
    }
}
