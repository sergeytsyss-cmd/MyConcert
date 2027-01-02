package ru.myconcert.stage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Font-independent open back chevron; retains the original return control footprint. */
final class BackTriangleView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path chevron=new Path();
    private final float radius,leftCenter;
    private float menuCenter=Float.NaN;
    BackTriangleView(Context c,int color,float radius,float leftCenter){
        super(c);paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);this.radius=radius;this.leftCenter=leftCenter;
        setContentDescription("Назад");setFocusable(true);
    }
    @Override protected void onMeasure(int ws,int hs){
        setMeasuredDimension(resolveSize(getSuggestedMinimumWidth(),ws),resolveSize(getSuggestedMinimumHeight(),hs));
    }
    void alignMenu(float windowTop,float firstTextTop,float rowTop){
        float next=MenuTrianglePlan.center(windowTop,firstTextTop,rowTop,getHeight(),radius);
        if(Float.isNaN(menuCenter)||Math.abs(next-menuCenter)>.25f){menuCenter=next;invalidate();}
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float cx=leftCenter<0?getWidth()/2f:Math.min(leftCenter,getWidth()/2f),mid=getHeight()/2f;
        if(!Float.isNaN(menuCenter))mid=menuCenter;
        float r=Math.min(radius,Math.min(cx,Math.min(getWidth()-cx,Math.min(mid,getHeight()-mid))));
        if(r<=0)return;
        // Keep the triangle's original full height, centre, and touch target. The
        // open chevron has the same height including its rounded stroke caps.
        float stroke=r*.30f,halfHeight=r-stroke/2f,halfWidth=r*.50f;
        paint.setStrokeWidth(stroke);
        chevron.reset();chevron.moveTo(cx+halfWidth,mid-halfHeight);chevron.lineTo(cx-halfWidth,mid);chevron.lineTo(cx+halfWidth,mid+halfHeight);
        canvas.drawPath(chevron,paint);
    }
}
