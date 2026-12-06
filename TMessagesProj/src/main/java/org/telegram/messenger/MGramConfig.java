package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stories;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * MGram: settings of features that the official client does not have.
 */
public class MGramConfig {

    private static final String PREFS = "mgram_config";

    /** Do not send the "online" status. */
    public static boolean ghostOnline;
    /** Do not send "typing…" and other chat actions. */
    public static boolean ghostTyping;
    /** Do not send read receipts (messages, voice/video listened, stories viewed). */
    public static boolean ghostRead;
    /** Keep messages that others delete, marked as deleted. */
    public static boolean saveDeleted;
    /** Look for new MGram releases on GitHub when the app opens. */
    public static boolean autoUpdate;

    private static boolean loaded;

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        SharedPreferences p = prefs();
        ghostOnline = p.getBoolean("ghostOnline", false);
        ghostTyping = p.getBoolean("ghostTyping", false);
        ghostRead = p.getBoolean("ghostRead", false);
        saveDeleted = p.getBoolean("saveDeleted", false);
        autoUpdate = p.getBoolean("autoUpdate", true);
        loaded = true;
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void setGhostOnline(boolean value) {
        ghostOnline = value;
        prefs().edit().putBoolean("ghostOnline", value).apply();
    }

    public static void setGhostTyping(boolean value) {
        ghostTyping = value;
        prefs().edit().putBoolean("ghostTyping", value).apply();
    }

    public static void setGhostRead(boolean value) {
        ghostRead = value;
        prefs().edit().putBoolean("ghostRead", value).apply();
    }

    public static void setSaveDeleted(boolean value) {
        saveDeleted = value;
        prefs().edit().putBoolean("saveDeleted", value).apply();
    }

    public static void setAutoUpdate(boolean value) {
        autoUpdate = value;
        prefs().edit().putBoolean("autoUpdate", value).apply();
    }

    public static boolean isGhostModeFull() {
        return ghostOnline && ghostTyping && ghostRead;
    }

    public static void setGhostModeFull(boolean value) {
        setGhostOnline(value);
        setGhostTyping(value);
        setGhostRead(value);
    }

    /**
     * Requests that ghost mode keeps from reaching the server. A dropped request gets no callback.
     */
    public static boolean shouldBlockRequest(TLObject request) {
        load();
        if (ghostTyping && (request instanceof TLRPC.TL_messages_setTyping || request instanceof TLRPC.TL_messages_setEncryptedTyping)) {
            return true;
        }
        if (ghostRead && (
                request instanceof TLRPC.TL_messages_readHistory ||
                request instanceof TLRPC.TL_channels_readHistory ||
                request instanceof TLRPC.TL_messages_readSavedHistory ||
                request instanceof TLRPC.TL_messages_readDiscussion ||
                request instanceof TLRPC.TL_messages_readEncryptedHistory ||
                request instanceof TLRPC.TL_messages_readMessageContents ||
                request instanceof TLRPC.TL_channels_readMessageContents ||
                request instanceof TL_stories.TL_stories_readStories ||
                request instanceof TL_stories.TL_stories_incrementStoryViews)) {
            return true;
        }
        return false;
    }

    // ---- Deleted messages ----

    private static final Object deletedLock = new Object();
    private static final Set<String>[] deletedCache = new Set[UserConfig.MAX_ACCOUNT_COUNT];

    private static String deletedKey(long channelDialogId, int messageId) {
        return channelDialogId + "_" + messageId;
    }

    private static Set<String> deletedSet(int account) {
        Set<String> set = deletedCache[account];
        if (set == null) {
            set = new HashSet<>(prefs().getStringSet("deleted_" + account, Collections.emptySet()));
            deletedCache[account] = set;
        }
        return set;
    }

    /**
     * Remembers messages that were deleted on the server.
     * @param channelDialogId dialog id of the channel or supergroup, 0 for private chats and basic groups
     */
    public static void markDeleted(int account, long channelDialogId, ArrayList<Integer> messageIds) {
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }
        synchronized (deletedLock) {
            Set<String> set = deletedSet(account);
            for (Integer id : messageIds) {
                set.add(deletedKey(channelDialogId, id));
            }
            prefs().edit().putStringSet("deleted_" + account, new HashSet<>(set)).apply();
        }
    }

    public static boolean isDeleted(MessageObject message) {
        if (message == null || message.messageOwner == null || message.getId() <= 0) {
            return false;
        }
        long channelDialogId = 0;
        if (message.messageOwner.peer_id != null && message.messageOwner.peer_id.channel_id != 0) {
            channelDialogId = -message.messageOwner.peer_id.channel_id;
        }
        synchronized (deletedLock) {
            return deletedSet(message.currentAccount).contains(deletedKey(channelDialogId, message.getId()));
        }
    }
}
