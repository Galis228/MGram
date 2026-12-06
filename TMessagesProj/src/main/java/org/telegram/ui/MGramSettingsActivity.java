package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MGramConfig;
import org.telegram.messenger.MGramUpdater;
import org.telegram.messenger.R;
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
        items.add(UItem.asRippleCheck(BUTTON_GHOST_ALL, getString(R.string.MGramGhostAll)).setChecked(MGramConfig.isGhostModeFull()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.MGramGhostHeader)));
        items.add(UItem.asCheck(BUTTON_GHOST_ONLINE, getString(R.string.MGramGhostOnline)).setChecked(MGramConfig.ghostOnline));
        items.add(UItem.asCheck(BUTTON_GHOST_TYPING, getString(R.string.MGramGhostTyping)).setChecked(MGramConfig.ghostTyping));
        items.add(UItem.asCheck(BUTTON_GHOST_READ, getString(R.string.MGramGhostRead)).setChecked(MGramConfig.ghostRead));
        items.add(UItem.asShadow(getString(R.string.MGramGhostInfo)));

        items.add(UItem.asHeader(getString(R.string.MGramMessagesHeader)));
        items.add(UItem.asCheck(BUTTON_SAVE_DELETED, getString(R.string.MGramSaveDeleted)).setChecked(MGramConfig.saveDeleted));
        items.add(UItem.asShadow(getString(R.string.MGramSaveDeletedInfo)));

        items.add(UItem.asHeader(getString(R.string.MGramUpdatesHeader)));
        items.add(UItem.asCheck(BUTTON_AUTO_UPDATE, getString(R.string.MGramAutoUpdate)).setChecked(MGramConfig.autoUpdate));
        final int build = MGramUpdater.currentBuild();
        items.add(UItem.asButton(BUTTON_CHECK_UPDATE, getString(R.string.MGramCheckUpdate),
                build > 0 ? LocaleController.formatString(R.string.MGramBuildNumber, build) : getString(R.string.MGramLocalBuild)));
        items.add(UItem.asShadow(getString(R.string.MGramUpdatesInfo)));

        items.add(UItem.asShadow(getString(R.string.MGramAbout)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == BUTTON_CHECK_UPDATE) {
            MGramUpdater.check(getParentActivity(), true);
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

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
