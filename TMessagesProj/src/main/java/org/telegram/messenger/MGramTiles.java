package org.telegram.messenger;

import android.annotation.TargetApi;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import org.telegram.tgnet.ConnectionsManager;

/**
 * MGram: Quick Settings tiles: ghost mode and the proxy.
 */
public class MGramTiles {

    /** Asks the system to redraw both tiles (after the setting changed inside the app). */
    public static void refresh() {
        if (Build.VERSION.SDK_INT < 24) {
            return;
        }
        Context context = ApplicationLoader.applicationContext;
        try {
            TileService.requestListeningState(context, new ComponentName(context, GhostTile.class));
            TileService.requestListeningState(context, new ComponentName(context, ProxyTile.class));
        } catch (Throwable ignore) {
        }
    }

    @TargetApi(24)
    private static void update(Tile tile, boolean active, int labelRes, CharSequence subtitle, int icon, boolean available) {
        if (tile == null) {
            return;
        }
        tile.setLabel(LocaleController.getString(labelRes));
        tile.setIcon(Icon.createWithResource(ApplicationLoader.applicationContext, icon));
        tile.setState(!available ? Tile.STATE_UNAVAILABLE : active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        if (Build.VERSION.SDK_INT >= 29 && subtitle != null) {
            tile.setSubtitle(subtitle);
        }
        tile.updateTile();
    }

    @TargetApi(24)
    public static class GhostTile extends TileService {
        @Override
        public void onStartListening() {
            MGramConfig.load();
            boolean on = MGramConfig.isGhostModeFull();
            update(getQsTile(), on, R.string.MGramSectionGhost, LocaleController.getString(on ? R.string.MGramTileOn : R.string.MGramTileOff), R.drawable.msg_mgram_ghost, true);
        }

        @Override
        public void onClick() {
            MGramConfig.load();
            MGramConfig.setGhostModeFull(!MGramConfig.isGhostModeFull());
            onStartListening();
        }
    }

    @TargetApi(24)
    public static class ProxyTile extends TileService {
        @Override
        public void onStartListening() {
            if (SharedConfig.proxyList.isEmpty()) {
                SharedConfig.loadProxyList();
            }
            boolean has = SharedConfig.currentProxy != null;
            boolean on = SharedConfig.isProxyEnabled();
            CharSequence subtitle = !has ? LocaleController.getString(R.string.MGramTileNoProxy)
                    : LocaleController.getString(on ? R.string.MGramTileOn : R.string.MGramTileOff);
            update(getQsTile(), on, R.string.MGramTileProxy, subtitle, R.drawable.outline_shield_check, has);
        }

        @Override
        public void onClick() {
            if (SharedConfig.proxyList.isEmpty()) {
                SharedConfig.loadProxyList();
            }
            if (SharedConfig.currentProxy == null) {
                return;
            }
            boolean enable = !SharedConfig.isProxyEnabled();
            SharedPreferences.Editor editor = MessagesController.getGlobalMainSettings().edit();
            editor.putBoolean("proxy_enabled", enable);
            editor.commit();
            ConnectionsManager.setProxySettings(enable, SharedConfig.currentProxy.settings);
            AndroidUtilities.runOnUIThread(() -> NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged));
            onStartListening();
        }
    }
}
