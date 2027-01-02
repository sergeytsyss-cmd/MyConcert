package ru.myconcert.stage;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** A single bottom safety band: one centered, baseline-aligned group at its safe lower edge. */
final class StageInfoView extends ViewGroup {
    private final StageViewportPlan.Edge edge;
    private final int gap,minBand,normalGap,narrowGap;
    private final String fullLabel,shortLabel;
    private final TextView position,mark;
    private int groupWidth,lineDescent,usedGap;
    StageInfoView(Context context,String label,String shortLabel,String note,int muted,int noteColor,
                  StageViewportPlan.Edge edge,int gap,int minBand,int normalGap,int narrowGap){
        super(context);this.edge=edge;this.gap=gap;this.minBand=minBand;this.normalGap=normalGap;this.narrowGap=narrowGap;
        this.fullLabel=label==null?"":label;this.shortLabel=shortLabel==null?this.fullLabel:shortLabel;
        position=fullLabel.isEmpty()?null:label(context,fullLabel,14,muted,false);
        mark=note==null||note.trim().isEmpty()?null:label(context,note,17,noteColor,true);
        if(position!=null){position.setContentDescription(fullLabel);addView(position);}
        if(mark!=null){mark.setContentDescription("Сценическая пометка: "+note);addView(mark);}
        setClipChildren(true);
    }
    private static TextView label(Context context,String value,int size,int color,boolean bold){
        TextView t=new TextView(context);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setIncludeFontPadding(false);t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);return t;
    }
    private static int exact(int n){return MeasureSpec.makeMeasureSpec(Math.max(0,n),MeasureSpec.EXACTLY);}
    private static int natural(){return MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED);}
    private static int desired(TextView t,String value){return (int)Math.ceil(Layout.getDesiredWidth(value,t.getPaint()))+1;}
    private static void measureLabel(TextView t,int width){if(t!=null)t.measure(exact(width),natural());}
    @Override protected void onMeasure(int ws,int hs){
        int width=MeasureSpec.getSize(ws);
        int available=Math.max(0,width-2*Math.min(edge.innerSide,width/2));
        int p=position==null?0:desired(position,fullLabel),m=mark==null?0:desired(mark,mark.getText().toString());
        usedGap=position!=null&&mark!=null?normalGap:0;
        if(position!=null){
            // Prefer a complete section/song label; use the established compact label on narrow screens.
            String value=fullLabel;
            if(p+usedGap+m>available){value=shortLabel;p=desired(position,value);}
            if(!value.contentEquals(position.getText()))position.setText(value);
        }
        if(position!=null&&mark!=null&&p+usedGap+m>available)usedGap=Math.min(narrowGap,Math.max(0,available/8));
        if(position!=null&&mark!=null&&p+usedGap+m>available){
            int content=Math.max(0,available-usedGap);
            // Keep a short meaningful note intact if possible; cut only long text at its end.
            int noteReserve=Math.min(m,content/2);
            p=Math.min(p,Math.max(0,content-noteReserve));m=Math.min(m,Math.max(0,content-p));
        }else{p=Math.min(p,available);m=Math.min(m,Math.max(0,available-p-usedGap));}
        measureLabel(position,p);measureLabel(mark,m);
        int ascent=0;lineDescent=0;
        for(int i=0;i<getChildCount();i++){
            View v=getChildAt(i);int baseline=Math.max(0,v.getBaseline());
            ascent=Math.max(ascent,baseline);lineDescent=Math.max(lineDescent,v.getMeasuredHeight()-baseline);
        }
        groupWidth=p+usedGap+m;
        int height=StageViewportPlan.bandHeight(edge,getChildCount()>0,minBand,ascent+lineDescent,gap);
        setMeasuredDimension(resolveSize(width,ws),resolveSize(height,hs));
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        int x=(getWidth()-groupWidth)/2,baseline=getHeight()-edge.cutout-gap-lineDescent;
        if(position!=null){layoutLabel(position,x,baseline);x+=position.getMeasuredWidth()+usedGap;}
        if(mark!=null)layoutLabel(mark,x,baseline);
    }
    private static void layoutLabel(TextView view,int x,int baseline){
        int y=baseline-Math.max(0,view.getBaseline());view.layout(x,y,x+view.getMeasuredWidth(),y+view.getMeasuredHeight());
    }
}
