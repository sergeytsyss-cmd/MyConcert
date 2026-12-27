package ru.myconcert.stage;

/** Locate the symbol without changing its row, text flow, or menu measurement. */
final class MenuTrianglePlan {
    static float center(float windowTop,float firstTextTop,float rowTop,float rowHeight,float radius){
        float midpoint=(windowTop+firstTextTop)/2f-rowTop;
        // Preserve the existing independently clickable row, even at unusual
        // display/font scales: the symbol must remain entirely in that row.
        float margin=Math.min(Math.max(0,radius),Math.max(0,rowHeight)/2f);
        return Math.max(margin,Math.min(rowHeight-margin,midpoint));
    }
}
