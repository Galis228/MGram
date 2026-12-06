package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.ui.ActionBar.AlertDialog;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MGram: updates from GitHub Releases.
 * A release is tagged build-N (N = MGRAM_BUILD of that build) and carries one APK.
 */
public class MGramUpdater {

    public static final String REPOSITORY = "Galis228/MGram";
    private static final String LATEST_RELEASE_URL = "https://api.github.com/repos/" + REPOSITORY + "/releases/latest";
    private static final long AUTO_CHECK_INTERVAL = 6 * 60 * 60 * 1000L;

    public static class Release {
        public int build;
        public String tag;
        public String name;
        public String notes;
        public String apkUrl;
        public long apkSize;
    }

    private static boolean checking;
    private static boolean downloading;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("mgram_updater", Context.MODE_PRIVATE);
    }

    public static int currentBuild() {
        return BuildConfig.MGRAM_BUILD;
    }

    /** Called when the app comes to the foreground. */
    public static void autoCheck(Activity activity) {
        MGramConfig.load();
        if (!MGramConfig.autoUpdate) {
            return;
        }
        long last = prefs().getLong("lastCheck", 0);
        if (Math.abs(System.currentTimeMillis() - last) < AUTO_CHECK_INTERVAL) {
            return;
        }
        check(activity, false);
    }

    /**
     * @param manual the user asked: report "no updates" and errors, ignore a skipped release
     */
    public static void check(Activity activity, boolean manual) {
        if (checking || downloading) {
            return;
        }
        checking = true;
        Utilities.globalQueue.postRunnable(() -> {
            Release release = null;
            Exception error = null;
            try {
                release = fetchLatest();
                prefs().edit().putLong("lastCheck", System.currentTimeMillis()).apply();
            } catch (Exception e) {
                error = e;
                FileLog.e(e);
            }
            final Release r = release;
            final Exception err = error;
            AndroidUtilities.runOnUIThread(() -> {
                checking = false;
                if (activity == null || activity.isFinishing()) {
                    return;
                }
                if (err != null || r == null) {
                    if (manual) {
                        Toast.makeText(activity, LocaleController.getString(R.string.MGramUpdateCheckFailed), Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                boolean newer = r.build > currentBuild();
                if (!newer) {
                    if (manual) {
                        Toast.makeText(activity, LocaleController.getString(R.string.MGramUpdateNone), Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                if (!manual && prefs().getInt("skippedBuild", 0) == r.build) {
                    return;
                }
                showUpdateDialog(activity, r);
            });
        });
    }

    private static Release fetchLatest() throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(LATEST_RELEASE_URL).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        connection.setRequestProperty("User-Agent", "MGram-Android");
        try {
            int code = connection.getResponseCode();
            if (code == 404) {
                return null; // no releases yet
            }
            if (code != 200) {
                throw new Exception("GitHub responded " + code);
            }
            JSONObject json = new JSONObject(readAll(connection.getInputStream()));
            Release release = new Release();
            release.tag = json.optString("tag_name");
            release.name = json.optString("name", release.tag);
            release.notes = json.optString("body", "");
            Matcher m = Pattern.compile("(\\d+)").matcher(release.tag);
            release.build = m.find() ? Integer.parseInt(m.group(1)) : 0;
            JSONArray assets = json.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.getJSONObject(i);
                    if (asset.optString("name").endsWith(".apk")) {
                        release.apkUrl = asset.optString("browser_download_url");
                        release.apkSize = asset.optLong("size");
                        break;
                    }
                }
            }
            if (release.build <= 0 || TextUtils.isEmpty(release.apkUrl)) {
                return null;
            }
            return release;
        } finally {
            connection.disconnect();
        }
    }

    private static String readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = input.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            return out.toString("UTF-8");
        }
    }

    private static void showUpdateDialog(Activity activity, Release release) {
        StringBuilder message = new StringBuilder();
        message.append(LocaleController.formatString(R.string.MGramUpdateMessage, release.name));
        if (!TextUtils.isEmpty(release.notes)) {
            message.append("\n\n").append(release.notes.trim());
        }
        new AlertDialog.Builder(activity)
                .setTitle(LocaleController.getString(R.string.MGramUpdateTitle))
                .setMessage(message)
                .setPositiveButton(LocaleController.getString(R.string.MGramUpdateInstall), (dialog, which) -> download(activity, release))
                .setNegativeButton(LocaleController.getString(R.string.MGramUpdateLater), null)
                .setNeutralButton(LocaleController.getString(R.string.MGramUpdateSkip), (dialog, which) -> prefs().edit().putInt("skippedBuild", release.build).apply())
                .show();
    }

    private static File apkFile() {
        // files/cache is shared through the app's FileProvider (provider_paths.xml)
        File dir = new File(ApplicationLoader.applicationContext.getFilesDir(), "cache");
        dir.mkdirs();
        return new File(dir, "mgram-update.apk");
    }

    private static void download(Activity activity, Release release) {
        if (downloading) {
            return;
        }
        downloading = true;
        final AlertDialog progress = new AlertDialog(activity, AlertDialog.ALERT_TYPE_LOADING);
        progress.setTitle(LocaleController.getString(R.string.MGramUpdateDownloading));
        progress.setMessage(release.name);
        progress.setCanCancel(false);
        progress.setCanceledOnTouchOutside(false);
        progress.show();

        Utilities.globalQueue.postRunnable(() -> {
            File target = apkFile();
            File partial = new File(target.getPath() + ".part");
            boolean ok = false;
            try {
                HttpURLConnection connection = (HttpURLConnection) new URL(release.apkUrl).openConnection();
                connection.setInstanceFollowRedirects(true);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.setRequestProperty("User-Agent", "MGram-Android");
                try {
                    if (connection.getResponseCode() != 200) {
                        throw new Exception("download responded " + connection.getResponseCode());
                    }
                    long total = connection.getContentLengthLong() > 0 ? connection.getContentLengthLong() : release.apkSize;
                    try (InputStream in = connection.getInputStream(); OutputStream out = new FileOutputStream(partial)) {
                        byte[] buffer = new byte[64 * 1024];
                        long done = 0;
                        int lastPercent = -1;
                        int n;
                        while ((n = in.read(buffer)) > 0) {
                            out.write(buffer, 0, n);
                            done += n;
                            if (total > 0) {
                                int percent = (int) (done * 100 / total);
                                if (percent != lastPercent) {
                                    lastPercent = percent;
                                    AndroidUtilities.runOnUIThread(() -> progress.setProgress(percent));
                                }
                            }
                        }
                    }
                } finally {
                    connection.disconnect();
                }
                target.delete();
                ok = partial.renameTo(target);
            } catch (Exception e) {
                FileLog.e(e);
                partial.delete();
            }
            final boolean success = ok;
            AndroidUtilities.runOnUIThread(() -> {
                downloading = false;
                try {
                    progress.dismiss();
                } catch (Exception ignore) {
                }
                if (!success) {
                    Toast.makeText(activity, LocaleController.getString(R.string.MGramUpdateDownloadFailed), Toast.LENGTH_LONG).show();
                    return;
                }
                install(activity, target);
            });
        });
    }

    private static void install(Activity activity, File apk) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(activity, LocaleController.getString(R.string.MGramUpdateAllowInstall), Toast.LENGTH_LONG).show();
            try {
                activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + activity.getPackageName())));
            } catch (Exception e) {
                FileLog.e(e);
            }
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri = FileProvider.getUriForFile(activity, ApplicationLoader.getApplicationId() + ".provider", apk);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            FileLog.e(e);
            Toast.makeText(activity, LocaleController.getString(R.string.MGramUpdateDownloadFailed), Toast.LENGTH_LONG).show();
        }
    }
}
