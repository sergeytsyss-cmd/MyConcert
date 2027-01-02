package ru.myconcert.stage;
/** Stage geometry shared by live display and page preparation. Values are physical pixels. */
final class StageViewportPlan {
    static final class Edge {
        final int safeBottom,cutout,innerSide;
        Edge(int safeBottom,int cutout,int innerSide){this.safeBottom=safeBottom;this.cutout=cutout;this.innerSide=innerSide;}
        boolean same(Edge other){return other!=null&&safeBottom==other.safeBottom&&cutout==other.cutout&&innerSide==other.innerSide;}
    }
    /** Quarter-circle inset at a given distance from the perpendicular edge. */
    static int cornerInset(int radius,int distance){
        int r=Math.max(0,radius),x=Math.max(0,distance);
        if(x>=r)return 0;
        double d=(double)r-x;
        return (int)Math.ceil(r-Math.sqrt(Math.max(0,(double)r*r-d*d)));
    }
    static Edge edges(int original,int fallback,boolean known,int left,int right,int cutout,int side,int footerGap){
        int r=Math.max(0,Math.max(left,right)),bottomCutout=Math.max(0,cutout);
        // Use one third of the larger radius, increasing ONLY if the actual side inset needs it.
        int rounded=known?Math.max((int)Math.ceil(r/3.0),cornerInset(r,side)):fallback;
        int safe=Math.max(Math.max(original,bottomCutout),rounded);
        // Even at the very bottom, the centered line must remain within the curved corners.
        int footerSide=known?cornerInset(r,bottomCutout+footerGap):fallback;
        return new Edge(safe,bottomCutout,Math.max(0,footerSide-side));
    }
    static int bandHeight(Edge edge,boolean present,int minBand,int lineHeight,int gap){
        if(!present)return edge.safeBottom;
        // A SINGLE band: do not add another row to the already reserved inset.
        return Math.max(edge.safeBottom,Math.max(minBand,lineHeight+2*gap)+edge.cutout);
    }
    static String positionLabel(int part,int number){return NavigationPlan.sectionName(part)+" / "+number+"-я песня";}
    static float titleSize(boolean auto,int fontSize){return .85f*(auto?20:Math.min(fontSize+4,22));}
}
