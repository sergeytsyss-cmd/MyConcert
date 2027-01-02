package ru.myconcert.stage;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

/** Fixed stage shell: header keeps its full touch targets, text can begin inside its unused lower part. */
final class StageColumn extends LinearLayout {
    private final int overlap,clearance,rowLimit;
    private StageHeaderView header;
    private View viewport,footer;
    private int viewportTop,footerTop;
    StageColumn(Context c,int overlap,int clearance,int rowLimit){
        super(c);setOrientation(VERTICAL);this.overlap=overlap;this.clearance=clearance;this.rowLimit=rowLimit;
    }
    void compact(StageHeaderView header,View viewport,View footer){
        this.header=header;this.viewport=viewport;this.footer=footer;
        // The transparent header still owns its full 48dp touch targets.
        header.setTranslationZ(1f);
        requestLayout();
    }
    private static int exact(int n){return MeasureSpec.makeMeasureSpec(Math.max(0,n),MeasureSpec.EXACTLY);}
    private static int natural(){return MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED);}
    private static int innerWidth(int width,View v){
        LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)v.getLayoutParams();
        return Math.max(0,width-lp.leftMargin-lp.rightMargin);
    }
    @Override protected void onMeasure(int ws,int hs){
        if(header==null||viewport==null||footer==null){super.onMeasure(ws,hs);return;}
        int width=MeasureSpec.getSize(ws),height=MeasureSpec.getSize(hs);
        header.measure(exact(width),natural());
        footer.measure(exact(innerWidth(width,footer)),natural());
        viewportTop=header.getMeasuredHeight()-header.compactOverlap(overlap,clearance,rowLimit);
        footerTop=Math.max(0,height-footer.getMeasuredHeight());
        viewport.measure(exact(innerWidth(width,viewport)),exact(Math.max(0,footerTop-viewportTop)));
        setMeasuredDimension(width,height);
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        if(header==null||viewport==null||footer==null){super.onLayout(changed,l,t,r,b);return;}
        header.layout(0,0,getWidth(),header.getMeasuredHeight());
        layoutAt(viewport,viewportTop);layoutAt(footer,footerTop);
    }
    private static void layoutAt(View v,int top){
        int left=((LinearLayout.LayoutParams)v.getLayoutParams()).leftMargin;
        v.layout(left,top,left+v.getMeasuredWidth(),top+v.getMeasuredHeight());
    }
}
