package ru.myconcert.stage;

/** The origin of playback determines its scope, not the current song position. */
final class StageNavigation {
    static final int ALL_SECTIONS=-1;
    static int restoredScope(ConcertParts parts,int scope,int index){
        if(scope==ALL_SECTIONS||parts.total()==0)return ALL_SECTIONS;
        if(scope>=0&&scope<parts.count()&&!parts.part(scope).isEmpty())return scope;
        return parts.partAt(Math.max(0,Math.min(index,parts.total()-1)));
    }
    static int clamp(ConcertParts parts,int scope,int index){
        if(parts.total()==0)return -1;
        scope=restoredScope(parts,scope,index);
        int start=scope==ALL_SECTIONS?0:parts.offset(scope);
        int end=scope==ALL_SECTIONS?parts.total()-1:start+parts.part(scope).size()-1;
        return Math.max(start,Math.min(index,end));
    }
    /** After removing exactly one occurrence, keep the same scope; prefer next, otherwise previous. */
    static int afterRemoval(ConcertParts parts,int scope,int removedIndex){
        if(parts.total()==0||scope!=ALL_SECTIONS&&(scope<0||scope>=parts.count()||parts.part(scope).isEmpty()))return -1;
        return clamp(parts,scope,removedIndex);
    }
    static int step(ConcertParts parts,int scope,int index,int direction){
        int at=clamp(parts,scope,index);
        if(at<0||direction==0)return at;
        return clamp(parts,scope,at+(direction>0?1:-1));
    }
}
