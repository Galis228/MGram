package org.telegram.messenger;

import android.media.MediaMetadataRetriever;
import android.net.Uri;

import androidx.media3.common.Effect;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.effect.Presentation;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.EditedMediaItemSequence;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.ProgressHolder;
import androidx.media3.transformer.Transformer;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * MGram: joins several videos into one, one after another. Clips of other sizes are fitted into the first
 * clip's frame; clips without sound get silence. Runs on the main thread's looper (Transformer's requirement).
 */
public class MGramVideoMerger {

    public interface Callback {
        void onProgress(int percent);

        void onDone(String path);

        void onError(String reason);
    }

    private Transformer transformer;
    private boolean finished;

    /** The output size: the first clip's picture (rotation applied), at most 1920 on the long side, even numbers. */
    private static int[] outputSize(String path) {
        int w = 1280, h = 720;
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(path);
            int vw = Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
            int vh = Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
            String rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
            int rotation = rot != null ? Integer.parseInt(rot) : 0;
            if (rotation == 90 || rotation == 270) {
                int t = vw;
                vw = vh;
                vh = t;
            }
            if (vw > 0 && vh > 0) {
                w = vw;
                h = vh;
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            try {
                r.release();
            } catch (Exception ignore) {
            }
        }
        float scale = Math.min(1f, 1920f / Math.max(w, h));
        w = Math.max(2, ((int) (w * scale)) & ~1);
        h = Math.max(2, ((int) (h * scale)) & ~1);
        return new int[]{w, h};
    }

    public void merge(List<String> paths, Callback callback) {
        if (paths == null || paths.size() < 2) {
            callback.onError("not enough videos");
            return;
        }
        final File out = new File(AndroidUtilities.getCacheDir(), "MGram_joined_" + System.currentTimeMillis() + ".mp4");
        int[] size = outputSize(paths.get(0));
        List<Effect> video = new ArrayList<>();
        video.add(Presentation.createForWidthAndHeight(size[0], size[1], Presentation.LAYOUT_SCALE_TO_FIT));
        ArrayList<EditedMediaItem> items = new ArrayList<>();
        for (String p : paths) {
            items.add(new EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(new File(p))))
                    .setEffects(new Effects(Collections.<AudioProcessor>emptyList(), video))
                    .build());
        }
        Composition composition = new Composition.Builder(EditedMediaItemSequence.withAudioAndVideoFrom(items))
                .experimentalSetForceAudioTrack(true)
                .build();
        transformer = new Transformer.Builder(ApplicationLoader.applicationContext)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(new Transformer.Listener() {
                    @Override
                    public void onCompleted(Composition composition, ExportResult exportResult) {
                        finished = true;
                        callback.onDone(out.getAbsolutePath());
                    }

                    @Override
                    public void onError(Composition composition, ExportResult exportResult, ExportException exportException) {
                        finished = true;
                        FileLog.e(exportException);
                        out.delete();
                        callback.onError(exportException.getErrorCodeName());
                    }
                })
                .build();
        transformer.start(composition, out.getAbsolutePath());
        final ProgressHolder holder = new ProgressHolder();
        Runnable poll = new Runnable() {
            @Override
            public void run() {
                if (finished || transformer == null) {
                    return;
                }
                if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    callback.onProgress(holder.progress);
                }
                AndroidUtilities.runOnUIThread(this, 300);
            }
        };
        AndroidUtilities.runOnUIThread(poll, 300);
    }

    public void cancel() {
        finished = true;
        if (transformer != null) {
            transformer.cancel();
        }
    }
}
