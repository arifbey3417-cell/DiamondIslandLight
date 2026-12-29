
package com.example.diamondislandlight;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

public class LockScreenActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setBackgroundDrawableResource(
                android.R.color.transparent
        );

        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        );

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        setContentView(new IslandView());
    }

    private class IslandView extends View {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        IslandView() {
            super(LockScreenActivity.this);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float d = getResources().getDisplayMetrics().density;
            float width = 125 * d;
            float height = 32 * d;

            float left = (getWidth() - width) / 2;
            float top = 8 * d;

            paint.setColor(Color.rgb(5, 6, 9));
            canvas.drawRoundRect(
                    left, top, left + width, top + height,
                    height / 2, height / 2, paint
            );

            paint.setColor(Color.rgb(0, 200, 255));
            paint.setShadowLayer(5 * d, 0, 0, Color.CYAN);

            canvas.drawCircle(
                    left + width - 16 * d,
                    top + height / 2,
                    3 * d,
                    paint
            );

            paint.clearShadowLayer();
        }
    }
}
