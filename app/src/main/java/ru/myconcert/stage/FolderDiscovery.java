package ru.myconcert.stage;
import java.text.Normalizer;
import java.util.*;
/** Bounded, read-only search. A failed/incomplete listing is not proof of absence. */
final class FolderDiscovery {
    interface Source { List<String> children(String path)throws Exception; }
    static String key(String name){
        return Normalizer.normalize(name,Normalizer.Form.NFKC).replaceAll("[\\s\\p{Z}]+"," ").trim().toLowerCase(Locale.ROOT);
    }
    static String leaf(String path){int n=path.lastIndexOf('/');return path.substring(n+1);}
    static final long SEARCH_TIMEOUT_MS=60000L;
    static final class Expired extends java.io.IOException {
        Expired(){super("Папка: превышено время поиска. Повторите или укажите точный путь.");}
    }
    /** Thread-local only for the read-only folder probe; ordinary project exchange keeps its existing timeouts. */
    private static final ThreadLocal<Budget> ACTIVE=new ThreadLocal<>();
    static final class Budget implements AutoCloseable {
        final java.util.function.LongSupplier clock;
        final long deadline;
        final Budget previous;private boolean closed;
        Budget(long milliseconds){this(milliseconds,()->System.nanoTime()/1000000L);}
        Budget(long milliseconds,java.util.function.LongSupplier clock){this.clock=clock;deadline=clock.getAsLong()+milliseconds;previous=ACTIVE.get();ACTIVE.set(this);}
        int timeout(int maximum)throws Expired{
            long left=deadline-clock.getAsLong();if(left<=0)throw new Expired();return (int)Math.min(maximum,left);
        }
        @Override public void close(){if(closed)return;closed=true;if(previous==null)ACTIVE.remove();else ACTIVE.set(previous);}
    }
    static int timeout(int maximum)throws Expired{Budget b=ACTIVE.get();return b==null?maximum:b.timeout(maximum);}
    static void check()throws Expired{timeout(Integer.MAX_VALUE);}
    static final class Result{
        final List<String> matches=new ArrayList<>();boolean complete=true;
    }
    static Result find(Source source,String target,int maxDepth,int maxFolders)throws Exception{
        Result result=new Result();List<String> level=Collections.singletonList("/");
        Set<String> seen=new HashSet<>();seen.add("/");int scanned=0;
        String wanted=key(target);
        // Only scan siblings on the shallowest matching level to establish uniqueness.
        // Never visit their descendants (or the matching folder contents) for discovery.
        for(int depth=1;depth<=maxDepth&&!level.isEmpty();depth++){
            ArrayList<String> next=new ArrayList<>();
            for(String parent:level){
                if(scanned>=maxFolders){result.complete=false;break;}
                List<String> children;
                try{check();scanned++;children=source.children(parent);check();}
                catch(Expired expired){result.complete=false;break;}
                for(String child:children){
                    if(child==null||child.equals("/")||!child.startsWith("/")||!seen.add(child))continue;
                    if(child.substring(1).split("/").length!=depth)continue;
                    if(key(leaf(child)).equals(wanted))result.matches.add(child);
                    else if(depth<maxDepth)next.add(child);
                }
            }
            if(!result.complete||!result.matches.isEmpty())break;
            level=next;
        }
        Collections.sort(result.matches);return result;
    }
}
