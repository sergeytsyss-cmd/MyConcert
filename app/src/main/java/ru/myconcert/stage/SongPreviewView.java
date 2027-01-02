package ru.myconcert.stage;

import android.content.Context;
import android.text.Layout;
import android.widget.TextView;

/** Uses the actual measured list width and font; no Android character ellipsis or broken words. */
final class SongPreviewView extends TextView {
    private final String firstLine;
    SongPreviewView(Context context,String lyrics,int color){
        super(context);firstLine=SongPreviewPlan.firstLine(lyrics);
        setTextSize(13);setTextColor(color);setIncludeFontPadding(true);
        setSingleLine(true);setEllipsize(null);setText(firstLine);
    }
    @Override protected void onMeasure(int ws,int hs){
        // A weighted row first receives an unspecified measuring pass, then its actual width.
        // Only the latter may shorten the original line; resizing always starts from the original.
        if(MeasureSpec.getMode(ws)!=MeasureSpec.UNSPECIFIED){
            int available=Math.max(0,MeasureSpec.getSize(ws)-getCompoundPaddingLeft()-getCompoundPaddingRight());
            String value=SongPreviewPlan.fit(firstLine,available,text->Layout.getDesiredWidth(text,getPaint()));
            if(!value.contentEquals(getText()))setText(value);
        }
        super.onMeasure(ws,hs);
    }
}
