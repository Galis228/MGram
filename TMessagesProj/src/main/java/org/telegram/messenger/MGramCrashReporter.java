package org.telegram.messenger;

import android.app.Activity;
import android.os.Build;
import android.text.TextUtils;
import android.util.Log;

import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * MGram: keeps a report when the app crashes and offers to send it on the next start.
 * The report has the place of the error, the app version, the phone model and Android version; no messages.
 */
public class MGramCrashReporter {

    private static final int MAX_MESSAGE = 3900;
    private static boolean installed;
    /** The screen that was open, to know where the crash happened. */
    public static volatile String lastScreen;

    private static File reportFile() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), "mgram_crash.txt");
    }

    public static void install() {
        if (installed || ApplicationLoader.applicationContext == null) {
            return;
        }
        installed = true;
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try {
                save(thread, error);
            } catch (Throwable ignore) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, error);
            } else {
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(10);
            }
        });
    }

    private static void save(Thread thread, Throwable error) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("MGram crash report\n");
        sb.append("Time: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())).append('\n');
        sb.append("MGram: build ").append(MGramUpdater.currentBuild()).append(" (").append(BuildVars.BUILD_VERSION_STRING).append(")\n");
        sb.append("Phone: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        sb.append("Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("Thread: ").append(thread != null ? thread.getName() : "?").append('\n');
        if (lastScreen != null) {
            sb.append("Screen: ").append(lastScreen).append('\n');
        }
        sb.append('\n').append(Log.getStackTraceString(error));
        try (FileOutputStream out = new FileOutputStream(reportFile())) {
            out.write(sb.toString().getBytes("UTF-8"));
            out.getFD().sync();
        }
    }

    public static boolean hasReport() {
        return ApplicationLoader.applicationContext != null && reportFile().exists();
    }

    public static String readReport() {
        File file = reportFile();
        if (!file.exists()) {
            return null;
        }
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] data = new byte[(int) Math.min(file.length(), 256 * 1024)];
            int read = 0, r;
            while (read < data.length && (r = in.read(data, read, data.length - read)) > 0) {
                read += r;
            }
            return new String(data, 0, read, "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    public static void deleteReport() {
        reportFile().delete();
    }

    /** The report shortened for one message: the header, the first lines of the error and of every "Caused by". */
    public static String shortReport(String report) {
        if (report == null || report.length() <= MAX_MESSAGE) {
            return report;
        }
        StringBuilder out = new StringBuilder();
        String[] lines = report.split("\n");
        int inBlock = 0;
        for (String line : lines) {
            boolean frame = line.trim().startsWith("at ") || line.trim().startsWith("...");
            if (!frame) {
                inBlock = 0;
                out.append(line).append('\n');
            } else if (inBlock < 14) {
                inBlock++;
                out.append(line).append('\n');
            }
            if (out.length() > MAX_MESSAGE) {
                break;
            }
        }
        return out.length() > MAX_MESSAGE ? out.substring(0, MAX_MESSAGE) : out.toString();
    }

    private static boolean shownThisRun;

    /** Shows the report of the last crash once, after the app is unlocked. */
    public static void showIfNeeded(Activity activity) {
        if (shownThisRun || activity == null || !hasReport() || SharedConfig.isWaitingForPasscodeEnter) {
            return;
        }
        shownThisRun = true;
        AndroidUtilities.runOnUIThread(() -> {
            final String report = readReport();
            if (TextUtils.isEmpty(report) || activity.isFinishing()) {
                deleteReport();
                return;
            }
            final String text = shortReport(report);
            try {
                AlertDialog.Builder builder = new AlertDialog.Builder(activity);
                builder.setTitle(LocaleController.getString(R.string.MGramCrashTitle));
                builder.setMessage(LocaleController.getString(R.string.MGramCrashText));
                builder.setPositiveButton(LocaleController.getString(R.string.MGramCrashSend), (d, w) -> {
                    int account = UserConfig.selectedAccount;
                    long self = UserConfig.getInstance(account).getClientUserId();
                    if (self != 0) {
                        SendMessagesHelper.getInstance(account).sendMessage(SendMessagesHelper.SendMessageParams.of(text, self));
                        android.widget.Toast.makeText(activity, LocaleController.getString(R.string.MGramCrashSent), android.widget.Toast.LENGTH_SHORT).show();
                    }
                    deleteReport();
                });
                builder.setNeutralButton(LocaleController.getString(R.string.MGramCrashCopy), (d, w) -> {
                    AndroidUtilities.addToClipboard(report);
                    deleteReport();
                });
                builder.setNegativeButton(LocaleController.getString(R.string.Close), (d, w) -> deleteReport());
                builder.show();
            } catch (Exception e) {
                FileLog.e(e);
            }
        }, 1200);
    }

    /** Remembers the open screen (called when a fragment is shown). */
    public static void onScreen(BaseFragment fragment) {
        if (fragment != null) {
            lastScreen = fragment.getClass().getSimpleName();
        }
    }
}
