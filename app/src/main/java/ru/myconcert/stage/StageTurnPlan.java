package ru.myconcert.stage;

/** Pure gesture/geometry/memory rules for a lightweight two-snapshot page wipe. */
final class StageTurnPlan {
    static final int SETTLE_MS=190;
    static final long MAX_PIXELS=1_500_000L;
    static final long MIN_PIXELS=160_000L;
    private StageTurnPlan(){}
    static float progress(float horizontal,int direction,int width){
        if(width<=0||direction==0||!Float.isFinite(horizontal))return 0;
        return Math.max(0,Math.min(.995f,-horizontal*Integer.signum(direction)/width));
    }
    static boolean commits(float x,float y,float threshold){
        return Math.abs(x)>threshold&&Math.abs(x)>Math.abs(y)*1.25f;
    }
    static float boundary(float width,int direction,float progress){
        return direction>0?width*(1-progress):width*progress;
    }
    /** Two ARGB_8888 snapshots, together using at most one third of free Java heap,
     * and never more than 12 MB. Small devices keep full resolution when possible. */
    static int[] snapshotSize(int width,int height,long headroom){
        if(width<=0||height<=0)return null;
        long area=(long)width*height,limit=Math.min(MAX_PIXELS,Math.max(0,headroom)/24L);
        if(limit<Math.min(area,MIN_PIXELS))return null;
        double scale=Math.min(1d,Math.sqrt((double)limit/area));
        return new int[]{Math.max(1,(int)Math.floor(width*scale)),Math.max(1,(int)Math.floor(height*scale))};
    }
}
