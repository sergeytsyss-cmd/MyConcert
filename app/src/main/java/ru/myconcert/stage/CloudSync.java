package ru.myconcert.stage;
import android.app.job.*;
import android.content.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;
import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;
/** One serial worker for all network operations. Local data stays available offline. */
final class CloudSync {
    static final int PERIODIC_JOB=73111, IMMEDIATE_JOB=73112, EXIT_JOB=73113;
    static final ScheduledExecutorService WORK=Executors.newSingleThreadScheduledExecutor();
    static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static volatile WeakReference<MainActivity> activity=new WeakReference<>(null);
    private static ScheduledFuture<?> pending;
    private static final SyncRequestGate REQUESTS=new SyncRequestGate();
    private static final SyncProgressPlan PROGRESS=new SyncProgressPlan();
    private static final SyncVisualPlan VISUAL=new SyncVisualPlan();
    static SyncVisualPlan.Snapshot visual(){return VISUAL.snapshot();}
    static int progress(){return PROGRESS.get();}
    static synchronized void suspendOffline(Context c){
        // No persistence or data deletion: the next online exchange uses the same local project.
        if(CloudAccess.online(c))return;
        REQUESTS.cancel();if(pending!=null)pending.cancel(false);
        CloudAccess.cancel();VISUAL.reset();PROGRESS.reset();cancelExit(c);
        notifyActivity();
    }
    static void progress(int value){if(PROGRESS.advance(value)){VISUAL.advance(PROGRESS.get());notifyActivity();}}
    static String userStatus(Context c){return active()?(visual().searchingFolder()?"Поиск папки с песнями":"Синхронизация с облаком · "+progress()+"%"):error(c);}
    static String error(Context c){return c.getSharedPreferences("mc-cloud-status",0).getString("syncError","");}
    private static void clearError(Context c){c.getSharedPreferences("mc-cloud-status",0).edit().remove("syncError").apply();}
    private static void recordError(Context c,String reason){
        c.getSharedPreferences("mc-cloud-status",0).edit().putString("syncError",reason).apply();
        status(c,reason);
    }
    private static void beginFolderExchange(Context c){
        if(VISUAL.folderReady())status(c,"Синхронизация с облаком");
    }
    static void markManual(){VISUAL.markManual();notifyActivity();}
    private static volatile boolean awaitingApply=false;
    private static volatile boolean running=false;
    private static volatile boolean lastRunTransient=false;
    static volatile List<SyncPlan.Rev> conflicts=Collections.emptyList();
    static volatile String conflictSession="";
    static volatile FolderSync.Issue docIssue;
    static String searchKey="";static long searchTime=0;static FolderDiscovery.Result searchResult;
    static void invalidateSearch(){searchKey="";searchResult=null;searchTime=0;}
    static FolderDiscovery.Result searchFolder(Context c,CloudConfig cfg,CloudApi api)throws Exception{
        String key=cfg.session+":"+cfg.folder;
        if(!key.equals(searchKey)||searchResult==null||System.currentTimeMillis()-searchTime>5*60*1000L){
            status(c,"Ищем папку «"+FolderDiscovery.leaf(cfg.folder)+"» на облачном диске…");
            searchResult=api.discover();searchKey=key;searchTime=System.currentTimeMillis();
        }
        return searchResult;
    }
    static boolean folderQuestion(FolderSync.Issue issue){return issue!=null&&("FOLDER".equals(issue.kind)||"FOLDER_FOUND".equals(issue.kind)||"FOLDER_SEARCH_LIMIT".equals(issue.kind));}
    static void searchLimit(Context c,CloudConfig cfg,String localHash)throws Exception{
        invalidateSearch();documentIssue(c,new FolderSync.Issue(cfg,"FOLDER_SEARCH_LIMIT",cfg.folder,localHash,false));
    }
    static void documentIssue(Context c,FolderSync.Issue issue){if(!CloudAccess.online(c)||CloudAccess.current()!=null&&!CloudAccess.current().valid())return;docIssue=issue;status(c,"Требуется решение: "+issue.name);}
    static void resolveDocument(Context c,FolderSync.Issue issue,String choice){
        Context app=c.getApplicationContext();
        if(!CloudAccess.online(app))return;
        WORK.schedule(()->{if(!CloudAccess.online(app))return;PROGRESS.reset();VISUAL.prepare(initialNeeded(app),true);if(folderQuestion(issue))VISUAL.markFolderSearch();markChangedFolder(app);clearError(app);run(app,null,null,null,issue,choice);},0,TimeUnit.MILLISECONDS);
    }
    static void folderIssue(Context c,CloudConfig cfg)throws Exception{
        boolean was=!cfg.replaceProject&&(!cfg.baseId.isEmpty()||FolderSync.loadIndex(c,cfg).length()>0);
        documentIssue(c,new FolderSync.Issue(cfg,"FOLDER",cfg.folder,CloudData.hash(CloudData.read(c)),was));
    }

    static void attach(MainActivity a){activity=new WeakReference<>(a);}
    static void detach(MainActivity a){if(activity.get()==a)activity=new WeakReference<>(null);}
    static void notifyActivity(){MAIN.post(()->{MainActivity a=activity.get();if(a!=null)a.cloudStatusChanged();});}
    static void status(Context c,String value){
        android.content.SharedPreferences prefs=c.getSharedPreferences("mc-cloud-status",0);
        android.content.SharedPreferences.Editor edit=prefs.edit().putString("status",value);
        String previous=prefs.getString("status","");
        if(prefs.getString("lastSuccess","").isEmpty()&&previous.startsWith("Синхронизировано "))edit.putString("lastSuccess",previous.substring("Синхронизировано ".length()));
        edit.apply();notifyActivity();
    }
    static void resetSuccess(Context c){VISUAL.reset();c.getSharedPreferences("mc-cloud-status",0).edit().remove("lastSuccess").remove("status").remove("syncError").remove("completedSession").remove("completedFolder").remove("completedHash").remove("completedRoot").remove("completedData").remove("completedHead").apply();}
    static boolean initialNeeded(Context c){
        if(!connected(c))return false;
        android.content.SharedPreferences prefs=c.getSharedPreferences("mc-cloud-status",0);
        return prefs.getString("lastSuccess","").isEmpty()&&!prefs.getString("status","").startsWith("Синхронизировано ");
    }
    // A changed known path is a new folder search, but not a new account/project.
    private static void markChangedFolder(Context c,CloudConfig cfg){
        SharedPreferences p=c.getSharedPreferences("mc-cloud-status",0);
        if(CloudUiPlan.changedFolder(p.getString("completedSession",""),p.getString("completedFolder",""),cfg.session,cfg.folder))VISUAL.markFolderSearch();
    }
    private static void markChangedFolder(Context c){try{CloudConfig cfg=CloudConfig.load(c);if(cfg!=null)markChangedFolder(c,cfg);}catch(Exception ignored){}}
    private static String prepareStatus(){return VISUAL.snapshot().searchingFolder()?"Поиск папки с песнями":"Синхронизация с облаком";}
    static String status(Context c){return c.getSharedPreferences("mc-cloud-status",0).getString("status","Не подключено");}
    static String lastSuccess(Context c){
        android.content.SharedPreferences prefs=c.getSharedPreferences("mc-cloud-status",0);
        String last=prefs.getString("lastSuccess","");
        if(last.isEmpty()){String old=prefs.getString("status","");if(old.startsWith("Синхронизировано "))last=old.substring("Синхронизировано ".length());}
        return last.isEmpty()?"":"Последняя успешная синхронизация: "+last;
    }
    static boolean connected(Context c){try{return CloudConfig.load(c)!=null;}catch(Exception e){return false;}}
    static boolean busy(){return running;}
    static synchronized boolean active(){return running||REQUESTS.queued();}
    static boolean needsSafeApply(){return awaitingApply;}
    static void cancelLegacyJobs(Context c){
        JobScheduler js=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if(js!=null){js.cancel(PERIODIC_JOB);js.cancel(IMMEDIATE_JOB);}
    }
    private static boolean exitDeferred(Context c){return c.getSharedPreferences("mc-cloud-status",0).getBoolean("deferUntilLaunch",false);}
    static synchronized void resumeExchange(Context c){c.getSharedPreferences("mc-cloud-status",0).edit().remove("deferUntilLaunch").apply();}
    static synchronized void skipExitUpdate(Context c){
        // Do not start another exchange or run a scheduled job until the next launch.
        // Stop subsequent network work too; a server write already committed cannot be undone.
        c.getSharedPreferences("mc-cloud-status",0).edit().putBoolean("deferUntilLaunch",true).commit();
        REQUESTS.cancel();if(pending!=null)pending.cancel(false);cancelExit(c);
        CloudAccess.cancel();VISUAL.reset();PROGRESS.reset();
    }
    static void request(Context context,long delay){request(context,delay,false);}
    static void requestManual(Context context,long delay){resumeExchange(context);request(context,delay,true);}
    private static synchronized void request(Context context,long delay,boolean manual){
        Context c=context.getApplicationContext();if(!CloudAccess.online(c)||exitDeferred(c)||!connected(c))return;
        if(!manual&&folderQuestion(docIssue))return;
        if(manual&&running&&!VISUAL.snapshot().folderReady){VISUAL.markManual();notifyActivity();return;}
        if(!active()){PROGRESS.reset();VISUAL.prepare(initialNeeded(c),manual);markChangedFolder(c);clearError(c);}
        else if(manual)VISUAL.markManual();
        if(pending!=null&&REQUESTS.queued())pending.cancel(false);
        final long ticket=REQUESTS.enqueue();
        if(!running)status(c,prepareStatus());else notifyActivity();
        pending=WORK.schedule(()->{synchronized(CloudSync.class){if(!REQUESTS.begin(ticket))return;running=true;}run(c,null,null,null);},delay,TimeUnit.MILLISECONDS);
    }
    static void pushStageEdit(Context context,String id){
        Context c=context.getApplicationContext();
        if(!CloudAccess.online(c)||exitDeferred(c)||!connected(c))return;
        WORK.execute(()->{
            if(exitDeferred(c))return;
            CloudConfig cfg=null;
            try(CloudAccess.Lease lease=CloudAccess.begin(c)){
                if(exitDeferred(c))return;
                cfg=CloudConfig.load(c);if(cfg==null||cfg.replaceProject)return;
                running=true;status(c,"Сохраняем исправленный текст в облаке…");
                boolean done=FolderSync.pushEditedSong(c,cfg,id);
                CloudAccess.check();if(CloudConfig.current(c,cfg)){
                    // Update the complete JSON revision after leaving the stage, never interrupt it.
                    awaitingApply=true;
                    status(c,done?"Исправленный документ сохранён. Облачные данные будут обновлены после концерта.":"Исправленный текст сохранён на устройстве. Обмен продолжится после концерта.");
                }
            }catch(Exception e){try{if(!(e instanceof CloudAccess.Offline)&&CloudAccess.online(c)&&cfg!=null&&CloudConfig.current(c,cfg)){awaitingApply=true;status(c,"Текст сохранён на устройстве. "+message(e));}}catch(Exception ignored){}}
            finally{running=false;notifyActivity();}
        });
    }
    // On upgrade, establish a legacy completed baseline before any new ACK can change baseHash.
    private static void rememberLegacyCompletion(Context c,CloudConfig cfg){
        android.content.SharedPreferences prefs=c.getSharedPreferences("mc-cloud-status",0);
        if(!cfg.baseHash.isEmpty()&&!prefs.getString("lastSuccess","").isEmpty()&&
           prefs.getString("completedHash","").isEmpty())
            prefs.edit().putString("completedSession",cfg.session).putString("completedFolder",cfg.folder).putString("completedHash",cfg.baseHash).apply();
    }
    static boolean needsExitSync(Context c){
        try{
            CloudConfig cfg=CloudConfig.load(c);if(cfg==null||!CloudUiPlan.supported(cfg.provider))return false;
            if(cfg.replaceProject||initialNeeded(c))return true;
            android.content.SharedPreferences prefs=c.getSharedPreferences("mc-cloud-status",0);
            String completed=cfg.session.equals(prefs.getString("completedSession",""))&&cfg.folder.equals(prefs.getString("completedFolder",""))?prefs.getString("completedHash",""):"";
            byte[] local=CloudData.read(c);
            return ExitSyncPlan.needed(CloudData.hash(local),CloudData.empty(local),cfg.baseHash,completed,!prefs.getString("lastSuccess","").isEmpty());
        }catch(Exception e){return false;}
    }
    static void syncOnExit(Context c){
        if(!CloudAccess.online(c)||exitDeferred(c)||!needsExitSync(c))return;
        scheduleExit(c);if(!active())request(c,0);
    }
    static void scheduleExit(Context context){
        Context c=context.getApplicationContext();
        if(!CloudAccess.online(c)||exitDeferred(c)||!needsExitSync(c))return;
        JobScheduler js=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if(js==null){request(c,0);return;}
        try{
            if(js.getPendingJob(EXIT_JOB)!=null)return;
            JobInfo info=new JobInfo.Builder(EXIT_JOB,new ComponentName(c,SyncJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setMinimumLatency(5000L).setPersisted(true)
                    .setBackoffCriteria(30_000L,JobInfo.BACKOFF_POLICY_EXPONENTIAL).build();
            if(js.schedule(info)!=JobScheduler.RESULT_SUCCESS)request(c,0);
        }catch(RuntimeException e){request(c,0);}
    }
    static void cancelExit(Context c){JobScheduler js=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);if(js!=null)js.cancel(EXIT_JOB);}
    // Keep the system job alive until all follow-up passes queued by document exchange finish.
    static void exitJob(Context c,AtomicBoolean stopped,java.util.function.Consumer<Boolean> done){
        WORK.execute(()->{
            if(stopped.get())return;
            if(CloudAccess.online(c)&&!exitDeferred(c)&&needsExitSync(c)&&!REQUESTS.queued()&&!folderQuestion(docIssue)){PROGRESS.reset();run(c,null,null,null);}
            finishExitJob(c,stopped,done);
        });
    }
    private static void finishExitJob(Context c,AtomicBoolean stopped,java.util.function.Consumer<Boolean> done){
        if(stopped.get())return;
        if(REQUESTS.queued()){
            WORK.schedule(()->finishExitJob(c,stopped,done),700,TimeUnit.MILLISECONDS);return;
        }
        boolean retry=CloudAccess.online(c)&&!exitDeferred(c)&&needsExitSync(c)&&lastRunTransient&&!awaitingApply&&docIssue==null&&conflicts.isEmpty();
        MAIN.post(()->{if(!stopped.get())done.accept(retry);});
    }
    private static boolean transientError(Exception e){
        if(e instanceof CloudApi.HttpError)return ExitSyncPlan.retryHttp(((CloudApi.HttpError)e).status);
        return e instanceof java.net.UnknownHostException||e instanceof java.net.SocketTimeoutException||
               e instanceof java.net.ConnectException||e instanceof java.net.SocketException;
    }
    static void resolve(Context c,String choice,String expected,List<SyncPlan.Rev> shown){List<String> expectedHeads=ids(shown);WORK.execute(()->run(c.getApplicationContext(),choice,expected,expectedHeads));}
    static void releaseOldFolder(Context c,CloudConfig next){
        try{CloudConfig old=CloudConfig.load(c);if(old!=null&&old.saf()&&(next==null||!old.treeUri.equals(next.treeUri)))c.getContentResolver().releasePersistableUriPermission(android.net.Uri.parse(old.treeUri),Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);}catch(Exception ignored){}
    }
    static void disconnect(Context c){
        synchronized(CloudSync.class){REQUESTS.cancel();if(pending!=null)pending.cancel(false);awaitingApply=false;}
        cancelExit(c);releaseOldFolder(c,null);
        try{CloudConfig old=CloudConfig.load(c);if(old!=null)CloudConfig.rememberOwner(c,old.provider,old.replaceProject);}catch(Exception ignored){}
        CloudConfig.clear(c);resetSuccess(c);CloudData.clearIncoming(c);CloudData.clearBase(c);invalidateSearch();conflicts=Collections.emptyList();conflictSession="";docIssue=null;
        JobScheduler js=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);if(js!=null){js.cancel(PERIODIC_JOB);js.cancel(IMMEDIATE_JOB);}
        status(c,"Не подключено. Локальные данные сохранены.");
    }
    static void connect(Context c,CloudConfig cfg,String code,String verifier,java.util.function.Consumer<String> done){connect(c,cfg,code,verifier,"",done);}
    static void connect(Context c,CloudConfig cfg,String code,String verifier,String redirect,java.util.function.Consumer<String> done){
        WORK.execute(()->{
            String err=null;try(CloudAccess.Lease lease=CloudAccess.begin(c)){
                if(!CloudUiPlan.supported(cfg.provider))throw new IllegalArgumentException("Неизвестный облачный сервис");
                CloudApi.exchange(cfg,code,verifier,redirect);CloudAccess.check();
                CloudConfig old=CloudConfig.load(c);
                cfg.replaceProject=CloudSwitchPlan.replaces(old==null?CloudConfig.localOwner(c):old.provider,CloudConfig.replacementPending(c)||(old!=null&&old.replaceProject),cfg.provider);
                cfg.session=UUID.randomUUID().toString();
                cancelExit(c);releaseOldFolder(c,cfg);CloudConfig.save(c,cfg);CloudConfig.rememberOwner(c,cfg.provider,cfg.replaceProject);awaitingApply=false;resetSuccess(c);CloudData.clearIncoming(c);CloudData.clearBase(c);conflicts=Collections.emptyList();conflictSession="";docIssue=null;
                invalidateSearch();status(c,"Авторизация прошла. Проверяем папку…");cancelLegacyJobs(c);
            }catch(Exception e){err=message(e);}
            final String result=err;if(err==null)request(c,500);MAIN.post(()->done.accept(result));
        });
    }
    static void setYandexSecret(Context c,String session,String secret,java.util.function.Consumer<String> done){
        WORK.execute(()->{String error=null;try(CloudAccess.Lease lease=CloudAccess.begin(c)){
            CloudConfig cfg=CloudConfig.load(c);if(cfg==null||!cfg.yandex()||!cfg.session.equals(session))throw new java.io.IOException("Подключение было изменено");
            cfg.secret=secret;
            if(secret.isEmpty()){if(!CloudConfig.saveCurrent(c,cfg))throw new java.io.IOException("Подключение было изменено");}
            else new CloudApi(c,cfg).ensureToken(true);
        }catch(Exception e){error=message(e);}final String value=error;MAIN.post(()->done.accept(value));});
    }
    static String message(Exception e){
        if(e instanceof CloudAccess.Offline)return "Нет подключения к интернету. Локальная копия сохранена.";
        if(e instanceof CloudApi.HttpError){
            CloudApi.HttpError h=(CloudApi.HttpError)e;int n=h.status;String code=YandexReadPolicy.safeCode(h.detail);String suffix=code.isEmpty()?"":" · "+code;
            if(n==401||n==403)return "Нет доступа к облаку (HTTP "+n+")"+suffix+". Проверьте разрешения и подключение.";
            if(n==429)return "Лимит запросов (HTTP 429)"+suffix+". Повторите позже.";
            if(n>=500)return "Сервер облака не ответил успешно (HTTP "+n+")"+suffix+". Локальная копия сохранена.";
            return "Ошибка облачного сервиса (HTTP "+n+")"+suffix;
        }
        if(e instanceof SecurityException)return "Нет доступа к выбранной папке. Подключите её заново.";
        if(e instanceof java.net.UnknownHostException||e instanceof java.net.SocketTimeoutException||e instanceof java.net.ConnectException)return "Нет связи с облаком. Локальная копия доступна; повторим позже.";
        if(e instanceof java.io.IOException||e instanceof IllegalArgumentException){
            String m=e.getMessage();if(m!=null&&(m.startsWith("Слишком ")||m.startsWith("Некорректная ")||m.startsWith("Неизвестный ")||m.startsWith("Песня ")||m.startsWith("Подключение ")||m.startsWith("Сервис не выдал")||m.startsWith("Нужна повторная авторизация")||m.startsWith("Не удалось прочитать")||m.startsWith("Папка ")||m.startsWith("Файл ")||m.startsWith("Запись ")||m.startsWith("Облачная копия ")||m.startsWith("Слишком много папок")))return m;
        }
        return "Не удалось синхронизировать. Локальная копия сохранена.";
    }
    static List<String> ids(List<SyncPlan.Rev> rr){ArrayList<String> a=new ArrayList<>();for(SyncPlan.Rev r:rr)a.add(r.id);return a;}
    static void ack(Context c,CloudConfig cfg,SyncPlan.Rev r,byte[] data)throws Exception{
        CloudAccess.check();if(!CloudConfig.current(c,cfg))return;
        String hash=CloudData.hash(data);
        if(CloudData.readBase(c,hash)==null)CloudData.rememberBase(c,data);
        if(!r.id.equals(cfg.baseId)||!hash.equals(cfg.baseHash)||!cfg.pendingId.isEmpty()||!cfg.pendingLocalHash.isEmpty()||!cfg.pendingDigest.isEmpty()){
            cfg.baseId=r.id;cfg.baseHash=hash;cfg.pendingId="";cfg.pendingLocalHash="";cfg.pendingDigest="";
            if(!CloudConfig.saveCurrent(c,cfg))return;
        }
        CloudData.clearIncoming(c);conflicts=Collections.emptyList();conflictSession="";docIssue=null;
        
    }
    static void conflict(Context c,CloudConfig cfg,List<SyncPlan.Rev> heads){
        if(!CloudAccess.online(c)||CloudAccess.current()!=null&&!CloudAccess.current().valid())return;
        conflicts=new ArrayList<>(heads);conflictSession=cfg.session;
        status(c,"Конфликт копий. Выберите версию в настройках облака.");
    }
    static boolean apply(Context c,CloudConfig cfg,byte[] data,String expectedHash)throws Exception{
        // All local pulls are committed on the UI thread, so they cannot race UI storage writes.
        CloudAccess.check();final CloudAccess.Lease lease=CloudAccess.current();
        final FutureTask<Boolean> task=new FutureTask<>(()->{
            if(!lease.valid()||exitDeferred(c)||!CloudConfig.current(c,cfg))return false;
            synchronized(CloudData.LOCK){
                if(!CloudData.hash(CloudData.read(c)).equals(expectedHash)){awaitingApply=true;return false;}
                MainActivity a=activity.get();
                if(a!=null&&(a.isFinishing()||a.isDestroyed()))a=null;
                if(a!=null&&!a.cloudCanApply()){awaitingApply=true;return false;}
                CloudData.write(c,data);awaitingApply=false;
                if(a!=null)a.cloudApplied(data);
                return true;
            }
        });
        MAIN.post(task);
        try{return task.get(30,TimeUnit.SECONDS);}catch(TimeoutException e){task.cancel(false);awaitingApply=true;return false;}
    }
    static void defer(Context c,CloudConfig cfg,SyncPlan.Rev rev,byte[] remote,String localHash)throws Exception{
        CloudAccess.check();if(!CloudConfig.current(c,cfg))return;
        CloudData.cacheIncoming(c,remote);
        cfg.pendingId=rev.id;cfg.pendingLocalHash=localHash;cfg.pendingDigest=CloudData.hash(remote);
        CloudConfig.saveCurrent(c,cfg);
        status(c,"Облачная копия загружена; локальное обновление ожидает окончания редактирования или выступления.");
    }
    private static String directoryFingerprint(CloudConfig cfg,List<CloudApi.Entry> files,boolean data,boolean docsOnly)throws Exception{
        List<SyncFingerprint.Row> rows=new ArrayList<>();
        for(CloudApi.Entry e:files){
            boolean include=docsOnly?FolderSync.document(e.name):(ServiceData.managed(e.name)||!data&&FolderSync.document(e.name));
            if(include)rows.add(new SyncFingerprint.Row(e.name,e.version,e.modified,e.size));
        }
        return SyncFingerprint.of(cfg.provider,rows);
    }
    private static boolean sameVersion(CloudConfig cfg,CloudApi.Entry a,CloudApi.Entry b){
        return a!=null&&b!=null&&a.name.equals(b.name)&&a.size==b.size&&SyncFingerprint.strong(cfg.provider,a.version)&&a.version.equals(b.version);
    }
    private static boolean hasLegacyRoot(List<CloudApi.Entry> files){for(CloudApi.Entry e:files)if(ServiceData.managed(e.name))return true;return false;}
    private static boolean completedScope(CloudConfig cfg,SharedPreferences p){
        return cfg.session.equals(p.getString("completedSession",""))&&cfg.folder.equals(p.getString("completedFolder",""))&&
                !cfg.baseId.isEmpty()&&cfg.baseId.equals(p.getString("completedHead",""))&&cfg.baseHash.equals(p.getString("completedHash",""));
    }
    private static void complete(Context c,CloudConfig cfg,String head,String hash,String rootStamp,String dataStamp)throws Exception{
        CloudAccess.check();
        if(!CloudConfig.current(c,cfg))return;
        if(!CloudData.hash(CloudData.read(c)).equals(hash)){request(c,350);return;}
        String last=new SimpleDateFormat("dd.MM.yyyy HH:mm",Locale.getDefault()).format(new Date());
        if(!c.getSharedPreferences("mc-cloud-status",0).edit().putString("lastSuccess",last)
            .putString("completedSession",cfg.session).putString("completedFolder",cfg.folder).putString("completedHash",hash)
            .putString("completedHead",head).putString("completedRoot",rootStamp).putString("completedData",dataStamp).commit())throw new java.io.IOException("Не удалось сохранить результат синхронизации");
        PROGRESS.complete();clearError(c);
        conflicts=Collections.emptyList();conflictSession="";docIssue=null;awaitingApply=false;
        status(c,"Синхронизировано "+last);
    }
    static void finish(Context c,CloudConfig cfg,CloudApi api,CloudApi dataApi,FolderSync.Mirror mirror,SyncPlan.Rev rev,byte[] content)throws Exception{
        finish(c,cfg,api,dataApi,mirror,rev,content,null,null);
    }
    static void finish(Context c,CloudConfig cfg,CloudApi api,CloudApi dataApi,FolderSync.Mirror mirror,SyncPlan.Rev rev,byte[] content,FolderSync.Issue selected,String choice)throws Exception{
        // A competing publication may arrive during the local exchange. Re-read before
        // acknowledging or touching shared DOCX files; do not overwrite a newer revision.
        List<CloudApi.Entry> currentData=dataApi.listFiles();
        List<SyncPlan.Rev> current=SyncPlan.heads(CloudApi.revisions(currentData));
        if(current.size()!=1||!current.get(0).id.equals(rev.id)){request(c,350);return;}
        ack(c,cfg,rev,content);
        if(!CloudConfig.current(c,cfg))return;
        String expected=CloudData.hash(content);
        if(!CloudData.hash(CloudData.read(c)).equals(expected)){request(c,350);return;}
        List<CloudApi.Entry> documentSnapshot=api.listFiles();
        String checkedDocs=directoryFingerprint(cfg,documentSnapshot,false,true);
        progress(35);status(c,"Проверяем изменения документов…");
        if(FolderSync.documents(c,cfg,api,content,true,selected,choice,documentSnapshot)){if(!CloudData.hash(CloudData.read(c)).equals(expected)&&docIssue==null)request(c,350);if(docIssue==null)status(c,REQUESTS.queued()?"Песни обновлены. Продолжаем синхронизацию…":"Обновление документов ожидает безопасного момента.");return;}
        if(!CloudData.hash(CloudData.read(c)).equals(expected)){request(c,350);return;}
        progress(80);JSONObject expectedProjection=CloudData.validate(content);expectedProjection.put("_mc_revision",rev.id);
        byte[] projected=expectedProjection.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        CloudApi.Entry currentMirror=CloudApi.find(currentData,FolderSync.META);
        boolean clean=!hasLegacyRoot(documentSnapshot);
        for(CloudApi.Entry e:currentData)if(ServiceData.obsolete(e.name,rev.name))clean=false;
        boolean projectionAlreadyVerified=clean&&sameVersion(cfg,currentMirror,mirror.entry)&&Arrays.equals(mirror.bytes,projected);
        if(!projectionAlreadyVerified){
            FolderSync.publishMirror(dataApi,mirror,rev,content);
            ServiceData.clean(api,dataApi,rev,content);
        }
        progress(90);List<CloudApi.Entry> finalData=dataApi.listFiles();
        List<SyncPlan.Rev> confirmed=SyncPlan.heads(CloudApi.revisions(finalData));
        CloudApi.Entry finalMirror=CloudApi.find(finalData,FolderSync.META);
        // Re-use the exact projection only when fresh listing confirms the same content version.
        byte[] projection=projectionAlreadyVerified&&sameVersion(cfg,currentMirror,finalMirror)?projected:
                finalMirror==null?null:dataApi.read(finalMirror,CloudData.LIMIT);
        if(confirmed.size()!=1||!confirmed.get(0).id.equals(rev.id)||finalMirror==null||
                !Arrays.equals(projection,projected)||!Arrays.equals(content,dataApi.download(rev))||
                !CloudData.hash(CloudData.read(c)).equals(expected)){request(c,350);return;}
        progress(96);List<CloudApi.Entry> finalRoot=api.listFiles();
        String finalDocs=directoryFingerprint(cfg,finalRoot,false,true);
        // If a Word document changed while checking the projection, start a new pass.
        if(!checkedDocs.isEmpty()&&!finalDocs.isEmpty()&&!checkedDocs.equals(finalDocs)){request(c,350);return;}
        // A provider with weak or absent content version tokens must use the normal exchange.
        String rootStamp=checkedDocs.isEmpty()||finalDocs.isEmpty()?"":directoryFingerprint(cfg,finalRoot,false,false);
        complete(c,cfg,rev.id,expected,rootStamp,directoryFingerprint(cfg,finalData,true,false));
    }
    // Wait for the complete old-project exchange, including document follow-up passes.
    static void syncBeforeSwitch(Context context,String session,java.util.function.Consumer<Boolean> done){
        Context c=context.getApplicationContext();request(c,0);
        WORK.schedule(()->waitBeforeSwitch(c,session,done),500,TimeUnit.MILLISECONDS);
    }
    private static void waitBeforeSwitch(Context c,String session,java.util.function.Consumer<Boolean> done){
        if(CloudAccess.online(c)&&REQUESTS.queued()){WORK.schedule(()->waitBeforeSwitch(c,session,done),500,TimeUnit.MILLISECONDS);return;}
        boolean ok=false;
        try{
            if(!CloudAccess.online(c))throw new CloudAccess.Offline();
            CloudConfig cfg=CloudConfig.load(c);android.content.SharedPreferences prefs=c.getSharedPreferences("mc-cloud-status",0);
            ok=cfg!=null&&session.equals(cfg.session)&&!cfg.replaceProject&&docIssue==null&&conflicts.isEmpty()&&!awaitingApply&&
                session.equals(prefs.getString("completedSession",""))&&cfg.folder.equals(prefs.getString("completedFolder",""))&&
                CloudData.hash(CloudData.read(c)).equals(prefs.getString("completedHash",""))&&status(c).startsWith("Синхронизировано ");
        }catch(Exception ignored){}
        final boolean success=ok;MAIN.post(()->done.accept(success));
    }
    private static void replaceProject(Context c,CloudConfig cfg,CloudApi api,CloudApi dataApi,String oldHash)throws Exception{
        status(c,"Загружаем проект из "+cfg.label()+"…");
        List<CloudApi.Entry> files=dataApi.listFiles();
        List<SyncPlan.Rev> revisions=CloudApi.revisions(files);
        FolderSync.Mirror mirror=FolderSync.mirror(dataApi,files);
        ServiceData.ingest(dataApi,revisions,mirror,files);
        List<SyncPlan.Rev> heads=SyncPlan.heads(revisions);
        SyncPlan.Rev head=CloudSwitchPlan.latest(heads);
        byte[] remote=head==null?CloudData.blank():dataApi.download(head);
        FolderSync.Replacement replacement=FolderSync.replacement(c,api,remote);
        if(!CloudConfig.current(c,cfg))return;
        // Only target-cloud content may enter the new cloud. No writes of the old local data.
        if(!new HashSet<>(ids(heads)).equals(new HashSet<>(ids(SyncPlan.heads(dataApi.list()))))){request(c,300);return;}
        SyncPlan.Rev adopted=head;
        if(head==null||heads.size()>1||!Arrays.equals(remote,replacement.data))
            adopted=dataApi.upload(replacement.data,ids(heads));
        if(!apply(c,cfg,replacement.data,oldHash)){status(c,"Новый проект загружен. Ожидается безопасный момент для замены.");return;}
        // Pending flag persists across a restart, so an interrupted switch cannot upload
        // the former project's content. Clear it only after the new local data is committed.
        FolderSync.saveIndex(c,cfg,replacement.index);
        SongTrash.clear(c);
        cfg.replaceProject=false;
        finish(c,cfg,api,dataApi,mirror,adopted,replacement.data);
        if(CloudConfig.current(c,cfg))CloudConfig.rememberOwner(c,cfg.provider,false);
    }
    private static byte[] commonBase(CloudApi api,List<SyncPlan.Rev> revisions,SyncPlan.Rev first,SyncPlan.Rev second)throws Exception{
        Set<String> a=ancestors(revisions,first),b=ancestors(revisions,second);a.retainAll(b);
        List<SyncPlan.Rev> common=new ArrayList<>();for(SyncPlan.Rev r:revisions)if(a.contains(r.id))common.add(r);
        SyncPlan.Rev base=CloudSwitchPlan.latest(SyncPlan.heads(common));return base==null?null:api.download(base);
    }
    private static Set<String> ancestors(List<SyncPlan.Rev> revisions,SyncPlan.Rev starting){
        Map<String,SyncPlan.Rev> byId=new HashMap<>();for(SyncPlan.Rev r:revisions)byId.put(r.id,r);
        Set<String> seen=new HashSet<>();ArrayDeque<String> pending=new ArrayDeque<>(starting.parents);
        while(!pending.isEmpty()){String id=pending.remove();if(seen.add(id)&&byId.containsKey(id))pending.addAll(byId.get(id).parents);}
        return seen;
    }
    private static void reconcileHeads(Context c,CloudConfig cfg,CloudApi api,CloudApi dataApi,FolderSync.Mirror mirror,List<SyncPlan.Rev> revisions,List<SyncPlan.Rev> heads,byte[] local,String lh)throws Exception{
        status(c,"Согласовываем облачные копии…");
        SyncPlan.Rev winner=CloudSwitchPlan.latest(heads);byte[] result=dataApi.download(winner);
        // Keep each losing revision before publishing a single reconciled head.
        for(SyncPlan.Rev other:heads)if(!other.id.equals(winner.id)){
            byte[] losing=dataApi.download(other);CloudData.preserve(c,losing);
            byte[] base=commonBase(dataApi,revisions,other,winner);
            if(base!=null){byte[] merged=ProjectMerge.merge(base,losing,result,true);if(merged!=null)result=merged;}
        }
        byte[] base=CloudData.readBase(c,cfg.baseHash);
        if(!lh.equals(cfg.baseHash)&&!ProjectMerge.equivalent(local,result)){
            CloudData.preserve(c,local);
            if(base!=null){byte[] merged=ProjectMerge.merge(base,local,result,true);if(merged!=null)result=merged;}
        }
        if(!CloudConfig.current(c,cfg)||!CloudData.hash(CloudData.read(c)).equals(lh)){request(c,350);return;}
        if(!new HashSet<>(ids(heads)).equals(new HashSet<>(ids(SyncPlan.heads(dataApi.list()))))){request(c,350);return;}
        // Fold at most 11 parents per immutable revision. The saved losers are recoverable.
        List<String> parents=ids(heads);
        while(parents.size()>11){List<String> batch=new ArrayList<>(parents.subList(0,11));SyncPlan.Rev partial=dataApi.upload(result,batch);parents.removeAll(batch);parents.add(partial.id);}
        SyncPlan.Rev merged=dataApi.upload(result,parents);
        if(apply(c,cfg,result,lh))finish(c,cfg,api,dataApi,mirror,merged,result);
        else defer(c,cfg,merged,result,lh);
    }
    static void run(Context c,String resolution,String expectedSession,List<String> expectedHeads) {
        run(c,resolution,expectedSession,expectedHeads,null,null);
    }
    static void run(Context c,String resolution,String expectedSession,List<String> expectedHeads,FolderSync.Issue selected,String choice) {
        CloudConfig cfg=null;String phase="Подключение";lastRunTransient=false;long visualRun=-1;CloudAccess.Lease lease=null;
        try{
            if(!CloudAccess.online(c)||exitDeferred(c))return;
            lease=CloudAccess.begin(c);
            cfg=CloudConfig.load(c);if(cfg==null)return;
            if(resolution!=null&&!cfg.session.equals(expectedSession))return;
            if(selected!=null&&!cfg.session.equals(selected.session))return;
            rememberLegacyCompletion(c,cfg);
            if(VISUAL.ensurePrepared(initialNeeded(c))||PROGRESS.get()==100){PROGRESS.reset();clearError(c);}
            markChangedFolder(c,cfg);
            visualRun=VISUAL.snapshot().ticket;running=true;awaitingApply=false;status(c,prepareStatus());
            CloudApi api=new CloudApi(c,cfg);
            byte[] local=CloudData.read(c);String lh=CloudData.hash(local);
            // Confirm folder existence before any document or metadata operation.
            phase="Проверка папки "+cfg.folder;status(c,phase+"…");
            List<CloudApi.Entry> rootFiles;
            try(FolderDiscovery.Budget budget=new FolderDiscovery.Budget(FolderDiscovery.SEARCH_TIMEOUT_MS)){
            if(selected!=null&&"retry".equals(choice))invalidateSearch();
            boolean selectedPath=selected!=null&&choice!=null&&
                ("FOLDER_FOUND".equals(selected.kind)&&choice.startsWith("path:")&&selected.paths.contains(choice.substring(5))
                ||folderQuestion(selected)&&choice.startsWith("manual:"));
            if(selectedPath){
                VISUAL.markFolderSearch();status(c,prepareStatus());
                // Validate the chosen exact path directly, not the original missing path or another search.
                String path=CloudApi.normalizeFolder(choice.substring(choice.indexOf(':')+1));
                if("/".equals(path))throw new java.io.IOException("Папка не может быть корнем диска");
                boolean was=!cfg.replaceProject&&(!cfg.baseId.isEmpty()||FolderSync.loadIndex(c,cfg).length()>0);
                cfg.folder=path;
                try{rootFiles=api.listFiles();}
                catch(CloudApi.MissingFolder missing){
                    if(!choice.startsWith("manual:")){invalidateSearch();throw new java.io.IOException("Папка изменилась. Повторите поиск");}
                    if(!CloudConfig.saveCurrent(c,cfg))return;
                    invalidateSearch();folderIssue(c,cfg);return;
                }
                if(was){FolderSync.saveIndex(c,cfg,new JSONObject());cfg.baseId="";cfg.baseHash="";cfg.pendingId="";cfg.pendingLocalHash="";cfg.pendingDigest="";CloudData.clearIncoming(c);}
                if(!CloudConfig.saveCurrent(c,cfg))return;
                docIssue=null;invalidateSearch();
            }else try{rootFiles=api.listFiles();}catch(CloudApi.MissingFolder missing){
                // A genuinely missing folder needs discovery, unlike a normal validation.
                VISUAL.markFolderSearch();status(c,prepareStatus());
                boolean was=!cfg.replaceProject&&(!cfg.baseId.isEmpty()||FolderSync.loadIndex(c,cfg).length()>0);
                if(selected!=null&&"FOLDER".equals(selected.kind)&&"create".equals(choice)&&lh.equals(selected.token)){
                    budget.close();api.createFolder();beginFolderExchange(c);if(!cfg.replaceProject)FolderSync.restoreFolder(c,cfg,api,local);docIssue=null;invalidateSearch();
                    cfg.pendingId="";cfg.pendingLocalHash="";cfg.pendingDigest="";CloudData.clearIncoming(c);
                    CloudConfig.saveCurrent(c,cfg);rootFiles=api.listFiles();
                }else{
                    FolderDiscovery.Result found=searchFolder(c,cfg,api);
                    if(!found.matches.isEmpty()){
                        if(found.complete&&!was&&found.matches.size()==1){
                            cfg.folder=found.matches.get(0);budget.close();rootFiles=api.listFiles();if(!CloudConfig.saveCurrent(c,cfg))return;
                            docIssue=null;invalidateSearch();
                        }else{
                            FolderSync.Issue issue=new FolderSync.Issue(cfg,"FOLDER_FOUND",cfg.folder,lh,was);issue.paths=found.matches;issue.partialSearch=!found.complete;documentIssue(c,issue);return;
                        }
                    }else if(!found.complete){searchLimit(c,cfg,lh);return;}else{folderIssue(c,cfg);return;}
                }
            }
            }catch(FolderDiscovery.Expired expired){searchLimit(c,cfg,lh);return;}
            if(folderQuestion(docIssue))docIssue=null;
            beginFolderExchange(c);phase="Подготовка папки Data";status(c,phase+"…");
            CloudApi dataApi=api.dataFolder();List<CloudApi.Entry> dataFiles=dataApi.takeInitialListing();
            progress(12);
            if(ServiceData.migrate(api,dataApi,rootFiles,dataFiles))dataFiles=dataApi.listFiles();
            progress(22);
            if(cfg.replaceProject){replaceProject(c,cfg,api,dataApi,lh);return;}
            // Decide against the latest metadata revision BEFORE reconciling Word files.
            // Importing an updated DOCX into a stale local snapshot first used to create
            // artificial concurrent changes when a second device had already synced.
            phase="Проверка облачных копий";status(c,phase+"…");
            boolean empty=CloudData.empty(local);
            List<SyncPlan.Rev> revisions=CloudApi.revisions(dataFiles);
            String rootStamp=directoryFingerprint(cfg,rootFiles,false,false),dataStamp=directoryFingerprint(cfg,dataFiles,true,false);
            SharedPreferences finished=c.getSharedPreferences("mc-cloud-status",0);
            List<SyncPlan.Rev> initialHeads=SyncPlan.heads(revisions);
            boolean sameData=selected==null&&resolution==null&&!hasLegacyRoot(rootFiles)&&completedScope(cfg,finished)&&
                    initialHeads.size()==1&&cfg.baseId.equals(initialHeads.get(0).id)&&
                    SyncFingerprint.matches(dataStamp,finished.getString("completedData",""));
            if(sameData&&docIssue==null&&conflicts.isEmpty()&&cfg.pendingId.isEmpty()&&lh.equals(cfg.baseHash)&&
                    SyncFingerprint.matches(rootStamp,finished.getString("completedRoot",""))){
                // Exactly the same verified local project and remote directory versions.
                // Two directory listings, zero document or metadata downloads.
                complete(c,cfg,cfg.baseId,lh,rootStamp,dataStamp);return;
            }
            byte[] verifiedBase=sameData?CloudData.readBase(c,cfg.baseHash):null;
            FolderSync.Mirror mirror;
            if(verifiedBase!=null){
                // The exact mirror and head were validated in the previous complete exchange.
                mirror=new FolderSync.Mirror();mirror.entry=CloudApi.find(dataFiles,FolderSync.META);
                if(mirror.entry!=null){JSONObject obj=CloudData.validate(verifiedBase);obj.put("_mc_revision",cfg.baseId);mirror.bytes=obj.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8);}
                else verifiedBase=null;
            }else mirror=null;
            if(verifiedBase==null){
                mirror=FolderSync.mirror(dataApi,dataFiles);
                ServiceData.ingest(dataApi,revisions,mirror,dataFiles);
            }
            List<SyncPlan.Rev> heads=SyncPlan.heads(revisions);
            progress(30);if(!CloudConfig.current(c,cfg))return;
            if(resolution!=null){
                // Recheck head identities: if cloud changed since the user saw the conflict, re-prompt.
                if(!new HashSet<>(expectedHeads).equals(new HashSet<>(ids(heads)))||heads.isEmpty()){
                    if(heads.isEmpty()){status(c,"Облако изменилось. Повторите синхронизацию.");}else conflict(c,cfg,heads);return;
                }
                List<String> parents=ids(heads);
                if("local".equals(resolution)){
                    SyncPlan.Rev r=dataApi.upload(local,parents);finish(c,cfg,api,dataApi,mirror,r,local);return;
                }
                SyncPlan.Rev selectedRev=null;for(SyncPlan.Rev h:heads)if(h.id.equals(resolution))selectedRev=h;
                if(selectedRev==null){conflict(c,cfg,heads);return;}
                byte[] remote=dataApi.download(selectedRev);
                // Save the local unsynced material as an immutable sibling before adopting remote.
                if(!lh.equals(CloudData.hash(remote))){
                    boolean baseExists=false;for(SyncPlan.Rev rev:revisions)if(rev.id.equals(cfg.baseId))baseExists=true;
                    SyncPlan.Rev preserved=dataApi.upload(local,baseExists?Collections.singletonList(cfg.baseId):Collections.emptyList());
                    parents.add(preserved.id);
                }
                SyncPlan.Rev merged=dataApi.upload(remote,parents);
                if(apply(c,cfg,remote,lh))finish(c,cfg,api,dataApi,mirror,merged,remote);
                else {defer(c,cfg,merged,remote,lh);FolderSync.publishMirror(dataApi,mirror,merged,remote);}
                return;
            }
            if(heads.size()>1){reconcileHeads(c,cfg,api,dataApi,mirror,revisions,heads,local,lh);return;}
            SyncPlan.Rev h=heads.isEmpty()?null:heads.get(0);
            byte[] remote=h==null?null:verifiedBase!=null?verifiedBase:dataApi.download(h);
            String rh=remote==null?"":CloudData.hash(remote);
            SyncPlan.Action action=SyncPlan.decide(cfg.baseId,cfg.baseHash,lh,empty,h,rh,heads.size());
            if(action==SyncPlan.Action.CONFLICT&&remote!=null&&ProjectMerge.equivalent(local,remote))action=SyncPlan.Action.PULL;
            // If a former deferred copy is still current, ordinary three-way comparison
            // is sufficient; never apply an obsolete pending snapshot before this check.
            switch(action){
                case ACK: finish(c,cfg,api,dataApi,mirror,h,remote,selected,choice);break;
                case PUSH:{
                    if(!CloudData.hash(CloudData.read(c)).equals(lh)){request(c,350);return;}
                    SyncPlan.Rev r=dataApi.upload(local,ids(heads));finish(c,cfg,api,dataApi,mirror,r,local,selected,choice);break;
                }
                case PULL:{
                    if(apply(c,cfg,remote,lh))finish(c,cfg,api,dataApi,mirror,h,remote,selected,choice);
                    else defer(c,cfg,h,remote,lh);
                    break;
                }
                case CONFLICT:{
                    // Distinct edits to distinct songs/concerts are a routine merge, even
                    // after the cloud has pruned the prior revision. Only a genuinely
                    // competing edit (or unprovable legacy baseline) needs intervention.
                    byte[] base=CloudData.readBase(c,cfg.baseHash);
                    if(base==null&&!cfg.baseHash.isEmpty())for(SyncPlan.Rev r:revisions)if(r.id.equals(cfg.baseId)){
                        byte[] candidate=dataApi.download(r);if(CloudData.hash(candidate).equals(cfg.baseHash))base=candidate;break;
                    }
                    byte[] merged=base==null||remote==null?null:ProjectMerge.merge(base,local,remote);
                    if(merged==null){
                        if(remote==null)throw new java.io.IOException("Облачная копия отсутствует");
                        CloudData.preserve(c,local);
                        merged=base==null?remote:ProjectMerge.merge(base,local,remote,true);
                        if(merged==null)merged=remote;
                    }
                    if(!apply(c,cfg,merged,lh)){status(c,"Обновление ожидает окончания редактирования или выступления.");break;}
                    // Local merged content is durable before upload: a network interruption
                    // cannot lose changes, and the next pass can retry with the same base.
                    SyncPlan.Rev r=Arrays.equals(merged,remote)?h:dataApi.upload(merged,ids(heads));
                    finish(c,cfg,api,dataApi,mirror,r,merged,selected,choice);break;
                }
            }
        }catch(Exception e){lastRunTransient=transientError(e);if(e instanceof CloudAccess.Offline||lease!=null&&!lease.valid()||!CloudAccess.online(c))return;try{if(cfg!=null&&e instanceof CloudApi.MissingFolder&&CloudConfig.current(c,cfg))folderIssue(c,cfg);else if(cfg==null||CloudConfig.current(c,cfg))recordError(c,phase+": "+message(e));}catch(Exception ignored){}}
        finally{
            boolean cancelled=lease!=null&&!lease.valid()||!CloudAccess.online(c);if(lease!=null)lease.close();
            if(cancelled){running=false;if(!CloudAccess.online(c))suspendOffline(c);else notifyActivity();return;}
            if(cfg!=null&&!REQUESTS.queued()&&awaitingApply&&docIssue==null)
                status(c,"Обновление ожидает окончания редактирования или выступления.");
            if(visualRun>=0&&!REQUESTS.queued()){
                boolean verified=PROGRESS.get()==100&&status(c).startsWith("Синхронизировано ");
                VISUAL.finish(visualRun,verified,awaitingApply||docIssue!=null||!conflicts.isEmpty());
            }
            running=false;notifyActivity();
        }
    }
}
