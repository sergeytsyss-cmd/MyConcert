package ru.myconcert.stage;
import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** Draws only a prepared page. The view itself never performs font fitting or text shaping. */
final class StageLyricsView extends View {
    private StagePage page;
    StageLyricsView(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
    void present(StagePage p){
        if(page==p)return;
        page=p;setContentDescription(p==null?null:p.key.text);
        requestLayout();invalidate();
    }
    StagePage current(){return page;}
    @Override protected void onMeasure(int ws,int hs){
        int w=MeasureSpec.getSize(ws),h=page==null?1:page.totalHeight;
        setMeasuredDimension(resolveSize(w,ws),resolveSize(h,hs));
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if(page!=null&&getWidth()==page.key.width&&getParent() instanceof View&&((View)getParent()).getHeight()==page.key.height)page.draw(canvas,getWidth());
    }
}
