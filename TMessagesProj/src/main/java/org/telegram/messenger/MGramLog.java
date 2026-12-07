package org.telegram.messenger;

import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * MGram: a small diagnostic log of video sending (what the editor, the sender and the converter saw).
 * No message texts; only settings like speed, volume and whether music is attached. Kept under 64 KB.
 */
public class MGramLog {

    private static final long MAX = 64 * 1024;

    private static File file() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), "mgram_video_log.txt");
    }

    public static synchronized void log(String text) {
        try {
            File f = file();
            if (f.length() > MAX) {
                byte[] tail = new byte[(int) (MAX / 2)];
                try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
                    r.seek(f.length() - tail.length);
                    r.readFully(tail);
                }
                try (FileOutputStream out = new FileOutputStream(f, false)) {
                    out.write(tail);
                }
            }
            try (FileOutputStream out = new FileOutputStream(f, true)) {
                String line = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + " " + text + "\n";
                out.write(line.getBytes("UTF-8"));
            }
        } catch (Throwable ignore) {
        }
    }

    public static synchronized String read() {
        try {
            File f = file();
            if (!f.exists()) {
                return "";
            }
            byte[] data = new byte[(int) Math.min(f.length(), MAX)];
            try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
                r.seek(f.length() - data.length);
                r.readFully(data);
            }
            return new String(data, "UTF-8");
        } catch (Throwable e) {
            return "";
        }
    }

    public static synchronized void clear() {
        file().delete();
    }
}
