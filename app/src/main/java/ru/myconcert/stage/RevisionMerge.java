package ru.myconcert.stage;
import java.util.*;
/** Merge independently edited records against a verified common ancestor.
 * A null result means a real overlapping data conflict, not a stale device.
 * The record values are canonical JSON objects; identity is stable across devices. */
final class RevisionMerge {
    static <T> T choose(T base,T local,T remote) {
        if(Objects.equals(local,remote))return local;
        if(Objects.equals(local,base))return remote;
        if(Objects.equals(remote,base))return local;
        throw new Collision();
    }
    static final class Collision extends IllegalArgumentException {}
    static <T> LinkedHashMap<String,T> records(Map<String,T> base,Map<String,T> local,Map<String,T> remote){
        return records(base,local,remote,false);
    }
    static <T> LinkedHashMap<String,T> records(Map<String,T> base,Map<String,T> local,Map<String,T> remote,boolean preferRemote){
        LinkedHashSet<String> ids=new LinkedHashSet<>(remote.keySet());ids.addAll(local.keySet());ids.addAll(base.keySet());
        Map<String,T> values=new HashMap<>();
        for(String id:ids){T value=choose(base.get(id),local.get(id),remote.get(id),preferRemote);if(value!=null)values.put(id,value);}
        // Detect real reordering only among common surviving records. Adding a new song
        // or concert on another device must not be mistaken for a competing reorder.
        Set<String> common=new HashSet<>(base.keySet());common.retainAll(local.keySet());common.retainAll(remote.keySet());common.retainAll(values.keySet());
        List<String> b=project(base.keySet(),common), l=project(local.keySet(),common), r=project(remote.keySet(),common);
        List<String> order=choose(b,l,r,preferRemote);
        boolean localOrder=!order.equals(r);
        LinkedHashMap<String,T> result=new LinkedHashMap<>();
        for(String id:(localOrder?local:remote).keySet())if(values.containsKey(id))result.put(id,values.get(id));
        for(String id:(localOrder?remote:local).keySet())if(values.containsKey(id))result.putIfAbsent(id,values.get(id));
        return result;
    }
    private static <T> T choose(T base,T local,T remote,boolean preferRemote){
        try{return choose(base,local,remote);}catch(Collision e){if(preferRemote)return remote;throw e;}
    }
    private static List<String> project(Collection<String> order,Set<String> keys){
        List<String> out=new ArrayList<>();for(String id:order)if(keys.contains(id))out.add(id);return out;
    }
}
