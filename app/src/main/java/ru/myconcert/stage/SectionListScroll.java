package ru.myconcert.stage;
import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.ScrollView;

/** Horizontal swipes over song rows; vertical scrolling and child-owned drag handles stay native. */
final class SectionListScroll extends ScrollView {
    interface Change { void select(int gesture); }
    private final boolean multi;
    private final Change change;
    private final int slop,threshold;
    private float x,y;
    private int direction;
    private boolean cancelled;
    SectionListScroll(Context context,boolean multi,Change change){
        super(context);this.multi=multi;this.change=change;
        slop=ViewConfiguration.get(context).getScaledTouchSlop();
        threshold=Math.round(48*getResources().getDisplayMetrics().density);
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent e){
        if(!multi)return super.onInterceptTouchEvent(e);
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){x=e.getX();y=e.getY();direction=0;cancelled=false;return super.onInterceptTouchEvent(e);}
        if(action==MotionEvent.ACTION_POINTER_DOWN){cancelled=true;return super.onInterceptTouchEvent(e);}
        if(action==MotionEvent.ACTION_MOVE&&!cancelled){
            if(direction==0)direction=SectionSwipe.lock(e.getX()-x,e.getY()-y,slop);
            if(direction==1)return true;
        }
        // Once vertical scrolling begins, never reinterpret it as a horizontal swipe.
        boolean intercepted=super.onInterceptTouchEvent(e);
        if(intercepted&&action==MotionEvent.ACTION_MOVE)direction=2;
        return intercepted;
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(!multi)return super.onTouchEvent(e);
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_POINTER_DOWN)cancelled=true;
        if(action==MotionEvent.ACTION_MOVE&&direction==0&&!cancelled)direction=SectionSwipe.lock(e.getX()-x,e.getY()-y,slop);
        if(direction==1){
            if(action==MotionEvent.ACTION_UP){
                int gesture=cancelled?SectionSwipe.NONE:SectionSwipe.classify(e.getX()-x,e.getY()-y,threshold,slop,true);
                direction=0;
                // Reset ScrollView's own pointer/velocity state without performing a click.
                MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.onTouchEvent(cancel);cancel.recycle();
                if(gesture==SectionSwipe.NEXT||gesture==SectionSwipe.PREVIOUS)change.select(gesture);
            }else if(action==MotionEvent.ACTION_CANCEL){direction=0;super.onTouchEvent(e);}
            return true;
        }
        return super.onTouchEvent(e);
    }
}
