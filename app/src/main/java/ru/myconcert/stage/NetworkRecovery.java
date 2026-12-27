package ru.myconcert.stage;

import android.content.Context;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;

/** Default-network callbacks are supported from Android 7.0 (API 24).
 * A one-shot debounce absorbs connection setup; no periodic connectivity checks.
 */
final class NetworkRecovery implements AutoCloseable {
    private final ConnectivityManager manager;
    private final Context context;private final Runnable offline;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Runnable sync;
    private final NetworkRecoveryGate gate;
    private boolean registered;
    private final Runnable fire=this::fireNow;
    private void fireNow(){
        if(!registered)return;
        int now=state();gate.observe(now);if(now==NetworkRecoveryGate.OFFLINE){offline.run();return;}
        if(gate.take())sync.run();
    }
    NetworkRecovery(Context context,Runnable sync,Runnable offline){
        this.context=context.getApplicationContext();this.offline=offline;
        manager=(ConnectivityManager)context.getSystemService(Context.CONNECTIVITY_SERVICE);
        this.sync=sync;
        gate=new NetworkRecoveryGate(state());
    }
    private int state(){return CloudAccess.online(context)?NetworkRecoveryGate.VALIDATED:NetworkRecoveryGate.OFFLINE;}
    private final BroadcastReceiver airplaneReceiver=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){changed();}
    };
    private void changed(){
        main.post(()->{
            if(!registered)return;
            int current=state();boolean schedule=gate.observe(current);
            if(current==NetworkRecoveryGate.OFFLINE)offline.run();
            if(!gate.pending())main.removeCallbacks(fire);
            else if(schedule){main.removeCallbacks(fire);main.postDelayed(fire,2000);}
        });
    }
    private final ConnectivityManager.NetworkCallback callback=new ConnectivityManager.NetworkCallback(){
        @Override public void onAvailable(Network n){changed();}
        @Override public void onLost(Network n){changed();}
        @Override public void onCapabilitiesChanged(Network n,NetworkCapabilities c){changed();}
    };
    void start(){
        if(manager==null||registered)return;
        try{registered=true;manager.registerDefaultNetworkCallback(callback);context.registerReceiver(airplaneReceiver,new IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED));}
        catch(RuntimeException e){registered=false;try{manager.unregisterNetworkCallback(callback);}catch(RuntimeException ignored){}try{context.unregisterReceiver(airplaneReceiver);}catch(RuntimeException ignored){}}
    }
    @Override public void close(){
        if(registered){registered=false;try{manager.unregisterNetworkCallback(callback);}catch(RuntimeException ignored){}try{context.unregisterReceiver(airplaneReceiver);}catch(RuntimeException ignored){}}
        main.removeCallbacksAndMessages(null);
    }
}
