package way.swill.esp;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicReference;

public class ScreenCaptureService extends Service {

    public static final AtomicReference<Bitmap> LAST_FRAME = new AtomicReference<>(null);
    private static final String TAG = "SWILL_ESP";

    private MediaProjection projection;
    private MediaProjection.Callback projectionCallback;
    private ImageReader reader;
    private VirtualDisplay vd;

    private void logError(String msg, Throwable t) {
        Log.e(TAG, msg, t);
        try {
            File f = new File(getFilesDir(), "esp_error.txt");
            FileWriter fw = new FileWriter(f, true);
            fw.write(msg + "\n");
            if (t != null) fw.write(Log.getStackTraceString(t) + "\n");
            fw.close();
        } catch (Exception ignored) {}
    }

    @Override
    public int onStartCommand(Intent i, int f, int id) {
        try {
            if (i == null) {
                stopSelf();
                return START_NOT_STICKY;
            }

            int resultCode = i.getIntExtra("code", 0);
            Intent data = i.getParcelableExtra("data");

            Notification n = new Notification.Builder(this, "swill")
                    .setContentTitle("SWILL ESP")
                    .setContentText("Захват экрана активен")
                    .setSmallIcon(android.R.drawable.ic_menu_view)
                    .build();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            } else {
                startForeground(1, n);
            }

            if (data == null) {
                logError("data == null", null);
                stopSelf();
                return START_NOT_STICKY;
            }

            MediaProjectionManager mgr =
                    (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            projection = mgr.getMediaProjection(resultCode, data);

            if (projection == null) {
                logError("projection == null", null);
                stopSelf();
                return START_NOT_STICKY;
            }

            projectionCallback = new MediaProjection.Callback() {
                @Override
                public void onStop() {
                    releaseResources();
                    stopSelf();
                }
            };
            projection.registerCallback(projectionCallback, null);

            DisplayMetrics dm = getResources().getDisplayMetrics();
            int w = dm.widthPixels;
            int h = dm.heightPixels;

            reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
            reader.setOnImageAvailableListener(r -> {
                Image img = null;
                try {
                    img = r.acquireLatestImage();
                    if (img == null) return;
                    Image.Plane plane = img.getPlanes()[0];
                    ByteBuffer buf = plane.getBuffer();
                    int pw = img.getWidth();
                    int ph = img.getHeight();
                    Bitmap bmp = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888);
                    bmp.copyPixelsFromBuffer(buf);
                    LAST_FRAME.set(bmp);
                } catch (Exception ignored) {
                } finally {
                    if (img != null) img.close();
                }
            }, null);

            vd = projection.createVirtualDisplay(
                    "swill",
                    w, h, dm.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    reader.getSurface(),
                    null,
                    null
            );

            return START_STICKY;
        } catch (Throwable t) {
            logError("onStartCommand error", t);
            stopSelf();
            return START_NOT_STICKY;
        }
    }

    private void releaseResources() {
        try { if (vd != null) { vd.release(); vd = null; } } catch (Exception ignored) {}
        try { if (reader != null) { reader.close(); reader = null; } } catch (Exception ignored) {}
        try {
            if (projection != null) {
                if (projectionCallback != null) projection.unregisterCallback(projectionCallback);
                projection.stop();
                projection = null;
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void onDestroy() {
        releaseResources();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }
}
