package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.media.FaceDetector;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.ui.Components.FilterGLThread;
import org.telegram.ui.Components.FilterShaders;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * MGram: additions to the photo and video editor: ready-made filters, own presets,
 * LUT files (.cube), face blur, rendering an edit onto other photos and the video speed.
 */
public class MGramEditor {

    // ---------- filters and presets ----------

    /** Values of the editor's adjustment sliders (the same ranges as in the editor). */
    public static class Look {
        public String name;
        public int nameRes;
        public float enhance, exposure, contrast, saturation, warmth, fade, highlights, shadows, vignette, grain, sharpen;

        Look(int nameRes, float enhance, float exposure, float contrast, float saturation, float warmth, float fade,
             float highlights, float shadows, float vignette, float grain, float sharpen) {
            this.nameRes = nameRes;
            this.enhance = enhance;
            this.exposure = exposure;
            this.contrast = contrast;
            this.saturation = saturation;
            this.warmth = warmth;
            this.fade = fade;
            this.highlights = highlights;
            this.shadows = shadows;
            this.vignette = vignette;
            this.grain = grain;
            this.sharpen = sharpen;
        }

        public Look() {
        }

        public String title() {
            return nameRes != 0 ? LocaleController.getString(nameRes) : name;
        }

        JSONObject toJson() throws Exception {
            JSONObject o = new JSONObject();
            o.put("name", name);
            o.put("enhance", enhance);
            o.put("exposure", exposure);
            o.put("contrast", contrast);
            o.put("saturation", saturation);
            o.put("warmth", warmth);
            o.put("fade", fade);
            o.put("highlights", highlights);
            o.put("shadows", shadows);
            o.put("vignette", vignette);
            o.put("grain", grain);
            o.put("sharpen", sharpen);
            return o;
        }

        static Look fromJson(JSONObject o) {
            Look l = new Look();
            l.name = o.optString("name");
            l.enhance = (float) o.optDouble("enhance", 0);
            l.exposure = (float) o.optDouble("exposure", 0);
            l.contrast = (float) o.optDouble("contrast", 0);
            l.saturation = (float) o.optDouble("saturation", 0);
            l.warmth = (float) o.optDouble("warmth", 0);
            l.fade = (float) o.optDouble("fade", 0);
            l.highlights = (float) o.optDouble("highlights", 0);
            l.shadows = (float) o.optDouble("shadows", 0);
            l.vignette = (float) o.optDouble("vignette", 0);
            l.grain = (float) o.optDouble("grain", 0);
            l.sharpen = (float) o.optDouble("sharpen", 0);
            return l;
        }
    }

    private static ArrayList<Look> builtIn;

    /** Ready-made filters built from the editor's own adjustments, so they work for photos and videos. */
    public static ArrayList<Look> getBuiltInLooks() {
        if (builtIn == null) {
            builtIn = new ArrayList<>();
            //                              enh  exp  con  sat  warm fade  hl   sh   vig grain sharp
            builtIn.add(new Look(R.string.MGramLookVivid, 30, 0, 15, 30, 0, 0, 0, 0, 0, 0, 10));
            builtIn.add(new Look(R.string.MGramLookWarm, 10, 5, 5, 5, 45, 8, 0, 0, 0, 0, 0));
            builtIn.add(new Look(R.string.MGramLookCool, 10, 0, 8, -5, -40, 0, 0, 0, 0, 0, 0));
            builtIn.add(new Look(R.string.MGramLookSoft, 0, 10, -15, -5, 5, 25, -15, 15, 0, 0, 0));
            builtIn.add(new Look(R.string.MGramLookDrama, 15, -5, 40, -10, 0, 0, -35, 30, 30, 0, 20));
            builtIn.add(new Look(R.string.MGramLookVintage, 0, 0, -5, -25, 25, 35, -10, 10, 25, 20, 0));
            builtIn.add(new Look(R.string.MGramLookFilm, 5, 0, 10, -15, 10, 20, -10, 10, 15, 30, 0));
            builtIn.add(new Look(R.string.MGramLookMono, 0, 0, 20, -100, 0, 0, 0, 0, 0, 0, 10));
            builtIn.add(new Look(R.string.MGramLookNoir, 10, -5, 45, -100, 0, 0, -20, -20, 40, 15, 15));
        }
        return builtIn;
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("mgram_editor", Context.MODE_PRIVATE);
    }

    public static ArrayList<Look> getPresets() {
        ArrayList<Look> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs().getString("presets", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                out.add(Look.fromJson(arr.getJSONObject(i)));
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return out;
    }

    private static void savePresets(ArrayList<Look> list) {
        try {
            JSONArray arr = new JSONArray();
            for (Look l : list) {
                arr.put(l.toJson());
            }
            prefs().edit().putString("presets", arr.toString()).apply();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public static void addPreset(Look look) {
        ArrayList<Look> list = getPresets();
        for (int i = 0; i < list.size(); i++) {
            if (TextUtils.equals(list.get(i).name, look.name)) {
                list.remove(i);
                break;
            }
        }
        list.add(look);
        savePresets(list);
    }

    public static void removePreset(String name) {
        ArrayList<Look> list = getPresets();
        for (int i = 0; i < list.size(); i++) {
            if (TextUtils.equals(list.get(i).name, name)) {
                list.remove(i);
                break;
            }
        }
        savePresets(list);
    }

    // ---------- LUT files (.cube) ----------

    public static class Lut {
        public final String name;
        final int size;
        final float[] table; // r fastest, then g, then b; 3 floats per entry, 0..1

        Lut(String name, int size, float[] table) {
            this.name = name;
            this.size = size;
            this.table = table;
        }
    }

    private static final HashMap<String, Lut> lutCache = new HashMap<>();

    public static File lutDir() {
        File dir = new File(ApplicationLoader.applicationContext.getFilesDir(), "mgram_luts");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    /** Names of the imported LUT files, without the extension. */
    public static ArrayList<String> getLutNames() {
        ArrayList<String> out = new ArrayList<>();
        File[] files = lutDir().listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.getName().toLowerCase().endsWith(".cube")) {
                    out.add(f.getName().substring(0, f.getName().length() - 5));
                }
            }
        }
        Collections.sort(out, String::compareToIgnoreCase);
        return out;
    }

    /** Copies a .cube file chosen by the user into the app; returns its name or throws with a reason. */
    public static String importLut(Uri uri) throws Exception {
        Context context = ApplicationLoader.applicationContext;
        String name = null;
        try (android.database.Cursor c = context.getContentResolver().query(uri, new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                name = c.getString(0);
            }
        } catch (Exception ignore) {
        }
        if (TextUtils.isEmpty(name)) {
            name = "LUT " + (getLutNames().size() + 1) + ".cube";
        }
        if (!name.toLowerCase().endsWith(".cube")) {
            name = name + ".cube";
        }
        name = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        File target = new File(lutDir(), name);
        try (InputStream in = context.getContentResolver().openInputStream(uri); FileOutputStream out = new FileOutputStream(target)) {
            if (in == null) {
                throw new Exception("no data");
            }
            byte[] buf = new byte[16384];
            int r;
            long total = 0;
            while ((r = in.read(buf)) > 0) {
                total += r;
                if (total > 32 * 1024 * 1024) {
                    throw new Exception("too big");
                }
                out.write(buf, 0, r);
            }
        }
        String base = name.substring(0, name.length() - 5);
        try {
            loadLut(base);
        } catch (Exception e) {
            target.delete();
            throw e;
        }
        return base;
    }

    public static void deleteLut(String name) {
        new File(lutDir(), name + ".cube").delete();
        lutCache.remove(name);
    }

    public static synchronized Lut loadLut(String name) throws Exception {
        Lut cached = lutCache.get(name);
        if (cached != null) {
            return cached;
        }
        File file = new File(lutDir(), name + ".cube");
        int size = 0;
        float[] table = null;
        int index = 0;
        float minR = 0, minG = 0, minB = 0, maxR = 1, maxG = 1, maxB = 1;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                char c = line.charAt(0);
                if (Character.isLetter(c)) {
                    String[] parts = line.split("\\s+");
                    if (parts[0].equals("LUT_3D_SIZE") && parts.length > 1) {
                        size = Integer.parseInt(parts[1]);
                        if (size < 2 || size > 128) {
                            throw new Exception("bad size");
                        }
                        table = new float[size * size * size * 3];
                    } else if (parts[0].equals("LUT_1D_SIZE")) {
                        throw new Exception("1D LUT");
                    } else if (parts[0].equals("DOMAIN_MIN") && parts.length > 3) {
                        minR = Float.parseFloat(parts[1]);
                        minG = Float.parseFloat(parts[2]);
                        minB = Float.parseFloat(parts[3]);
                    } else if (parts[0].equals("DOMAIN_MAX") && parts.length > 3) {
                        maxR = Float.parseFloat(parts[1]);
                        maxG = Float.parseFloat(parts[2]);
                        maxB = Float.parseFloat(parts[3]);
                    }
                    continue;
                }
                if (table == null) {
                    throw new Exception("no LUT_3D_SIZE");
                }
                String[] parts = line.split("\\s+");
                if (parts.length < 3 || index + 3 > table.length) {
                    continue;
                }
                table[index++] = (Float.parseFloat(parts[0]) - minR) / (maxR - minR);
                table[index++] = (Float.parseFloat(parts[1]) - minG) / (maxG - minG);
                table[index++] = (Float.parseFloat(parts[2]) - minB) / (maxB - minB);
            }
        }
        if (table == null || index < table.length) {
            throw new Exception("incomplete LUT");
        }
        Lut lut = new Lut(name, size, table);
        lutCache.put(name, lut);
        return lut;
    }

    /** A copy of the bitmap with the LUT applied (trilinear interpolation). */
    public static Bitmap applyLut(Bitmap src, Lut lut) {
        final int w = src.getWidth(), h = src.getHeight();
        final int n = lut.size;
        final float[] t = lut.table;
        final float scale = (n - 1) / 255f;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            src.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                int p = row[x];
                float fr = ((p >> 16) & 0xFF) * scale, fg = ((p >> 8) & 0xFF) * scale, fb = (p & 0xFF) * scale;
                int r0 = (int) fr, g0 = (int) fg, b0 = (int) fb;
                int r1 = Math.min(r0 + 1, n - 1), g1 = Math.min(g0 + 1, n - 1), b1 = Math.min(b0 + 1, n - 1);
                float dr = fr - r0, dg = fg - g0, db = fb - b0;
                int i000 = ((b0 * n + g0) * n + r0) * 3, i100 = ((b0 * n + g0) * n + r1) * 3;
                int i010 = ((b0 * n + g1) * n + r0) * 3, i110 = ((b0 * n + g1) * n + r1) * 3;
                int i001 = ((b1 * n + g0) * n + r0) * 3, i101 = ((b1 * n + g0) * n + r1) * 3;
                int i011 = ((b1 * n + g1) * n + r0) * 3, i111 = ((b1 * n + g1) * n + r1) * 3;
                int rgb = 0;
                for (int c = 0; c < 3; c++) {
                    float c00 = t[i000 + c] + (t[i100 + c] - t[i000 + c]) * dr;
                    float c10 = t[i010 + c] + (t[i110 + c] - t[i010 + c]) * dr;
                    float c01 = t[i001 + c] + (t[i101 + c] - t[i001 + c]) * dr;
                    float c11 = t[i011 + c] + (t[i111 + c] - t[i011 + c]) * dr;
                    float c0 = c00 + (c10 - c00) * dg;
                    float c1 = c01 + (c11 - c01) * dg;
                    int v = (int) ((c0 + (c1 - c0) * db) * 255f + 0.5f);
                    v = v < 0 ? 0 : (v > 255 ? 255 : v);
                    rgb = (rgb << 8) | v;
                }
                row[x] = (p & 0xFF000000) | rgb;
            }
            out.setPixels(row, 0, w, 0, y, w, 1);
        }
        return out;
    }

    // ---------- face blur ----------

    /** Finds faces (on the phone, no network) and blurs them; returns the number of faces, the bitmap is changed in place. */
    public static int blurFaces(Bitmap mutable) {
        final int w = mutable.getWidth(), h = mutable.getHeight();
        float scale = Math.min(1f, 1024f / Math.max(w, h));
        int dw = Math.max(2, ((int) (w * scale)) & ~1), dh = Math.max(2, (int) (h * scale));
        Bitmap small = Bitmap.createBitmap(dw, dh, Bitmap.Config.RGB_565);
        Canvas sc = new Canvas(small);
        sc.drawBitmap(mutable, null, new Rect(0, 0, dw, dh), new Paint(Paint.FILTER_BITMAP_FLAG));
        FaceDetector.Face[] faces = new FaceDetector.Face[24];
        int count;
        try {
            count = new FaceDetector(dw, dh, faces.length).findFaces(small, faces);
        } catch (Throwable e) {
            FileLog.e(e);
            count = 0;
        }
        small.recycle();
        if (count <= 0) {
            return 0;
        }
        final float k = w / (float) dw;
        Canvas canvas = new Canvas(mutable);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        PointF mid = new PointF();
        int blurred = 0;
        for (int i = 0; i < count; i++) {
            FaceDetector.Face face = faces[i];
            if (face == null || face.confidence() < 0.3f) {
                continue;
            }
            face.getMidPoint(mid);
            float eyes = face.eyesDistance() * k;
            float cx = mid.x * k, cy = mid.y * k + eyes * 0.35f;
            float rx = eyes * 1.25f, ry = eyes * 1.65f;
            Rect area = new Rect((int) Math.max(0, cx - rx), (int) Math.max(0, cy - ry), (int) Math.min(w, cx + rx), (int) Math.min(h, cy + ry));
            if (area.width() < 4 || area.height() < 4) {
                continue;
            }
            Bitmap part = Bitmap.createBitmap(mutable, area.left, area.top, area.width(), area.height());
            int tw = Math.max(2, area.width() / 14), th = Math.max(2, area.height() / 14);
            Bitmap tiny = Bitmap.createScaledBitmap(part, tw, th, true);
            Bitmap mid3 = Bitmap.createScaledBitmap(tiny, tw * 3, th * 3, true);
            Bitmap blurredPart = Bitmap.createScaledBitmap(mid3, area.width(), area.height(), true);
            mid3.recycle();
            canvas.save();
            Path clip = new Path();
            clip.addOval(new RectF(area), Path.Direction.CW);
            canvas.clipPath(clip);
            canvas.drawBitmap(blurredPart, area.left, area.top, paint);
            canvas.restore();
            part.recycle();
            tiny.recycle();
            blurredPart.recycle();
            blurred++;
        }
        return blurred;
    }

    // ---------- what an edit used, kept beside Telegram's own state ----------

    /** Extra steps done before the adjustments: a LUT and the face blur. */
    public static class Extra {
        public String lut;
        public boolean faces;

        public boolean isEmpty() {
            return lut == null && !faces;
        }

        public Extra copy() {
            Extra e = new Extra();
            e.lut = lut;
            e.faces = faces;
            return e;
        }
    }

    private static final Map<Object, Extra> extras = Collections.synchronizedMap(new WeakHashMap<>());

    public static Extra getExtra(Object filterState) {
        return filterState == null ? null : extras.get(filterState);
    }

    public static void setExtra(Object filterState, Extra extra) {
        if (filterState == null) {
            return;
        }
        if (extra == null || extra.isEmpty()) {
            extras.remove(filterState);
        } else {
            extras.put(filterState, extra.copy());
        }
    }

    /** The source picture with the extra steps (LUT, face blur); the source itself when there are none. */
    public static Bitmap applyExtra(Bitmap src, Extra extra) {
        if (src == null || extra == null || extra.isEmpty()) {
            return src;
        }
        Bitmap out = src;
        if (extra.lut != null) {
            try {
                out = applyLut(out, loadLut(extra.lut));
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        if (extra.faces) {
            if (out == src || !out.isMutable()) {
                out = out.copy(Bitmap.Config.ARGB_8888, true);
            }
            blurFaces(out);
        }
        return out;
    }

    // ---------- rendering an edit off screen (for "apply to all photos") ----------

    /** Renders the editor's adjustments onto a bitmap on the calling (background) thread. */
    public static Bitmap renderFilters(Bitmap src, MediaController.SavedFilterState state) {
        if (src == null || state == null || state.isEmpty()) {
            return src;
        }
        SurfaceTexture surface = Build.VERSION.SDK_INT >= 26 ? new SurfaceTexture(false) : new SurfaceTexture(0);
        surface.setDefaultBufferSize(src.getWidth(), src.getHeight());
        FilterGLThread thread = null;
        try {
            thread = new FilterGLThread(surface, src, 0, false, null, false, null, src.getWidth(), src.getHeight());
            thread.setFilterGLThreadDelegate(FilterShaders.getFilterShadersDelegate(state));
            thread.requestRender(true, true, false);
            Bitmap out = thread.getTexture();
            return out != null ? out : src;
        } catch (Throwable e) {
            FileLog.e(e);
            return src;
        } finally {
            if (thread != null) {
                thread.shutdown();
            }
        }
    }

    // ---------- video speed ----------

    private static final Map<Object, Float> speeds = Collections.synchronizedMap(new WeakHashMap<>());

    public static final float[] SPEEDS = {0.25f, 0.5f, 0.75f, 1f, 1.5f, 2f, 3f, 4f};

    public static float getSpeed(Object entry) {
        Float s = entry == null ? null : speeds.get(entry);
        return s == null ? 1f : s;
    }

    public static void setSpeed(Object entry, float speed) {
        if (entry == null) {
            return;
        }
        if (speed == 1f) {
            speeds.remove(entry);
        } else {
            speeds.put(entry, speed);
        }
    }

    public static String formatSpeed(float speed) {
        if (speed == (int) speed) {
            return (int) speed + "×";
        }
        String s = String.valueOf(speed);
        return s.replace('.', LocaleController.getInstance().getCurrentLocale().getLanguage().equals("ru") ? ',' : '.') + "×";
    }

    // ---------- background music for videos ----------

    public static class Music {
        public final String path;
        public final String title;
        public final boolean keepOriginal;

        public Music(String path, String title, boolean keepOriginal) {
            this.path = path;
            this.title = title;
            this.keepOriginal = keepOriginal;
        }
    }

    private static final Map<Object, Music> music = Collections.synchronizedMap(new WeakHashMap<>());

    public static Music getMusic(Object entry) {
        return entry == null ? null : music.get(entry);
    }

    public static void setMusic(Object entry, Music m) {
        if (entry == null) {
            return;
        }
        if (m == null) {
            music.remove(entry);
        } else {
            music.put(entry, m);
        }
    }

    public static class Track {
        public String path, title, artist;
        public long duration;
    }

    /** Music files on the phone, newest first (needs the audio permission). */
    public static ArrayList<Track> queryMusic() {
        ArrayList<Track> out = new ArrayList<>();
        String[] projection = {android.provider.MediaStore.Audio.Media.DATA, android.provider.MediaStore.Audio.Media.TITLE,
                android.provider.MediaStore.Audio.Media.ARTIST, android.provider.MediaStore.Audio.Media.DURATION};
        try (android.database.Cursor c = ApplicationLoader.applicationContext.getContentResolver().query(
                android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, projection,
                android.provider.MediaStore.Audio.Media.IS_MUSIC + " != 0", null,
                android.provider.MediaStore.Audio.Media.DATE_ADDED + " DESC")) {
            while (c != null && c.moveToNext() && out.size() < 300) {
                Track t = new Track();
                t.path = c.getString(0);
                t.title = c.getString(1);
                t.artist = c.getString(2);
                t.duration = c.getLong(3);
                if (!TextUtils.isEmpty(t.path) && new File(t.path).exists()) {
                    out.add(t);
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return out;
    }

    // ---------- camera ----------

    public static final int CAMERA_STANDARD = 0, CAMERA_SYSTEM = 1, CAMERA_ENHANCED = 2;

    /** The camera tile the built-in camera opens from (for the reveal animation). */
    public static java.lang.ref.WeakReference<android.view.View> cameraRevealView;

    public static int getCameraMode() {
        return ApplicationLoader.applicationContext.getSharedPreferences("mgram_config", Context.MODE_PRIVATE).getInt("cameraMode", CAMERA_STANDARD);
    }

    public static void setCameraMode(int mode) {
        ApplicationLoader.applicationContext.getSharedPreferences("mgram_config", Context.MODE_PRIVATE).edit().putInt("cameraMode", mode).apply();
    }
}
