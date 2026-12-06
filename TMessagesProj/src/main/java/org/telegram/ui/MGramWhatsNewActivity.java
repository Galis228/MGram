package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MGramUpdater;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/**
 * MGram: "What's new?" — the changes of each MGram build, bundled in res/raw/mgram_changelog_*.txt
 * ("# <build>" starts a release, every other line is one change).
 */
public class MGramWhatsNewActivity extends UniversalFragment {

    public static class Release {
        public int build;
        public final ArrayList<String> changes = new ArrayList<>();
    }

    public static ArrayList<Release> load() {
        ArrayList<Release> releases = new ArrayList<>();
        String lang = LocaleController.getInstance().getCurrentLocale() != null ? LocaleController.getInstance().getCurrentLocale().getLanguage() : "en";
        int res = "ru".equals(lang) || "uk".equals(lang) ? R.raw.mgram_changelog_ru : R.raw.mgram_changelog_en;
        try (InputStream in = ApplicationLoader.applicationContext.getResources().openRawResource(res);
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            Release current = null;
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                if (line.startsWith("#")) {
                    current = new Release();
                    try {
                        current.build = Integer.parseInt(line.substring(1).trim());
                    } catch (NumberFormatException ignore) {
                    }
                    releases.add(current);
                } else if (current != null) {
                    current.changes.add(line);
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return releases;
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.MGramWhatsNew);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final int current = MGramUpdater.currentBuild();
        for (Release r : load()) {
            String header = LocaleController.formatString(R.string.MGramBuildNumber, r.build);
            if (r.build == current) {
                header += " · " + getString(R.string.MGramWhatsNewInstalled);
            }
            items.add(UItem.asHeader(header));
            StringBuilder sb = new StringBuilder();
            for (String c : r.changes) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append("• ").append(c);
            }
            items.add(UItem.asShadow(sb.toString()));
        }
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    // ---- shown once after an update ----

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("mgram_updater", Context.MODE_PRIVATE);
    }

    /** After an update to a newer build: a short "What's new" dialog, once. */
    public static void showAfterUpdate(Activity activity) {
        final int current = MGramUpdater.currentBuild();
        if (activity == null || current <= 0) {
            return;
        }
        int seen = prefs().getInt("whatsNewSeen", 0);
        if (seen >= current) {
            return;
        }
        prefs().edit().putInt("whatsNewSeen", current).apply();
        if (seen == 0) {
            seen = current - 1; // the first build with this feature: show its own changes
        }
        StringBuilder sb = new StringBuilder();
        for (Release r : load()) {
            if (r.build > seen && r.build <= current) {
                for (String c : r.changes) {
                    sb.append("• ").append(c).append('\n');
                }
            }
        }
        if (sb.length() == 0) {
            return;
        }
        try {
            new AlertDialog.Builder(activity)
                    .setTitle(getString(R.string.MGramWhatsNewTitle))
                    .setMessage(sb.toString().trim())
                    .setPositiveButton(getString(R.string.OK), null)
                    .show();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
