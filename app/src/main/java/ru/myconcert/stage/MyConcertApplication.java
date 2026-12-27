package ru.myconcert.stage;
import android.app.Application;
/** Prepare installation identity before either Activity or persisted sync job can run. */
public final class MyConcertApplication extends Application {
    @Override public void onCreate(){
        super.onCreate();
        try{InstallState.initialize(this);}catch(Exception e){
            android.util.Log.e("MyConcert","Installation identity check failed",e);
        }
    }
}
