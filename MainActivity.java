package com.example.smartscreenshot;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 501;
    private static final int REQUEST_OVERLAY = 502;
    private MediaProjectionManager projectionManager;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        projectionManager = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);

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
        note.setText("Capture ordinary screen content with Android's screen-capture permission. Protected FLAG_SECURE content remains blocked.");
        note.setTextSize(15);
        note.setTextColor(0xFFD8E5F5);
        note.setPadding(0, 0, 0, 24);
        layout.addView(note);

        Button capture = makeButton("Capture screen");
        capture.setOnClickListener(v -> requestCapture());
        layout.addView(capture);

        Button overlay = makeButton("Enable floating button");
        overlay.setOnClickListener(v -> enableOverlay());
        layout.addView(overlay);

        Button gallery = makeButton("Open screenshot gallery");
        gallery.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setType("image/*");
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(intent); }
            catch (Exception e) { Toast.makeText(this, "No gallery app found", Toast.LENGTH_SHORT).show(); }
        });
        layout.addView(gallery);

        setContentView(layout);

        if (getIntent().getBooleanExtra("start_capture", false)) {
            getIntent().removeExtra("start_capture");
            requestCapture();
        }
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

    private Button makeButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.bottomMargin = 16;
        b.setLayoutParams(p);
        return b;
    }

    private void requestCapture() {
        // Android requires fresh user consent for each MediaProjection session.
        startActivityForResult(projectionManager.createScreenCaptureIntent(), REQUEST_CAPTURE);
    }

    private void enableOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivityForResult(i, REQUEST_OVERLAY);
            return;
        }
        startService(new Intent(this, FloatingService.class));
        Toast.makeText(this, "Floating button enabled", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAPTURE) {
            if (resultCode == RESULT_OK && data != null) {
                Intent service = new Intent(this, CaptureService.class);
                service.putExtra(CaptureService.EXTRA_RESULT_CODE, resultCode);
                service.putExtra(CaptureService.EXTRA_RESULT_DATA, data);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
                else startService(service);
            } else {
                Toast.makeText(this, "Screen capture permission was not granted", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQUEST_OVERLAY && Settings.canDrawOverlays(this)) {
            startService(new Intent(this, FloatingService.class));
        }
    }
}
