package ru.myconcert.stage;
import java.util.Objects;
/** Complete layout identity. A changed text, viewport or setting never reuses a stale page. */
final class StagePageKey {
    final String id,text,family;
    final boolean auto,bold,italic;
    final int width,height,minPx,maxPx,color,top,bottom;
    final float manualPx,spacing,density;
    private final int hash;
    StagePageKey(String id,String text,String family,boolean auto,boolean bold,boolean italic,int width,int height,int minPx,int maxPx,float manualPx,float spacing,float density,int color,int top,int bottom){
        this.id=id;this.text=text;this.family=family;this.auto=auto;this.bold=bold;this.italic=italic;
        this.width=width;this.height=height;this.minPx=minPx;this.maxPx=maxPx;
        this.manualPx=manualPx;this.spacing=spacing;this.density=density;this.color=color;this.top=top;this.bottom=bottom;
        hash=Objects.hash(id,text,family,auto,bold,italic,width,height,minPx,maxPx,manualPx,spacing,density,color,top,bottom);
    }
    @Override public int hashCode(){return hash;}
    @Override public boolean equals(Object obj){
        if(this==obj)return true;if(!(obj instanceof StagePageKey))return false;
        StagePageKey o=(StagePageKey)obj;
        return auto==o.auto&&bold==o.bold&&italic==o.italic&&width==o.width&&height==o.height&&minPx==o.minPx&&maxPx==o.maxPx&&color==o.color&&top==o.top&&bottom==o.bottom
                &&Float.compare(manualPx,o.manualPx)==0&&Float.compare(spacing,o.spacing)==0&&Float.compare(density,o.density)==0
                &&id.equals(o.id)&&text.equals(o.text)&&family.equals(o.family);
    }
}
