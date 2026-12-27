package ru.myconcert.stage;

/** Horizontal translation of an already shaped lyric layout. Never rewraps
 * or changes the independent positions/indentation of its lines. */
final class StageBlockPlan {
    private float left=Float.POSITIVE_INFINITY,right=Float.NEGATIVE_INFINITY;
    static boolean visible(CharSequence text,int start,int end){
        for(int i=start;i<end;i++){
            char c=text.charAt(i);
            if(!Character.isWhitespace(c)&&!Character.isSpaceChar(c))return true;
        }
        return false;
    }
    void include(float lineLeft,float lineRight){
        if(Float.isNaN(lineLeft)||Float.isNaN(lineRight)||Float.isInfinite(lineLeft)||Float.isInfinite(lineRight)||lineRight<lineLeft)return;
        left=Math.min(left,lineLeft);right=Math.max(right,lineRight);
    }
    float offset(int viewport){
        if(left==Float.POSITIVE_INFINITY||viewport<=0||right-left>viewport)return 0;
        // The layout can be full width even when all visible lines are narrow.
        // Shift its complete visible extent, not the layout container.
        return (viewport-(right-left))/2f-left;
    }
}
