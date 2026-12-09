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
    /** Watch stories without the "viewed" mark (independent of ghostRead). */
    public static boolean ghostStories;
    /** Copy and save content of chats that forbid it (forwarding stays blocked by the server). */
    public static boolean allowCopy;
    /** "Hide sender's name" is on by default when forwarding. */
    public static boolean forwardNoAuthor;
    /** Send all messages without sound. */
    public static boolean silentDefault;
    /** Remember the voice message speed for each chat. */
    public static boolean voiceSpeedPerChat;
    /** Remove location, camera and other metadata from images sent as files. */
    public static boolean stripExif;
    /** Message details (ids, exact time) in the message menu. */
    public static boolean devMode;
    /** A system notification about every new login to the account. */
    public static boolean loginAlerts;
    /** Hide Telegram Premium, Stars, Business and gift items in Settings. */
    public static boolean hidePremium;
    /** Keep the previous texts of edited messages. */
    public static boolean saveEdits;
    /** Avatars as rounded squares instead of circles (chat list, chat header). */
    public static boolean avatarSquareShape;
    /** Android-style back gesture: the page shrinks with rounded corners while swiping back. */
    public static boolean backAnimation;
    /** Pixel-style haptics on switches and when sending. */
    public static boolean haptics;
    /** A row of favorite people above the chat list (design B). */
    public static boolean favoritesRowEnabled;
    /** Download the media of incoming messages at once, so a deleted message keeps its photo, voice or file. */
    public static boolean saveDeletedMedia;
    /** Hide the News tab (Telegram's news feed); Contacts come back in its place. */
    public static boolean hideNewsFeedEnabled;

    public static boolean hideNewsFeed() {
        load();
        return hideNewsFeedEnabled;
    }

    /** MGram: called for new incoming messages; downloads their media (up to 20 MB) when "keep deleted media" is on. */
    public static void preloadMedia(java.util.ArrayList<MessageObject> messages) {
        load();
        if (!saveDeleted || !saveDeletedMedia || messages == null) {
            return;
        }
        for (int i = 0; i < messages.size(); i++) {
            MessageObject m = messages.get(i);
            if (m == null || m.isOut() || m.messageOwner == null || m.messageOwner.media == null) {
                continue;
            }
            try {
                FileLoader loader = FileLoader.getInstance(m.currentAccount);
                if (m.isPhoto()) {
                    TLRPC.PhotoSize size = FileLoader.getClosestPhotoSizeWithSize(m.photoThumbs, AndroidUtilities.getPhotoSize());
                    if (size != null) {
                        loader.loadFile(ImageLocation.getForObject(size, m.photoThumbsObject), m, "jpg", FileLoader.PRIORITY_LOW, 0);
                    }
                } else if (m.getDocument() != null && m.getSize() <= 20L * 1024 * 1024 && !m.isSticker() && !m.isAnimatedSticker()) {
                    loader.loadFile(m.getDocument(), m, FileLoader.PRIORITY_LOW, 0);
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
    }

    public static boolean favoritesRow() {
        load();
        return favoritesRowEnabled;
    }

    /** Interface scale in percent (everything: text, buttons, avatars). Read before the settings are loaded. */
    public static int uiScale(android.content.Context context) {
        try {
            return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("uiScale", 100);
        } catch (Throwable e) {
            return 100;
        }
    }

    public static void setUiScale(int percent) {
        prefs().edit().putInt("uiScale", percent).commit();
    }

    public static final int HAPTIC_TOGGLE_ON = 1, HAPTIC_TOGGLE_OFF = 2, HAPTIC_SEND = 3;

    /** A short vibration in the style of Pixel (follows the system "touch feedback" setting). */
    public static void haptic(android.view.View view, int kind) {
        if (view == null) {
            return;
        }
        load();
        if (!haptics) {
            return;
        }
        int constant;
        if (kind == HAPTIC_SEND) {
            constant = android.os.Build.VERSION.SDK_INT >= 30 ? android.view.HapticFeedbackConstants.CONFIRM : android.view.HapticFeedbackConstants.KEYBOARD_TAP;
        } else if (android.os.Build.VERSION.SDK_INT >= 34) {
            constant = kind == HAPTIC_TOGGLE_ON ? android.view.HapticFeedbackConstants.TOGGLE_ON : android.view.HapticFeedbackConstants.TOGGLE_OFF;
        } else {
            constant = android.view.HapticFeedbackConstants.CLOCK_TICK;
        }
        try {
            view.performHapticFeedback(constant);
        } catch (Throwable ignore) {
        }
    }

    public static boolean avatarSquare() {
        load();
        return avatarSquareShape;
    }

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
        ghostStories = p.getBoolean("ghostStories", false);
        allowCopy = p.getBoolean("allowCopy", false);
        forwardNoAuthor = p.getBoolean("forwardNoAuthor", false);
        silentDefault = p.getBoolean("silentDefault", false);
        voiceSpeedPerChat = p.getBoolean("voiceSpeedPerChat", false);
        stripExif = p.getBoolean("stripExif", true);
        devMode = p.getBoolean("devMode", false);
        loginAlerts = p.getBoolean("loginAlerts", true);
        hidePremium = p.getBoolean("hidePremium", false);
        avatarSquareShape = p.getBoolean("avatarSquare", false);
        saveEdits = p.getBoolean("saveEdits", true);
        backAnimation = p.getBoolean("backAnim", true);
        haptics = p.getBoolean("haptics", true);
        favoritesRowEnabled = p.getBoolean("favoritesRow", true);
        saveDeletedMedia = p.getBoolean("saveDeletedMedia", false);
        hideNewsFeedEnabled = p.getBoolean("hideNewsFeed", false);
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

    /** Stores a boolean setting by its key and updates the field. */
    public static void setBoolean(String key, boolean value) {
        prefs().edit().putBoolean(key, value).apply();
        switch (key) {
            case "ghostStories": ghostStories = value; break;
            case "allowCopy": allowCopy = value; break;
            case "forwardNoAuthor": forwardNoAuthor = value; break;
            case "silentDefault": silentDefault = value; break;
            case "voiceSpeedPerChat": voiceSpeedPerChat = value; break;
            case "stripExif": stripExif = value; break;
            case "devMode": devMode = value; break;
            case "loginAlerts": loginAlerts = value; break;
            case "hidePremium": hidePremium = value; break;
            case "avatarSquare": avatarSquareShape = value; break;
            case "saveEdits": saveEdits = value; break;
            case "backAnim": backAnimation = value; break;
            case "haptics": haptics = value; break;
            case "favoritesRow": favoritesRowEnabled = value; break;
            case "saveDeletedMedia": saveDeletedMedia = value; break;
            case "hideNewsFeed": hideNewsFeedEnabled = value; break;
        }
    }

    // ---- Local names and notes for users (stored only on this device) ----

    private static java.util.HashMap<Long, String> customNames;

    private static synchronized java.util.HashMap<Long, String> names() {
        if (customNames == null) {
            customNames = new java.util.HashMap<>();
            for (java.util.Map.Entry<String, ?> e : prefs().getAll().entrySet()) {
                if (e.getKey().startsWith("cname_") && e.getValue() instanceof String) {
                    try {
                        customNames.put(Long.parseLong(e.getKey().substring(6)), (String) e.getValue());
                    } catch (NumberFormatException ignore) {
                    }
                }
            }
        }
        return customNames;
    }

    /** The name the user gave this person in MGram, or null. */
    public static String getCustomName(long userId) {
        if (userId == 0) {
            return null;
        }
        java.util.HashMap<Long, String> map = names();
        synchronized (MGramConfig.class) {
            return map.get(userId);
        }
    }

    public static void setCustomName(long userId, String name) {
        java.util.HashMap<Long, String> map = names();
        synchronized (MGramConfig.class) {
            if (name == null || name.trim().isEmpty()) {
                map.remove(userId);
                prefs().edit().remove("cname_" + userId).apply();
            } else {
                map.put(userId, name.trim());
                prefs().edit().putString("cname_" + userId, name.trim()).apply();
            }
        }
    }

    public static String getNote(long userId) {
        return prefs().getString("note_" + userId, null);
    }

    public static void setNote(long userId, String note) {
        if (note == null || note.trim().isEmpty()) {
            prefs().edit().remove("note_" + userId).apply();
        } else {
            prefs().edit().putString("note_" + userId, note.trim()).apply();
        }
    }

    // ---- Screenshot protection for chosen chats ----

    public static boolean isScreenshotProtected(int account, long dialogId) {
        return prefs().getBoolean("secure_" + account + "_" + dialogId, false);
    }

    public static void setScreenshotProtected(int account, long dialogId, boolean value) {
        if (value) {
            prefs().edit().putBoolean("secure_" + account + "_" + dialogId, true).apply();
        } else {
            prefs().edit().remove("secure_" + account + "_" + dialogId).apply();
        }
    }

    // ---- "Tell me when this contact is online" ----

    public static boolean isWatchOnline(int account, long userId) {
        return prefs().getBoolean("watch_" + account + "_" + userId, false);
    }

    public static void setWatchOnline(int account, long userId, boolean value) {
        if (value) {
            prefs().edit().putBoolean("watch_" + account + "_" + userId, true).apply();
        } else {
            prefs().edit().remove("watch_" + account + "_" + userId).apply();
        }
    }

    private static final String ONLINE_CHANNEL = "mgram_contact_online";

    public static void notifyOnline(int account, TLRPC.User user, long userId) {
        try {
            Context ctx = ApplicationLoader.applicationContext;
            android.app.NotificationManager nm = (android.app.NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (android.os.Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(ONLINE_CHANNEL) == null) {
                nm.createNotificationChannel(new android.app.NotificationChannel(ONLINE_CHANNEL,
                        LocaleController.getString(R.string.MGramOnlineChannel), android.app.NotificationManager.IMPORTANCE_DEFAULT));
            }
            String name = user != null ? UserObject.getUserName(user) : String.valueOf(userId);
            android.content.Intent intent = new android.content.Intent(ctx, org.telegram.ui.LaunchActivity.class);
            intent.setAction("com.tmessages.openchat" + Math.random() + Integer.MAX_VALUE);
            intent.setFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP);
            intent.putExtra("userId", userId);
            intent.putExtra("currentAccount", account);
            android.app.PendingIntent pi = android.app.PendingIntent.getActivity(ctx, (int) (userId % 100000) + 8000, intent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE);
            androidx.core.app.NotificationCompat.Builder b = new androidx.core.app.NotificationCompat.Builder(ctx, ONLINE_CHANNEL)
                    .setSmallIcon(R.drawable.notification)
                    .setContentTitle(LocaleController.formatString(R.string.MGramOnlineNow, name))
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            nm.notify(ONLINE_CHANNEL, (int) (userId % Integer.MAX_VALUE), b.build());
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    // ---- New login alerts ----

    private static final String LOGIN_CHANNEL = "mgram_new_logins";

    /** A high priority notification about a new login; opening it shows Telegram's "Was this you?" hint. */
    public static void notifyNewLogin(int account, String device, String location) {
        load();
        if (!loginAlerts) {
            return;
        }
        try {
            Context ctx = ApplicationLoader.applicationContext;
            android.app.NotificationManager nm = (android.app.NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (android.os.Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(LOGIN_CHANNEL) == null) {
                android.app.NotificationChannel channel = new android.app.NotificationChannel(LOGIN_CHANNEL,
                        LocaleController.getString(R.string.MGramLoginAlerts), android.app.NotificationManager.IMPORTANCE_HIGH);
                nm.createNotificationChannel(channel);
            }
            android.content.Intent intent = new android.content.Intent(ctx, org.telegram.ui.LaunchActivity.class);
            intent.setAction("com.tmessages.openchat" + Math.random() + Integer.MAX_VALUE);
            intent.setFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP);
            intent.putExtra("currentAccount", account);
            android.app.PendingIntent pi = android.app.PendingIntent.getActivity(ctx, 7001 + account, intent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE);
            String text = LocaleController.formatString(R.string.MGramLoginAlertText,
                    device == null ? "?" : device, location == null ? "?" : location);
            androidx.core.app.NotificationCompat.Builder b = new androidx.core.app.NotificationCompat.Builder(ctx, LOGIN_CHANNEL)
                    .setSmallIcon(R.drawable.notification)
                    .setContentTitle(LocaleController.getString(R.string.MGramLoginAlertTitle))
                    .setContentText(text)
                    .setStyle(new androidx.core.app.NotificationCompat.BigTextStyle().bigText(text))
                    .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                    .setCategory(androidx.core.app.NotificationCompat.CATEGORY_STATUS)
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            nm.notify(LOGIN_CHANNEL, account, b.build());
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    // ---- Voice speed per chat ----

    public static float getChatVoiceSpeed(int account, long dialogId) {
        return prefs().getFloat("voiceSpeed_" + account + "_" + dialogId, 0f);
    }

    public static void setChatVoiceSpeed(int account, long dialogId, float speed) {
        prefs().edit().putFloat("voiceSpeed_" + account + "_" + dialogId, speed).apply();
    }

    // ---- Requests allowed once despite ghost mode ----

    private static final Set<TLObject> allowedOnce = Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    public static void allowOnce(TLObject request) {
        synchronized (allowedOnce) {
            allowedOnce.add(request);
        }
    }

    // ---- Metadata ----

    private static final String[] EXIF_PRIVATE_TAGS = {
        androidx.exifinterface.media.ExifInterface.TAG_GPS_LATITUDE, androidx.exifinterface.media.ExifInterface.TAG_GPS_LATITUDE_REF,
        androidx.exifinterface.media.ExifInterface.TAG_GPS_LONGITUDE, androidx.exifinterface.media.ExifInterface.TAG_GPS_LONGITUDE_REF,
        androidx.exifinterface.media.ExifInterface.TAG_GPS_ALTITUDE, androidx.exifinterface.media.ExifInterface.TAG_GPS_ALTITUDE_REF,
        androidx.exifinterface.media.ExifInterface.TAG_GPS_TIMESTAMP, androidx.exifinterface.media.ExifInterface.TAG_GPS_DATESTAMP,
        androidx.exifinterface.media.ExifInterface.TAG_GPS_PROCESSING_METHOD, androidx.exifinterface.media.ExifInterface.TAG_GPS_AREA_INFORMATION,
        androidx.exifinterface.media.ExifInterface.TAG_GPS_SPEED, androidx.exifinterface.media.ExifInterface.TAG_GPS_SPEED_REF,
        androidx.exifinterface.media.ExifInterface.TAG_GPS_IMG_DIRECTION, androidx.exifinterface.media.ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
        androidx.exifinterface.media.ExifInterface.TAG_GPS_DEST_LATITUDE, androidx.exifinterface.media.ExifInterface.TAG_GPS_DEST_LONGITUDE,
        androidx.exifinterface.media.ExifInterface.TAG_MAKE, androidx.exifinterface.media.ExifInterface.TAG_MODEL,
        androidx.exifinterface.media.ExifInterface.TAG_SOFTWARE, androidx.exifinterface.media.ExifInterface.TAG_ARTIST,
        androidx.exifinterface.media.ExifInterface.TAG_COPYRIGHT, androidx.exifinterface.media.ExifInterface.TAG_CAMERA_OWNER_NAME,
        androidx.exifinterface.media.ExifInterface.TAG_BODY_SERIAL_NUMBER, androidx.exifinterface.media.ExifInterface.TAG_LENS_SERIAL_NUMBER,
        androidx.exifinterface.media.ExifInterface.TAG_LENS_MAKE, androidx.exifinterface.media.ExifInterface.TAG_LENS_MODEL,
        androidx.exifinterface.media.ExifInterface.TAG_IMAGE_UNIQUE_ID, androidx.exifinterface.media.ExifInterface.TAG_USER_COMMENT,
        androidx.exifinterface.media.ExifInterface.TAG_MAKER_NOTE, androidx.exifinterface.media.ExifInterface.TAG_DATETIME_ORIGINAL,
        androidx.exifinterface.media.ExifInterface.TAG_DATETIME_DIGITIZED, androidx.exifinterface.media.ExifInterface.TAG_DATETIME,
        androidx.exifinterface.media.ExifInterface.TAG_OFFSET_TIME, androidx.exifinterface.media.ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
        androidx.exifinterface.media.ExifInterface.TAG_OFFSET_TIME_DIGITIZED, androidx.exifinterface.media.ExifInterface.TAG_IMAGE_DESCRIPTION
    };

    /**
     * For an image sent as a file: a copy without private metadata, under the same file name.
     * @return the copy's path, or null to send the original (not an image, or cleaning failed)
     */
    public static String stripExifCopy(String path) {
        load();
        if (!stripExif || path == null) {
            return null;
        }
        String lower = path.toLowerCase(java.util.Locale.ROOT);
        if (!(lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp"))) {
            return null;
        }
        try {
            java.io.File source = new java.io.File(path);
            java.io.File dir = new java.io.File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), "mgram_clean_" + Utilities.random.nextLong());
            if (!dir.mkdirs()) {
                return null;
            }
            java.io.File copy = new java.io.File(dir, source.getName());
            if (!AndroidUtilities.copyFileSafe(source, copy)) {
                return null;
            }
            androidx.exifinterface.media.ExifInterface exif = new androidx.exifinterface.media.ExifInterface(copy.getAbsolutePath());
            for (String tag : EXIF_PRIVATE_TAGS) {
                exif.setAttribute(tag, null);
            }
            exif.saveAttributes();
            return copy.getAbsolutePath();
        } catch (Throwable e) {
            FileLog.e(e);
            return null;
        }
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
        return shouldBlockRequest(request, -1);
    }

    // ---- Ghost mode for chosen chats ----

    public static boolean isGhostChat(int account, long dialogId) {
        return dialogId != 0 && prefs().getBoolean("ghostchat_" + account + "_" + dialogId, false);
    }

    public static void setGhostChat(int account, long dialogId, boolean value) {
        if (value) {
            prefs().edit().putBoolean("ghostchat_" + account + "_" + dialogId, true).apply();
        } else {
            prefs().edit().remove("ghostchat_" + account + "_" + dialogId).apply();
        }
    }

    private static long peerDialogId(TLRPC.InputPeer peer) {
        if (peer == null) {
            return 0;
        }
        if (peer.user_id != 0) {
            return peer.user_id;
        }
        if (peer.chat_id != 0) {
            return -peer.chat_id;
        }
        if (peer.channel_id != 0) {
            return -peer.channel_id;
        }
        return 0;
    }

    /** The chat a typing or read request is about, 0 if unknown. */
    private static long requestDialogId(TLObject request) {
        if (request instanceof TLRPC.TL_messages_setTyping) {
            return peerDialogId(((TLRPC.TL_messages_setTyping) request).peer);
        } else if (request instanceof TLRPC.TL_messages_readHistory) {
            return peerDialogId(((TLRPC.TL_messages_readHistory) request).peer);
        } else if (request instanceof TLRPC.TL_messages_readDiscussion) {
            return peerDialogId(((TLRPC.TL_messages_readDiscussion) request).peer);
        } else if (request instanceof TLRPC.TL_messages_readSavedHistory) {
            return peerDialogId(((TLRPC.TL_messages_readSavedHistory) request).parent_peer);
        } else if (request instanceof TLRPC.TL_channels_readHistory) {
            TLRPC.InputChannel c = ((TLRPC.TL_channels_readHistory) request).channel;
            return c != null ? -c.channel_id : 0;
        } else if (request instanceof TLRPC.TL_channels_readMessageContents) {
            TLRPC.InputChannel c = ((TLRPC.TL_channels_readMessageContents) request).channel;
            return c != null ? -c.channel_id : 0;
        } else if (request instanceof TL_stories.TL_stories_readStories) {
            return peerDialogId(((TL_stories.TL_stories_readStories) request).peer);
        }
        return 0;
    }

    public static boolean shouldBlockRequest(TLObject request, int account) {
        load();
        synchronized (allowedOnce) {
            if (!allowedOnce.isEmpty() && allowedOnce.remove(request)) {
                return false;
            }
        }
        if (silentDefault) {
            // MGram: "send without sound" for everything sent
            if (request instanceof TLRPC.TL_messages_sendMessage) {
                ((TLRPC.TL_messages_sendMessage) request).silent = true;
            } else if (request instanceof TLRPC.TL_messages_sendMedia) {
                ((TLRPC.TL_messages_sendMedia) request).silent = true;
            } else if (request instanceof TLRPC.TL_messages_sendMultiMedia) {
                ((TLRPC.TL_messages_sendMultiMedia) request).silent = true;
            } else if (request instanceof TLRPC.TL_messages_forwardMessages) {
                ((TLRPC.TL_messages_forwardMessages) request).silent = true;
            } else if (request instanceof TLRPC.TL_messages_sendInlineBotResult) {
                ((TLRPC.TL_messages_sendInlineBotResult) request).silent = true;
            }
        }
        if (ghostStories && (request instanceof TL_stories.TL_stories_readStories || request instanceof TL_stories.TL_stories_incrementStoryViews)) {
            return true;
        }
        if (account >= 0 && (!ghostTyping || !ghostRead)) {
            // MGram: ghost mode switched on for this chat only
            long dialogId = requestDialogId(request);
            if (dialogId != 0 && isGhostChat(account, dialogId)) {
                return true;
            }
        }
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

    // ---- Backup ----

    /** All MGram settings as JSON (the list of deleted messages stays on the device). */
    public static String exportJson() throws org.json.JSONException {
        load();
        org.json.JSONObject settings = new org.json.JSONObject();
        for (java.util.Map.Entry<String, ?> e : prefs().getAll().entrySet()) {
            if (e.getKey().startsWith("deleted_")) {
                continue;
            }
            Object v = e.getValue();
            if (v instanceof Boolean || v instanceof Integer || v instanceof Long || v instanceof String || v instanceof Float) {
                settings.put(e.getKey(), v);
            }
        }
        org.json.JSONObject root = new org.json.JSONObject();
        root.put("app", "MGram");
        root.put("version", 1);
        root.put("settings", settings);
        return root.toString(2);
    }

    /** @return the number of settings restored */
    public static int importJson(String json) throws org.json.JSONException {
        org.json.JSONObject root = new org.json.JSONObject(json);
        if (!"MGram".equals(root.optString("app"))) {
            throw new org.json.JSONException("not an MGram settings file");
        }
        org.json.JSONObject settings = root.getJSONObject("settings");
        SharedPreferences.Editor editor = prefs().edit();
        int count = 0;
        java.util.Iterator<String> keys = settings.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            if (key.startsWith("deleted_")) {
                continue;
            }
            Object v = settings.get(key);
            if (v instanceof Boolean) {
                editor.putBoolean(key, (Boolean) v);
            } else if (v instanceof Integer) {
                editor.putInt(key, (Integer) v);
            } else if (v instanceof Long) {
                editor.putLong(key, (Long) v);
            } else if (v instanceof Double) {
                editor.putFloat(key, ((Double) v).floatValue());
            } else if (v instanceof String) {
                editor.putString(key, (String) v);
            } else {
                continue;
            }
            count++;
        }
        editor.commit();
        synchronized (MGramConfig.class) {
            loaded = false;
            customNames = null;
        }
        load();
        return count;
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
