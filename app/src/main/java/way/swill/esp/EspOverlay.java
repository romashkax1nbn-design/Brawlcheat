package way.swill.esp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

public class EspOverlay extends View {

    public static volatile int[] enemyXs = new int[0];
    public static volatile int[] enemyYs = new int[0];

    private final Paint circlePaint = new Paint();
    private final Paint linePaint = new Paint();

    public EspOverlay(Context context) {
        super(context);

        circlePaint.setColor(Color.RED);
        circlePaint.setStyle(Paint.Style.STROKE);
        circlePaint.setStrokeWidth(5f);
        circlePaint.setAntiAlias(true);

        linePaint.setColor(Color.RED);
        linePaint.setStrokeWidth(3f);
        linePaint.setAntiAlias(true);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        int[] xs = enemyXs;
        int[] ys = enemyYs;

        for (int i = 0; i < xs.length && i < ys.length; i++) {
            int ex = xs[i];
            int ey = ys[i];

            canvas.drawLine(cx, cy, ex, ey, linePaint);
            canvas.drawCircle(ex, ey, 32f, circlePaint);
        }
    }
}
