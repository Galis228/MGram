package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MGramConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.MGramEditor;
import org.telegram.messenger.MGramPrivacy;
import org.telegram.messenger.MGramUpdater;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.AppIconsSelectorCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * MGram: settings of MGram's own features. The main screen lists sections; each section is the
 * same fragment opened with a "section" argument.
 */
public class MGramSettingsActivity extends UniversalFragment {

    // sections
    public static final int SECTION_MAIN = 0, SECTION_GHOST = 1, SECTION_MESSAGES = 2, SECTION_MEDIA = 3,
            SECTION_SECURITY = 4, SECTION_APPEARANCE = 5, SECTION_NOTIFICATIONS = 6, SECTION_UPDATES = 7,
            SECTION_BACKUP = 8, SECTION_DEV = 9, SECTION_HIDDEN = 10, SECTION_GUIDE = 11;

    // main screen entries: 100 + section
    private static final int OPEN_SECTION = 100;

    private static final int BUTTON_GHOST_ALL = 1;
    private static final int BUTTON_GHOST_ONLINE = 2;
    private static final int BUTTON_GHOST_TYPING = 3;
    private static final int BUTTON_GHOST_READ = 4;
    private static final int BUTTON_SAVE_DELETED = 5;
    private static final int BUTTON_AUTO_UPDATE = 6;
    private static final int BUTTON_CHECK_UPDATE = 7;
    private static final int BUTTON_BACKUP_EXPORT = 8;
    private static final int BUTTON_BACKUP_IMPORT = 9;
    private static final int BUTTON_WHATS_NEW = 10;
    private static final int BUTTON_CACHE = 11;
    private static final int BUTTON_AUTO_DOWNLOAD = 12;
    private static final int BUTTON_HIDDEN_CHATS = 13;
    private static final int BUTTON_FAKE_PIN = 14;
    private static final int BUTTON_QUIET = 15;
    private static final int BUTTON_QUIET_START = 16;
    private static final int BUTTON_QUIET_END = 17;
    private static final int BUTTON_QUIET_PINNED = 18;
    private static final int BUTTON_TRANSLATE = 19;
    private static final int BUTTON_GUIDE = 50;
    private static final int BUTTON_GUIDE_PASSCODE = 51;
    private static final int BUTTON_GUIDE_FAKE_PIN = 52;
    private static final int BUTTON_UI_SCALE = 53;
    private static final int BUTTON_CAMERA = 54;
    private static final int BUTTON_MGRAM_DARK = 56;
    private static final int BUTTON_SPEECH = 57;
    private static final int BUTTON_CAMERA_LICENSE = 58;
    private static final int BUTTON_VIDEO_LOG = 59;
    private static final int BUTTON_LUT_IMPORT = 55;
    private static final int LUT_ITEM = 20000;
    private static final int REQUEST_LUT = 4402;
    private final ArrayList<String> lutNames = new ArrayList<>();
    private static final int REQUEST_IMPORT = 4401;
    // hidden chats list: 10000 + index
    private static final int HIDDEN_CHAT = 10000;

    // simple MGramConfig switches: id -> key
    private static final int SW_GHOST_STORIES = 20, SW_ALLOW_COPY = 21, SW_FORWARD_NO_AUTHOR = 22,
            SW_SILENT = 23, SW_VOICE_SPEED = 24, SW_STRIP_EXIF = 25, SW_DEV_MODE = 26, SW_LOGIN_ALERTS = 27,
            SW_MATERIAL_YOU = 28, SW_HIDE_PREMIUM = 29, SW_AVATAR_SQUARE = 30, SW_SAVE_EDITS = 31,
            SW_BACK_ANIM = 32, SW_HAPTICS = 33, SW_FAVORITES = 34, SW_DELETED_MEDIA = 35, SW_HIDE_NEWS = 36;
    // Telegram's own settings shown here too
    private static final int TG_PHOTO_HD = 40, TG_AUTOPLAY_GIFS = 41, TG_AUTOPLAY_VIDEO = 42, TG_ANIMATED_STICKERS = 43;

    private final int section;
    private final ArrayList<Long> hiddenDialogs = new ArrayList<>();

    public MGramSettingsActivity() {
        this(SECTION_MAIN);
    }

    public MGramSettingsActivity(int section) {
        super();
        this.section = section;
    }

    private static String switchKey(int id) {
        switch (id) {
            case SW_GHOST_STORIES: return "ghostStories";
            case SW_ALLOW_COPY: return "allowCopy";
            case SW_FORWARD_NO_AUTHOR: return "forwardNoAuthor";
            case SW_SILENT: return "silentDefault";
            case SW_VOICE_SPEED: return "voiceSpeedPerChat";
            case SW_STRIP_EXIF: return "stripExif";
            case SW_DEV_MODE: return "devMode";
            case SW_LOGIN_ALERTS: return "loginAlerts";
            case SW_HIDE_PREMIUM: return "hidePremium";
            case SW_AVATAR_SQUARE: return "avatarSquare";
            case SW_SAVE_EDITS: return "saveEdits";
            case SW_BACK_ANIM: return "backAnim";
            case SW_HAPTICS: return "haptics";
            case SW_FAVORITES: return "favoritesRow";
            case SW_DELETED_MEDIA: return "saveDeletedMedia";
            case SW_HIDE_NEWS: return "hideNewsFeed";
        }
        return null;
    }

    private boolean switchValue(int id) {
        switch (id) {
            case SW_GHOST_STORIES: return MGramConfig.ghostStories;
            case SW_ALLOW_COPY: return MGramConfig.allowCopy;
            case SW_FORWARD_NO_AUTHOR: return MGramConfig.forwardNoAuthor;
            case SW_SILENT: return MGramConfig.silentDefault;
            case SW_VOICE_SPEED: return MGramConfig.voiceSpeedPerChat;
            case SW_STRIP_EXIF: return MGramConfig.stripExif;
            case SW_DEV_MODE: return MGramConfig.devMode;
            case SW_LOGIN_ALERTS: return MGramConfig.loginAlerts;
            case SW_MATERIAL_YOU: return MGramTheme.isMaterialYou();
            case SW_HIDE_PREMIUM: return MGramConfig.hidePremium;
            case SW_AVATAR_SQUARE: return MGramConfig.avatarSquareShape;
            case SW_SAVE_EDITS: return MGramConfig.saveEdits;
            case SW_BACK_ANIM: return MGramConfig.backAnimation;
            case SW_HAPTICS: return MGramConfig.haptics;
            case SW_FAVORITES: return MGramConfig.favoritesRowEnabled;
            case SW_DELETED_MEDIA: return MGramConfig.saveDeletedMedia;
            case SW_HIDE_NEWS: return MGramConfig.hideNewsFeedEnabled;
            case TG_PHOTO_HD: return SharedConfig.photoHighQualityDefault;
            case TG_AUTOPLAY_GIFS: return SharedConfig.isAutoplayGifs();
            case TG_AUTOPLAY_VIDEO: return SharedConfig.isAutoplayVideo();
            case TG_ANIMATED_STICKERS: return SharedConfig.loopStickers();
            case BUTTON_QUIET: return MGramPrivacy.quietEnabled();
            case BUTTON_QUIET_PINNED: return MGramPrivacy.quietExceptPinned();
            case BUTTON_TRANSLATE: return getMessagesController().getTranslateController().isContextTranslateEnabled();
        }
        return false;
    }

    private UItem sw(int id, String text) {
        return UItem.asCheck(id, text).setChecked(switchValue(id));
    }

    private AppIconsSelectorCell iconsCell;
    private View headerView;
    private View previewView;

    @Override
    public boolean onFragmentCreate() {
        MGramConfig.load();
        if (section == SECTION_HIDDEN) {
            hiddenDialogs.clear();
            hiddenDialogs.addAll(MGramPrivacy.getHiddenDialogs(currentAccount));
        }
        return super.onFragmentCreate();
    }

    @Override
    protected CharSequence getTitle() {
        switch (section) {
            case SECTION_GHOST: return getString(R.string.MGramSectionGhost);
            case SECTION_MESSAGES: return getString(R.string.MGramMessagesHeader);
            case SECTION_MEDIA: return getString(R.string.MGramMediaHeader);
            case SECTION_SECURITY: return getString(R.string.MGramSecurityHeader);
            case SECTION_APPEARANCE: return getString(R.string.MGramAppearanceHeader);
            case SECTION_NOTIFICATIONS: return getString(R.string.MGramSectionNotifications);
            case SECTION_UPDATES: return getString(R.string.MGramUpdatesHeader);
            case SECTION_BACKUP: return getString(R.string.MGramBackupHeader);
            case SECTION_DEV: return getString(R.string.MGramSectionDev);
            case SECTION_HIDDEN: return getString(R.string.MGramHiddenChats);
            case SECTION_GUIDE: return getString(R.string.MGramGuideTitle);
        }
        return getString(R.string.MGramSettings);
    }

    // ---------- visual pieces ----------

    /** An illustration at the top of a section: a big colored tile with the section icon and a description. */
    private View header(int icon, int colorTop, int colorBottom, CharSequence text) {
        if (headerView != null) {
            return headerView;
        }
        Context context = getContext();
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(dp(24), dp(20), dp(24), dp(18));
        layout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, getResourceProvider()));

        FrameLayout tile = new FrameLayout(context);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{colorTop, colorBottom});
        bg.setCornerRadius(dp(24));
        tile.setBackground(bg);
        ImageView image = new ImageView(context);
        image.setImageResource(icon);
        image.setColorFilter(0xFFFFFFFF);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        tile.addView(image, LayoutHelper.createFrame(44, 44, Gravity.CENTER));
        layout.addView(tile, LayoutHelper.createLinear(80, 80, Gravity.CENTER_HORIZONTAL));

        TextView textView = new TextView(context);
        textView.setText(text);
        textView.setGravity(Gravity.CENTER);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        textView.setLineSpacing(dp(2), 1f);
        textView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, getResourceProvider()));
        layout.addView(textView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 14, 0, 0));
        headerView = layout;
        return layout;
    }

    private TextView bubble(Context context, CharSequence text, CharSequence label, int labelColor) {
        TextView tv = new TextView(context);
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(text);
        if (label != null) {
            int start = sb.length();
            sb.append("\n").append(label);
            sb.setSpan(new android.text.style.ForegroundColorSpan(labelColor), start, sb.length(), 0);
            sb.setSpan(new android.text.style.AbsoluteSizeSpan(12, true), start, sb.length(), 0);
        }
        tv.setText(sb);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        tv.setTextColor(Theme.getColor(Theme.key_chat_messageTextIn, getResourceProvider()));
        tv.setPadding(dp(14), dp(9), dp(14), dp(9));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Theme.getColor(Theme.key_chat_inBubble, getResourceProvider()));
        bg.setCornerRadii(new float[]{dp(18), dp(18), dp(18), dp(18), dp(18), dp(18), dp(6), dp(6)});
        tv.setBackground(bg);
        return tv;
    }

    /** Example messages: how deleted and edited messages look. */
    private View messagesPreview() {
        if (previewView != null) {
            return previewView;
        }
        Context context = getContext();
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(14), dp(16), dp(14));
        layout.setBackgroundColor(Theme.getColor(Theme.key_chat_wallpaper, getResourceProvider()));
        layout.addView(bubble(context, getString(R.string.MGramPreviewDeletedText),
                getString(R.string.MGramDeletedMark) + " · 18:33", Theme.getColor(Theme.key_text_RedRegular, getResourceProvider())),
                LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT, 0, 0, 60, 6));
        layout.addView(bubble(context, getString(R.string.MGramPreviewEditedText),
                getString(R.string.MGramPreviewEditedLabel), Theme.getColor(Theme.key_chat_inTimeText, getResourceProvider())),
                LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT, 0, 0, 60, 0));
        previewView = layout;
        return layout;
    }

    /** Example avatars: a circle and a rounded square. */
    private View avatarsPreview() {
        if (previewView != null) {
            return previewView;
        }
        Context context = getContext();
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(16), dp(16), dp(16), dp(16));
        layout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, getResourceProvider()));
        boolean square = MGramConfig.avatarSquareShape;
        for (int i = 0; i < 2; i++) {
            LinearLayout col = new LinearLayout(context);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView avatar = new TextView(context);
            avatar.setText(i == 0 ? "АС" : "MG");
            avatar.setGravity(Gravity.CENTER);
            avatar.setTextColor(0xFFFFFFFF);
            avatar.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
            avatar.setTypeface(org.telegram.messenger.AndroidUtilities.bold());
            GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    i == 0 ? new int[]{IconBackgroundColors.PURPLE.top, IconBackgroundColors.PURPLE.bottom} : new int[]{0xFFB44CFF, 0xFF6A3DE8});
            bg.setCornerRadius(i == 0 ? dp(28) : dp(18));
            avatar.setBackground(bg);
            col.addView(avatar, LayoutHelper.createLinear(56, 56));
            TextView label = new TextView(context);
            label.setText(getString(i == 0 ? R.string.MGramAvatarCircle : R.string.MGramAvatarSquareShort));
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            label.setTextColor(Theme.getColor((i == 1) == square ? Theme.key_windowBackgroundWhiteBlueText : Theme.key_windowBackgroundWhiteGrayText, getResourceProvider()));
            col.addView(label, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 8, 0, 0));
            layout.addView(col, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        }
        previewView = layout;
        return layout;
    }

    // ---------- items ----------

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        switch (section) {
            case SECTION_MAIN: fillMain(items); break;
            case SECTION_GHOST: fillGhost(items); break;
            case SECTION_MESSAGES: fillMessages(items); break;
            case SECTION_MEDIA: fillMedia(items); break;
            case SECTION_SECURITY: fillSecurity(items); break;
            case SECTION_APPEARANCE: fillAppearance(items); break;
            case SECTION_NOTIFICATIONS: fillNotifications(items); break;
            case SECTION_UPDATES: fillUpdates(items); break;
            case SECTION_BACKUP: fillBackup(items); break;
            case SECTION_DEV: fillDev(items); break;
            case SECTION_HIDDEN: fillHidden(items); break;
            case SECTION_GUIDE: fillGuide(items); break;
        }
    }

    private UItem tile(int sectionId, int[] colors, int icon, int title, int subtitle) {
        return SettingsActivity.SettingCell.Factory.of(OPEN_SECTION + sectionId, colors[0], colors[1], icon, getString(title), getString(subtitle));
    }

    private void fillMain(ArrayList<UItem> items) {
        items.add(UItem.asCustom(header(R.drawable.settings_mgram, 0xFFB44CFF, 0xFF6A3DE8, getString(R.string.MGramAbout))));
        items.add(SettingsActivity.SettingCell.Factory.of(BUTTON_WHATS_NEW, 0xFFFFB1C8, 0xFFE0607E, R.drawable.settings_features, getString(R.string.MGramWhatsNew),
                LocaleController.formatString(R.string.MGramBuildNumber, MGramUpdater.currentBuild())));
        items.add(UItem.asShadow(null));
        items.add(tile(SECTION_GHOST, new int[]{0xFFB44CFF, 0xFF6A3DE8}, R.drawable.msg_mgram_ghost, R.string.MGramSectionGhost, R.string.MGramSectionGhostInfo));
        items.add(tile(SECTION_MESSAGES, new int[]{IconBackgroundColors.BLUE.top, IconBackgroundColors.BLUE.bottom}, R.drawable.settings_chat, R.string.MGramMessagesHeader, R.string.MGramSectionMessagesInfo));
        items.add(tile(SECTION_MEDIA, new int[]{IconBackgroundColors.GREEN.top, IconBackgroundColors.GREEN.bottom}, R.drawable.settings_data, R.string.MGramMediaHeader, R.string.MGramSectionMediaInfo));
        if (!MGramPrivacy.decoyMode) // with the fake passcode the security section is not shown
        items.add(tile(SECTION_SECURITY, new int[]{IconBackgroundColors.RED.top, IconBackgroundColors.RED.bottom}, R.drawable.settings_privacy, R.string.MGramSecurityHeader, R.string.MGramSectionSecurityInfo));
        items.add(tile(SECTION_NOTIFICATIONS, new int[]{IconBackgroundColors.ORANGE.top, IconBackgroundColors.ORANGE.bottom}, R.drawable.settings_sounds, R.string.MGramSectionNotifications, R.string.MGramSectionNotificationsInfo));
        items.add(tile(SECTION_APPEARANCE, new int[]{IconBackgroundColors.PURPLE.top, IconBackgroundColors.PURPLE.bottom}, R.drawable.settings_chat, R.string.MGramAppearanceHeader, R.string.MGramSectionAppearanceInfo));
        items.add(UItem.asShadow(null));
        items.add(tile(SECTION_UPDATES, new int[]{IconBackgroundColors.CYAN.top, IconBackgroundColors.CYAN.bottom}, R.drawable.settings_devices, R.string.MGramUpdatesHeader, R.string.MGramSectionUpdatesInfo));
        items.add(tile(SECTION_BACKUP, new int[]{IconBackgroundColors.BLUE_DEEP.top, IconBackgroundColors.BLUE_DEEP.bottom}, R.drawable.settings_folders, R.string.MGramBackupHeader, R.string.MGramSectionBackupInfo));
        items.add(tile(SECTION_DEV, new int[]{IconBackgroundColors.GRAY.top, IconBackgroundColors.GRAY.bottom}, R.drawable.settings_features, R.string.MGramSectionDev, R.string.MGramSectionDevInfo));
        items.add(UItem.asShadow(null));
    }

    private void fillGhost(ArrayList<UItem> items) {
        items.add(UItem.asCustom(header(R.drawable.msg_mgram_ghost, 0xFFB44CFF, 0xFF6A3DE8, getString(R.string.MGramGhostInfo))));
        items.add(UItem.asRippleCheck(BUTTON_GHOST_ALL, getString(R.string.MGramGhostAll)).setChecked(MGramConfig.isGhostModeFull()));
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(getString(R.string.MGramGhostHeader)));
        items.add(UItem.asCheck(BUTTON_GHOST_ONLINE, getString(R.string.MGramGhostOnline)).setChecked(MGramConfig.ghostOnline));
        items.add(UItem.asCheck(BUTTON_GHOST_TYPING, getString(R.string.MGramGhostTyping)).setChecked(MGramConfig.ghostTyping));
        items.add(UItem.asCheck(BUTTON_GHOST_READ, getString(R.string.MGramGhostRead)).setChecked(MGramConfig.ghostRead));
        items.add(sw(SW_GHOST_STORIES, getString(R.string.MGramGhostStories)));
        items.add(UItem.asShadow(getString(R.string.MGramGhostPerChatInfo)));
    }

    private void fillMessages(ArrayList<UItem> items) {
        items.add(UItem.asCustom(messagesPreview()));
        items.add(UItem.asShadow(getString(R.string.MGramPreviewInfo)));
        items.add(UItem.asCheck(BUTTON_SAVE_DELETED, getString(R.string.MGramSaveDeleted)).setChecked(MGramConfig.saveDeleted));
        items.add(sw(SW_SAVE_EDITS, getString(R.string.MGramSaveEdits)));
        if (MGramConfig.saveDeleted) {
            items.add(sw(SW_DELETED_MEDIA, getString(R.string.MGramSaveDeletedMedia)));
        }
        items.add(UItem.asShadow(getString(R.string.MGramSaveDeletedInfo)));
        items.add(sw(SW_ALLOW_COPY, getString(R.string.MGramAllowCopy)));
        items.add(sw(SW_FORWARD_NO_AUTHOR, getString(R.string.MGramForwardNoAuthor)));
        items.add(sw(SW_SILENT, getString(R.string.MGramSilentDefault)));
        items.add(sw(SW_VOICE_SPEED, getString(R.string.MGramVoiceSpeedPerChat)));
        items.add(sw(BUTTON_TRANSLATE, getString(R.string.MGramTranslateButton)));
        items.add(UItem.asButton(BUTTON_SPEECH, getString(R.string.MGramSpeechToText)));
        items.add(UItem.asShadow(getString(R.string.MGramMessagesInfo)));
    }

    private void fillMedia(ArrayList<UItem> items) {
        items.add(UItem.asCustom(header(R.drawable.settings_data, IconBackgroundColors.GREEN.top, IconBackgroundColors.GREEN.bottom, getString(R.string.MGramMediaInfo))));
        items.add(sw(SW_STRIP_EXIF, getString(R.string.MGramStripExif)));
        items.add(sw(TG_PHOTO_HD, getString(R.string.MGramPhotoHd)));
        items.add(UItem.asShadow(null));
        items.add(sw(TG_AUTOPLAY_GIFS, getString(R.string.MGramAutoplayGifs)));
        items.add(sw(TG_AUTOPLAY_VIDEO, getString(R.string.MGramAutoplayVideo)));
        items.add(sw(TG_ANIMATED_STICKERS, getString(R.string.MGramAnimatedStickers)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(getString(R.string.MGramCameraHeader)));
        items.add(UItem.asButton(BUTTON_CAMERA, getString(R.string.MGramCamera), cameraModeName(MGramEditor.getCameraMode())));
        items.add(UItem.asButton(BUTTON_CAMERA_LICENSE, getString(R.string.MGramCameraLicense)));
        items.add(UItem.asShadow(getString(R.string.MGramCameraInfo)));
        items.add(UItem.asHeader(getString(R.string.MGramLutHeader)));
        lutNames.clear();
        lutNames.addAll(MGramEditor.getLutNames());
        for (int i = 0; i < lutNames.size(); i++) {
            items.add(UItem.asButton(LUT_ITEM + i, lutNames.get(i)));
        }
        items.add(UItem.asButton(BUTTON_LUT_IMPORT, getString(R.string.MGramLutImport)));
        items.add(UItem.asShadow(getString(R.string.MGramLutInfo)));
        items.add(UItem.asShadow(getString(R.string.MGramEditorInfo)));
    }

    private void fillSecurity(ArrayList<UItem> items) {
        items.add(UItem.asCustom(header(R.drawable.settings_privacy, IconBackgroundColors.RED.top, IconBackgroundColors.RED.bottom, getString(R.string.MGramSecurityHeaderInfo))));
        items.add(SettingsActivity.SettingCell.Factory.of(BUTTON_GUIDE, IconBackgroundColors.ORANGE.top, IconBackgroundColors.ORANGE.bottom, R.drawable.msg_help,
                getString(R.string.MGramGuideTitle), getString(R.string.MGramGuideSubtitle)));
        items.add(UItem.asShadow(null));
        items.add(sw(SW_LOGIN_ALERTS, getString(R.string.MGramLoginAlerts)));
        items.add(UItem.asShadow(getString(R.string.MGramSecurityInfo)));
        items.add(UItem.asButton(BUTTON_HIDDEN_CHATS, getString(R.string.MGramHiddenChats),
                String.valueOf(MGramPrivacy.getHiddenDialogs(currentAccount).size())));
        items.add(UItem.asShadow(getString(R.string.MGramHiddenChatsInfo)));
        items.add(UItem.asButton(BUTTON_FAKE_PIN, getString(R.string.MGramFakePin),
                getString(MGramPrivacy.hasFakePasscode() ? R.string.MGramFakePinSet : R.string.MGramFakePinNotSet)));
        boolean passcodeOn = SharedConfig.passcodeHash != null && SharedConfig.passcodeHash.length() > 0;
        items.add(UItem.asShadow(getString(passcodeOn ? R.string.MGramFakePinInfo : R.string.MGramFakePinNeedsPasscode)));
        items.add(UItem.asShadow(getString(R.string.MGramLockChatInfo)));
    }

    private void fillAppearance(ArrayList<UItem> items) {
        items.add(UItem.asCustom(avatarsPreview()));
        if (MGramTheme.isSupported()) {
            items.add(sw(SW_MATERIAL_YOU, getString(R.string.MGramMaterialYou)));
            items.add(UItem.asShadow(getString(R.string.MGramMaterialYouInfo)));
        } else {
            items.add(UItem.asShadow(getString(R.string.MGramMaterialYouUnsupported)));
        }
        Theme.ThemeInfo mgramDark = Theme.getTheme("MGram Dark");
        boolean darkOn = mgramDark != null && Theme.getActiveTheme() == mgramDark;
        items.add(UItem.asCheck(BUTTON_MGRAM_DARK, getString(R.string.MGramDarkTheme)).setChecked(darkOn));
        items.add(UItem.asShadow(getString(R.string.MGramDarkThemeInfo)));
        items.add(sw(SW_HIDE_NEWS, getString(R.string.MGramHideNewsFeed)));
        items.add(sw(SW_FAVORITES, getString(R.string.MGramFavoritesRow)));
        items.add(sw(SW_AVATAR_SQUARE, getString(R.string.MGramAvatarSquare)));
        items.add(sw(SW_HIDE_PREMIUM, getString(R.string.MGramHidePremium)));
        items.add(UItem.asShadow(getString(R.string.MGramHidePremiumInfo)));
        items.add(UItem.asHeader(getString(R.string.MGramInterfaceHeader)));
        items.add(UItem.asButton(BUTTON_UI_SCALE, getString(R.string.MGramUiScale), MGramConfig.uiScale(getContext()) + " %"));
        items.add(sw(SW_BACK_ANIM, getString(R.string.MGramBackAnimation)));
        items.add(sw(SW_HAPTICS, getString(R.string.MGramHaptics)));
        items.add(UItem.asShadow(getString(R.string.MGramInterfaceInfo)));
        items.add(UItem.asHeader(getString(R.string.MGramIconHeader)));
        if (iconsCell == null) {
            iconsCell = new AppIconsSelectorCell(getContext(), this, currentAccount);
        }
        items.add(UItem.asCustom(iconsCell));
        items.add(UItem.asShadow(getString(R.string.MGramIconInfo)));
    }

    private void fillNotifications(ArrayList<UItem> items) {
        items.add(UItem.asCustom(header(R.drawable.settings_sounds, IconBackgroundColors.ORANGE.top, IconBackgroundColors.ORANGE.bottom, getString(R.string.MGramQuietInfo))));
        items.add(sw(BUTTON_QUIET, getString(R.string.MGramQuietHours)));
        if (MGramPrivacy.quietEnabled()) {
            items.add(UItem.asButton(BUTTON_QUIET_START, getString(R.string.MGramQuietFrom), MGramPrivacy.formatTime(MGramPrivacy.quietStart())));
            items.add(UItem.asButton(BUTTON_QUIET_END, getString(R.string.MGramQuietTo), MGramPrivacy.formatTime(MGramPrivacy.quietEnd())));
            items.add(sw(BUTTON_QUIET_PINNED, getString(R.string.MGramQuietPinned)));
        }
        items.add(UItem.asShadow(getString(R.string.MGramQuietPinnedInfo)));
        items.add(UItem.asShadow(getString(R.string.MGramPerContactSoundInfo)));
    }

    private void fillUpdates(ArrayList<UItem> items) {
        items.add(UItem.asCustom(header(R.drawable.settings_devices, IconBackgroundColors.CYAN.top, IconBackgroundColors.CYAN.bottom, getString(R.string.MGramUpdatesInfo))));
        items.add(UItem.asCheck(BUTTON_AUTO_UPDATE, getString(R.string.MGramAutoUpdate)).setChecked(MGramConfig.autoUpdate));
        final int build = MGramUpdater.currentBuild();
        items.add(UItem.asButton(BUTTON_CHECK_UPDATE, getString(R.string.MGramCheckUpdate),
                build > 0 ? LocaleController.formatString(R.string.MGramBuildNumber, build) : getString(R.string.MGramLocalBuild)));
        items.add(UItem.asButton(BUTTON_WHATS_NEW, getString(R.string.MGramWhatsNew)));
        items.add(UItem.asShadow(null));
    }

    private void fillBackup(ArrayList<UItem> items) {
        items.add(UItem.asCustom(header(R.drawable.settings_folders, IconBackgroundColors.BLUE_DEEP.top, IconBackgroundColors.BLUE_DEEP.bottom, getString(R.string.MGramBackupInfo))));
        items.add(UItem.asButton(BUTTON_BACKUP_EXPORT, getString(R.string.MGramBackupExport)));
        items.add(UItem.asButton(BUTTON_BACKUP_IMPORT, getString(R.string.MGramBackupImport)));
        items.add(UItem.asShadow(null));
    }

    private void fillDev(ArrayList<UItem> items) {
        items.add(UItem.asCustom(header(R.drawable.settings_features, IconBackgroundColors.GRAY.top, IconBackgroundColors.GRAY.bottom, getString(R.string.MGramDevModeInfo))));
        items.add(sw(SW_DEV_MODE, getString(R.string.MGramDevMode)));
        items.add(UItem.asButton(BUTTON_VIDEO_LOG, getString(R.string.MGramVideoLog)));
        items.add(UItem.asShadow(null));
    }

    private final android.util.SparseArray<View> guideViews = new android.util.SparseArray<>();

    private void fillGuide(ArrayList<UItem> items) {
        items.add(UItem.asCustom(guideView(0)));
        items.add(UItem.asShadow(getString(R.string.MGramGuidePreviewInfo)));
        items.add(UItem.asCustom(guideView(1)));
        boolean passcodeOn = SharedConfig.passcodeHash != null && SharedConfig.passcodeHash.length() > 0;
        items.add(UItem.asButton(BUTTON_GUIDE_PASSCODE, getString(passcodeOn ? R.string.MGramGuidePasscodeOn : R.string.MGramGuidePasscodeOpen)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asCustom(guideView(2)));
        items.add(UItem.asButton(BUTTON_GUIDE_FAKE_PIN, getString(R.string.MGramFakePin),
                getString(MGramPrivacy.hasFakePasscode() ? R.string.MGramFakePinSet : R.string.MGramFakePinNotSet)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asCustom(guideView(3)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asCustom(guideView(4)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asCustom(guideView(5)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asCustom(guideView(6)));
        items.add(UItem.asShadow(getString(R.string.MGramGuideTips)));
    }

    private View guideView(int index) {
        View v = guideViews.get(index);
        if (v == null) {
            if (index == 0) {
                v = guideComparison();
            } else {
                final int[][] steps = {
                        {R.string.MGramGuideStep1Title, R.string.MGramGuideStep1Text},
                        {R.string.MGramGuideStep2Title, R.string.MGramGuideStep2Text},
                        {R.string.MGramGuideStep3Title, R.string.MGramGuideStep3Text},
                        {R.string.MGramGuideStep4Title, R.string.MGramGuideStep4Text},
                        {R.string.MGramGuideStep5Title, R.string.MGramGuideStep5Text},
                        {R.string.MGramGuideStep6Title, R.string.MGramGuideStep6Text},
                };
                v = guideStep(index, getString(steps[index - 1][0]), AndroidUtilities.replaceTags(getString(steps[index - 1][1])));
            }
            guideViews.put(index, v);
        }
        return v;
    }

    /** A numbered step: a colored circle with the number, a title and the text. */
    private View guideStep(int number, CharSequence title, CharSequence text) {
        Context context = getContext();
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(18), dp(14), dp(18), dp(14));
        row.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, getResourceProvider()));

        TextView num = new TextView(context);
        num.setText(String.valueOf(number));
        num.setGravity(Gravity.CENTER);
        num.setTextColor(0xFFFFFFFF);
        num.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        num.setTypeface(AndroidUtilities.bold());
        GradientDrawable circle = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFFB44CFF, 0xFF6A3DE8});
        circle.setShape(GradientDrawable.OVAL);
        num.setBackground(circle);
        row.addView(num, LayoutHelper.createLinear(32, 32, 0, 0, 14, 0));

        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(context);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        t.setTypeface(AndroidUtilities.bold());
        t.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, getResourceProvider()));
        col.addView(t, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));
        TextView b = new TextView(context);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        b.setLineSpacing(dp(2), 1f);
        b.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, getResourceProvider()));
        col.addView(b, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));
        row.addView(col, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        return row;
    }

    /** Two small chat lists side by side: after the real passcode and after the fake one. */
    private View guideComparison() {
        Context context = getContext();
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setPadding(dp(12), dp(18), dp(12), dp(18));
        layout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, getResourceProvider()));
        final String[] names = {getString(R.string.MGramGuideChatMom), getString(R.string.MGramGuideChatWork), getString(R.string.MGramGuideChatPersonal), getString(R.string.MGramGuideChatSecret)};
        final int[] colors = {0xFFFF8A65, 0xFF4FC3F7, 0xFF81C784, 0xFFBA68C8};
        for (int side = 0; side < 2; side++) {
            LinearLayout phone = new LinearLayout(context);
            phone.setOrientation(LinearLayout.VERTICAL);
            phone.setPadding(dp(10), dp(10), dp(10), dp(10));
            GradientDrawable frame = new GradientDrawable();
            frame.setCornerRadius(dp(18));
            frame.setColor(Theme.getColor(Theme.key_windowBackgroundGray, getResourceProvider()));
            frame.setStroke(dp(side == 1 ? 2 : 1), side == 1 ? 0xFFB44CFF : Theme.getColor(Theme.key_divider, getResourceProvider()));
            phone.setBackground(frame);

            TextView caption = new TextView(context);
            caption.setText(getString(side == 0 ? R.string.MGramGuideRealCode : R.string.MGramGuideFakeCode));
            caption.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            caption.setTypeface(AndroidUtilities.bold());
            caption.setTextColor(side == 1 ? 0xFFB44CFF : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, getResourceProvider()));
            phone.addView(caption, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 2, 0, 0, 8));

            for (int i = 0; i < 4; i++) {
                // 0, 1: ordinary; 2: locked; 3: hidden (never in the list, shown dimmed on the left)
                boolean visible = side == 0 ? true : i < 2;
                LinearLayout chat = new LinearLayout(context);
                chat.setOrientation(LinearLayout.HORIZONTAL);
                chat.setGravity(Gravity.CENTER_VERTICAL);
                chat.setPadding(0, dp(5), 0, dp(5));
                TextView avatar = new TextView(context);
                avatar.setText(names[i].substring(0, 1));
                avatar.setGravity(Gravity.CENTER);
                avatar.setTextColor(0xFFFFFFFF);
                avatar.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
                avatar.setTypeface(AndroidUtilities.bold());
                GradientDrawable a = new GradientDrawable();
                a.setShape(GradientDrawable.OVAL);
                a.setColor(colors[i]);
                avatar.setBackground(a);
                chat.addView(avatar, LayoutHelper.createLinear(28, 28, 0, 0, 8, 0));
                TextView name = new TextView(context);
                String label = names[i];
                if (i == 2) label += "  🔒";
                if (i == 3) label += "  👻";
                name.setText(label);
                name.setSingleLine(true);
                name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
                name.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, getResourceProvider()));
                chat.addView(name, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
                if (!visible) {
                    chat.setAlpha(0f); // the place stays empty: these chats are gone
                } else if (i == 3) {
                    chat.setAlpha(0.45f);
                }
                phone.addView(chat, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            }
            layout.addView(phone, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, side == 0 ? 0 : 6, 0, side == 0 ? 6 : 0, 0));
        }
        return layout;
    }

    private void pickUiScale() {
        final int[] values = {90, 100, 110, 120};
        CharSequence[] labels = new CharSequence[values.length];
        for (int i = 0; i < values.length; i++) {
            labels[i] = values[i] == 100 ? values[i] + " % · " + getString(R.string.MGramUiScaleDefault) : values[i] + " %";
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(getString(R.string.MGramUiScale));
        builder.setItems(labels, (d, which) -> {
            if (values[which] == MGramConfig.uiScale(getContext())) {
                return;
            }
            MGramConfig.setUiScale(values[which]);
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
            AlertDialog.Builder restart = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
            restart.setTitle(getString(R.string.MGramUiScale));
            restart.setMessage(getString(R.string.MGramUiScaleRestart));
            restart.setPositiveButton(getString(R.string.MGramRestartNow), (d2, w2) -> restartApp());
            restart.setNegativeButton(getString(R.string.MGramLater), null);
            showDialog(restart.create());
        });
        showDialog(builder.create());
    }

    private String cameraModeName(int mode) {
        switch (mode) {
            case MGramEditor.CAMERA_SYSTEM: return getString(R.string.MGramCameraPhone);
            case MGramEditor.CAMERA_ENHANCED: return getString(R.string.MGramCameraEnhanced);
        }
        return getString(R.string.MGramCameraStandard);
    }

    private void pickCamera() {
        CharSequence[] labels = {cameraModeName(MGramEditor.CAMERA_STANDARD), cameraModeName(MGramEditor.CAMERA_SYSTEM), cameraModeName(MGramEditor.CAMERA_ENHANCED)};
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(getString(R.string.MGramCamera));
        builder.setItems(labels, (d, which) -> {
            MGramEditor.setCameraMode(which);
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        });
        showDialog(builder.create());
    }

    /** MGram Dark on: the previous day and night themes are remembered; off: they come back. */
    private void toggleMGramDark() {
        Theme.ThemeInfo dark = Theme.getTheme("MGram Dark");
        if (dark == null) {
            return;
        }
        android.content.SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences("mgram_config", android.content.Context.MODE_PRIVATE);
        Theme.ThemeInfo target;
        if (Theme.getActiveTheme() != dark) {
            Theme.ThemeInfo active = Theme.getActiveTheme();
            Theme.ThemeInfo night = Theme.getCurrentNightTheme();
            prefs.edit()
                    .putString("darkPrevTheme", active != null ? active.getKey() : null)
                    .putString("darkPrevNight", night != null && night != dark ? night.getKey() : null)
                    .apply();
            Theme.setCurrentNightTheme(dark);
            target = dark;
        } else {
            Theme.ThemeInfo prevNight = Theme.getTheme(prefs.getString("darkPrevNight", "Night"));
            if (prevNight == null || prevNight == dark) {
                prevNight = Theme.getTheme("Night");
            }
            if (prevNight != null) {
                Theme.setCurrentNightTheme(prevNight);
            }
            Theme.ThemeInfo prev = Theme.getTheme(prefs.getString("darkPrevTheme", "Blue"));
            if (prev == null || prev == dark) {
                prev = prevNight != null ? prevNight : Theme.getTheme("Blue");
            }
            target = prev;
        }
        if (target != null) {
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, target, false, null, -1);
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        }, 300);
    }

    private void restartApp() {
        Activity activity = getParentActivity();
        if (activity == null) {
            return;
        }
        try {
            Intent launch = activity.getPackageManager().getLaunchIntentForPackage(activity.getPackageName());
            if (launch != null && launch.getComponent() != null) {
                activity.startActivity(Intent.makeRestartActivityTask(launch.getComponent()));
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        Runtime.getRuntime().exit(0);
    }

    private void fillHidden(ArrayList<UItem> items) {
        if (hiddenDialogs.isEmpty()) {
            items.add(UItem.asShadow(getString(R.string.MGramHiddenChatsEmpty)));
            return;
        }
        for (int i = 0; i < hiddenDialogs.size(); i++) {
            items.add(UItem.asButton(HIDDEN_CHAT + i, dialogName(hiddenDialogs.get(i))));
        }
        items.add(UItem.asShadow(getString(R.string.MGramHiddenChatsListInfo)));
    }

    private String dialogName(long dialogId) {
        if (dialogId > 0) {
            TLRPC.User user = getMessagesController().getUser(dialogId);
            return user != null ? UserObject.getUserName(user) : String.valueOf(dialogId);
        }
        TLRPC.Chat chat = getMessagesController().getChat(-dialogId);
        return chat != null ? chat.title : String.valueOf(dialogId);
    }

    // ---------- clicks ----------

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id >= OPEN_SECTION && item.id < OPEN_SECTION + 50) {
            presentFragment(new MGramSettingsActivity(item.id - OPEN_SECTION));
            return;
        }
        if (section == SECTION_MEDIA && item.id >= LUT_ITEM && item.id - LUT_ITEM < lutNames.size()) {
            final String name = lutNames.get(item.id - LUT_ITEM);
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
            builder.setTitle(name);
            builder.setMessage(getString(R.string.MGramLutDeleteQuestion));
            builder.setPositiveButton(getString(R.string.Delete), (d, w) -> {
                MGramEditor.deleteLut(name);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            });
            builder.setNegativeButton(getString(R.string.Cancel), null);
            showDialog(builder.create());
            return;
        }
        if (item.id >= HIDDEN_CHAT && item.id < LUT_ITEM && item.id - HIDDEN_CHAT < hiddenDialogs.size()) {
            long dialogId = hiddenDialogs.get(item.id - HIDDEN_CHAT);
            Bundle args = new Bundle();
            if (dialogId > 0) {
                args.putLong("user_id", dialogId);
            } else {
                args.putLong("chat_id", -dialogId);
            }
            presentFragment(new ChatActivity(args));
            return;
        }
        switch (item.id) {
            case BUTTON_WHATS_NEW:
                presentFragment(new MGramWhatsNewActivity());
                return;
            case BUTTON_CACHE:
                presentFragment(new CacheControlActivity());
                return;
            case BUTTON_AUTO_DOWNLOAD:
                presentFragment(new DataSettingsActivity());
                return;
            case BUTTON_CHECK_UPDATE:
                MGramUpdater.check(getParentActivity(), true);
                return;
            case BUTTON_BACKUP_EXPORT:
                exportSettings();
                return;
            case BUTTON_BACKUP_IMPORT: {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try {
                    startActivityForResult(intent, REQUEST_IMPORT);
                } catch (Exception e) {
                    FileLog.e(e);
                }
                return;
            }
            case BUTTON_HIDDEN_CHATS:
                openHiddenChats();
                return;
            case BUTTON_GUIDE:
                presentFragment(new MGramSettingsActivity(SECTION_GUIDE));
                return;
            case BUTTON_GUIDE_PASSCODE:
                presentFragment(PasscodeActivity.determineOpenFragment());
                return;
            case BUTTON_GUIDE_FAKE_PIN:
                editFakePin();
                return;
            case BUTTON_UI_SCALE:
                pickUiScale();
                return;
            case BUTTON_CAMERA:
                pickCamera();
                return;
            case BUTTON_VIDEO_LOG: {
                String log = org.telegram.messenger.MGramLog.read();
                if (log.isEmpty()) {
                    Toast.makeText(getParentActivity(), getString(R.string.MGramVideoLogEmpty), Toast.LENGTH_SHORT).show();
                    return;
                }
                if (log.length() > 3900) {
                    log = log.substring(log.length() - 3900);
                }
                long self = getUserConfig().getClientUserId();
                getSendMessagesHelper().sendMessage(org.telegram.messenger.SendMessagesHelper.SendMessageParams.of("MGram video log\n" + log, self));
                org.telegram.messenger.MGramLog.clear();
                Toast.makeText(getParentActivity(), getString(R.string.MGramCrashSent), Toast.LENGTH_SHORT).show();
                return;
            }
            case BUTTON_CAMERA_LICENSE: {
                String text;
                try (java.io.InputStream in = getParentActivity().getAssets().open("licenses/grapheneos_camera.txt")) {
                    java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                    byte[] b = new byte[4096];
                    int n;
                    while ((n = in.read(b)) > 0) buf.write(b, 0, n);
                    text = buf.toString("UTF-8");
                } catch (Exception e) {
                    text = "GrapheneOS Camera — MIT License";
                }
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
                builder.setTitle("GrapheneOS Camera");
                builder.setMessage(text);
                builder.setPositiveButton(getString(R.string.OK), null);
                showDialog(builder.create());
                return;
            }
            case BUTTON_SPEECH:
                presentFragment(new org.telegram.ui.Dictation.SpeechSettingsActivity());
                return;
            case BUTTON_MGRAM_DARK: {
                toggleMGramDark();
                return;
            }
            case BUTTON_LUT_IMPORT: {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try {
                    startActivityForResult(intent, REQUEST_LUT);
                } catch (Exception e) {
                    FileLog.e(e);
                }
                return;
            }
            case BUTTON_FAKE_PIN:
                editFakePin();
                return;
            case BUTTON_QUIET_START:
            case BUTTON_QUIET_END:
                pickQuietTime(item.id == BUTTON_QUIET_START);
                return;
            case SW_MATERIAL_YOU:
                MGramTheme.setMaterialYou(!MGramTheme.isMaterialYou());
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(MGramTheme.isMaterialYou());
                }
                if (getParentLayout() != null) {
                    getParentLayout().rebuildAllFragmentViews(false, false);
                }
                return;
        }
        final String key = switchKey(item.id);
        boolean handled = true;
        if (key != null) {
            MGramConfig.setBoolean(key, !switchValue(item.id));
            if (item.id == SW_HIDE_NEWS) {
                // the tabs follow at once
                for (int a = 0; a < org.telegram.messenger.UserConfig.MAX_ACCOUNT_COUNT; a++) {
                    if (org.telegram.messenger.UserConfig.getInstance(a).isClientActivated()) {
                        NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.callTabsVisibleToggled);
                    }
                }
            }
            if (item.id == SW_FAVORITES) {
                getNotificationCenter().postNotificationName(NotificationCenter.dialogsNeedReload);
            }
            if (item.id == SW_AVATAR_SQUARE) {
                previewView = null;
                getNotificationCenter().postNotificationName(NotificationCenter.dialogsNeedReload);
            }
        } else if (item.id == TG_PHOTO_HD) {
            SharedConfig.photoHighQualityDefault = !SharedConfig.photoHighQualityDefault;
            MessagesController.getGlobalMainSettings().edit().putBoolean("photoHighQualityDefault", SharedConfig.photoHighQualityDefault).apply();
        } else if (item.id == TG_AUTOPLAY_GIFS) {
            SharedConfig.toggleAutoplayGifs();
        } else if (item.id == TG_AUTOPLAY_VIDEO) {
            SharedConfig.toggleAutoplayVideo();
        } else if (item.id == TG_ANIMATED_STICKERS) {
            SharedConfig.toggleLoopStickers();
        } else if (item.id == BUTTON_QUIET) {
            MGramPrivacy.setQuietEnabled(!MGramPrivacy.quietEnabled());
        } else if (item.id == BUTTON_QUIET_PINNED) {
            MGramPrivacy.setQuietExceptPinned(!MGramPrivacy.quietExceptPinned());
        } else if (item.id == BUTTON_TRANSLATE) {
            getMessagesController().getTranslateController().setContextTranslateEnabled(!switchValue(BUTTON_TRANSLATE));
        } else {
            handled = false;
        }
        if (!handled) {
            switch (item.id) {
                case BUTTON_GHOST_ALL:
                    MGramConfig.setGhostModeFull(!MGramConfig.isGhostModeFull());
                    break;
                case BUTTON_GHOST_ONLINE:
                    MGramConfig.setGhostOnline(!MGramConfig.ghostOnline);
                    break;
                case BUTTON_GHOST_TYPING:
                    MGramConfig.setGhostTyping(!MGramConfig.ghostTyping);
                    break;
                case BUTTON_GHOST_READ:
                    MGramConfig.setGhostRead(!MGramConfig.ghostRead);
                    break;
                case BUTTON_SAVE_DELETED:
                    MGramConfig.setSaveDeleted(!MGramConfig.saveDeleted);
                    AndroidUtilities.runOnUIThread(() -> {
                        if (listView != null && listView.adapter != null) {
                            listView.adapter.update(true);
                        }
                    });
                    break;
                case BUTTON_AUTO_UPDATE:
                    MGramConfig.setAutoUpdate(!MGramConfig.autoUpdate);
                    break;
                default:
                    return;
            }
        }
        if (view instanceof TextCheckCell) {
            final boolean checked;
            switch (item.id) {
                case BUTTON_GHOST_ALL: checked = MGramConfig.isGhostModeFull(); break;
                case BUTTON_GHOST_ONLINE: checked = MGramConfig.ghostOnline; break;
                case BUTTON_GHOST_TYPING: checked = MGramConfig.ghostTyping; break;
                case BUTTON_GHOST_READ: checked = MGramConfig.ghostRead; break;
                case BUTTON_AUTO_UPDATE: checked = MGramConfig.autoUpdate; break;
                case BUTTON_SAVE_DELETED: checked = MGramConfig.saveDeleted; break;
                default: checked = switchValue(item.id); break;
            }
            ((TextCheckCell) view).setChecked(checked);
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void openHiddenChats() {
        Activity activity = getParentActivity();
        if (!(activity instanceof androidx.fragment.app.FragmentActivity)) {
            return;
        }
        if (!MGramPrivacy.canAuthenticate(activity)) {
            // no fingerprint or screen lock on the phone: open as is
            presentFragment(new MGramSettingsActivity(SECTION_HIDDEN));
            return;
        }
        MGramPrivacy.authenticate((androidx.fragment.app.FragmentActivity) activity, getString(R.string.MGramHiddenChats),
                () -> presentFragment(new MGramSettingsActivity(SECTION_HIDDEN)), null);
    }

    private void editFakePin() {
        if (getParentActivity() == null) {
            return;
        }
        final EditText editText = new EditText(getParentActivity());
        editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        editText.setHint(getString(R.string.MGramFakePinHint));
        editText.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, getResourceProvider()));
        editText.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint, getResourceProvider()));
        FrameLayout frame = new FrameLayout(getParentActivity());
        frame.addView(editText, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 22, 0, 22, 0));
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(getString(R.string.MGramFakePin));
        builder.setMessage(getString(R.string.MGramFakePinDialog));
        builder.setView(frame);
        builder.setPositiveButton(getString(R.string.Save), (d, w) -> {
            String code = editText.getText().toString().trim();
            if (code.length() < 4) {
                Toast.makeText(getParentActivity(), getString(R.string.MGramFakePinTooShort), Toast.LENGTH_SHORT).show();
                return;
            }
            if (SharedConfig.passcodeHash != null && SharedConfig.passcodeHash.length() > 0 && SharedConfig.checkPasscode(code)) {
                Toast.makeText(getParentActivity(), getString(R.string.MGramFakePinSameAsReal), Toast.LENGTH_LONG).show();
                return;
            }
            MGramPrivacy.setFakePasscode(code);
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        });
        if (MGramPrivacy.hasFakePasscode()) {
            builder.setNeutralButton(getString(R.string.MGramFakePinRemove), (d, w) -> {
                MGramPrivacy.setFakePasscode(null);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            });
        }
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void pickQuietTime(boolean start) {
        if (getParentActivity() == null) {
            return;
        }
        int current = start ? MGramPrivacy.quietStart() : MGramPrivacy.quietEnd();
        new TimePickerDialog(getParentActivity(), (picker, hour, minute) -> {
            int value = hour * 60 + minute;
            if (start) {
                MGramPrivacy.setQuietTimes(value, MGramPrivacy.quietEnd());
            } else {
                MGramPrivacy.setQuietTimes(MGramPrivacy.quietStart(), value);
            }
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        }, current / 60, current % 60, true).show();
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        if (section == SECTION_HIDDEN && item.id >= HIDDEN_CHAT && item.id - HIDDEN_CHAT < hiddenDialogs.size()) {
            final long dialogId = hiddenDialogs.get(item.id - HIDDEN_CHAT);
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
            builder.setTitle(dialogName(dialogId));
            builder.setMessage(getString(R.string.MGramUnhideChatQuestion));
            builder.setPositiveButton(getString(R.string.MGramUnhideChat), (d, w) -> {
                MGramPrivacy.setHidden(currentAccount, dialogId, false);
                hiddenDialogs.remove(dialogId);
                getNotificationCenter().postNotificationName(NotificationCenter.dialogsNeedReload);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            });
            builder.setNegativeButton(getString(R.string.Cancel), null);
            showDialog(builder.create());
            return true;
        }
        return false;
    }

    // ---------- backup ----------

    private void exportSettings() {
        Activity activity = getParentActivity();
        if (activity == null) {
            return;
        }
        try {
            File dir = new File(ApplicationLoader.applicationContext.getFilesDir(), "cache");
            dir.mkdirs();
            String date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            File file = new File(dir, "mgram-settings-" + date + ".json");
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(MGramConfig.exportJson().getBytes(StandardCharsets.UTF_8));
            }
            Uri uri = FileProvider.getUriForFile(activity, ApplicationLoader.getApplicationId() + ".provider", file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(intent, getString(R.string.MGramBackupExport)));
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_LUT) {
            if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null || getParentActivity() == null) {
                return;
            }
            final Activity activity = getParentActivity();
            final android.net.Uri uri = data.getData();
            Utilities.globalQueue.postRunnable(() -> {
                String name = null;
                try {
                    name = MGramEditor.importLut(uri);
                } catch (Exception e) {
                    FileLog.e(e);
                }
                final String result = name;
                AndroidUtilities.runOnUIThread(() -> {
                    if (result != null) {
                        Toast.makeText(activity, LocaleController.formatString(R.string.MGramLutImported, result), Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(activity, getString(R.string.MGramLutFailed), Toast.LENGTH_LONG).show();
                    }
                    if (listView != null && listView.adapter != null) {
                        listView.adapter.update(true);
                    }
                });
            });
            return;
        }
        if (requestCode != REQUEST_IMPORT || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Activity activity = getParentActivity();
        if (activity == null) {
            return;
        }
        try (InputStream in = activity.getContentResolver().openInputStream(data.getData())) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while (in != null && (n = in.read(chunk)) > 0 && buffer.size() < 1024 * 1024) {
                buffer.write(chunk, 0, n);
            }
            int count = MGramConfig.importJson(buffer.toString("UTF-8"));
            Toast.makeText(activity, LocaleController.formatString(R.string.MGramBackupImported, count), Toast.LENGTH_SHORT).show();
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        } catch (Exception e) {
            FileLog.e(e);
            Toast.makeText(activity, getString(R.string.MGramBackupFailed), Toast.LENGTH_LONG).show();
        }
    }
}
