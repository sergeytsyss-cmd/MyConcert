package ru.myconcert.stage;
import java.util.*;
/** Stable IDs, independent of repertoire creation order and transient sort mode. */
final class FreeSongOrder {
    static ArrayList<String> reconcile(Collection<String> saved,Collection<String> available){
        LinkedHashSet<String> live=new LinkedHashSet<>(available),result=new LinkedHashSet<>();
        if(saved!=null)for(String id:saved)if(live.contains(id))result.add(id);
        result.addAll(live);return new ArrayList<>(result);
    }
    static boolean moveVisible(List<String> full,List<String> visible,int from,int to){
        ArrayList<String> moved=new ArrayList<>(visible);
        if(!ListOrder.move(moved,from,to))return false;
        HashSet<String> selected=new HashSet<>(visible);int i=0;
        for(int p=0;p<full.size();p++)if(selected.contains(full.get(p)))full.set(p,moved.get(i++));
        return true;
    }
}
