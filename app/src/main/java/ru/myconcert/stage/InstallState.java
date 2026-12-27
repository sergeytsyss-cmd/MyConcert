package ru.myconcert.stage;

import android.app.job.JobScheduler;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

/** The no-backup identity belongs to this installation, not the cloud project. */
final class InstallState {
    private static boolean initialized=false;
    static synchronized void initialize(Context c)throws Exception {
        if(initialized)return;
        PackageInfo info=c.getPackageManager().getPackageInfo(c.getPackageName(),0);
        File markerFile=new File(c.getNoBackupFilesDir(),"mc-install-id");
        AtomicFile marker=new AtomicFile(markerFile);
        long old=0;
        try{old=Long.parseLong(new String(marker.readFully(),StandardCharsets.UTF_8));}catch(Exception ignored){}
        if(InstallPlan.fresh(info.firstInstallTime,info.lastUpdateTime,old)){
            // Guard against unexpected OEM restore/retained private data on reinstall.
            // Keep a private recovery snapshot of unexpectedly retained songs/concerts;
            // it is not part of the active project and is never synchronized automatically.
            synchronized(CloudData.LOCK){
                File active=new File(c.getFilesDir(),CloudData.STORE);
                AtomicFile project=new AtomicFile(active);
                if(active.exists()||new File(active.getPath()+".bak").exists()){
                    byte[] data=project.readFully();
                    File recovery=new File(c.getNoBackupFilesDir(),"previous-install-"+System.currentTimeMillis()+".json");
                    SongTrash.atomic(recovery,data);
                }
                // Disconnect FIRST; no worker can upload an empty project to the old account.
                for(String name:new String[]{CloudConfig.PREF,"mc-cloud-status","mc-doc-index","MainActivity","mc-export-counters"}){
                    if(!c.getSharedPreferences(name,0).edit().clear().commit())throw new IOException("Не удалось очистить данные прежней установки");
                }
                JobScheduler js=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                if(js!=null){js.cancel(CloudSync.PERIODIC_JOB);js.cancel(CloudSync.IMMEDIATE_JOB);js.cancel(CloudSync.EXIT_JOB);}
                project.delete();
                CloudData.clearBase(c);CloudData.clearIncoming(c);SongTrash.clear(c);
                File cache=new File(c.getFilesDir(),"mc-document-cache");
                clearDirectory(cache);
                try{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);ks.deleteEntry(CloudConfig.ALIAS);}catch(Exception ignored){}
            }
        }
        SongTrash.atomic(markerFile,Long.toString(info.firstInstallTime).getBytes(StandardCharsets.UTF_8));
        initialized=true;
    }
    private static void clearDirectory(File file){
        File[] entries=file.listFiles();if(entries!=null)for(File item:entries){if(item.isDirectory())clearDirectory(item);else new AtomicFile(item).delete();}
        file.delete();
    }
}
