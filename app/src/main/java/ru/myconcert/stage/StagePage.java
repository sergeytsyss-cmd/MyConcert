package ru.myconcert.stage;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.graphics.Paint;
import java.util.ArrayList;

/** One immutable, already shaped layout. Nothing is reflowed during a page turn. */
final class StagePage {
    final StagePageKey key;
    final StaticLayout layout;
    final float x;
    final int top,totalHeight;
    final int[] boundaries,extra;
    final boolean fits;
    private StagePage(StagePageKey k,StaticLayout l,float x,int top,int totalHeight,int[] boundaries,int[] extra,boolean fits){
        key=k;layout=l;this.x=x;this.top=top;this.totalHeight=totalHeight;this.boundaries=boundaries;this.extra=extra;this.fits=fits;
    }
    private static StaticLayout build(String text,TextPaint paint,int w,float spacing){
        return StaticLayout.Builder.obtain(text,0,text.length(),paint,Math.max(1,w))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true).setLineSpacing(0,spacing)
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE).setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE).build();
    }
    static StagePage prepare(StagePageKey key,Typeface typeface){
        String text=key.text.isEmpty()?"[Текст пока не добавлен]":StageDisplayText.prepare(key.text);
        TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        paint.setTypeface(typeface);paint.setColor(key.color);paint.density=key.density;
        int w=Math.max(1,key.width),h=Math.max(1,key.height-key.top-key.bottom);
        if(!key.auto){
            paint.setTextSize(key.manualPx);
            StaticLayout layout=build(text,paint,w,key.spacing);
            return new StagePage(key,layout,centeredX(layout,w),key.top,key.top+layout.getHeight()+key.bottom,new int[0],new int[0],layout.getHeight()<=h);
        }
        final int guard=Math.min(8,Math.max(0,w-1)),limit=Math.max(1,w-guard);
        paint.setTextSize(1);
        float tiny=Layout.getDesiredWidth(text,paint);
        paint.setTextScaleX(tiny>limit?Math.max(.000001f,limit/tiny):1f);
        StageFit.Result result=StageFit.chooseUnwrapped(key.minPx,key.maxPx,size->{
            paint.setTextSize(size);return Layout.getDesiredWidth(text,paint)<=limit;
        },(size,spacing)->{
            paint.setTextSize(size);StaticLayout trial=build(text,paint,w,spacing);
            return trial.getHeight()<=h&&trial.getLineCount()==StageFit.sourceLines(text);
        });
        paint.setTextSize(result.px);
        int block=Math.min(w,StageFit.blockWidth(Layout.getDesiredWidth(text,paint),w)+guard);
        StaticLayout layout=build(text,paint,block,result.spacing);
        // Keep the original breaks, even for unusual glyphs for which line measurement
        // differs slightly from the actual shaping of the selected typeface.
        if(layout.getLineCount()!=StageFit.sourceLines(text)&&block<w){block=w;layout=build(text,paint,block,result.spacing);}
        float x=centeredX(layout,w);
        int spare=Math.max(0,h-layout.getHeight());
        ArrayList<Integer> ends=new ArrayList<>();
        if(spare>0)for(int start:StageGapPlan.interiorBlankStarts(text)){
            int line=layout.getLineForOffset(start);
            if(line<layout.getLineCount()-1&&layout.getLineStart(line)==start){
                int end=layout.getLineTop(line+1);
                if(ends.isEmpty()||end>ends.get(ends.size()-1))ends.add(end);
            }
        }
        int[] boundaries=new int[ends.size()];for(int i=0;i<ends.size();i++)boundaries[i]=ends.get(i);
        int[] extras=StageGapPlan.distribute(spare,boundaries.length);
        boolean fits=layout.getHeight()<=h;
        // No artificial stanza breaks: if there are no internal blank lines, center
        // the compact text block as before. Long lyrics remain vertically scrollable.
        int top=key.top+(boundaries.length==0&&fits?spare/2:0);
        int total=Math.max(key.height,key.top+layout.getHeight()+key.bottom);
        return new StagePage(key,layout,x,top,total,boundaries,extras,fits);
    }
    /** Shared by manual, automatically fitted and fallback layouts. The
     * precise line positions come from Android's shaped StaticLayout, including
     * leading spaces, tabs, wrapping and bidi. Empty lines have no visual width. */
    private static float centeredX(StaticLayout layout,int width){
        StageBlockPlan extent=new StageBlockPlan();
        for(int i=0;i<layout.getLineCount();i++){
            if(StageBlockPlan.visible(layout.getText(),layout.getLineStart(i),layout.getLineEnd(i)))
                extent.include(layout.getLineLeft(i),layout.getLineRight(i));
        }
        return extent.offset(width);
    }
    void draw(Canvas canvas,int width){
        if(boundaries.length==0){int save=canvas.save();canvas.translate(x,top);layout.draw(canvas);canvas.restoreToCount(save);return;}
        int start=0,shift=0;
        for(int i=0;i<=boundaries.length;i++){
            int end=i<boundaries.length?boundaries[i]:layout.getHeight();
            int save=canvas.save();
            canvas.clipRect(0,top+start+shift,width,top+end+shift);
            canvas.translate(x,top+shift);layout.draw(canvas);canvas.restoreToCount(save);
            if(i<boundaries.length){shift+=extra[i];start=end;}
        }
    }
}
