package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Locale;

/**
 * MGram: history of edited messages. Before an edit is written to the database, the previous
 * text is read from it (on the same storage queue, so the read happens first) and kept here.
 */
public class MGramEdits {

    public static class Version {
        public int date;
        public String text;
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("mgram_edits", Context.MODE_PRIVATE);
    }

    private static String key(int account, long dialogId, int messageId) {
        return account + "_" + dialogId + "_" + messageId;
    }

    /** Called for an incoming edit, before it is stored. */
    public static void recordBeforeEdit(int account, TLRPC.Message edited) {
        if (edited == null || edited.id <= 0) {
            return;
        }
        final long dialogId = MessageObject.getDialogId(edited);
        final int messageId = edited.id;
        final String newText = edited.message == null ? "" : edited.message;
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            SQLiteCursor cursor = null;
            try {
                cursor = storage.getDatabase().queryFinalized(String.format(Locale.US,
                        "SELECT data FROM messages_v2 WHERE mid = %d AND uid = %d LIMIT 1", messageId, dialogId));
                if (cursor.next()) {
                    NativeByteBuffer data = cursor.byteBufferValue(0);
                    if (data != null) {
                        TLRPC.Message old = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                        data.reuse();
                        if (old != null) {
                            String oldText = old.message == null ? "" : old.message;
                            if (!TextUtils.equals(oldText, newText)) {
                                add(account, dialogId, messageId, old.edit_date != 0 ? old.edit_date : old.date, oldText);
                            }
                        }
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            } finally {
                if (cursor != null) {
                    cursor.dispose();
                }
            }
        });
    }

    private static synchronized void add(int account, long dialogId, int messageId, int date, String text) {
        try {
            String k = key(account, dialogId, messageId);
            JSONArray arr = new JSONArray(prefs().getString(k, "[]"));
            JSONObject v = new JSONObject();
            v.put("d", date);
            v.put("t", text);
            arr.put(v);
            prefs().edit().putString(k, arr.toString()).apply();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public static boolean hasHistory(int account, long dialogId, int messageId) {
        return prefs().contains(key(account, dialogId, messageId));
    }

    /** Previous versions, oldest first. */
    public static ArrayList<Version> getHistory(int account, long dialogId, int messageId) {
        ArrayList<Version> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs().getString(key(account, dialogId, messageId), "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Version v = new Version();
                v.date = o.optInt("d");
                v.text = o.optString("t");
                out.add(v);
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return out;
    }
}
