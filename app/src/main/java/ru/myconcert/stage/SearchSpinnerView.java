package ru.myconcert.stage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

/** Small rotating vinyl; no loading animation while hidden, no network side effects. */
final class SearchSpinnerView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int accent=ThemePalette.BUTTON_PRIMARY, center=0xff253b46;
    void colors(ThemePalette p){accent=p.primary;center=p.family==ThemePalette.BLUE?0xff253b46:p.primaryText;invalidate();}
    SearchSpinnerView(Context context){
        super(context);setVisibility(GONE);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float side=Math.min(getWidth(),getHeight()),r=side*.45f;
        if(side<=0)return;
        canvas.save();canvas.translate(getWidth()*.5f,getHeight()*.5f);
        canvas.rotate((SystemClock.uptimeMillis()%2400L)*360f/2400f);
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xff141719);canvas.drawCircle(0,0,r,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(.7f,r*.045f));
        paint.setColor(0xff77838a);canvas.drawCircle(0,0,r,paint);
        paint.setColor(0xff484e54);
        for(int i=0;i<5;i++)canvas.drawCircle(0,0,r*(.50f+i*.095f),paint);
        // Subtle reflections rotate with the grooves, making rotation apparent in both themes.
        paint.setColor(0xff939da4);paint.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<3;i++){
            float groove=r*(.67f+i*.095f);
            canvas.drawArc(-groove,-groove,groove,groove,220f,40f,false,paint);
            canvas.drawArc(-groove,-groove,groove,groove,40f,40f,false,paint);
        }
        paint.setStyle(Paint.Style.FILL);paint.setColor(accent);
        canvas.drawCircle(0,0,r*.36f,paint);
        paint.setColor(center);canvas.drawCircle(0,0,r*.075f,paint);
        canvas.drawRect(-r*.21f,-r*.17f,r*.10f,-r*.11f,paint);
        canvas.restore();
        if(isShown())postInvalidateOnAnimation();
    }
    @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);if(visibility==VISIBLE)invalidate();}
}
