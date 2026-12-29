package way.swill.esp;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

import java.util.ArrayList;
import java.util.List;

public class EspService extends AccessibilityService {

    static final long LOOP_MS = 120;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = false;

    private WindowManager wm;
    private EspOverlay overlay;

    private final Runnable loop = new Runnable() {
        @Override
        public void run() {
            if (!running) return;

            if (BotState.enabled) {
                Bitmap img = ScreenCaptureService.LAST_FRAME.get();
                if (img != null) process(img);
            }

            handler.postDelayed(this, LOOP_MS);
        }
    };

    void process(Bitmap img) {
        int w = img.getWidth();
        int h = img.getHeight();

        int uiTop = (int) (h * 0.80);

        List<int[]> reds = new ArrayList<>();

        for (int y = 40; y < uiTop; y += 5) {
            for (int x = 40; x < w - 40; x += 5) {
                int c = img.getPixel(x, y);
                int r = (c >> 16) & 0xFF;
                int g = (c >> 8) & 0xFF;
                int b = c & 0xFF;

                if (r > 180 && g < 80 && b < 80) {
                    reds.add(new int[]{x, y});
                }
            }
        }

        List<int[]> clusters = new ArrayList<>();

        for (int[] p : reds) {
            boolean merged = false;

            for (int[] cl : clusters) {
                if (Math.hypot(p[0] - cl[0], p[1] - cl[1]) < 65) {
                    cl[0] = (cl[0] + p[0]) / 2;
                    cl[1] = (cl[1] + p[1]) / 2;
                    merged = true;
                    break;
                }
            }

            if (!merged) clusters.add(new int[]{p[0], p[1]});
        }

        List<int[]> enemies = new ArrayList<>();

        for (int[] cl : clusters) {
            int count = 0;

            for (int[] p : reds) {
                if (Math.hypot(p[0] - cl[0], p[1] - cl[1]) < 65) count++;
            }

            if (count >= 8) enemies.add(cl);
        }

        int[] xs = new int[enemies.size()];
        int[] ys = new int[enemies.size()];

        for (int i = 0; i < enemies.size(); i++) {
            xs[i] = enemies.get(i)[0];
            ys[i] = enemies.get(i)[1];
        }

        EspOverlay.enemyXs = xs;
        EspOverlay.enemyYs = ys;

        if (overlay != null) overlay.postInvalidate();
    }

    @Override
    public void onServiceConnected() {
        running = true;

        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        overlay = new EspOverlay(this);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );

        lp.gravity = Gravity.TOP | Gravity.START;

        try {
            wm.addView(overlay, lp);
        } catch (Exception ignored) {
        }

        handler.post(loop);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        running = false;

        try {
            if (wm != null && overlay != null) wm.removeView(overlay);
        } catch (Exception ignored) {
        }

        super.onDestroy();
    }
}
