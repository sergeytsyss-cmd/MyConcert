package ru.myconcert.stage;

import android.content.Context;
import android.text.Layout;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Three areas with non-overlapping visible content. A long second line belongs only to the title,
 * with the controls still centred on the first line. No post-layout font resizing. */
final class StageHeaderView extends ViewGroup {
    private final int preferredEdge,minimumEdge,gap;
    private View left,right;
    private TextView title;
    private StageHeaderPlan plan;
    private int rowHeight,titleTop;
    StageHeaderView(Context context,int preferredEdge,int minimumEdge,int gap){
        super(context);
        this.preferredEdge=preferredEdge;this.minimumEdge=minimumEdge;this.gap=gap;
    }
    void content(View left,TextView title,View right){
        removeAllViews();
        this.left=left;this.title=title;this.right=right;
        if(title!=null)addView(title);addView(left);addView(right);
    }
    private static int exact(int n){return MeasureSpec.makeMeasureSpec(Math.max(0,n),MeasureSpec.EXACTLY);}
    private static int atMost(int n){return MeasureSpec.makeMeasureSpec(Math.max(0,n),MeasureSpec.AT_MOST);}
    private static int natural(){return MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED);}
    @Override protected void onMeasure(int ws,int hs){
        int width=MeasureSpec.getSize(ws);
        if(left==null||right==null){setMeasuredDimension(width,0);return;}
        right.measure(atMost(width),natural());
        left.measure(atMost(width-right.getMeasuredWidth()),natural());
        int desired=title==null?0:(int)Math.ceil(Layout.getDesiredWidth(title.getText(),title.getPaint()))+1;
        plan=StageHeaderPlan.choose(width,left.getMeasuredWidth(),right.getMeasuredWidth(),preferredEdge,minimumEdge,gap,desired);
        rowHeight=Math.max(left.getMeasuredHeight(),right.getMeasuredHeight());
        titleTop=0;int height=rowHeight;
        if(title!=null){
            title.measure(exact(plan.titleWidth),natural());
            Layout lines=title.getLayout();
            // The first pass finds the correct line break using all available space.
            // Reposition that measured layout using its longest displayed line, not
            // the width of the invisible title view. No reflow or font change.
            if(lines!=null&&lines.getLineCount()>1){
                float longest=0;
                for(int i=0;i<Math.min(title.getMaxLines(),lines.getLineCount());i++)
                    longest=Math.max(longest,lines.getLineRight(i)-lines.getLineLeft(i));
                plan=StageHeaderPlan.positionWrapped(width,left.getMeasuredWidth(),right.getMeasuredWidth(),minimumEdge,gap,plan,(int)Math.ceil(longest)+1);
            }
            int firstLine=lines!=null&&lines.getLineCount()>0?lines.getLineBottom(0)-lines.getLineTop(0):title.getLineHeight();
            rowHeight=Math.max(rowHeight,firstLine);
            titleTop=Math.max(0,(rowHeight-firstLine)/2);
            height=Math.max(rowHeight,titleTop+title.getMeasuredHeight());
        }
        setMeasuredDimension(width,resolveSize(height,hs));
    }
    /** Only the unused region of a normal single-line header can overlap the lyric viewport. */
    int compactOverlap(int limit,int clearance,int rowLimit){
        if(plan==null||rowHeight>rowLimit)return 0;
        if(title==null)return Math.max(0,limit);
        Layout lines=title.getLayout();
        if(lines==null||lines.getLineCount()!=1)return 0;
        return Math.max(0,Math.min(limit,getMeasuredHeight()-titleTop-title.getMeasuredHeight()-clearance));
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        if(plan==null||left==null||right==null)return;
        int width=r-l;
        // A very narrow multi-window can use less than the normal edge margin.
        int edge=Math.min(plan.edge,Math.max(0,(width-left.getMeasuredWidth()-right.getMeasuredWidth())/2));
        int y=(rowHeight-left.getMeasuredHeight())/2;
        left.layout(edge,y,edge+left.getMeasuredWidth(),y+left.getMeasuredHeight());
        int x=width-edge-right.getMeasuredWidth();y=(rowHeight-right.getMeasuredHeight())/2;
        right.layout(x,y,x+right.getMeasuredWidth(),y+right.getMeasuredHeight());
        if(title!=null)title.layout(plan.titleLeft,titleTop,plan.titleLeft+plan.titleWidth,titleTop+title.getMeasuredHeight());
    }
}
