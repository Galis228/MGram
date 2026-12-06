package org.telegram.ui;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.extensions.ExtensionMode;
import androidx.camera.extensions.ExtensionsManager;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;

import java.io.File;
import java.util.ArrayList;

/**
 * MGram: a camera for photos with the phone's camera extensions (night, HDR, portrait, retouch, auto)
 * where the phone supports them. The picture is written to the path given in "output", like a system camera.
 */
public class MGramCameraActivity extends ComponentActivity {

    public static final String EXTRA_OUTPUT = "output";

    private static final int[] MODES = {ExtensionMode.NONE, ExtensionMode.AUTO, ExtensionMode.NIGHT, ExtensionMode.HDR, ExtensionMode.BOKEH, ExtensionMode.FACE_RETOUCH};
    private static final int[] MODE_NAMES = {R.string.MGramCameraModeNormal, R.string.MGramCameraModeAuto, R.string.MGramCameraModeNight,
            R.string.MGramCameraModeHdr, R.string.MGramCameraModePortrait, R.string.MGramCameraModeRetouch};

    private PreviewView previewView;
    private LinearLayout modesRow;
    private ImageView flashButton;
    private View shutter;
    private ProcessCameraProvider provider;
    private ExtensionsManager extensions;
    private ImageCapture imageCapture;
    private Camera camera;
    private boolean front;
    private int mode = ExtensionMode.NONE;
    private int flashMode = ImageCapture.FLASH_MODE_AUTO;
    private boolean capturing;
    private String outputPath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        outputPath = getIntent().getStringExtra(EXTRA_OUTPUT);
        if (outputPath == null) {
            finish();
            return;
        }
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        window.setStatusBarColor(Color.BLACK);
        window.setNavigationBarColor(Color.BLACK);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        previewView = new PreviewView(this);
        previewView.setScaleType(PreviewView.ScaleType.FIT_CENTER);
        root.addView(previewView, new FrameLayout.LayoutParams(-1, -1));

        ImageView close = icon(R.drawable.ic_close_white);
        close.setOnClickListener(v -> {
            setResult(Activity.RESULT_CANCELED);
            finish();
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP | Gravity.LEFT);
        lp.topMargin = dp(32);
        lp.leftMargin = dp(8);
        root.addView(close, lp);

        flashButton = icon(R.drawable.flash_auto);
        flashButton.setOnClickListener(v -> toggleFlash());
        lp = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP | Gravity.RIGHT);
        lp.topMargin = dp(32);
        lp.rightMargin = dp(8);
        root.addView(flashButton, lp);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setGravity(Gravity.CENTER_HORIZONTAL);
        bottom.setPadding(0, dp(8), 0, dp(28));
        bottom.setBackgroundColor(0x66000000);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        modesRow = new LinearLayout(this);
        modesRow.setOrientation(LinearLayout.HORIZONTAL);
        modesRow.setPadding(dp(12), 0, dp(12), 0);
        scroll.addView(modesRow);
        bottom.addView(scroll, new LinearLayout.LayoutParams(-2, dp(44)));

        FrameLayout controls = new FrameLayout(this);
        shutter = new View(this);
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Color.WHITE);
        ring.setStroke(dp(5), 0xff9e8cff);
        shutter.setBackground(ring);
        shutter.setContentDescription(LocaleController.getString(R.string.AccDescrTakePhoto));
        shutter.setOnClickListener(v -> takePicture());
        controls.addView(shutter, new FrameLayout.LayoutParams(dp(76), dp(76), Gravity.CENTER));
        ImageView flip = icon(R.drawable.msg_photo_switch2);
        flip.setOnClickListener(v -> {
            front = !front;
            bind();
        });
        controls.addView(flip, new FrameLayout.LayoutParams(dp(52), dp(52), Gravity.CENTER_VERTICAL | Gravity.RIGHT));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, dp(92));
        clp.leftMargin = dp(24);
        clp.rightMargin = dp(24);
        clp.topMargin = dp(8);
        bottom.addView(controls, clp);
        root.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        setContentView(root);

        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 1);
        } else {
            start();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            start();
        } else {
            finish();
        }
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private ImageView icon(int res) {
        ImageView v = new ImageView(this);
        v.setImageResource(res);
        v.setColorFilter(Color.WHITE);
        v.setScaleType(ImageView.ScaleType.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0x33000000);
        v.setBackground(bg);
        return v;
    }

    private void start() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                provider = future.get();
                ListenableFuture<ExtensionsManager> ext = ExtensionsManager.getInstanceAsync(this, provider);
                ext.addListener(() -> {
                    try {
                        extensions = ext.get();
                    } catch (Exception e) {
                        FileLog.e(e);
                    }
                    bind();
                }, ContextCompat.getMainExecutor(this));
            } catch (Exception e) {
                FileLog.e(e);
                Toast.makeText(this, LocaleController.getString(R.string.MGramCameraFailed), Toast.LENGTH_LONG).show();
                finish();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private boolean available(CameraSelector base, int m) {
        if (m == ExtensionMode.NONE) {
            return true;
        }
        try {
            return extensions != null && extensions.isExtensionAvailable(base, m);
        } catch (Throwable e) {
            return false;
        }
    }

    private void fillModes(CameraSelector base) {
        modesRow.removeAllViews();
        ArrayList<Integer> list = new ArrayList<>();
        for (int i = 0; i < MODES.length; i++) {
            if (available(base, MODES[i])) {
                list.add(i);
            }
        }
        if (!list.contains(indexOf(mode))) {
            mode = ExtensionMode.NONE;
        }
        for (int i : list) {
            final int m = MODES[i];
            TextView chip = new TextView(this);
            chip.setText(LocaleController.getString(MODE_NAMES[i]));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(14), 0, dp(14), 0);
            boolean selected = m == mode;
            chip.setTextColor(selected ? Color.BLACK : Color.WHITE);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(16));
            bg.setColor(selected ? 0xffd0c6ff : 0x33ffffff);
            chip.setBackground(bg);
            chip.setOnClickListener(v -> {
                if (mode != m) {
                    mode = m;
                    bind();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(34));
            lp.gravity = Gravity.CENTER_VERTICAL;
            lp.rightMargin = dp(8);
            modesRow.addView(chip, lp);
        }
        if (list.size() <= 1) {
            TextView info = new TextView(this);
            info.setText(LocaleController.getString(R.string.MGramCameraNoModes));
            info.setTextColor(0xccffffff);
            info.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            modesRow.addView(info, new LinearLayout.LayoutParams(-2, -1));
            info.setGravity(Gravity.CENTER_VERTICAL);
        }
    }

    private static int indexOf(int m) {
        for (int i = 0; i < MODES.length; i++) {
            if (MODES[i] == m) {
                return i;
            }
        }
        return 0;
    }

    private void bind() {
        if (provider == null) {
            return;
        }
        CameraSelector base = front ? CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA;
        try {
            if (!provider.hasCamera(base)) {
                front = !front;
                base = front ? CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA;
            }
        } catch (Exception ignore) {
        }
        fillModes(base);
        CameraSelector selector = base;
        if (mode != ExtensionMode.NONE && extensions != null) {
            try {
                selector = extensions.getExtensionEnabledCameraSelector(base, mode);
            } catch (Throwable e) {
                FileLog.e(e);
                mode = ExtensionMode.NONE;
            }
        }
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());
        int rotation = getWindowManager().getDefaultDisplay().getRotation();
        imageCapture = new ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setFlashMode(flashMode)
                .setTargetRotation(rotation)
                .build();
        try {
            provider.unbindAll();
            camera = provider.bindToLifecycle(this, selector, preview, imageCapture);
        } catch (Exception e) {
            FileLog.e(e);
            if (mode != ExtensionMode.NONE) {
                mode = ExtensionMode.NONE;
                bind();
            }
        }
        flashButton.setVisibility(camera != null && camera.getCameraInfo().hasFlashUnit() ? View.VISIBLE : View.INVISIBLE);
    }

    private void toggleFlash() {
        if (flashMode == ImageCapture.FLASH_MODE_AUTO) {
            flashMode = ImageCapture.FLASH_MODE_ON;
            flashButton.setImageResource(R.drawable.flash_on);
        } else if (flashMode == ImageCapture.FLASH_MODE_ON) {
            flashMode = ImageCapture.FLASH_MODE_OFF;
            flashButton.setImageResource(R.drawable.flash_off);
        } else {
            flashMode = ImageCapture.FLASH_MODE_AUTO;
            flashButton.setImageResource(R.drawable.flash_auto);
        }
        if (imageCapture != null) {
            imageCapture.setFlashMode(flashMode);
        }
    }

    private void takePicture() {
        if (imageCapture == null || capturing) {
            return;
        }
        capturing = true;
        shutter.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        shutter.animate().scaleX(0.85f).scaleY(0.85f).setDuration(120).withEndAction(() -> shutter.animate().scaleX(1f).scaleY(1f).setDuration(120).start()).start();
        File file = new File(outputPath);
        ImageCapture.Metadata metadata = new ImageCapture.Metadata();
        metadata.setReversedHorizontal(front);
        ImageCapture.OutputFileOptions options = new ImageCapture.OutputFileOptions.Builder(file).setMetadata(metadata).build();
        imageCapture.takePicture(options, ContextCompat.getMainExecutor(this), new ImageCapture.OnImageSavedCallback() {
            @Override
            public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                setResult(Activity.RESULT_OK);
                finish();
            }

            @Override
            public void onError(@NonNull ImageCaptureException exception) {
                FileLog.e(exception);
                capturing = false;
                Toast.makeText(MGramCameraActivity.this, LocaleController.getString(R.string.MGramCameraFailed), Toast.LENGTH_LONG).show();
            }
        });
    }
}
