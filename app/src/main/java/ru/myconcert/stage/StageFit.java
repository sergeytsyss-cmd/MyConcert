package ru.myconcert.stage;
/** Select the largest legible text size, then the most comfortable line spacing that fits. */
final class StageFit {
    interface Fits {boolean at(int px,float spacing);}
    interface WidthFits {boolean at(int px);}
    static final class Result {
        final int px; final float spacing; final boolean fits;
        Result(int p,float s,boolean f){px=p;spacing=s;fits=f;}
    }
    /** Width of the longest unwrapped line, constrained to the available viewport. */
    static int blockWidth(float desired,int available){
        int limit=Math.max(1,available);
        if(Float.isNaN(desired)||desired<=0)return 1;
        if(desired>=limit)return limit;
        return Math.max(1,Math.min(limit,(int)Math.ceil(desired)));
    }
    /** Never trade the original line breaks for a larger font. Width is the hard limit.
     * If even the smallest comfortable size is too wide, lower that floor for this song.
     * If height cannot fit, keep the minimum size allowed by width and enable vertical scrolling. */
    static Result chooseUnwrapped(int min,int max,WidthFits width,Fits fits){
        max=Math.max(1,max);
        int lo=1,hi=max;
        while(lo<hi){int middle=lo+(hi-lo+1)/2;if(width.at(middle))lo=middle;else hi=middle-1;}
        int cap=lo;
        return choose(Math.min(Math.max(1,min),cap),cap,(px,spacing)->width.at(px)&&fits.at(px,spacing));
    }
    static int sourceLines(CharSequence text){
        int count=1;for(int i=0;i<text.length();i++)if(text.charAt(i)=='\n')count++;return count;
    }
    static Result choose(int min,int max,Fits fits){
        min=Math.max(1,min);max=Math.max(min,max);
        if(!fits.at(min,1f))return new Result(min,1f,false);
        int lo=min,hi=max;
        while(lo<hi){int middle=lo+(hi-lo+1)/2;if(fits.at(middle,1f))lo=middle;else hi=middle-1;}
        for(float spacing:new float[]{1.20f,1.15f,1.10f,1.05f,1f})if(fits.at(lo,spacing))return new Result(lo,spacing,true);
        return new Result(lo,1f,true);
    }
}
