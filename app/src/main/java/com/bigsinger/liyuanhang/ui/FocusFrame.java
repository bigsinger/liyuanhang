package com.bigsinger.liyuanhang.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.SoundEffectConstants;
import android.widget.FrameLayout;

public class FocusFrame extends FrameLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();

    public FocusFrame(Context context) { this(context, null); }

    public FocusFrame(Context context, AttributeSet attrs) {
        super(context, attrs);
        setFocusable(true);
        setClickable(true);
        setClipChildren(false);
        setClipToPadding(false);
        setWillNotDraw(false);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(context, 5));
        paint.setColor(Color.WHITE);
        setOnFocusChangeListener((view, focused) -> {
            float scale = focused ? 1.055f : 1f;
            animate().scaleX(scale).scaleY(scale).setDuration(110).start();
            if (focused) playSoundEffect(SoundEffectConstants.NAVIGATION_DOWN);
            invalidate();
        });
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (hasFocus()) {
            float half = paint.getStrokeWidth() / 2f;
            bounds.set(half, half, getWidth() - half, getHeight() - half);
            canvas.drawRoundRect(bounds, Ui.dp(getContext(), 12), Ui.dp(getContext(), 12), paint);
        }
    }
}
