package ru.myconcert.stage;
import java.util.*;
import java.util.regex.*;
/** Cloud revisions are immutable. A revision names its parent(s), forming a DAG. */
final class SyncPlan {
    static final Pattern NAME=Pattern.compile("mc1_([0-9a-f]{16})_(root|[0-9a-f]{16}(?:\\.[0-9a-f]{16})*)\\.json");
    static final class Rev {
        final String id,name,modified; final List<String> parents;
        Rev(String id,String name,List<String> p,String modified){this.id=id;this.name=name;this.parents=p;this.modified=modified;}
    }
    static Rev parse(String name,String modified){
        Matcher m=NAME.matcher(name);if(!m.matches())return null;
        List<String> p=m.group(2).equals("root")?Collections.emptyList():Arrays.asList(m.group(2).split("\\."));
        if(p.contains(m.group(1)))return null;return new Rev(m.group(1),name,p,modified);
    }
    static String name(String id,Collection<String> parents){
        if(parents.size()>11)throw new IllegalArgumentException("Слишком много конфликтующих копий");
        return "mc1_"+id+"_"+(parents.isEmpty()?"root":join(parents))+".json";
    }
    static String join(Collection<String> parents){StringBuilder b=new StringBuilder();for(String p:parents){if(b.length()>0)b.append(".");b.append(p);}return b.toString();}
    static List<Rev> heads(Collection<Rev> revisions) {
        Map<String,Rev> all=new LinkedHashMap<>();Set<String> childrenOf=new HashSet<>();
        for(Rev r:revisions){if(all.put(r.id,r)!=null)throw new IllegalArgumentException("Повтор облачной версии");childrenOf.addAll(r.parents);}
        ArrayList<Rev> result=new ArrayList<>();for(Rev r:all.values())if(!childrenOf.contains(r.id))result.add(r);
        if(!all.isEmpty()&&result.isEmpty())throw new IllegalArgumentException("Некорректная история облака");
        result.sort((a,b)->b.modified.compareTo(a.modified));return result;
    }
    enum Action { PUSH, PULL, ACK, CONFLICT }
    static Action decide(String baseId,String baseHash,String localHash,boolean localEmpty,Rev head,String remoteHash,int headCount){
        if(headCount==0)return Action.PUSH;
        if(headCount>1)return Action.CONFLICT;
        if(localHash.equals(remoteHash))return Action.ACK;
        if(baseId.isEmpty()||baseHash.isEmpty())return localEmpty?Action.PULL:Action.CONFLICT;
        boolean lc=!localHash.equals(baseHash), rc=!remoteHash.equals(baseHash);
        if(lc&&rc)return Action.CONFLICT;
        if(lc)return Action.PUSH;
        if(rc)return Action.PULL;
        return Action.ACK;
    }
}
