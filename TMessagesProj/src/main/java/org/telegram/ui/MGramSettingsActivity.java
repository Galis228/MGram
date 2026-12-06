package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MGramConfig;
import org.telegram.messenger.MGramUpdater;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.Cells.AppIconsSelectorCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/**
 * MGram: settings of MGram's own features.
 */
public class MGramSettingsActivity extends UniversalFragment {

    private static final int BUTTON_GHOST_ALL = 1;
    private static final int BUTTON_GHOST_ONLINE = 2;
    private static final int BUTTON_GHOST_TYPING = 3;
    private static final int BUTTON_GHOST_READ = 4;
    private static final int BUTTON_SAVE_DELETED = 5;
    private static final int BUTTON_AUTO_UPDATE = 6;
    private static final int BUTTON_CHECK_UPDATE = 7;
    private static final int BUTTON_BACKUP_EXPORT = 8;
    private static final int BUTTON_BACKUP_IMPORT = 9;
    private static final int REQUEST_IMPORT = 4401;
    private static final int BUTTON_WHATS_NEW = 10;
    private static final int BUTTON_CACHE = 11;

    // simple MGramConfig switches: id -> key
    private static final int SW_GHOST_STORIES = 20, SW_ALLOW_COPY = 21, SW_FORWARD_NO_AUTHOR = 22,
            SW_SILENT = 23, SW_VOICE_SPEED = 24, SW_STRIP_EXIF = 25, SW_DEV_MODE = 26, SW_LOGIN_ALERTS = 27, SW_MATERIAL_YOU = 28, SW_HIDE_PREMIUM = 29, SW_AVATAR_SQUARE = 30, SW_SAVE_EDITS = 31;
    // Telegram's own settings shown here too
    private static final int TG_PHOTO_HD = 40, TG_AUTOPLAY_GIFS = 41, TG_AUTOPLAY_VIDEO = 42, TG_ANIMATED_STICKERS = 43;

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
        }
        return null;
    }

    private static boolean switchValue(int id) {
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
            case TG_PHOTO_HD: return SharedConfig.photoHighQualityDefault;
            case TG_AUTOPLAY_GIFS: return SharedConfig.isAutoplayGifs();
            case TG_AUTOPLAY_VIDEO: return SharedConfig.isAutoplayVideo();
            case TG_ANIMATED_STICKERS: return SharedConfig.loopStickers();
        }
        return false;
    }

    private static UItem sw(int id, String text) {
        return UItem.asCheck(id, text).setChecked(switchValue(id));
    }

    private AppIconsSelectorCell iconsCell;

    @Override
    public boolean onFragmentCreate() {
        MGramConfig.load();
        return super.onFragmentCreate();
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.MGramSettings);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asButton(BUTTON_WHATS_NEW, getString(R.string.MGramWhatsNew)));
        items.add(UItem.asShadow(null));

        items.add(UItem.asRippleCheck(BUTTON_GHOST_ALL, getString(R.string.MGramGhostAll)).setChecked(MGramConfig.isGhostModeFull()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.MGramGhostHeader)));
        items.add(UItem.asCheck(BUTTON_GHOST_ONLINE, getString(R.string.MGramGhostOnline)).setChecked(MGramConfig.ghostOnline));
        items.add(UItem.asCheck(BUTTON_GHOST_TYPING, getString(R.string.MGramGhostTyping)).setChecked(MGramConfig.ghostTyping));
        items.add(UItem.asCheck(BUTTON_GHOST_READ, getString(R.string.MGramGhostRead)).setChecked(MGramConfig.ghostRead));
        items.add(sw(SW_GHOST_STORIES, getString(R.string.MGramGhostStories)));
        items.add(UItem.asShadow(getString(R.string.MGramGhostInfo)));

        items.add(UItem.asHeader(getString(R.string.MGramSecurityHeader)));
        items.add(sw(SW_LOGIN_ALERTS, getString(R.string.MGramLoginAlerts)));
        items.add(UItem.asShadow(getString(R.string.MGramSecurityInfo)));

        items.add(UItem.asHeader(getString(R.string.MGramMessagesHeader)));
        items.add(UItem.asCheck(BUTTON_SAVE_DELETED, getString(R.string.MGramSaveDeleted)).setChecked(MGramConfig.saveDeleted));
        items.add(sw(SW_SAVE_EDITS, getString(R.string.MGramSaveEdits)));
        items.add(sw(SW_ALLOW_COPY, getString(R.string.MGramAllowCopy)));
        items.add(sw(SW_FORWARD_NO_AUTHOR, getString(R.string.MGramForwardNoAuthor)));
        items.add(sw(SW_SILENT, getString(R.string.MGramSilentDefault)));
        items.add(sw(SW_VOICE_SPEED, getString(R.string.MGramVoiceSpeedPerChat)));
        items.add(UItem.asShadow(getString(R.string.MGramMessagesInfo)));

        items.add(UItem.asHeader(getString(R.string.MGramMediaHeader)));
        items.add(sw(SW_STRIP_EXIF, getString(R.string.MGramStripExif)));
        items.add(sw(TG_PHOTO_HD, getString(R.string.MGramPhotoHd)));
        items.add(sw(TG_AUTOPLAY_GIFS, getString(R.string.MGramAutoplayGifs)));
        items.add(sw(TG_AUTOPLAY_VIDEO, getString(R.string.MGramAutoplayVideo)));
        items.add(sw(TG_ANIMATED_STICKERS, getString(R.string.MGramAnimatedStickers)));
        items.add(UItem.asButton(BUTTON_CACHE, getString(R.string.MGramCacheCleanup)));
        items.add(UItem.asShadow(getString(R.string.MGramMediaInfo)));

        items.add(UItem.asHeader(getString(R.string.MGramAppearanceHeader)));
        if (MGramTheme.isSupported()) {
            items.add(sw(SW_MATERIAL_YOU, getString(R.string.MGramMaterialYou)));
            items.add(UItem.asShadow(getString(R.string.MGramMaterialYouInfo)));
        } else {
            items.add(UItem.asShadow(getString(R.string.MGramMaterialYouUnsupported)));
        }

        items.add(sw(SW_AVATAR_SQUARE, getString(R.string.MGramAvatarSquare)));
        items.add(sw(SW_HIDE_PREMIUM, getString(R.string.MGramHidePremium)));
        items.add(UItem.asShadow(getString(R.string.MGramHidePremiumInfo)));

        items.add(UItem.asHeader(getString(R.string.MGramIconHeader)));
        if (iconsCell == null) {
            iconsCell = new AppIconsSelectorCell(getContext(), this, currentAccount);
        }
        items.add(UItem.asCustom(iconsCell));
        items.add(UItem.asShadow(getString(R.string.MGramIconInfo)));

        items.add(UItem.asHeader(getString(R.string.MGramUpdatesHeader)));
        items.add(UItem.asCheck(BUTTON_AUTO_UPDATE, getString(R.string.MGramAutoUpdate)).setChecked(MGramConfig.autoUpdate));
        final int build = MGramUpdater.currentBuild();
        items.add(UItem.asButton(BUTTON_CHECK_UPDATE, getString(R.string.MGramCheckUpdate),
                build > 0 ? LocaleController.formatString(R.string.MGramBuildNumber, build) : getString(R.string.MGramLocalBuild)));
        items.add(UItem.asShadow(getString(R.string.MGramUpdatesInfo)));

        items.add(UItem.asHeader(getString(R.string.MGramBackupHeader)));
        items.add(UItem.asButton(BUTTON_BACKUP_EXPORT, getString(R.string.MGramBackupExport)));
        items.add(UItem.asButton(BUTTON_BACKUP_IMPORT, getString(R.string.MGramBackupImport)));
        items.add(UItem.asShadow(getString(R.string.MGramBackupInfo)));

        items.add(sw(SW_DEV_MODE, getString(R.string.MGramDevMode)));
        items.add(UItem.asShadow(getString(R.string.MGramDevModeInfo)));

        items.add(UItem.asShadow(getString(R.string.MGramAbout)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == BUTTON_WHATS_NEW) {
            presentFragment(new MGramWhatsNewActivity());
            return;
        }
        if (item.id == BUTTON_CACHE) {
            presentFragment(new CacheControlActivity());
            return;
        }
        if (item.id == BUTTON_CHECK_UPDATE) {
            MGramUpdater.check(getParentActivity(), true);
            return;
        }
        if (item.id == BUTTON_BACKUP_EXPORT) {
            exportSettings();
            return;
        }
        if (item.id == BUTTON_BACKUP_IMPORT) {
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
        if (item.id == SW_MATERIAL_YOU) {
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
        if (key != null || item.id >= TG_PHOTO_HD && item.id <= TG_ANIMATED_STICKERS) {
            if (key != null) {
                MGramConfig.setBoolean(key, !switchValue(item.id));
                if (item.id == SW_AVATAR_SQUARE) {
                    getNotificationCenter().postNotificationName(org.telegram.messenger.NotificationCenter.dialogsNeedReload);
                }
            } else if (item.id == TG_PHOTO_HD) {
                SharedConfig.photoHighQualityDefault = !SharedConfig.photoHighQualityDefault;
                MessagesController.getGlobalMainSettings().edit().putBoolean("photoHighQualityDefault", SharedConfig.photoHighQualityDefault).apply();
            } else if (item.id == TG_AUTOPLAY_GIFS) {
                SharedConfig.toggleAutoplayGifs();
            } else if (item.id == TG_AUTOPLAY_VIDEO) {
                SharedConfig.toggleAutoplayVideo();
            } else {
                SharedConfig.toggleLoopStickers();
            }
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(switchValue(item.id));
            }
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
            return;
        }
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
                break;
            case BUTTON_AUTO_UPDATE:
                MGramConfig.setAutoUpdate(!MGramConfig.autoUpdate);
                break;
            default:
                return;
        }
        if (view instanceof TextCheckCell) {
            final boolean checked;
            switch (item.id) {
                case BUTTON_GHOST_ALL: checked = MGramConfig.isGhostModeFull(); break;
                case BUTTON_GHOST_ONLINE: checked = MGramConfig.ghostOnline; break;
                case BUTTON_GHOST_TYPING: checked = MGramConfig.ghostTyping; break;
                case BUTTON_GHOST_READ: checked = MGramConfig.ghostRead; break;
                case BUTTON_AUTO_UPDATE: checked = MGramConfig.autoUpdate; break;
                default: checked = MGramConfig.saveDeleted; break;
            }
            ((TextCheckCell) view).setChecked(checked);
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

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

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
