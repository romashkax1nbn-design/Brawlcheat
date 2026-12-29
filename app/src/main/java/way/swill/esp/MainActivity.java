package way.swill.esp;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private TextView status;
    private Button toggle;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(40, 80, 40, 40);

        status = new TextView(this);
        status.setText("ESP: ВЫКЛ");
        status.setTextSize(20);

        toggle = new Button(this);
        toggle.setText("ВКЛЮЧИТЬ");
        toggle.setOnClickListener(v -> {
            BotState.enabled = !BotState.enabled;
            toggle.setText(BotState.enabled ? "ВЫКЛЮЧИТЬ" : "ВКЛЮЧИТЬ");
            status.setText("ESP: " + (BotState.enabled ? "ВКЛ" : "ВЫКЛ"));
        });

        Button perm = new Button(this);
        perm.setText("1. Включить Accessibility (EspService)");
        perm.setOnClickListener(v -> startActivity(
                new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button overlayBtn = new Button(this);
        overlayBtn.setText("2. Разрешить поверх других приложений");
        overlayBtn.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())
                ));
            } else {
                Toast.makeText(this, "Уже разрешено", Toast.LENGTH_SHORT).show();
            }
        });

        Button cap = new Button(this);
        cap.setText("3. Разрешить захват экрана");
        cap.setOnClickListener(v -> {
            MediaProjectionManager mgr =
                    (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            startActivityForResult(mgr.createScreenCaptureIntent(), 100);
        });

        ll.addView(status);
        ll.addView(toggle);
        ll.addView(perm);
        ll.addView(overlayBtn);
        ll.addView(cap);

        setContentView(ll);

        if (!Settings.canDrawOverlays(this)) {
            startActivity(new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            ));
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);

        if (req == 100 && res == RESULT_OK && data != null) {
            Intent i = new Intent(this, ScreenCaptureService.class);
            i.putExtra("code", res);
            i.putExtra("data", data);
            startForegroundService(i);
            Toast.makeText(this, "Захват запущен", Toast.LENGTH_SHORT).show();
        } else if (req == 100) {
            Toast.makeText(this, "Захват не разрешён", Toast.LENGTH_SHORT).show();
        }
    }
}
