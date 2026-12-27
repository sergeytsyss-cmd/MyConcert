package ru.myconcert.stage;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Bounded, process-local cache of immutable shaped pages. High-priority page
 * requests overtake queued warmup work. UI callbacks are always on the main thread. */
final class StagePageCache {
    private static final int MAX_PAGES=96,MAX_CHARS=500_000;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ThreadPoolExecutor worker=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new PriorityBlockingQueue<>());
    private final LinkedHashMap<StagePageKey,StagePage> pages=new LinkedHashMap<>(16,.75f,true);
    private final Map<StagePageKey,Task> tasks=new HashMap<>();
    private long serial;
    private int chars;
    private boolean closed;
    synchronized StagePage get(StagePageKey key){return pages.get(key);}
    synchronized void prepare(StagePageKey key,Typeface face,boolean urgent,Consumer<StagePage> callback){
        if(closed)return;
        StagePage ready=pages.get(key);
        if(ready!=null){if(callback!=null)main.post(()->callback.accept(ready));return;}
        Task t=tasks.get(key);
        if(t!=null){
            if(callback!=null)t.callbacks.add(callback);
            if(urgent&&t.priority!=0&&worker.getQueue().remove(t)){t.priority=0;worker.getQueue().offer(t);}
            return;
        }
        t=new Task(key,face,urgent?0:1,serial++);if(callback!=null)t.callbacks.add(callback);
        tasks.put(key,t);worker.execute(t);
    }
    private final class Task implements Runnable,Comparable<Task>{
        final StagePageKey key; final Typeface face; final long order;
        int priority; final ArrayList<Consumer<StagePage>> callbacks=new ArrayList<>();
        Task(StagePageKey k,Typeface f,int p,long n){key=k;face=f;priority=p;order=n;}
        public int compareTo(Task other){int p=Integer.compare(priority,other.priority);return p!=0?p:Long.compare(order,other.order);}
        public void run(){
            StagePage ready=null;
            try{android.os.Process.setThreadPriority(priority==0?android.os.Process.THREAD_PRIORITY_DEFAULT:android.os.Process.THREAD_PRIORITY_BACKGROUND);ready=StagePage.prepare(key,face);}
            catch(RuntimeException|OutOfMemoryError failure){android.util.Log.w("MyConcert","Unable to prepare lyric page",failure);}
            final StagePage result=ready;ArrayList<Consumer<StagePage>> notify;
            synchronized(StagePageCache.this){
                boolean current=tasks.get(key)==this;
                if(current)tasks.remove(key);
                if(closed||!current)return;
                if(result!=null){pages.put(key,result);chars+=key.text.length();trim();}
                notify=new ArrayList<>(callbacks);
            }
            if(!notify.isEmpty())main.post(()->{for(Consumer<StagePage> cb:notify)cb.accept(result);});
        }
    }
    private void trim(){
        Iterator<Map.Entry<StagePageKey,StagePage>> it=pages.entrySet().iterator();
        while((pages.size()>MAX_PAGES||chars>MAX_CHARS)&&pages.size()>1&&it.hasNext()){Map.Entry<StagePageKey,StagePage> item=it.next();chars-=item.getKey().text.length();it.remove();}
    }
    synchronized void cancelWarmups(){
        Iterator<Task> it=tasks.values().iterator();
        while(it.hasNext()){Task t=it.next();if(t.priority!=0&&worker.getQueue().remove(t))it.remove();}
    }
    synchronized void cancelQueued(){
        Iterator<Task> it=tasks.values().iterator();
        while(it.hasNext()){Task t=it.next();if(worker.getQueue().remove(t))it.remove();}
    }
    synchronized void retainCurrent(Map<String,String> words){
        Iterator<Map.Entry<StagePageKey,StagePage>> it=pages.entrySet().iterator();
        while(it.hasNext()){StagePageKey key=it.next().getKey();if(!Objects.equals(words.get(key.id),key.text)){chars-=key.text.length();it.remove();}}
        Iterator<Task> pending=tasks.values().iterator();
        while(pending.hasNext()){Task task=pending.next();if(!Objects.equals(words.get(task.key.id),task.key.text)){worker.getQueue().remove(task);pending.remove();}}
    }
    synchronized void trimMemory(){pages.clear();chars=0;cancelWarmups();}
    synchronized void close(){closed=true;tasks.clear();pages.clear();chars=0;worker.shutdownNow();main.removeCallbacksAndMessages(null);}
}
