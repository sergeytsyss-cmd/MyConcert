package ru.myconcert.stage;
/** Geometry without Android dependencies; the finger selects the nearest row, including both ends. */
final class DragPlan {
    static int destination(float y,float[] centers,int[] indexes,int fallback){
        if(centers.length==0)return fallback;
        int closest=0;float best=Math.abs(y-centers[0]);
        for(int i=1;i<centers.length;i++){float d=Math.abs(y-centers[i]);if(d<best){best=d;closest=i;}}
        return indexes[closest];
    }
    static float shift(int source,int target,int row,float stride){return source<target&&row>source&&row<=target?-stride:source>target&&row>=target&&row<source?stride:0;}
    static float translation(float startFinger,float finger,int startScroll,int currentScroll){return finger-startFinger+currentScroll-startScroll;}
    static int scrollStep(float y,int height,int zone,int max){
        if(height<=0||zone<=0)return 0;zone=Math.min(zone,Math.max(1,height/2));
        if(y<zone)return -Math.max(1,Math.round(max*Math.min(1,(zone-y)/zone)));
        if(y>height-zone)return Math.max(1,Math.round(max*Math.min(1,(y-height+zone)/zone)));
        return 0;
    }
}
