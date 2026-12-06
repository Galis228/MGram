package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

/**
 * MGram: the "MGram" wordmark in an outlined capsule (Material 3 chip style), shown in the
 * chat list header instead of Telegram's logo text. Colors come from the theme at draw time:
 * the outline uses the accent, the text the title color. Color filters set by callers are ignored.
 */
public class MGramWordmarkDrawable extends Drawable {

    private static final String TEXT = "MGram";

    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float heightPx;
    private final float textWidth;

    public MGramWordmarkDrawable() {
        this(26);
    }

    public MGramWordmarkDrawable(float heightDp) {
        heightPx = dpf2(heightDp);
        textPaint.setTypeface(AndroidUtilities.getTypeface("fonts/outfit_bold.ttf"));
        textPaint.setTextSize(heightPx * 0.68f);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dpf2(2));
        textWidth = textPaint.measureText(TEXT);
    }

    @Override
    public int getIntrinsicHeight() {
        return (int) Math.ceil(heightPx);
    }

    @Override
    public int getIntrinsicWidth() {
        return (int) Math.ceil(textWidth + heightPx * 0.62f * 2);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final android.graphics.Rect b = getBounds();
        final float stroke = strokePaint.getStrokeWidth();
        rect.set(b.left + stroke / 2, b.top + stroke / 2, b.left + getIntrinsicWidth() - stroke / 2, b.top + heightPx - stroke / 2);
        strokePaint.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        textPaint.setColor(Theme.getColor(Theme.key_telegram_color_dialogsLogo));
        canvas.drawRoundRect(rect, rect.height() / 2, rect.height() / 2, strokePaint);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(TEXT, rect.centerX() - textWidth / 2f, baseline, textPaint);
    }

    @Override
    public void setAlpha(int alpha) {
        textPaint.setAlpha(alpha);
        strokePaint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        // the colors come from the theme
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
