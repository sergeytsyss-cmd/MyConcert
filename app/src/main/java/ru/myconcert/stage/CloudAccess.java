package ru.myconcert.stage;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import java.io.IOException;
import javax.net.ssl.HttpsURLConnection;

/** Enforce local-only mode at the worker boundary, at each HTTP request and before local pulls. */
final class CloudAccess {
    static final class Offline extends IOException { Offline(){super("Нет подключения к интернету");} }
    private static final Object LOCK=new Object();
    private static final ThreadLocal<Lease> CURRENT=new ThreadLocal<>();
    private static Lease active;
    static boolean online(Context c){
        try{
            ConnectivityManager m=(ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if(m==null)return false;
            Network n=m.getActiveNetwork();if(n==null)return false;
            NetworkCapabilities caps=m.getNetworkCapabilities(n);
            return caps!=null&&OfflinePolicy.allowsCloud(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED));
        }catch(RuntimeException e){return false;}
    }
    static Lease begin(Context c)throws Offline{
        synchronized(LOCK){
            if(!online(c))throw new Offline();
            Lease l=new Lease(c.getApplicationContext());CURRENT.set(l);active=l;return l;
        }
    }
    static Lease current(){return CURRENT.get();}
    static void check()throws Offline{
        Lease l=CURRENT.get();if(l==null||!l.valid())throw new Offline();
    }
    static void checkCancelled()throws Offline{
        Lease l=CURRENT.get();if(l==null||l.cancelled)throw new Offline();
    }
    static void attach(HttpsURLConnection h)throws Offline{
        synchronized(LOCK){check();CURRENT.get().connection=h;}
    }
    static void detach(HttpsURLConnection h){
        synchronized(LOCK){Lease l=CURRENT.get();if(l!=null&&l.connection==h)l.connection=null;}
    }
    static void cancel(){
        HttpsURLConnection h;
        synchronized(LOCK){if(active==null||active.cancelled)return;active.cancelled=true;h=active.connection;}
        // disconnect() can wait on an in-flight read on older Android; never do it on UI thread.
        if(h!=null){Thread t=new Thread(()->{try{h.disconnect();}catch(RuntimeException ignored){}},"MyConcertOffline");t.setDaemon(true);t.start();}
    }
    static final class Lease implements AutoCloseable {
        final Context context;volatile boolean cancelled;HttpsURLConnection connection;
        Lease(Context context){this.context=context;}
        boolean valid(){return !cancelled&&online(context);}
        @Override public void close(){synchronized(LOCK){if(active==this)active=null;if(CURRENT.get()==this)CURRENT.remove();connection=null;}}
    }
}
