package ru.myconcert.stage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Font-independent left triangle, centred on the control's vertical midpoint. */
final class BackTriangleView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path triangle=new Path();
    private final float radius,leftCenter;
    private float menuCenter=Float.NaN;
    BackTriangleView(Context c,int color,float radius,float leftCenter){
        super(c);paint.setColor(color);this.radius=radius;this.leftCenter=leftCenter;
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
        triangle.reset();triangle.moveTo(cx-r,mid);triangle.lineTo(cx+r,mid-r);triangle.lineTo(cx+r,mid+r);triangle.close();
        canvas.drawPath(triangle,paint);
    }
}
