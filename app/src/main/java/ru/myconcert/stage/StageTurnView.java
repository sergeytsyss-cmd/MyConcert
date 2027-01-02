package ru.myconcert.stage;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Only visible during a page-turn gesture. Two bounded temporary snapshots
 * include the real header, lyrics, scroll position and footer, not a new text layout.
 * The actual accessible stage stays untouched under the overlay. */
final class StageTurnView extends View {
    private final Paint image=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF screen=new RectF();
    private Bitmap front,behind;
    private int sourceWidth,sourceHeight,direction;
    private float progress;
    private boolean active;
    private ValueAnimator animator;
    StageTurnView(Context context){
        super(context);
        setVisibility(GONE);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);setFocusable(false);
    }
    boolean active(){return active;}
    boolean start(View current,View target,int dir,boolean light){
        cancel();
        int w=current.getWidth(),h=current.getHeight();
        if(w<=0||h<=0||target.getWidth()!=w||target.getHeight()!=h||dir==0)return false;
        try{
            if(front==null||behind==null||sourceWidth!=w||sourceHeight!=h){
                dropBuffers();
                Runtime rt=Runtime.getRuntime();long headroom=rt.maxMemory()-(rt.totalMemory()-rt.freeMemory());
                int[] size=StageTurnPlan.snapshotSize(w,h,headroom);
                if(size==null)return false;
                front=Bitmap.createBitmap(size[0],size[1],Bitmap.Config.ARGB_8888);
                behind=Bitmap.createBitmap(size[0],size[1],Bitmap.Config.ARGB_8888);
                sourceWidth=w;sourceHeight=h;
            }
            capture(front,current);capture(behind,target);
            this.direction=Integer.signum(dir);progress=0;active=true;
            setVisibility(VISIBLE);invalidate();return true;
        }catch(RuntimeException|OutOfMemoryError unavailable){
            // No animation is a safe and fully functional fallback.
            dropBuffers();return false;
        }
    }
    private static void capture(Bitmap bitmap,View view){
        Canvas c=new Canvas(bitmap);
        c.scale((float)bitmap.getWidth()/view.getWidth(),(float)bitmap.getHeight()/view.getHeight());
        view.draw(c);
    }
    void progress(float value){
        if(!active)return;
        progress=Math.max(0,Math.min(1,value));postInvalidateOnAnimation();
    }
    void settle(boolean commit,Runnable end){
        if(!active){end.run();return;}
        stopAnimator();
        float goal=commit?1:0;
        if(Math.abs(goal-progress)<.002f){progress(goal);end.run();return;}
        ValueAnimator a=ValueAnimator.ofFloat(progress,goal);animator=a;
        a.setDuration(StageTurnPlan.SETTLE_MS);
        a.setInterpolator(new DecelerateInterpolator(1.7f));
        a.addUpdateListener(v->progress((Float)v.getAnimatedValue()));
        a.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator ended){
                if(animator!=a)return;animator=null;end.run();
            }
        });
        a.start();
    }
    private void stopAnimator(){
        if(animator!=null){ValueAnimator a=animator;animator=null;a.removeAllListeners();a.removeAllUpdateListeners();a.cancel();}
    }
    void cancel(){
        stopAnimator();active=false;progress=0;direction=0;setVisibility(GONE);
    }
    void dropBuffers(){
        cancel();
        // Keep no live references on exit/trim. Do not recycle a bitmap still used by a render thread.
        front=null;behind=null;sourceWidth=sourceHeight=0;
    }
    @Override protected void onDetachedFromWindow(){dropBuffers();super.onDetachedFromWindow();}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        if(!active||front==null||behind==null)return;
        float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
        screen.set(0,0,w,h);
        if(progress<=0){c.drawBitmap(front,null,screen,image);return;}
        c.drawBitmap(behind,null,screen,image);if(progress>=1)return;
        // Stationary prepared pages, revealed by a rectangular clip without a drawn line.
        float x=StageTurnPlan.boundary(w,direction,progress);
        int save=c.save();
        if(direction>0)c.clipRect(0,0,x,h);
        else c.clipRect(x,0,w,h);
        c.drawBitmap(front,null,screen,image);
        c.restoreToCount(save);
    }
}
