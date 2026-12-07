package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * MGram: chats pinned on this device only (beyond Telegram's limit). They stay right below the chats pinned in
 * Telegram, in the main chat list, and are not synced to other devices.
 */
public class MGramPins {

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("mgram_pins", Context.MODE_PRIVATE);
    }

    private static HashMap<String, Long> cache;
    private static int version;

    private static synchronized HashMap<String, Long> pins() {
        if (cache == null) {
            cache = new HashMap<>();
            for (Map.Entry<String, ?> e : prefs().getAll().entrySet()) {
                if (e.getValue() instanceof Long) {
                    cache.put(e.getKey(), (Long) e.getValue());
                }
            }
        }
        return cache;
    }

    public static boolean isPinned(int account, long dialogId) {
        return dialogId != 0 && pins().containsKey(account + "_" + dialogId);
    }

    public static synchronized void setPinned(int account, long dialogId, boolean value) {
        String key = account + "_" + dialogId;
        if (value) {
            long time = System.currentTimeMillis();
            prefs().edit().putLong(key, time).apply();
            pins().put(key, time);
        } else {
            prefs().edit().remove(key).apply();
            pins().remove(key);
        }
        version++;
    }

    private static long time(HashMap<String, Long> map, String key) {
        Long v = map.get(key);
        return v == null ? 0 : v;
    }

    private static ArrayList<TLRPC.Dialog> lastSource, lastResult;
    private static TLRPC.Dialog lastFirst;
    private static int lastSize = -1, lastVersion = -1, lastAccount = -1;

    /** The main chat list with the chats pinned on this device moved up, after Telegram's pinned chats. */
    public static synchronized ArrayList<TLRPC.Dialog> apply(int account, ArrayList<TLRPC.Dialog> source) {
        if (source == null || source.isEmpty()) {
            return source;
        }
        String prefix = account + "_";
        boolean any = false;
        for (String k : pins().keySet()) {
            if (k.startsWith(prefix)) {
                any = true;
                break;
            }
        }
        if (!any) {
            return source;
        }
        if (source == lastSource && source.size() == lastSize && source.get(0) == lastFirst && version == lastVersion && account == lastAccount && lastResult != null) {
            return lastResult;
        }
        ArrayList<TLRPC.Dialog> pinned = new ArrayList<>();
        ArrayList<TLRPC.Dialog> local = new ArrayList<>();
        ArrayList<TLRPC.Dialog> rest = new ArrayList<>();
        for (int i = 0; i < source.size(); i++) {
            TLRPC.Dialog d = source.get(i);
            if (d == null) {
                rest.add(d);
            } else if (d.pinned) {
                pinned.add(d);
            } else if (isPinned(account, d.id)) {
                local.add(d);
            } else {
                rest.add(d);
            }
        }
        if (local.isEmpty()) {
            return source;
        }
        final HashMap<String, Long> map = pins();
        Collections.sort(local, (a, b) -> Long.compare(time(map, prefix + b.id), time(map, prefix + a.id)));
        ArrayList<TLRPC.Dialog> out = new ArrayList<>(source.size());
        out.addAll(pinned);
        out.addAll(local);
        out.addAll(rest);
        lastSource = source;
        lastSize = source.size();
        lastFirst = source.get(0);
        lastVersion = version;
        lastAccount = account;
        lastResult = out;
        return out;
    }
}
