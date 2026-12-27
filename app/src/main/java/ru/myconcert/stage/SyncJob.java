package ru.myconcert.stage;
import android.app.job.*;
import java.util.concurrent.atomic.AtomicBoolean;
/** A single durable network-constrained job, never a periodic timer. */
public final class SyncJob extends JobService {
    private AtomicBoolean stopped;
    private JobParameters current;
    @Override public boolean onStartJob(JobParameters p){
        if(p.getJobId()!=CloudSync.EXIT_JOB){CloudSync.cancelLegacyJobs(this);return false;}
        if(stopped!=null)stopped.set(true);
        AtomicBoolean token=new AtomicBoolean(false);stopped=token;current=p;
        CloudSync.exitJob(getApplicationContext(),token,retry->{
            if(current!=p||token.get())return;
            current=null;stopped=null;jobFinished(p,retry);
        });
        return true;
    }
    @Override public boolean onStopJob(JobParameters p){
        if(current!=null&&p.getJobId()==current.getJobId()){if(stopped!=null)stopped.set(true);current=null;stopped=null;}
        return p.getJobId()==CloudSync.EXIT_JOB;
    }
}
