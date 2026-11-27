package com.example.smartscreenshot;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int REQUEST_CAPTURE = 501;
    private static final int REQUEST_OVERLAY = 502;

    private MediaProjectionManager projectionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        projectionManager = (MediaProjectionManager)
            getSystemService(MEDIA_PROJECTION_SERVICE);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(36, 50, 36, 30);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setBackgroundColor(0xFF080D18);

        TextView title = new TextView(this);
        title.setText("SMART SCREENSHOT");
        title.setTextSize(25);
        title.setTextColor(0xFF45D9FF);
        title.setPadding(0, 0, 0, 24);
        layout.addView(title);

        TextView note = new TextView(this);
        note.setText("Capture screen content with Android permission. Protected screens remain protected.");
        note.setTextSize(15);
        note.setTextColor(0xFFD8E5F5);
        layout.addView(note);

        Button capture = makeButton("Capture Screen");
        capture.setOnClickListener(v -> requestCapture());
        layout.addView(capture);

        Button overlay = makeButton("Enable Floating Button");
        overlay.setOnClickListener(v -> enableOverlay());
        layout.addView(overlay);

        Button gallery = makeButton("Open Gallery");
        gallery.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setType("image/*");
            try {
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, "Gallery unavailable",
                    Toast.LENGTH_SHORT).show();
            }
        });
        layout.addView(gallery);

        setContentView(layout);

        if (getIntent().getBooleanExtra("start_capture", false)) {
            getIntent().removeExtra("start_capture");
            requestCapture();
        }
    }

    private Button makeButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        params.bottomMargin = 16;
        b.setLayoutParams(params);

        return b;
    }

    private void requestCapture() {
        startActivityForResult(
            projectionManager.createScreenCaptureIntent(),
            REQUEST_CAPTURE
        );
    }

    private void enableOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())
            );
            startActivityForResult(intent, REQUEST_OVERLAY);
            return;
        }

        startService(new Intent(this, FloatingService.class));
        Toast.makeText(this, "Floating button enabled",
            Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);

        if (intent.getBooleanExtra("start_capture", false)) {
            intent.removeExtra("start_capture");
            requestCapture();
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_CAPTURE) {

            if (resultCode == RESULT_OK && data != null) {

                Intent service = new Intent(this, CaptureService.class);
                service.putExtra(
                    CaptureService.EXTRA_RESULT_CODE, resultCode);
                service.putExtra(
                    CaptureService.EXTRA_RESULT_DATA, data);

                if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(service);
                } else {
                    startService(service);
                }

            } else {
                Toast.makeText(this, "Capture permission denied",
                    Toast.LENGTH_SHORT).show();
            }

        } else if (requestCode == REQUEST_OVERLAY
                && Settings.canDrawOverlays(this)) {

            startService(new Intent(this, FloatingService.class));
        }
    }
        }
