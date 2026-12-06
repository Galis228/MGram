package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.text.TextUtils;

import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import org.telegram.messenger.DialogObject;
import org.telegram.tgnet.TLRPC;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

/**
 * MGram: locked chats, hidden chats, a fake passcode and quiet hours.
 */
public class MGramPrivacy {

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("mgram_privacy", Context.MODE_PRIVATE);
    }

    // ---------- locked chats (fingerprint / screen lock) ----------

    /** Chats unlocked since the app came to the foreground. */
    private static final Set<String> unlockedNow = new HashSet<>();

    public static boolean isLocked(int account, long dialogId) {
        return dialogId != 0 && prefs().getBoolean("lock_" + account + "_" + dialogId, false);
    }

    public static void setLocked(int account, long dialogId, boolean value) {
        if (value) {
            prefs().edit().putBoolean("lock_" + account + "_" + dialogId, true).apply();
        } else {
            prefs().edit().remove("lock_" + account + "_" + dialogId).apply();
        }
        unlockedNow.remove(account + "_" + dialogId);
        lockedCache = null;
        hiddenVersion++;
    }

    public static boolean isUnlockedNow(int account, long dialogId) {
        return unlockedNow.contains(account + "_" + dialogId);
    }

    /** The app went to the background: every locked chat asks again. */
    public static void relockAll() {
        unlockedNow.clear();
    }

    private static int authenticators() {
        return Build.VERSION.SDK_INT >= 30
                ? BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL
                : BiometricManager.Authenticators.BIOMETRIC_WEAK;
    }

    /** Whether the phone has a fingerprint, face or (Android 11+) a screen lock to unlock with. */
    public static boolean canAuthenticate(Context context) {
        try {
            return BiometricManager.from(context).canAuthenticate(authenticators()) == BiometricManager.BIOMETRIC_SUCCESS;
        } catch (Throwable e) {
            return false;
        }
    }

    /** Asks for a fingerprint / screen lock. onSuccess or onFail runs on the UI thread. */
    public static void authenticate(FragmentActivity activity, CharSequence title, Runnable onSuccess, Runnable onFail) {
        if (activity == null) {
            if (onFail != null) onFail.run();
            return;
        }
        if (decoyMode) {
            // the fake passcode was used: nothing protected opens
            if (onFail != null) onFail.run();
            return;
        }
        try {
            BiometricPrompt.PromptInfo.Builder info = new BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setAllowedAuthenticators(authenticators());
            if (Build.VERSION.SDK_INT < 30) {
                info.setNegativeButtonText(LocaleController.getString(R.string.Cancel));
            }
            BiometricPrompt prompt = new BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    if (onSuccess != null) onSuccess.run();
                }

                @Override
                public void onAuthenticationError(int errorCode, CharSequence errString) {
                    if (onFail != null) onFail.run();
                }
            });
            prompt.authenticate(info.build());
        } catch (Throwable e) {
            FileLog.e(e);
            if (onFail != null) onFail.run();
        }
    }

    public static void markUnlocked(int account, long dialogId) {
        unlockedNow.add(account + "_" + dialogId);
    }

    // ---------- hidden chats ----------

    private static int hiddenVersion;

    public static boolean isHidden(int account, long dialogId) {
        return dialogId != 0 && prefs().getBoolean("hide_" + account + "_" + dialogId, false);
    }

    public static void setHidden(int account, long dialogId, boolean value) {
        if (value) {
            prefs().edit().putBoolean("hide_" + account + "_" + dialogId, true).apply();
        } else {
            prefs().edit().remove("hide_" + account + "_" + dialogId).apply();
        }
        hiddenCache = null;
        hiddenVersion++;
    }

    private static Set<String> hiddenCache;

    private static Set<String> hiddenKeys() {
        Set<String> set = hiddenCache;
        if (set == null) {
            set = new HashSet<>();
            for (String k : prefs().getAll().keySet()) {
                if (k.startsWith("hide_")) {
                    set.add(k.substring(5));
                }
            }
            hiddenCache = set;
        }
        return set;
    }

    public static ArrayList<Long> getHiddenDialogs(int account) {
        ArrayList<Long> out = new ArrayList<>();
        String prefix = account + "_";
        for (String k : hiddenKeys()) {
            if (k.startsWith(prefix)) {
                try {
                    out.add(Long.parseLong(k.substring(prefix.length())));
                } catch (NumberFormatException ignore) {
                }
            }
        }
        return out;
    }

    private static ArrayList<TLRPC.Dialog> lastSource, lastResult;
    private static TLRPC.Dialog lastFirst;
    private static int lastSize = -1, lastVersion = -1, lastAccount = -1;

    /** The chat list without hidden chats (a cached copy, made only when there are hidden chats). */
    public static ArrayList<TLRPC.Dialog> filterDialogs(int account, ArrayList<TLRPC.Dialog> source) {
        if (source == null || !concealsAny(account)) {
            return source;
        }
        if (source == lastSource && source.size() == lastSize && hiddenVersion == lastVersion && account == lastAccount && lastResult != null
                && (lastSize == 0 || source.get(0) == lastFirst)) {
            return lastResult;
        }
        ArrayList<TLRPC.Dialog> out = new ArrayList<>(source.size());
        for (int i = 0; i < source.size(); i++) {
            TLRPC.Dialog d = source.get(i);
            if (d == null || !conceals(account, d.id)) {
                out.add(d);
            }
        }
        lastSource = source;
        lastSize = source.size();
        lastFirst = lastSize == 0 ? null : source.get(0);
        lastVersion = hiddenVersion;
        lastAccount = account;
        lastResult = out;
        return out;
    }

    private static Set<String> lockedCache;

    private static Set<String> lockedKeys() {
        Set<String> set = lockedCache;
        if (set == null) {
            set = new HashSet<>();
            for (String k : prefs().getAll().keySet()) {
                if (k.startsWith("lock_")) {
                    set.add(k.substring(5));
                }
            }
            lockedCache = set;
        }
        return set;
    }

    private static boolean anyFor(Set<String> keys, int account) {
        String prefix = account + "_";
        for (String k : keys) {
            if (k.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the chat must not show up anywhere now: it is hidden, or locked while the fake passcode is in use. */
    public static boolean conceals(int account, long dialogId) {
        if (dialogId == 0) {
            return false;
        }
        String key = account + "_" + dialogId;
        return hiddenKeys().contains(key) || decoyMode && lockedKeys().contains(key);
    }

    /** The same for a user, chat or secret chat object from search results. */
    public static boolean concealsObject(int account, Object obj) {
        if (obj instanceof TLRPC.User) {
            return conceals(account, ((TLRPC.User) obj).id);
        } else if (obj instanceof TLRPC.Chat) {
            return conceals(account, -((TLRPC.Chat) obj).id);
        } else if (obj instanceof TLRPC.EncryptedChat) {
            return conceals(account, DialogObject.makeEncryptedDialogId(((TLRPC.EncryptedChat) obj).id));
        }
        return false;
    }

    private static boolean concealsAny(int account) {
        return anyFor(hiddenKeys(), account) || decoyMode && anyFor(lockedKeys(), account);
    }

    // ---------- fake passcode ----------

    /** True after the app was unlocked with the fake passcode, until the real one is used. */
    public static boolean decoyMode = prefs().getBoolean("decoy", false);

    /** Turns the decoy mode on or off and redraws the chat lists. */
    public static void setDecoyMode(boolean value) {
        if (decoyMode == value) {
            return;
        }
        decoyMode = value;
        prefs().edit().putBoolean("decoy", value).apply();
        hiddenVersion++;
        AndroidUtilities.runOnUIThread(() -> {
            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                if (UserConfig.getInstance(a).isClientActivated()) {
                    NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.dialogsNeedReload);
                }
            }
        });
    }

    private static String hash(String code) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(("mgram-fake-" + code).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static boolean hasFakePasscode() {
        return !TextUtils.isEmpty(prefs().getString("fakePin", null));
    }

    public static void setFakePasscode(String code) {
        if (TextUtils.isEmpty(code)) {
            prefs().edit().remove("fakePin").apply();
        } else {
            prefs().edit().putString("fakePin", hash(code)).apply();
        }
    }

    /** Called with a passcode Telegram rejected: the fake one unlocks the app in decoy mode. */
    public static boolean checkFakePasscode(String code) {
        String stored = prefs().getString("fakePin", null);
        if (!TextUtils.isEmpty(stored) && !TextUtils.isEmpty(code) && stored.equals(hash(code))) {
            setDecoyMode(true);
            return true;
        }
        return false;
    }

    // ---------- quiet hours ----------

    public static boolean quietEnabled() {
        return prefs().getBoolean("quiet", false);
    }

    public static void setQuietEnabled(boolean value) {
        prefs().edit().putBoolean("quiet", value).apply();
    }

    /** Minutes after midnight. */
    public static int quietStart() {
        return prefs().getInt("quietStart", 23 * 60);
    }

    public static int quietEnd() {
        return prefs().getInt("quietEnd", 8 * 60);
    }

    public static void setQuietTimes(int start, int end) {
        prefs().edit().putInt("quietStart", start).putInt("quietEnd", end).apply();
    }

    public static boolean quietExceptPinned() {
        return prefs().getBoolean("quietPinned", true);
    }

    public static void setQuietExceptPinned(boolean value) {
        prefs().edit().putBoolean("quietPinned", value).apply();
    }

    public static boolean isQuietNow() {
        if (!quietEnabled()) {
            return false;
        }
        Calendar c = Calendar.getInstance();
        int now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        int s = quietStart(), e = quietEnd();
        return s <= e ? now >= s && now < e : now >= s || now < e;
    }

    /** Whether a notification for this message should be silent because of quiet hours. */
    public static boolean silenceForQuietHours(MessageObject message) {
        if (message == null || !isQuietNow()) {
            return false;
        }
        if (quietExceptPinned()) {
            TLRPC.Dialog d = MessagesController.getInstance(message.currentAccount).dialogs_dict.get(message.getDialogId());
            if (d != null && d.pinned) {
                return false;
            }
        }
        return true;
    }

    public static String formatTime(int minutes) {
        return String.format(java.util.Locale.US, "%02d:%02d", minutes / 60, minutes % 60);
    }
}
