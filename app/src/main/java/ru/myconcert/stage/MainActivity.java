package ru.myconcert.stage;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import java.io.*;
import java.nio.charset.*;
import org.json.*;

public class MainActivity extends Activity {
    private static final int IMPORT=10, EXPORT=11, RESTORE=12, CONCERT_EXPORT_PERMISSION=13, RECOVERY_EXPORT=14;
    private int ACCENT, INK;
    private int colorTheme=ThemePalette.BLUE, stageColorTheme=ThemePalette.BLUE, fontColorTheme=ThemePalette.BLUE, appliedColorTheme=-1, appliedFontColorTheme=-1;
    private ThemePalette uiPalette(){return ThemePalette.of(stageLight,colorTheme);}
    private ThemePalette.StageColors stagePalette(){return ThemePalette.stageColors(stageLight,stageColorTheme,fontColorTheme);}
    private int BG,PANEL,LINE,FG,MUTED,DRAG;
    private Boolean appliedLight=null;
    private boolean resumed=false, launchSyncPending=false, exiting=false, exitFinished=false, exitUpdateChosen=false;
    private AlertDialog exitDialog, trackedDialog;
    private TextView syncBanner;
    private LinearLayout syncStrip;
    private SearchSpinnerView syncSpinner;
    private ProgressBar cloudSettingsProgress;
    private SyncCrossingView crossingView;
    private boolean exitVisualFinishing=false,exitApplyRetried=false;
    private File recoveryExport;
    private TextView cloudStatusView,cloudLastSyncView,cloudConflictButton,cloudPathView;
    private AlertDialog cloudDialog,documentDialog,switchSyncDialog,cloudAuthDialog;
    private AuthClipboard authClipboard;
    private boolean pendingInitialCloudChoice=false;
    private String deferredStageMessage="";
    private Toast visibleToast;
    private final Handler foregroundHandler=new Handler(Looper.getMainLooper());
    private NetworkRecovery networkRecovery;
    private int songSort=SongSortPlan.ALPHABETICAL;
    private ArrayList<String> freeOrder;
    private boolean scrollProgramEnd=false;
    private static final class SongDraft{final String title,text,stageNote;SongDraft(String title,String text,String stageNote){this.title=title;this.text=text;this.stageNote=stageNote;}}
    private final Map<String,SongDraft> songDrafts=new HashMap<>();
    private boolean hasDraft(Song s){return songDrafts.containsKey(s==null?"":s.id);}
    private void rememberDraft(Song s,String title,String words,String note){
        String key=s==null?"":s.id;
        if(title.equals(s==null?"":s.title)&&words.equals(s==null?"":s.text)&&note.equals(s==null?"":s.stageNote))songDrafts.remove(key);
        else songDrafts.put(key,new SongDraft(title,words,note));
    }
    private void discardDraft(Song s){songDrafts.remove(s==null?"":s.id);retryWhenSafe();}
    private boolean commitDraft(Song s,boolean fromStage){
        SongDraft draft=songDrafts.get(s==null?"":s.id);if(draft==null)return true;
        String name=draft.title.trim();if(name.isEmpty()){toast("Введите название");return false;}
        Song changed=s==null?new Song(uuid(),name,draft.text):s;
        String oldTitle=changed.title,oldText=changed.text,oldNote=changed.stageNote;
        if(s==null)songs.add(changed);else{changed.title=name;changed.text=draft.text;}
        changed.stageNote=draft.stageNote;
        if(!saveSong()){if(s==null)songs.remove(changed);else{changed.title=oldTitle;changed.text=oldText;changed.stageNote=oldNote;}return false;}
        discardDraft(s);
        if(fromStage){renderStage();CloudSync.pushStageEdit(this,changed.id);}
        else{render();CloudSync.request(this,0);}
        return true;
    }
    private void songOptions(Song s,String title,String[] labels,DialogInterface.OnClickListener handler){
        ArrayList<String> options=new ArrayList<>(Arrays.asList(labels));
        if(hasDraft(s)){options.add(0,"Сохранить изменения");options.add(1,"Отменить изменения");}
        final boolean pending=hasDraft(s);
        BackDialogBuilder builder=backDialog(title);
        if(s==null)builder.parent(this::menu);
        if("stage".equals(page))builder.setOnDismissListener(d->{if("stage".equals(page))immersive();});
        builder.setItems(options.toArray(new String[0]),(d,i)->{
            if(pending&&i==0){if(!commitDraft(s,"stage".equals(page))){if("stage".equals(page))editStageText();else editSong(s);}}
            else if(pending&&i==1){discardDraft(s);}
            else handler.onClick(d,i-(pending?2:0));
        }).show();
    }
    private String shownDocumentIssue="";
    private DropboxLoopback dropboxListener;
    private static final int FONT_MIN=8, FONT_MAX=40, FONT_DEFAULT=26;
    private static final float OVERFLOW_MENU_SIZE=32f, GRIP_SIZE=36f;
    private final ArrayList<Song> songs=new ArrayList<>();
    private final ArrayList<Program> programs=new ArrayList<>();
    private String currentProgram="", page="repertoire", search="",stageReturnPage="program", standaloneSong="";
    private boolean stageLight=false, showNext=true, showTitle=true, autoFit=false;
    private int fontSize=FONT_DEFAULT, stageIndex=0, editingPart=0;
    private int stageSection=StageNavigation.ALL_SECTIONS;
    private float lineSpacing=1.2f;
    private String stageFontFamily=StageFontPlan.DEFAULT;
    private boolean stageFontBold=false,stageFontItalic=false;
    private final Map<String,Typeface> fontCache=new HashMap<>();
    private LinearLayout root, body, songRows;
    private ScrollView stageScroll,programScroll,activeListScroll;
    private String renderedPage="",renderedProgram="";
    private int renderedPart=-1;
    private ListScrollAnchor pendingListAnchor,stageReturnAnchor,concertListAnchor,nextListAnchor;
    private boolean draggingRow;
    static final class ListRow {final String key;final int index;ListRow(String key,int index){this.key=key;this.index=index;}}
    private StageLyricsView stageLyrics;
    private LinearLayout stageRoot;
    private StageHeaderView stageHeader;
    private FrameLayout stageFoot;
    private StageViewportPlan.Edge stageEdge;
    private TextView stageLoading;
    private final StagePageCache stagePages=new StagePageCache();
    private final ArrayList<String> stageRepertoire=new ArrayList<>();
    private StagePageKey stageCurrentKey;
    private long stageGeneration=0,stageNavigationTicket=0,stageWarmTicket=0;
    private int stagePendingIndex=-1;
    private StageTurnView stageTurn;
    private StagePage stageTurnPage;
    private int stageTurnIndex=-1,stageTurnDirection=0,stageGestureDirection=0;
    private boolean stageTurnCommitted;
    private float downX,downY;
    private boolean gestureStage, gestureConsumed;
    private boolean busy=false, exportingConcert=false;
    private ConcertExport pendingConcertExport;
    static class Song {String id,title,text,stageNote=""; Song(String i,String t,String b){id=i;title=t;text=b;}
        Song(String i,String t,String b,String note){this(i,t,b);stageNote=note;}}
    static class Program {String id,title; ConcertParts sections=new ConcertParts(); Program(String i,String t){id=i;title=t;}}
    private String uuid(){return UUID.randomUUID().toString();}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        colorTheme=ThemePalette.normalize(getPreferences(0).getInt("colorTheme",ThemePalette.BLUE));
        stageColorTheme=ThemePalette.normalize(getPreferences(0).getInt("stageColorTheme",colorTheme));
        if(!getPreferences(0).contains("stageColorTheme"))getPreferences(0).edit().putInt("stageColorTheme",stageColorTheme).apply();
        fontColorTheme=ThemePalette.normalize(getPreferences(0).getInt("fontColorTheme",stageColorTheme));
        if(!getPreferences(0).contains("fontColorTheme"))getPreferences(0).edit().putInt("fontColorTheme",fontColorTheme).apply();
        // Mode 2 formerly meant oldest first; do not silently select free order on upgrade.
        int oldMode=getPreferences(0).getInt("songSort",0);
        if(!getPreferences(0).getBoolean("freeSortIntroduced",false)){
            if(oldMode==2)oldMode=SongSortPlan.ALPHABETICAL;
            getPreferences(0).edit().putInt("songSort",oldMode).putBoolean("freeSortIntroduced",true).apply();
        }
        songSort=SongSortPlan.normalize(oldMode);
        load();
        // Upgrade only a real local choice. A fresh tablet must pull first.
        if(colorTheme!=ThemePalette.BLUE||stageColorTheme!=ThemePalette.BLUE||fontColorTheme!=ThemePalette.BLUE){
            try{
                synchronized(CloudData.LOCK){
                    JSONObject previous=CloudData.validate(CloudData.read(this));
                    if(!previous.has("colorTheme")&&!previous.has("stageColorTheme")&&!previous.has("fontColorTheme")){
                        writeColors(previous);
                        CloudData.write(this,previous.toString().getBytes(StandardCharsets.UTF_8));
                    }
                }
            }catch(Exception e){toast("Не удалось перенести настройки цвета");}
        }
        // On upgrade, publish an existing non-default preference from 1.7.9;
        // never publish a guessed alphabetic setting on a clean installation.
        if(songSort!=SongSortPlan.ALPHABETICAL)try{
            JSONObject previous=new JSONObject(new String(CloudData.read(this),StandardCharsets.UTF_8));
            if(!previous.has("songSort")){previous.put("songSort",songSort);CloudData.write(this,previous.toString().getBytes(StandardCharsets.UTF_8));}
        }catch(Exception e){toast("Не удалось перенести режим сортировки");}
        if(b!=null){page=b.getString("page","repertoire");stageIndex=b.getInt("stageIndex",0);stageSection=b.getInt("stageSection",StageNavigation.ALL_SECTIONS);editingPart=b.getInt("editingPart",0);stageReturnPage=NavigationPlan.stageReturn(b.getString("stageReturnPage","program"));standaloneSong=b.getString("standaloneSong","");currentProgram=b.getString("currentProgram",currentProgram);search=b.getString("search","");}
        else{page="repertoire";stageIndex=0;stageSection=StageNavigation.ALL_SECTIONS;editingPart=0;standaloneSong="";search="";}
        if("stage".equals(page)&&!standaloneSong.isEmpty())restoreRepertoireStage(standaloneSong);
        if(page.equals("program")&&program()==null)page="programs";
        if(page.equals("stage")&&!hasStage())page=standaloneSong.isEmpty()?"programs":"repertoire";
        render();
        CloudSync.attach(this);CloudSync.cancelLegacyJobs(this);
        networkRecovery=new NetworkRecovery(this,this::networkOnline,this::networkOffline);networkRecovery.start();
        // Old Android-folder accounts are disconnected without touching songs or programs.
        // Only direct cloud providers can be connected in this release.
        try{CloudConfig old=CloudConfig.load(this);if(old!=null&&!CloudUiPlan.supported(old.provider))CloudSync.disconnect(this);}catch(Exception ignored){}
        pendingInitialCloudChoice=!CloudSync.connected(this);
        foregroundHandler.post(this::maybeChooseInitialCloud);
    }
    private void maybeChooseInitialCloud(){
        if(!pendingInitialCloudChoice||"stage".equals(page)||!resumed||isFinishing()||isDestroyed()||!CloudAccess.online(this)||!hasWindowFocus()||busy)return;
        pendingInitialCloudChoice=false;
        if(!CloudSync.connected(this))chooseCloud(true);
    }
    private void networkOffline(){
        CloudSync.suspendOffline(this);
        if(cloudAuthDialog!=null&&cloudAuthDialog.isShowing()){cloudAuthDialog.dismiss();cloudAuthDialog=null;pendingInitialCloudChoice=!CloudSync.connected(this);}
        if(cloudDialog!=null&&cloudDialog.isShowing())cloudDialog.dismiss();
        if(documentDialog!=null&&documentDialog.isShowing())documentDialog.dismiss();
        if(switchSyncDialog!=null&&switchSyncDialog.isShowing())switchSyncDialog.dismiss();
        if(exiting){if(exitUpdateChosen)finishExitLocal();else finishExit();}
        updateSyncBanner();
    }
    private void networkOnline(){
        if(!CloudAccess.online(this))return;
        if(CloudSync.connected(this)){shownDocumentIssue="";CloudSync.request(this,0);if(resumed)maybeDocumentIssue(false);}
        else if(resumed)maybeChooseInitialCloud();
        updateSyncBanner();
    }
    @Override protected void onResume(){
        super.onResume();resumed=true;shownDocumentIssue="";CloudSync.attach(this);
        foregroundHandler.post(()->{if(authClipboard!=null)authClipboard.tryAutomatic();});
        if(!CloudAccess.online(this))networkOffline();
        foregroundHandler.post(this::maybeChooseInitialCloud);
        launchSyncPending=true;
        foregroundHandler.postDelayed(this::startLaunchSync,300);
    }
    private void startLaunchSync(){
        if(!resumed||!launchSyncPending||isFinishing()||isDestroyed())return;
        launchSyncPending=false;CloudSync.resumeExchange(this);if(!CloudAccess.online(this))return;if(!CloudSync.active())CloudSync.request(this,0);
    }
    @Override protected void onPause(){if(authClipboard!=null)authClipboard.departed();finishStageTurnNow();if(stageTurn!=null)stageTurn.dropBuffers();gestureStage=false;gestureConsumed=false;stageGestureDirection=0;resumed=false;foregroundHandler.removeCallbacks(this::startLaunchSync);super.onPause();}
    @Override protected void onStop(){super.onStop();if(!isChangingConfigurations()&&!exitFinished)CloudSync.syncOnExit(this);}
    @Override protected void onDestroy(){if(networkRecovery!=null)networkRecovery.close();foregroundHandler.removeCallbacksAndMessages(null);if(dropboxListener!=null)dropboxListener.close();CloudSync.detach(this);stagePages.close();super.onDestroy();}
    boolean cloudCanApply(){
        boolean readOnlyDialog=(exiting&&exitUpdateChosen)||(cloudDialog!=null&&cloudDialog.isShowing())||(switchSyncDialog!=null&&switchSyncDialog.isShowing())||(exitDialog!=null&&exitDialog.isShowing());
        return CloudAccess.online(this)&&!busy&&!draggingRow&&songDrafts.isEmpty()&&!"stage".equals(page)&&(documentDialog==null||!documentDialog.isShowing())&&(hasWindowFocus()||readOnlyDialog||(!resumed&&(trackedDialog==null||!trackedDialog.isShowing())))&&!isFinishing();
    }
    private void retryWhenSafe(){
        if(CloudAccess.online(this)&&CloudSync.needsSafeApply()&&cloudCanApply()&&!CloudSync.active())CloudSync.request(this,250);
    }
    void cloudApplied(byte[] data)throws Exception{
        String opened=currentProgram;deserialize(new JSONObject(new String(data,StandardCharsets.UTF_8)));
        if("program".equals(page)){boolean found=false;for(Program p:programs)if(p.id.equals(opened)){currentProgram=opened;found=true;break;}if(!found)page="programs";}
        render();
    }
    private void updateCloudSettingsViews(){
        if(cloudStatusView!=null){
            boolean plain=CloudSync.initialNeeded(this)||CloudSync.visual().first||CloudSync.visual().searchingFolder();
            String value=CloudSync.active()?(plain?CloudSync.userStatus(this):""):CloudSync.error(this);
            cloudStatusView.setText(value);cloudStatusView.setVisibility(value.isEmpty()?View.GONE:View.VISIBLE);
            if(cloudSettingsProgress!=null){
                cloudSettingsProgress.setProgress(CloudSync.progress());
                cloudSettingsProgress.setVisibility(plain&&CloudUiPlan.initialProgress(CloudSync.active(),CloudSync.visual().folderReady)?View.VISIBLE:View.GONE);
            }
        }
        if(cloudLastSyncView!=null){String last=CloudSync.lastSuccess(this);cloudLastSyncView.setText(last);cloudLastSyncView.setVisibility(last.isEmpty()?View.GONE:View.VISIBLE);}
        if(cloudPathView!=null)try{CloudConfig cfg=CloudConfig.load(this);if(cfg!=null&&!cfg.saf())cloudPathView.setText(cfg.folder);}catch(Exception ignored){}
        if(cloudConflictButton!=null)cloudConflictButton.setVisibility(CloudSync.conflicts.isEmpty()&&CloudSync.docIssue==null?View.GONE:View.VISIBLE);
    }
    void cloudStatusChanged(){
        if(!resumed||isFinishing()||isDestroyed())return;
        if(!CloudAccess.online(this)){updateSyncBanner();if(exiting&&exitUpdateChosen)finishExitLocal();return;}
        if("stage".equals(page)){
            // Never interrupt the performance for automatic exchange. Manual exchange
            // has an overlay only; applying a remote text/project still waits for a safe screen.
            updateSyncBanner();
            if(CloudSync.visual().manual){updateCloudSettingsViews();maybeDocumentIssue(false);}
            return;
        }
        updateCloudSettingsViews();
        updateSyncBanner();updateExitUi();
        if(exiting&&exitUpdateChosen||exitFinished)return;
        retryWhenSafe();
        maybeDocumentIssue(false);
    }
    @Override public void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("page",page);b.putInt("stageIndex",stageIndex);b.putInt("stageSection",stageSection);b.putInt("editingPart",editingPart);b.putString("stageReturnPage",stageReturnPage);b.putString("standaloneSong",standaloneSong);b.putString("currentProgram",currentProgram);b.putString("search",search);}
    private Song song(String id){for(Song s:songs)if(s.id.equals(id))return s;return null;}
    private Program program(){for(Program p:programs)if(p.id.equals(currentProgram))return p;return null;}
    private boolean repertoireStage(){return !standaloneSong.isEmpty();}
    private boolean hasStage(){return repertoireStage()?stageSongAt(stageIndex)!=null:hasConcertStage();}
    private boolean hasConcertStage(){Program p=program();return p!=null&&p.sections.total()>0;}
    private Song stageSongAt(int index){
        if(repertoireStage())return index>=0&&index<stageRepertoire.size()?song(stageRepertoire.get(index)):null;
        Program p=program();return p==null||index<0||index>=p.sections.total()?null:song(p.sections.songAt(index));
    }
    private Song stageSong(){return stageSongAt(stageIndex);}
    private int stageStep(int index,int direction){
        if(repertoireStage())return RepertoireNavigation.step(stageRepertoire.size(),index,direction);
        Program p=program();return p==null?-1:StageNavigation.step(p.sections,stageSection,index,direction);
    }
    private void updateStageCacheSongs(){
        Map<String,String> words=new HashMap<>();for(Song song:songs)words.put(song.id,song.text);
        stagePages.retainCurrent(words);
    }
    private void writeColors(JSONObject o)throws JSONException{
        o.put("colorTheme",colorTheme);
        o.put("stageColorTheme",stageColorTheme);
        o.put("fontColorTheme",fontColorTheme);
    }
    private void rememberColors(){
        getPreferences(0).edit().putInt("colorTheme",colorTheme).putInt("stageColorTheme",stageColorTheme)
            .putInt("fontColorTheme",fontColorTheme).apply();
    }
    private boolean saveSettings(){
        if(!save())return false;
        CloudSync.request(this,1200);
        return true;
    }
    private JSONObject serialize() throws JSONException {
        JSONObject o=new JSONObject();o.put("format","setlist");o.put("version",1);
        JSONArray a=new JSONArray(), ps=new JSONArray();
        for(Song s:songs){JSONObject x=new JSONObject();x.put("id",s.id);x.put("title",s.title);x.put("text",s.text);StageNote.write(x,s.stageNote);a.put(x);}
        for(Program p:programs){JSONObject x=new JSONObject();x.put("id",p.id);x.put("title",p.title);ConcertCodec.write(x,p.sections);ps.put(x);}
        o.put("songs",a);o.put("programs",ps);
        if(freeOrder!=null){freeOrder=FreeSongOrder.reconcile(freeOrder,songIds(songs));o.put("freeOrder",new JSONArray(freeOrder));}o.put("songSort",songSort);o.put("active",currentProgram);o.put("font",fontSize);o.put("light",stageLight);o.put("spacing",lineSpacing);o.put("next",showNext);o.put("showTitle",showTitle);o.put("autoFit",autoFit);
        writeColors(o);
        // Keep old default-format revisions compatible; optional fields describe only a changed typeface.
        if(!StageFontPlan.isDefault(stageFontFamily,stageFontBold,stageFontItalic)){
            o.put("fontFamily",stageFontFamily);o.put("fontBold",stageFontBold);o.put("fontItalic",stageFontItalic);
        }return o;
    }
    private void deserialize(JSONObject o) throws JSONException {
        if(!"setlist".equals(o.optString("format"))||o.optInt("version",0)!=1)throw new JSONException("Неизвестный формат резервной копии");
        ArrayList<Song> ss=new ArrayList<>();ArrayList<Program> pp=new ArrayList<>(); HashSet<String> ids=new HashSet<>(), pids=new HashSet<>();
        JSONArray a=o.getJSONArray("songs"), p=o.getJSONArray("programs");
        for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);String id=x.getString("id"),title=x.getString("title").trim();if(id.isEmpty()||title.isEmpty()||!ids.add(id))throw new JSONException("Некорректная песня");ss.add(new Song(id,title,x.getString("text"),StageNote.read(x)));}
        for(int i=0;i<p.length();i++){JSONObject x=p.getJSONObject(i);String id=x.getString("id"),title=x.getString("title").trim();if(id.isEmpty()||title.isEmpty()||!pids.add(id))throw new JSONException("Некорректная программа");Program pr=new Program(id,title);pr.sections=ConcertCodec.read(x);for(String sid:pr.sections.flat())if(!ids.contains(sid))throw new JSONException("Песня в программе отсутствует");pp.add(pr);}
        songs.clear();songs.addAll(ss);programs.clear();programs.addAll(pp);
        JSONArray order=o.optJSONArray("freeOrder");freeOrder=null;
        if(order!=null){ArrayList<String> stored=new ArrayList<>();for(int i=0;i<order.length();i++)stored.add(order.optString(i));freeOrder=FreeSongOrder.reconcile(stored,songIds(songs));}
        if(o.has("songSort")){
            songSort=SongSortPlan.normalize(o.optInt("songSort",SongSortPlan.ALPHABETICAL));
            getPreferences(0).edit().putInt("songSort",songSort).putBoolean("freeSortIntroduced",true).apply();
        }
        updateStageCacheSongs();
        currentProgram=o.optString("active","");if(program()==null)currentProgram=programs.isEmpty()?"":programs.get(0).id;
        // Older revisions contain no palettes. Preserve the existing device choices.
        colorTheme=ThemePalette.normalize(o.optInt("colorTheme",colorTheme));
        stageColorTheme=ThemePalette.normalize(o.optInt("stageColorTheme",stageColorTheme));
        fontColorTheme=ThemePalette.normalize(o.optInt("fontColorTheme",fontColorTheme));
        rememberColors();
        fontSize=Math.max(FONT_MIN,Math.min(FONT_MAX,o.optInt("font",FONT_DEFAULT)));stageLight=o.optBoolean("light",false);lineSpacing=(float)Math.max(1.0,Math.min(2.0,o.optDouble("spacing",1.2)));showNext=o.optBoolean("next",true);showTitle=o.optBoolean("showTitle",true);autoFit=o.optBoolean("autoFit",false);stageFontFamily=StageFontPlan.normalize(o.optString("fontFamily",StageFontPlan.DEFAULT));stageFontBold=o.optBoolean("fontBold",false);stageFontItalic=o.optBoolean("fontItalic",false);
    }
    private void load(){try{deserialize(new JSONObject(new String(CloudData.read(this),StandardCharsets.UTF_8)));}catch(Exception e){toast("Не удалось прочитать сохранённые данные");}}
    private boolean save(){try{CloudData.write(this,serialize().toString().getBytes(StandardCharsets.UTF_8));updateStageCacheSongs();if(!isChangingConfigurations()&&!resumed&&!exitFinished)CloudSync.scheduleExit(this);
        return true;}catch(Exception e){toast("Ошибка сохранения");return false;}}
    private boolean saveSong(){return save();}
    private void cancelVisibleToast(){if(visibleToast!=null){visibleToast.cancel();visibleToast=null;}}
    private void toast(String msg){if("stage".equals(page)){deferredStageMessage=msg;return;}cancelVisibleToast();visibleToast=Toast.makeText(this,msg,Toast.LENGTH_LONG);visibleToast.show();}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private GradientDrawable outlined(int color,int stroke,int radius){GradientDrawable d=bg(color,radius);d.setStroke(dp(1),stroke);return d;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView text(String value,float size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(true);if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    private Typeface stageTypeface(String family,boolean bold,boolean italic){
        String asset=StageFontPlan.asset(family,bold,italic);
        int style=(bold?Typeface.BOLD:0)|(italic?Typeface.ITALIC:0);
        if(asset==null)return Typeface.create("sans-serif",style);
        Typeface cached=fontCache.get(asset);
        if(cached==null){try{cached=Typeface.createFromAsset(getAssets(),asset);}catch(RuntimeException e){cached=Typeface.create("sans-serif",style);}fontCache.put(asset,cached);}
        return cached;
    }
    private void applyStageFont(TextView view){view.setTypeface(stageTypeface(stageFontFamily,stageFontBold,stageFontItalic));}
    private TextView action(String label, boolean primary, Runnable fn){ThemePalette palette=uiPalette();TextView t=text(label,15,primary?INK:ThemePalette.readableText(palette.secondaryButton,stageLight,fontColorTheme),true);t.setGravity(Gravity.CENTER);t.setPadding(dp(13),dp(11),dp(13),dp(11));t.setMinHeight(dp(44));t.setBackground(primary?bg(ACCENT,12):outlined(palette.secondaryButton,palette.secondaryBorder,12));t.setOnClickListener(v->fn.run());return t;}
    private TextView quiet(String label,Runnable fn){boolean overflow="⋮".equals(label);TextView t=text(label,overflow?OVERFLOW_MENU_SIZE:15,MUTED,true);if(overflow)t.setContentDescription("Меню");t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setMinHeight(dp(44));t.setOnClickListener(v->fn.run());return t;}
    // One recognizable back control, using the same action as Android's Back.
    private int backIconColor(boolean reading){return reading?stagePalette().back:FG;}
    private View backButton(Runnable fn){return backButton(fn,false);}
    private View backButton(Runnable fn,boolean reading){
        BackTriangleView back=new BackTriangleView(this,backIconColor(reading),dp(11),-1);
        back.setMinimumWidth(dp(48));back.setMinimumHeight(dp(48));
        back.setOnClickListener(v->fn.run());return back;
    }
    private android.content.res.ColorStateList radioTint(){
        ThemePalette p=uiPalette();
        return new android.content.res.ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{android.R.attr.state_checked},new int[]{}},
            new int[]{p.muted,p.radioChecked,p.radioUnchecked});
    }
    private RadioButton contrastRadio(){
        RadioButton b=new RadioButton(this);b.setButtonTintList(radioTint());return b;
    }
    private final class BackDialogBuilder extends AlertDialog.Builder {
        private View back;
        private boolean stepBack=false;
        private Runnable onStepBack;
        private String titleText="";

        private DialogInterface.OnClickListener menuClick;
        private String[] menuItems;
        private Runnable parent;
        private DialogInterface.OnDismissListener dismissListener;
        BackDialogBuilder(){super(MainActivity.this);applyFontOverlay(getContext());}
        BackDialogBuilder(int theme){super(MainActivity.this,theme);applyFontOverlay(getContext());}
        @Override public AlertDialog.Builder setTitle(CharSequence title){
            titleText=title.toString();
            LinearLayout header=row();header.setBaselineAligned(false);header.setPadding(dp(8),dp(10),dp(18),dp(2));
            back=backButton(()->{});header.addView(back,new LinearLayout.LayoutParams(-2,-2));
            if(title.length()>0){TextView label=text(title.toString(),DIALOG_HEADER_SP,FG,true);label.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);label.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);weight(header,label);}
            return super.setCustomTitle(header);
        }
        BackDialogBuilder parent(Runnable action){parent=action;return this;}
        BackDialogBuilder withoutHeaderBack(){
            back=null;TextView label=text(titleText,DIALOG_HEADER_SP,FG,true);
            label.setPadding(dp(18),dp(14),dp(18),dp(4));
            label.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.CENTER_VERTICAL);
            label.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
            label.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
            super.setCustomTitle(label);return this;
        }
        BackDialogBuilder embeddedBack(View view){back=view;super.setCustomTitle(null);return this;}
        BackDialogBuilder onStepBack(Runnable action){onStepBack=action;return this;}
        @Override public AlertDialog.Builder setItems(CharSequence[] items,DialogInterface.OnClickListener listener){
            menuItems=new String[items.length];for(int i=0;i<items.length;i++)menuItems[i]=items[i].toString();
            menuClick=listener;return this;
        }
        @Override public AlertDialog.Builder setSingleChoiceItems(CharSequence[] items,int selected,DialogInterface.OnClickListener listener){
            final android.content.res.ColorStateList tint=radioTint();
            ArrayAdapter<CharSequence> adapter=new ArrayAdapter<CharSequence>(getContext(),android.R.layout.select_dialog_singlechoice,android.R.id.text1,items){
                @Override public View getView(int position,View convertView,ViewGroup parent){
                    View v=super.getView(position,convertView,parent);
                    CheckedTextView item=(CheckedTextView)v.findViewById(android.R.id.text1);
                    if(item!=null){
                        android.graphics.drawable.Drawable indicator=item.getCheckMarkDrawable();
                        if(indicator!=null){
                            item.setCheckMarkDrawable((android.graphics.drawable.Drawable)null);
                            item.setCompoundDrawablesWithIntrinsicBounds(indicator,null,null,null);
                            item.setCompoundDrawablePadding(dp(16));
                        }
                        // A compound drawable on the left follows the CheckedTextView's checked state.
                        item.setCompoundDrawableTintList(tint);item.setTextColor(FG);
                    }
                    return v;
                }
            };
            return super.setSingleChoiceItems(adapter,selected,listener);
        }
        private void buildMenu(){
            LinearLayout outer=col();outer.setPadding(dp(8),dp(4),dp(12),dp(8));outer.setGravity(Gravity.CENTER_HORIZONTAL);
            // Titleless action menus use a compact panel, without a return row.
            LinearLayout panel=null;
            if(titleText.isEmpty()){
                panel=col();panel.setPadding(dp(8),0,dp(8),0);
                back=null;
                super.setCustomTitle(null);
                outer.setPadding(dp(0),dp(8),dp(4),dp(8));
            }
            LinearLayout entries=col();entries.setPadding(dp(4),0,dp(8),0);
            for(String value:menuItems){
                TextView label=text(value,16,FG,false);label.setMinHeight(dp(48));label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                label.setPadding(dp(4),dp(8),dp(4),dp(8));label.setSingleLine(false);
                android.util.TypedValue selectable=new android.util.TypedValue();if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,selectable,true))label.setBackgroundResource(selectable.resourceId);
                label.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);label.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
                final float max=label.getTextSize();
                label.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
                    if(r-l<=0||r-l==or-ol)return;
                    android.text.TextPaint paint=new android.text.TextPaint(label.getPaint());paint.setTextSize(max);
                    float widest=0;for(String word:value.split("\\s+"))widest=Math.max(widest,paint.measureText(word));
                    int available=r-l-label.getPaddingLeft()-label.getPaddingRight();
                    if(available>0)label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,widest>available?max*available/widest:max);
                });
                full(entries,label);
            }
            outer.addView(entries,new LinearLayout.LayoutParams(-2,-2));
            ScrollView sc=new ScrollView(MainActivity.this);sc.addView(outer);
            if(panel!=null){panel.addView(sc,new LinearLayout.LayoutParams(-1,-2));super.setView(panel);}
            else super.setView(sc);
            // Store the container so listeners can dismiss the actual dialog before dispatch.
            menuEntries=entries;
        }
        private LinearLayout menuEntries;
        @Override public AlertDialog.Builder setOnDismissListener(DialogInterface.OnDismissListener listener){dismissListener=listener;return this;}
        @Override public AlertDialog create(){
            if(menuItems!=null)buildMenu();
            AlertDialog dialog=super.create();trackedDialog=dialog;
            if(menuEntries!=null){
                for(int i=0;i<menuEntries.getChildCount();i++){final int index=i;
                    menuEntries.getChildAt(i).setOnClickListener(v->{dialog.dismiss();menuClick.onClick(dialog,index);});
                }
            }
            dialog.setCanceledOnTouchOutside(true);
            if(back!=null)back.setOnClickListener(v->{stepBack=true;if(onStepBack!=null)onStepBack.run();dialog.dismiss();});
            dialog.setOnKeyListener((d,key,event)->{
                if(key==KeyEvent.KEYCODE_BACK&&event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled()){
                    stepBack=true;if(onStepBack!=null)onStepBack.run();dialog.dismiss();return true;
                }return false;
            });
            dialog.setOnDismissListener(d->{
                if(dismissListener!=null)dismissListener.onDismiss(d);
                if(stepBack&&parent!=null&&!isFinishing()&&!isDestroyed())parent.run();
                foregroundHandler.postDelayed(()->{retryWhenSafe();},150);
            });
            return dialog;
        }
        @Override public AlertDialog show(){
            AlertDialog dialog=create();
            if("stage".equals(page)&&menuItems!=null){
                // Set the dialog's own immersive flags before it takes focus. Otherwise
                // the system bars briefly appear over the stage's unchanged header.
                Window w=dialog.getWindow();
                if(w!=null){
                    w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_FULLSCREEN);
                    w.getDecorView().setSystemUiVisibility(immersiveFlags());
                    dialog.show();
                    w.getDecorView().setSystemUiVisibility(immersiveFlags());
                    w.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
                    immersive();
                    return dialog;
                }
            }
            dialog.show();return dialog;
        }
    }
    private BackDialogBuilder backDialog(String title){BackDialogBuilder b=new BackDialogBuilder();b.setTitle(title);return b;}
    private AlertDialog.Builder strictDialog(String title){return strictDialog(title,true);}
    private AlertDialog.Builder strictDialog(String title,boolean centered){
        TextView heading=text(title,DIALOG_HEADER_SP,FG,true);
        heading.setPadding(dp(18),dp(14),dp(18),dp(4));
        heading.setGravity((centered?Gravity.CENTER_HORIZONTAL:Gravity.START)|Gravity.CENTER_VERTICAL);
        heading.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        heading.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
        AlertDialog.Builder builder=new AlertDialog.Builder(this);applyFontOverlay(builder.getContext());return builder.setCustomTitle(heading).setCancelable(false);
    }
    private BackDialogBuilder editorDialog(View back){
        int theme=getResources().getIdentifier(uiPalette().editorStyle(),"style",getPackageName());
        return new BackDialogBuilder(theme).embeddedBack(back);
    }
    private void gap(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    private void hgap(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(dp(n),1));}
    private void line(LinearLayout l){View v=new View(this);v.setBackgroundColor(LINE);l.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
    private void weight(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    private void full(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    private void scroll(LinearLayout l,LinearLayout content){ScrollView sc=new ScrollView(this);activeListScroll=sc;sc.setFillViewport(true);sc.setClipToPadding(false);sc.addView(content,new ScrollView.LayoutParams(-1,-2));l.addView(sc,new LinearLayout.LayoutParams(-1,0,1));}
    private void applyUiTheme(){
        if(appliedLight!=null&&appliedLight==stageLight&&appliedColorTheme==colorTheme&&appliedFontColorTheme==fontColorTheme)return;
        ThemePalette p=uiPalette();
        BG=p.background;PANEL=p.panel;LINE=p.border;FG=ThemePalette.fontColor(stageLight,fontColorTheme);
        MUTED=ThemePalette.subdued(BG,FG,.80,4.5);DRAG=p.drag;ACCENT=p.primary;INK=ThemePalette.readableText(ACCENT,stageLight,fontColorTheme);
        int style=getResources().getIdentifier(p.appStyle(),"style",getPackageName());
        if(style!=0)setTheme(style);
        applyFontOverlay(this);appliedLight=stageLight;appliedColorTheme=colorTheme;appliedFontColorTheme=fontColorTheme;
    }
    private void applyFontOverlay(Context context){
        int style=getResources().getIdentifier(ThemePalette.fontStyle(stageLight,fontColorTheme),"style",getPackageName());
        if(style!=0)context.getTheme().applyStyle(style,true);
    }
    private int systemBarAppearance(){
        if(!stageLight)return 0;
        return View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
    }
    private ListScrollAnchor captureListAnchor(ScrollView sc){
        if(sc==null||sc.getChildCount()==0)return null;
        ViewGroup rows=(ViewGroup)sc.getChildAt(0);ArrayList<String> keys=new ArrayList<>();ArrayList<Integer> tops=new ArrayList<>(),bottoms=new ArrayList<>();
        for(int i=0;i<rows.getChildCount();i++){View v=rows.getChildAt(i);if(v.getTag() instanceof ListRow){keys.add(((ListRow)v.getTag()).key);tops.add(v.getTop());bottoms.add(v.getBottom());}}
        return ListScrollAnchor.capture(sc.getScrollY(),keys,tops,bottoms);
    }
    private void restoreListAnchor(ScrollView sc,ListScrollAnchor anchor){
        if(sc==null||anchor==null)return;
        sc.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener(){
            @Override public void onGlobalLayout(){
                if(sc.getHeight()<=0)return;
                sc.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                if(activeListScroll!=sc)return;
                ViewGroup rows=(ViewGroup)sc.getChildAt(0);ArrayList<String> keys=new ArrayList<>();ArrayList<Integer> tops=new ArrayList<>();
                for(int i=0;i<rows.getChildCount();i++){View v=rows.getChildAt(i);if(v.getTag() instanceof ListRow){keys.add(((ListRow)v.getTag()).key);tops.add(v.getTop());}}
                sc.scrollTo(0,anchor.target(keys,tops,rows.getHeight(),sc.getHeight()));
                pendingListAnchor=null;
            }
        });
    }
    private void render(){
        applyUiTheme();
        if("program".equals(page)&&program()!=null)editingPart=program().sections.clamp(editingPart);
        boolean jumpEnd=scrollProgramEnd&&"program".equals(page);scrollProgramEnd=false;
        boolean same=page.equals(renderedPage)&&(!"program".equals(page)||(currentProgram.equals(renderedProgram)&&editingPart==renderedPart));
        ListScrollAnchor anchor=jumpEnd?null:nextListAnchor!=null?nextListAnchor:(same?(pendingListAnchor!=null?pendingListAnchor:captureListAnchor(activeListScroll)):null);nextListAnchor=null;
        activeListScroll=null;programScroll=null;pendingListAnchor=anchor;
        renderedPage=page;renderedProgram=currentProgram;renderedPart=editingPart;
        if(page.equals("stage")&&hasStage()){renderStage();return;}
        if(page.equals("stage"))page=standaloneSong.isEmpty()?"programs":"repertoire";
        clearStageShell();stageWarmTicket++;stagePages.cancelWarmups();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(systemBarAppearance());getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(stageLight&&Build.VERSION.SDK_INT<26?0xff111417:BG);
        root=col();root.setBackgroundColor(BG);root.setPadding(dp(18),dp(12),dp(18),dp(12));
        installCrossingSurface();
        if(!"program".equals(page)){
        LinearLayout header=row();TextView brand=text("МОЙ КОНЦЕРТ",HEADER_MAX_SP,FG,true);brand.setLetterSpacing(0.06f);weight(header,brand);
        TextView mainMenu=quiet("⋮",this::menu);mainMenu.setContentDescription("Меню");header.addView(mainMenu);full(root,header);gap(root,10);
        LinearLayout nav=row();tab(nav,NavigationPlan.repertoireLabel(songs.size()),"repertoire");hgap(nav,6);tab(nav,NavigationPlan.concertsLabel(programs.size()),"programs");full(root,nav);gap(root,10);}
        body=col();root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        if(page.equals("repertoire"))renderRepertoire();else if(page.equals("program"))renderProgram();else renderPrograms();
        syncStrip=col();syncStrip.setGravity(Gravity.CENTER_HORIZONTAL);syncStrip.setPadding(0,dp(2),0,dp(2));
        syncSpinner=new SearchSpinnerView(this);syncSpinner.colors(uiPalette());
        syncStrip.addView(syncSpinner,new LinearLayout.LayoutParams(dp(64),dp(64)));
        syncBanner=text("",12,MUTED,false);syncBanner.setPadding(dp(6),dp(4),dp(6),dp(4));syncBanner.setGravity(Gravity.CENTER);
        syncStrip.addView(syncBanner,new LinearLayout.LayoutParams(-2,-2));full(root,syncStrip);syncBanner.setOnClickListener(v->openSyncStatus());
        updateSyncBanner();
        if(jumpEnd&&activeListScroll!=null){final ScrollView list=activeListScroll;list.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener(){public void onGlobalLayout(){if(list.getHeight()<=0)return;list.getViewTreeObserver().removeOnGlobalLayoutListener(this);if(list==activeListScroll&&list.getChildCount()>0)list.scrollTo(0,Math.max(0,list.getChildAt(0).getHeight()-list.getHeight()));}});}
        else restoreListAnchor(activeListScroll,anchor);scheduleOffstageWarmup();
    }
    private void installCrossingSurface(){
        FrameLayout workSurface=new FrameLayout(this);
        workSurface.addView(root,new FrameLayout.LayoutParams(-1,-1));
        if(stageRoot!=null&&root==stageRoot){
            stageTurn=new StageTurnView(this);workSurface.addView(stageTurn,new FrameLayout.LayoutParams(-1,-1));
        }
        if(crossingView==null){
            crossingView=new SyncCrossingView(this);
            crossingView.setOnClickListener(v->{if(CloudSync.visual().phase==SyncVisualPlan.Phase.FAILED)showCloud();});
            crossingView.setClickable(false);
        }
        if(crossingView.getParent() instanceof ViewGroup)((ViewGroup)crossingView.getParent()).removeView(crossingView);
        workSurface.addView(crossingView,new FrameLayout.LayoutParams(-1,dp(68),Gravity.BOTTOM));
        setContentView(workSurface);
    }
    private void tab(LinearLayout l,String label,String target){boolean selected=target.equals(page)||(target.equals("programs")&&page.equals("program"));ThemePalette palette=uiPalette();TextView t=text(label,13,selected?ThemePalette.readableText(palette.selectedTab,stageLight,fontColorTheme):ThemePalette.subdued(palette.unselectedTab,FG,.80,4.5),true);SpannableString caption=new SpannableString(label);int countAt=label.lastIndexOf(" (");if(countAt>=0)caption.setSpan(new android.text.style.RelativeSizeSpan(.83f),countAt+1,label.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);t.setText(caption);t.setMaxLines(1);t.setEllipsize(TextUtils.TruncateAt.END);t.setGravity(Gravity.CENTER);t.setPadding(dp(4),dp(11),dp(4),dp(11));int fill=selected?palette.selectedTab:palette.unselectedTab;int edge=selected?palette.selectedTabBorder:palette.unselectedTabBorder;t.setBackground(stageLight?outlined(fill,edge,10):bg(fill,10));t.setOnClickListener(v->{page=target;render();});weight(l,t);}
    private static final float HEADER_MAX_SP=22f, DIALOG_HEADER_SP=20f;
    private TextView concertHeaderTitle(String value){
        TextView title=text(value,HEADER_MAX_SP,FG,true);
        title.setSingleLine(false);title.setMaxLines(Integer.MAX_VALUE);
        title.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        title.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
        title.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.CENTER_VERTICAL);
        final float maxPx=title.getTextSize();
        title.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int available=r-l-title.getCompoundPaddingLeft()-title.getCompoundPaddingRight();
            if(available<=0)return;
            android.text.TextPaint paint=new android.text.TextPaint(title.getPaint());
            paint.setTextSize(maxPx);float widest=0;
            for(String token:value.split("\\s+"))widest=Math.max(widest,paint.measureText(token));
            // An exceptionally long single word is scaled just enough to avoid forced splitting.
            float size=widest>available?maxPx*available/widest:maxPx;
            if(Math.abs(title.getTextSize()-size)>.2f)title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,size);
            paint.setTextSize(size);
            title.setGravity((!value.contains("\n")&&paint.measureText(value)<=available?Gravity.CENTER_HORIZONTAL:Gravity.LEFT)|Gravity.CENTER_VERTICAL);
        });
        return title;
    }
    private void heading(LinearLayout l,String title,String subtitle){full(l,text(title,HEADER_MAX_SP,FG,true));if(subtitle!=null&&!subtitle.isEmpty()){gap(l,4);full(l,text(subtitle,14,MUTED,false));}}
    private EditText field(String hint,String value,boolean multi){EditText e=new EditText(this);e.setTextColor(FG);e.setHintTextColor(MUTED);e.setTextSize(16);e.setHint(hint);e.setText(value);e.setPadding(dp(12),dp(9),dp(12),dp(9));e.setBackground(outlined(PANEL,LINE,10));e.setSingleLine(!multi);if(multi){e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);e.setGravity(Gravity.TOP|Gravity.START);e.setMinLines(8);e.setMaxLines(16);}return e;}
    private void renderRepertoire(){
        EditText searchBox=field("Поиск по названию",search,false);searchBox.setInputType(android.text.InputType.TYPE_CLASS_TEXT);full(body,searchBox);gap(body,14);
        songRows=col();scroll(body,songRows);fillSongRows();
        searchBox.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){search=s.toString();fillSongRows();scheduleOffstageWarmup();}public void afterTextChanged(Editable e){}});
        root.setFocusableInTouchMode(true);root.requestFocus();
    }
    private ArrayList<String> songIds(Collection<Song> items){ArrayList<String> ids=new ArrayList<>();for(Song item:items)ids.add(item.id);return ids;}
    private ArrayList<Song> alphabeticSongs(){java.text.Collator collator=java.text.Collator.getInstance(new Locale("ru"));return SongSortPlan.ordered(songs,SongSortPlan.ALPHABETICAL,(a,b)->collator.compare(a.title,b.title));}
    private ArrayList<Song> orderedSongs(){
        if(songSort==SongSortPlan.FREE){
            if(freeOrder==null)return alphabeticSongs();
            freeOrder=FreeSongOrder.reconcile(freeOrder,songIds(songs));
            ArrayList<Song> result=new ArrayList<>();for(String id:freeOrder){Song song=song(id);if(song!=null)result.add(song);}return result;
        }
        java.text.Collator collator=java.text.Collator.getInstance(new Locale("ru"));return SongSortPlan.ordered(songs,songSort,(a,b)->collator.compare(a.title,b.title));
    }
    private ArrayList<Song> visibleSongs(List<Song> ordered){
        String q=search.toLowerCase(Locale.ROOT).trim();ArrayList<Song> found=new ArrayList<>();
        for(Song s:ordered)if(s.title.toLowerCase(Locale.ROOT).contains(q))found.add(s);return found;
    }
    private void fillSongRows(){songRows.removeAllViews();ArrayList<Song> ordered=orderedSongs(),found=visibleSongs(ordered);
        if(found.isEmpty()){if(!songs.isEmpty())empty(songRows,"Ничего не найдено");return;}
        for(int i=0;i<found.size();i++){final int index=i;Song s=found.get(i);LinearLayout item=row();item.setTag(new ListRow(s.id,index));item.setPadding(0,dp(5),0,dp(5));
            TextView grip=null;if(songSort==SongSortPlan.FREE){grip=dragGrip("Перетащить песню "+s.title);item.addView(grip);}
            TextView number=rowNumber(ordered.indexOf(s),ordered.size());item.addView(number);number.setOnClickListener(v->startStandalone(s));
            LinearLayout info=col();TextView title=text(s.title,18,FG,true);full(info,title);TextView preview=new SongPreviewView(this,s.text,MUTED);full(info,preview);weight(item,info);info.setOnClickListener(v->startStandalone(s));item.addView(quiet("⋮",()->songMenu(s)));full(songRows,item);line(songRows);
            if(grip!=null)bindDrag(grip,item,songRows,activeListScroll,index,found.size(),dest->{
                if(freeOrder==null)freeOrder=songIds(alphabeticSongs());
                ArrayList<String> previous=new ArrayList<>(freeOrder);
                if(!FreeSongOrder.moveVisible(freeOrder,songIds(found),index,dest))return;
                if(!save()){freeOrder=previous;return;}render();
            });
        }
    }
    private void empty(LinearLayout parent,String title){LinearLayout c=col();c.setPadding(dp(18),dp(24),dp(18),dp(24));c.setBackground(bg(PANEL,14));full(c,text(title,18,FG,true));full(parent,c);}
    private void songMenu(Song s){songOptions(s,"",new String[]{"Редактировать текст","Добавить в концерт"},(d,i)->{if(i==0)editSong(s);else addToProgram(s);});}
    private void showTrash(){
        List<JSONObject> items=SongTrash.songs(this);if(items.isEmpty()){toast("Корзина пуста");return;}
        String[] names=new String[items.size()];for(int i=0;i<names.length;i++)names[i]=items.get(i).optString("title");
        backDialog("Корзина · 30 дней").setItems(names,(d,i)->{
            JSONObject x=items.get(i);backDialog("Восстановить «"+names[i]+"»?").setMessage("Песня будет добавлена в репертуар. При необходимости добавьте её обратно в концертные программы.").setNegativeButton("Отмена",null).setPositiveButton("Восстановить",(a,b)->{
                String id=x.optString("id");if(id.isEmpty()||song(id)!=null)id=uuid();songs.add(new Song(id,x.optString("title"),x.optString("text"),StageNote.read(x)));saveSong();render();
            }).show();
        }).show();
    }
    /** Same text face and source lines as the stage; formatting is display-only, never inserted into saved lyrics. */
    private static final class EditorGap implements android.text.style.LineHeightSpan {
        final int extra;EditorGap(int extra){this.extra=extra;}
        public void chooseHeight(CharSequence t,int start,int end,int spanstartv,int v,android.graphics.Paint.FontMetricsInt fm){fm.descent+=extra;fm.bottom+=extra;}
    }
    private void disableSongSuggestions(EditText field,boolean multiline){
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|
            (multiline?android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE:0));
        if(Build.VERSION.SDK_INT>=26)field.setImeOptions(field.getImeOptions()|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
    }
    private EditText lyricEditor(Song s,StagePage prepared){
        final String words=s==null?"":s.text;
        EditText lyric=field("Текст песни",words,true);disableSongSuggestions(lyric,true);applyStageFont(lyric);
        lyric.setMinLines(1);lyric.setMaxLines(Integer.MAX_VALUE);
        lyric.setHorizontallyScrolling(true);lyric.setVerticalScrollBarEnabled(true);lyric.setHorizontalScrollBarEnabled(true);
        lyric.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        lyric.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
        float px=prepared==null?android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,fontSize,getResources().getDisplayMetrics()):prepared.layout.getPaint().getTextSize();
        float spacing=prepared==null?lineSpacing:prepared.layout.getSpacingMultiplier();
        float scaleX=prepared==null?1f:prepared.layout.getPaint().getTextScaleX();
        lyric.setLineSpacing(0,spacing);lyric.setTextScaleX(scaleX);
        lyric.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,px);
        final Runnable format=()->{
            int available=lyric.getWidth()-lyric.getCompoundPaddingLeft()-lyric.getCompoundPaddingRight();
            if(available<=0)return;
            android.text.TextPaint paint=new android.text.TextPaint(lyric.getPaint());paint.setTextSize(px);paint.setTextScaleX(scaleX);
            float width=android.text.Layout.getDesiredWidth(words,paint);
            float factor=width>available-2?Math.max(.0001f,(available-2)/width):1f;
            lyric.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,px*factor);
            Editable editable=lyric.getText();
            for(EditorGap gap:editable.getSpans(0,editable.length(),EditorGap.class))editable.removeSpan(gap);
            if(prepared!=null&&prepared.extra.length>0){
                int[] starts=StageGapPlan.interiorBlankStarts(words);
                for(int n=0;n<Math.min(starts.length,prepared.extra.length);n++){
                    int start=starts[n];if(start<editable.length()&&editable.toString().equals(words))
                        editable.setSpan(new EditorGap(Math.round(prepared.extra[n]*factor)),start,start+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
        };
        lyric.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)format.run();});
        lyric.post(format);return lyric;
    }
    private StagePage editorReference(Song s){
        if(s==null||!autoFit||s.text.isEmpty())return null;
        StagePage prepared=stageLyrics==null?null:stageLyrics.current();
        if(prepared!=null&&prepared.key.id.equals(s.id)&&prepared.key.text.equals(s.text))return prepared;
        android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
        StagePageKey key=keyForSong(s,Math.max(1,dm.widthPixels-2*dp(8)),Math.max(1,dm.heightPixels-dp(110)));
        StagePage cached=stagePages.get(key);return cached!=null?cached:StagePage.prepare(key,currentStageTypeface());
    }
    private void largeEditorWindow(AlertDialog d){
        Window w=d.getWindow();if(w==null)return;
        // A non-floating window with MATCH_PARENT measures into the space left by the IME,
        // instead of retaining the pre-keyboard fixed height of the old alert window.
        w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS|
            WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS|WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        int surface=uiPalette().dialogBackground;
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(surface));
        w.getDecorView().setPadding(0,0,0,0);
        w.setStatusBarColor(surface);
        // Android API 24/25 only supports light navigation icons; keep contrast there.
        w.setNavigationBarColor(stageLight&&Build.VERSION.SDK_INT<26?0xff111417:surface);
        if(Build.VERSION.SDK_INT>=29){w.setStatusBarContrastEnforced(false);w.setNavigationBarContrastEnforced(false);}
        w.getDecorView().setSystemUiVisibility(systemBarAppearance());
        w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        w.setGravity(Gravity.CENTER);
    }
    private void editSong(Song s){editSong(s,s==null?this::addSongMenu:null);}
    private void editSong(Song s,Runnable parent){openLyricEditor(s,parent,false);}
    private TextView editorAction(String label){
        TextView t=text(label,14,FG,true);
        t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(6),dp(8),dp(6),dp(8));
        t.setSingleLine(true);t.setMaxLines(1);
        android.util.TypedValue selectable=new android.util.TypedValue();
        if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,selectable,true))t.setBackgroundResource(selectable.resourceId);
        final float max=t.getTextSize();
        t.addOnLayoutChangeListener((v,l,top,r,b,ol,ot,or,ob)->{
            if(r-l<=0||r-l==or-ol)return;
            android.text.TextPaint paint=new android.text.TextPaint(t.getPaint());paint.setTextSize(max);
            int available=r-l-t.getPaddingLeft()-t.getPaddingRight();float width=paint.measureText(label);
            if(available>0&&width>0)t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,Math.min(max,max*available/width));
        });
        return t;
    }
    private TextView lyricMenuAction(String label){
        TextView t=text(label,16,FG,false);
        t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);
        t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);
        android.util.TypedValue selectable=new android.util.TypedValue();
        if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,selectable,true))t.setBackgroundResource(selectable.resourceId);
        return t;
    }
    // A real, symmetric icon: independent of font metrics and centered in the existing touch target.
    private static final class EditorChevron extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path=new Path();
        private final float density;
        private boolean expanded;
        EditorChevron(Context context,int color){
            super(context);
            density=getResources().getDisplayMetrics().density;
            paint.setColor(color);paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f*density);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
        }
        void setExpanded(boolean value){expanded=value;invalidate();}
        @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);
            float cx=getWidth()/2f,cy=getHeight()/2f;
            float halfWidth=7f*density,halfHeight=3.5f*density*(expanded?-1f:1f);
            path.reset();path.moveTo(cx-halfWidth,cy-halfHeight);
            path.lineTo(cx,cy+halfHeight);path.lineTo(cx+halfWidth,cy-halfHeight);
            canvas.drawPath(path,paint);
        }
    }
    private void openLyricEditor(Song s,Runnable parent,boolean fromStage){
        LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(6));
        EditText title=field("Название",s==null?"":s.title,false);disableSongSuggestions(title,false);
        EditText lyric=lyricEditor(s,editorReference(s));
        EditText note=field("",s==null?"":s.stageNote,false);disableSongSuggestions(note,false);
        note.setSingleLine(true);note.setHorizontallyScrolling(true);
        note.setContentDescription("Сценическая пометка");
        note.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        note.setTextColor(FG);
        note.setIncludeFontPadding(false);note.setMinHeight(0);note.setMinimumHeight(0);
        note.setGravity(Gravity.CENTER);note.setPadding(dp(5),0,dp(5),0);
        SongDraft draft=songDrafts.get(s==null?"":s.id);
        if(draft!=null){title.setText(draft.title);lyric.setText(draft.text);note.setText(draft.stageNote);}
        LinearLayout titleRow=row();titleRow.setBackground(outlined(PANEL,LINE,10));
        title.setBackgroundColor(Color.TRANSPARENT);weight(titleRow,title);
        EditorChevron toggle=new EditorChevron(this,title.getCurrentTextColor());
        toggle.setContentDescription("Открыть меню редактирования");
        titleRow.addView(toggle,new LinearLayout.LayoutParams(dp(44),dp(44)));
        View editorBack=backButton(()->{});
        LinearLayout header=row();header.setBaselineAligned(false);
        header.addView(editorBack,new LinearLayout.LayoutParams(dp(48),dp(48)));
        weight(header,titleRow);full(c,header);
        LinearLayout menu=col();menu.setBackground(bg(uiPalette().editorMenu,12));
        menu.setPadding(dp(12),dp(4),dp(12),dp(4));
        int rowHeight=dp(44);
        LinearLayout noteRow=row();noteRow.setBaselineAligned(false);
        TextView label=text("Сценическая пометка",16,FG,false);label.setIncludeFontPadding(false);
        label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        label.setSingleLine(true);label.setEllipsize(TextUtils.TruncateAt.END);
        noteRow.addView(label,new LinearLayout.LayoutParams(0,-1,1));
        noteRow.addView(note,new LinearLayout.LayoutParams(dp(76),dp(30)));
        menu.addView(noteRow,new LinearLayout.LayoutParams(-1,rowHeight));
        TextView saveButton=lyricMenuAction("Сохранить изменения"),cancelButton=lyricMenuAction("Отмена");
        menu.addView(saveButton,new LinearLayout.LayoutParams(-1,rowHeight));
        menu.addView(cancelButton,new LinearLayout.LayoutParams(-1,rowHeight));
        full(c,menu);menu.setVisibility(View.GONE);
        toggle.setOnClickListener(v->{
            boolean expand=menu.getVisibility()!=View.VISIBLE;
            if(!expand&&note.hasFocus()){
                ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(note.getWindowToken(),0);
                note.clearFocus();lyric.requestFocus();
            }
            menu.setVisibility(expand?View.VISIBLE:View.GONE);
            toggle.setExpanded(expand);
            toggle.setContentDescription(expand?"Закрыть меню редактирования":"Открыть меню редактирования");
        });
        gap(c,10);c.addView(lyric,new LinearLayout.LayoutParams(-1,0,1));
        Runnable remember=()->rememberDraft(s,title.getText().toString(),lyric.getText().toString(),note.getText().toString());
        if(s==null)title.setContentDescription("Новая песня — название");
        AlertDialog d=editorDialog(editorBack).parent(parent).onStepBack(remember)
            .setOnDismissListener(v->{if(fromStage&&"stage".equals(page))immersive();})
            .setView(c).create();
        d.setCanceledOnTouchOutside(false);
        d.setOnShowListener(v->{
            largeEditorWindow(d);
            TextWatcher watcher=new TextWatcher(){
                public void beforeTextChanged(CharSequence value,int start,int count,int after){}
                public void onTextChanged(CharSequence value,int start,int before,int count){remember.run();saveButton.setEnabled(hasDraft(s));saveButton.setAlpha(hasDraft(s)?1f:.45f);}
                public void afterTextChanged(Editable value){}
            };
            lyric.addTextChangedListener(watcher);title.addTextChangedListener(watcher);note.addTextChangedListener(watcher);
            remember.run();saveButton.setEnabled(hasDraft(s));saveButton.setAlpha(hasDraft(s)?1f:.45f);
            View.OnClickListener commit=w->{
                remember.run();
                if(title.getText().toString().trim().isEmpty()){title.setError("Введите название");return;}
                if(!hasDraft(s)){d.dismiss();return;}
                if(commitDraft(s,fromStage))d.dismiss();
            };
            saveButton.setOnClickListener(commit);
            cancelButton.setOnClickListener(w->{discardDraft(s);d.dismiss();});
        });largeEditorWindow(d);d.show();
    }
    private static String partName(int part){return "Отделение "+(part+1);}
    private String[] partLabels(Program p){
        String[] result=new String[p.sections.count()];for(int i=0;i<result.length;i++)result[i]=NavigationPlan.sectionLabel(i,p.sections.part(i).size());return result;
    }
    private void addSongToPart(Program p,Song s,int part){
        ArrayList<String> ids=p.sections.part(part);
        if(!ids.contains(s.id)){ids.add(s.id);save();if("program".equals(page)&&program()==p&&editingPart==part)scrollProgramEnd=true;toast("Песня добавлена");render();}else toast("Песня уже в этом отделении");
    }
    private void choosePartForSong(Program p,Song s){
        if(p.sections.count()==1){addSongToPart(p,s,0);return;}
        backDialog("Выберите отделение").setItems(partLabels(p),(d,i)->addSongToPart(p,s,i)).show();
    }
    private void addToProgram(Song s){
        if(programs.isEmpty()){newProgram(p->choosePartForSong(p,s));return;}
        String[] labels=new String[programs.size()+1];for(int i=0;i<programs.size();i++)labels[i]=programs.get(i).title;labels[programs.size()]="＋ Новый концерт";
        backDialog("Добавить в концерт").setItems(labels,(d,i)->{if(i==programs.size())newProgram(p->choosePartForSong(p,s));else choosePartForSong(programs.get(i),s);}).show();
    }
    interface ProgramAction {void applied(Program p);}
    private void newProgram(ProgramAction done){nameProgram(null,done);}
    private void nameProgram(Program p,ProgramAction done){nameProgram(p,done,p==null?null:()->programMenu(p));}
    private void nameProgram(Program p,ProgramAction done,Runnable parent){
        LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(8));EditText e=field("Название концерта",p==null?"":p.title,false);full(c,e);gap(c,12);
        full(c,text("Количество отделений",15,FG,true));gap(c,6);
        final int[] selected={p==null?1:p.sections.count()};
        RadioGroup rg=new RadioGroup(this);rg.setOrientation(RadioGroup.HORIZONTAL);
        for(int i=1;i<=ConcertParts.MAX;i++){RadioButton b=contrastRadio();b.setId(View.generateViewId());b.setText(String.valueOf(i));b.setTextColor(FG);final int value=i;b.setOnClickListener(v->selected[0]=value);rg.addView(b,new RadioGroup.LayoutParams(0,-2,1));if(i==selected[0])rg.check(b.getId());}
        full(c,rg);if(p!=null){gap(c,8);full(c,text("При уменьшении числа отделений песни будут перенесены в последнее оставшееся.",13,MUTED,false));}
        gap(c,6);line(c);
        LinearLayout buttons=row();TextView saveButton=editorAction("СОХРАНИТЬ"),cancelButton=editorAction("ОТМЕНА");
        buttons.addView(saveButton,new LinearLayout.LayoutParams(0,-2,1));
        buttons.addView(cancelButton,new LinearLayout.LayoutParams(0,-2,1));full(c,buttons);
        AlertDialog d=backDialog(p==null?"Новый концерт":"Настройки концерта").parent(parent).setView(c).create();
        saveButton.setOnClickListener(w->{String name=e.getText().toString().trim();if(name.isEmpty()){e.setError("Введите название");return;}Program out=p;if(p==null){out=new Program(uuid(),name);programs.add(out);editingPart=0;}else p.title=name;out.sections.resize(selected[0]);editingPart=out.sections.clamp(editingPart);currentProgram=out.id;if(!save())return;d.dismiss();done.applied(out);});
        cancelButton.setOnClickListener(w->d.dismiss());
        d.show();
    }
    private void openProgram(Program p){concertListAnchor=currentAnchor();currentProgram=p.id;editingPart=0;page="program";render();}
    private ListScrollAnchor currentAnchor(){return pendingListAnchor!=null?pendingListAnchor:captureListAnchor(activeListScroll);}
    private void returnToConcerts(){nextListAnchor=concertListAnchor;concertListAnchor=null;page="programs";render();}
    private void renderPrograms(){
        LinearLayout list=col();scroll(body,list);ScrollView sc=activeListScroll;
        if(programs.isEmpty())return;
        for(int i=0;i<programs.size();i++){final int index=i;Program p=programs.get(i);LinearLayout item=row();item.setTag(new ListRow(p.id,i));item.setPadding(0,dp(5),dp(0),dp(5));
            TextView grip=dragGrip("Перетащить концерт "+p.title);item.addView(grip);item.addView(rowNumber(i,programs.size()));
            LinearLayout info=col();full(info,text(p.title,18,FG,true));full(info,text(NavigationPlan.songCount(p.sections.total())+" · "+p.sections.count()+" отд.",13,MUTED,false));weight(item,info);info.setOnClickListener(v->openProgram(p));TextView overflow=quiet("⋮",()->programMenu(p));overflow.setContentDescription("Меню концерта "+p.title);item.addView(overflow);full(list,item);line(list);
            bindDrag(grip,item,list,sc,index,programs.size(),dest->{if(!ListOrder.move(programs,index,dest))return;save();render();});
        }
    }
    private void programMenu(Program p){
        String[] items={"Настройки концерта","Экспорт концерта","Удалить концерт"};
        backDialog("").setItems(items,(d,i)->{
            if(i==0){if(!p.id.equals(currentProgram)&&"programs".equals(page))editingPart=0;nameProgram(p,x->render());}
            else if(i==1)exportConcert(p);
            else backDialog("Удалить концерт?").setMessage("Песни останутся в репертуаре.").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(a,b)->{
                programs.remove(p);if(p.id.equals(currentProgram)){currentProgram=programs.isEmpty()?"":programs.get(0).id;editingPart=0;}save();if("program".equals(page))returnToConcerts();else render();
            }).show();
        }).show();
    }
    private void renderProgram(){
        Program p=program();if(p==null){page="programs";render();return;}
        editingPart=p.sections.clamp(editingPart);
        final int part=editingPart;ArrayList<String> ids=p.sections.part(part);
        LinearLayout top=row();top.setBaselineAligned(false);View back=backButton(this::returnToConcerts);
        top.addView(back,new LinearLayout.LayoutParams(dp(54),-2));
        weight(top,concertHeaderTitle(p.title));
        TextView overflow=quiet("⋮",()->programMenu(p));overflow.setPadding(0,dp(10),0,dp(10));
        top.addView(overflow,new LinearLayout.LayoutParams(dp(54),-2));full(body,top);
        gap(body,10);
        if(p.sections.count()>1){
            full(body,action(NavigationPlan.sectionLabel(part,ids.size())+"  ▾",false,()->backDialog("Отделения концерта").setSingleChoiceItems(partLabels(p),part,(d,i)->{d.dismiss();editingPart=i;pendingListAnchor=null;render();}).show()));gap(body,8);
        }
        full(body,action("＋ Добавить песни",false,()->pickSongs(p,part)));gap(body,10);
        LinearLayout list=col();ScrollView sc=new SectionListScroll(this,p.sections.count()>1,gesture->switchPart(p,part,gesture));sc.setFillViewport(true);sc.addView(list,new ScrollView.LayoutParams(-1,-2));body.addView(sc,new LinearLayout.LayoutParams(-1,0,1));programScroll=sc;activeListScroll=sc;fillProgramRows(p,part,list,sc);
        gap(body,10);full(body,sectionStartButton(p,part));
    }
    /** A normal tap starts the selected section; a horizontal swipe changes it. */
    private TextView sectionStartButton(Program p,int part){
        final int count=p.sections.count(), first=p.sections.firstIn(part);
        TextView play=action((count==1?"▶  ":"")+NavigationPlan.startLabel(count,part),true,()->{if(first>=0)startStage(first,part);});
        if(count==1){if(first<0){play.setEnabled(false);play.setAlpha(.45f);}return play;}
        // Equal reserved width at both edges keeps the label centred even at the boundaries.
        play.setCompoundDrawables(sectionArrow(true,part>0),null,sectionArrow(false,part<count-1),null);
        play.setCompoundDrawablePadding(dp(6));
        if(first<0)play.setTextColor(android.graphics.Color.argb(110,Color.red(INK),Color.green(INK),Color.blue(INK)));
        play.setContentDescription(NavigationPlan.startLabel(count,part)+(first<0?", нет песен":"")+", свайп влево или вправо для смены отделения");
        play.setOnTouchListener(new View.OnTouchListener(){
            float x,y;boolean moved,cancelled;
            final int slop=ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
            @Override public boolean onTouch(View v,MotionEvent e){
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        x=e.getRawX();y=e.getRawY();moved=false;cancelled=false;
                        v.setPressed(true);v.getParent().requestDisallowInterceptTouchEvent(true);return true;
                    case MotionEvent.ACTION_POINTER_DOWN:
                        cancelled=true;v.setPressed(false);return true;
                    case MotionEvent.ACTION_MOVE:
                        if(Math.abs(e.getRawX()-x)>slop||Math.abs(e.getRawY()-y)>slop){moved=true;v.setPressed(false);}return true;
                    case MotionEvent.ACTION_UP:
                        v.setPressed(false);v.getParent().requestDisallowInterceptTouchEvent(false);
                        if(cancelled)return true;
                        int gesture=SectionSwipe.classify(e.getRawX()-x,e.getRawY()-y,dp(48),slop,moved);
                        if(gesture==SectionSwipe.TAP){if(first>=0)v.performClick();}
                        else if(gesture==SectionSwipe.NEXT||gesture==SectionSwipe.PREVIOUS){
                            switchPart(p,part,gesture);
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        cancelled=true;v.setPressed(false);v.getParent().requestDisallowInterceptTouchEvent(false);return true;
                    default:return true;
                }
            }
        });
        return play;
    }
    private android.graphics.drawable.Drawable sectionArrow(boolean left,boolean visible){
        android.graphics.drawable.Drawable icon=new android.graphics.drawable.Drawable(){
            final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override public void draw(android.graphics.Canvas canvas){
                if(!visible)return;
                android.graphics.Rect r=getBounds();float cx=r.exactCenterX(),cy=r.exactCenterY(),w=r.width()*.34f,h=r.height()*.39f;
                android.graphics.Path shape=new android.graphics.Path();
                shape.moveTo(cx+(left?-w:w),cy);shape.lineTo(cx+(left?w:-w),cy-h);shape.lineTo(cx+(left?w:-w),cy+h);shape.close();
                paint.setColor(INK);canvas.drawPath(shape,paint);
            }
            @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}
            @Override public void setColorFilter(android.graphics.ColorFilter filter){paint.setColorFilter(filter);}
            @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
        };
        icon.setBounds(0,0,dp(20),dp(22));return icon;
    }
    private void restoreProgramPosition(ScrollView sc,LinearLayout content,int y){
        sc.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener(){
            @Override public void onGlobalLayout(){
                if(sc.getHeight()<=0)return;
                sc.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                sc.scrollTo(0,NavigationPlan.clampScroll(y,content.getHeight(),sc.getHeight()));
            }
        });
    }
    private void pickSongs(Program p,int part){ArrayList<String> ids=p.sections.part(part);if(songs.isEmpty()){toast("Сначала добавь песни в репертуар");return;}String[] names=new String[songs.size()];boolean[] checked=new boolean[songs.size()];for(int i=0;i<songs.size();i++){names[i]=songs.get(i).title;checked[i]=ids.contains(songs.get(i).id);}
        backDialog(p.sections.count()>1?NavigationPlan.sectionName(part):"Песни концерта").setMultiChoiceItems(names,checked,(d,i,b)->checked[i]=b).setNegativeButton("Отмена",null).setPositiveButton("Готово",(d,w)->{HashSet<String> selected=new HashSet<>();for(int i=0;i<songs.size();i++)if(checked[i])selected.add(songs.get(i).id);ids.removeIf(id->!selected.contains(id));for(int i=0;i<songs.size();i++)if(checked[i]&&!ids.contains(songs.get(i).id)){ids.add(songs.get(i).id);scrollProgramEnd=true;}save();render();}).show();}
    private void switchPart(Program p,int part,int gesture){
        if(!"program".equals(page)||program()!=p||editingPart!=part)return;
        int next=SectionSwipe.target(p.sections.count(),part,gesture);
        if(next!=part){editingPart=next;pendingListAnchor=null;render();}
    }
    private TextView dragGrip(String description){TextView grip=quiet("≡",()->{});grip.setTextSize(GRIP_SIZE);grip.setMinWidth(dp(54));grip.setMinHeight(dp(54));grip.setContentDescription(description);return grip;}
    private TextView rowNumber(int index,int total){TextView n=text((index+1)+".",19,FG,true);n.setSingleLine(true);int width=Math.max(dp(35),(int)Math.ceil(n.getPaint().measureText(total+"."))+dp(6));n.setLayoutParams(new LinearLayout.LayoutParams(width,-2));return n;}
    interface DragMove{void move(int destination);}
    private void bindDrag(TextView grip,LinearLayout item,LinearLayout list,ScrollView sc,int index,int size,DragMove move){
        grip.setOnTouchListener(new View.OnTouchListener(){
            float startY,fingerY;int startScroll,dest=index;
            boolean held=false,cancelled=false;
            final int[] listPos=new int[2],viewport=new int[2];
            float[] centers;int[] indexes;View[] rows,dividers;int lastGap=-1;
            private void prepareGeometry(){
                float[] c=new float[size];int[] ids=new int[size];rows=new View[size];dividers=new View[size];int count=0;
                for(int j=0;j<list.getChildCount()&&count<size;j++){View child=list.getChildAt(j);if(child.getTag() instanceof ListRow){
                    c[count]=(child.getTop()+child.getBottom())/2f;ids[count]=((ListRow)child.getTag()).index;rows[count]=child;
                    View next=j+1<list.getChildCount()?list.getChildAt(j+1):null;
                    if(next!=null&&!(next.getTag() instanceof ListRow))dividers[count]=next;count++;
                }}
                centers=Arrays.copyOf(c,count);indexes=Arrays.copyOf(ids,count);
            }
            private void position(){
                item.setTranslationY(DragPlan.translation(startY,fingerY,startScroll,sc.getScrollY()));
                list.getLocationOnScreen(listPos);float y=fingerY-listPos[1];
                if(centers!=null)dest=DragPlan.destination(y,centers,indexes,index);
                if(lastGap!=dest){
                    lastGap=dest;float stride=item.getHeight()+dp(1);
                    for(int i=0;i<indexes.length;i++)if(rows[i]!=item){
                        float shift=DragPlan.shift(index,dest,indexes[i],stride);
                        rows[i].animate().translationY(shift).setDuration(100).start();
                        if(dividers[i]!=null)dividers[i].animate().translationY(shift).setDuration(100).start();
                    }
                }
            }
            final Runnable tick=new Runnable(){public void run(){
                if(!held||cancelled||!item.isAttachedToWindow())return;
                sc.getLocationOnScreen(viewport);
                int step=DragPlan.scrollStep(fingerY-viewport[1],sc.getHeight(),dp(64),dp(16));
                if(step!=0)sc.scrollBy(0,step);
                position();sc.postOnAnimation(this);
            }};
            public boolean onTouch(View v,MotionEvent e){switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    sc.removeCallbacks(tick);startY=fingerY=e.getRawY();startScroll=sc.getScrollY();dest=index;lastGap=-1;cancelled=false;held=true;draggingRow=true;prepareGeometry();
                    v.getParent().requestDisallowInterceptTouchEvent(true);item.setBackground(bg(DRAG,10));item.setElevation(dp(12));sc.postOnAnimation(tick);return true;
                case MotionEvent.ACTION_POINTER_DOWN:cancelled=true;sc.removeCallbacks(tick);return true;
                case MotionEvent.ACTION_MOVE:if(!cancelled){fingerY=e.getRawY();position();}return true;
                case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
                    if(!cancelled&&e.getActionMasked()==MotionEvent.ACTION_UP){fingerY=e.getRawY();position();}
                    held=false;sc.removeCallbacks(tick);
                    if(rows!=null)for(int i=0;i<indexes.length;i++){rows[i].animate().cancel();rows[i].setTranslationY(0);if(dividers[i]!=null){dividers[i].animate().cancel();dividers[i].setTranslationY(0);}}
                    item.setTranslationY(0);item.setElevation(0);item.setBackgroundColor(Color.TRANSPARENT);draggingRow=false;
                    if(v.getParent()!=null)v.getParent().requestDisallowInterceptTouchEvent(false);
                    if(!cancelled&&e.getActionMasked()==MotionEvent.ACTION_UP&&dest!=index&&dest>=0&&dest<size)move.move(dest);
                    retryWhenSafe();return true;
            }return true;}
        });
    }
    private void fillProgramRows(Program p,int part,LinearLayout list,ScrollView sc){ArrayList<String> ids=p.sections.part(part);list.removeAllViews();if(ids.isEmpty())return;
        HashMap<String,Integer> occurrences=new HashMap<>();
        for(int i=0;i<ids.size();i++){final int index=i;Song s=song(ids.get(i));if(s==null)continue;int occurrence=occurrences.getOrDefault(s.id,0);occurrences.put(s.id,occurrence+1);LinearLayout item=row();item.setTag(new ListRow(s.id+"#"+occurrence,index));item.setPadding(0,dp(5),0,dp(5));
            TextView grip=dragGrip("Перетащить песню "+s.title);item.addView(grip);
            TextView n=rowNumber(i,ids.size());item.addView(n);TextView t=text(s.title,17,FG,true);t.setPadding(0,dp(10),0,dp(10));weight(item,t);
            Runnable play=()->startStage(p.sections.flatIndex(part,index),StageNavigation.ALL_SECTIONS);n.setOnClickListener(v->play.run());t.setOnClickListener(v->play.run());
            item.addView(quiet("⋮",()->concertSongMenu(p,part,index,s,sc)));full(list,item);line(list);
            bindDrag(grip,item,list,sc,index,ids.size(),dest->{if(!ListOrder.move(ids,index,dest))return;save();int oldY=sc.getScrollY();fillProgramRows(p,part,list,sc);restoreProgramPosition(sc,list,oldY);});
        }
    }
    private void concertSongMenu(Program p,int part,int index,Song s,ScrollView sc){
        ConcertSongAction[] actions=ConcertSongAction.forSections(p.sections.count());
        String[] labels=new String[actions.length];
        for(int i=0;i<actions.length;i++)labels[i]=actions[i].label;
        songOptions(s,"",labels,(d,which)->{
            switch(actions[which]){
                case EDIT:editSong(s,null);break;
                case REMOVE:p.sections.part(part).remove(index);save();render();break;
                case MOVE:moveSongToPart(p,part,index,sc);break;
            }
        });
    }
    private void moveSongToPart(Program p,int source,int index,ScrollView sc){
        backDialog("Перенести песню").setItems(partLabels(p),(d,i)->{if(i==source)return;p.sections.move(source,index,i);save();render();}).show();
    }
    private void rememberStageReturn(){if(!"stage".equals(page)){cancelVisibleToast();stageReturnPage=NavigationPlan.stageReturn(page);stageReturnAnchor=currentAnchor();}}
    private void restoreRepertoireStage(String selected){
        stageRepertoire.clear();for(Song item:visibleSongs(orderedSongs()))stageRepertoire.add(item.id);
        int index=RepertoireNavigation.index(stageRepertoire,selected);
        if(index<0&&song(selected)!=null){stageRepertoire.clear();for(Song item:orderedSongs())stageRepertoire.add(item.id);index=RepertoireNavigation.index(stageRepertoire,selected);}
        stageIndex=index;standaloneSong=selected;
    }
    private void startStandalone(Song s){if(s==null)return;rememberStageReturn();restoreRepertoireStage(s.id);stageSection=StageNavigation.ALL_SECTIONS;page="stage";render();}
    private void startStage(int i,int scope){if(!hasConcertStage())return;rememberStageReturn();standaloneSong="";stageRepertoire.clear();stageSection=StageNavigation.restoredScope(program().sections,scope,i);stageIndex=StageNavigation.clamp(program().sections,stageSection,i);page="stage";render();}
    private int immersiveFlags(){return View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|systemBarAppearance();}
    private void immersive(){getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);getWindow().getDecorView().setSystemUiVisibility(immersiveFlags());}
    private int stageSide(){return dp(autoFit?8:20);}
    private StageViewportPlan.Edge stageEdges(){return stageEdges(getWindow().getDecorView().getRootWindowInsets());}
    private StageViewportPlan.Edge stageEdges(WindowInsets insets){
        int left=0,right=0,cutout=0;
        boolean known=Build.VERSION.SDK_INT>=31&&insets!=null;
        if(Build.VERSION.SDK_INT>=28&&insets!=null&&insets.getDisplayCutout()!=null)
            cutout=insets.getDisplayCutout().getSafeInsetBottom();
        if(known){
            RoundedCorner l=insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT);
            RoundedCorner r=insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT);
            if(l!=null)left=l.getRadius();if(r!=null)right=r.getRadius();
        }
        return StageViewportPlan.edges(dp(autoFit?2:4),dp(16),known,left,right,cutout,stageSide(),dp(2));
    }
    private StageHeaderView newStageHeader(){return new StageHeaderView(this,stageSide(),dp(2),dp(2));}
    private void configureStageHeader(StageHeaderView lead,Song s){
        LinearLayout left=row();left.setBaselineAligned(false);
        left.addView(backButton(this::onBackPressed,true),new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView title=null;
        if(showTitle){
            title=text(s.title,StageViewportPlan.titleSize(autoFit,fontSize),stagePalette().foreground,true);
            title.setIncludeFontPadding(false);title.setSingleLine(false);
            title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);
            title.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
            title.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
            title.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.TOP);
        }
        TextView settings=text("⋮",OVERFLOW_MENU_SIZE,stagePalette().muted,true);settings.setGravity(Gravity.CENTER);
        settings.setIncludeFontPadding(false);settings.setMinWidth(dp(48));settings.setMinHeight(dp(48));
        settings.setContentDescription("Меню сцены");settings.setOnClickListener(v->stageMenu());
        lead.content(left,title,settings);
    }
    private void fillStageHeader(StageHeaderView lead,int index){
        Song s=stageSongAt(index);if(s!=null)configureStageHeader(lead,s);
    }
    private int stageHeaderOverlap(StageHeaderView lead){return lead.compactOverlap(dp(10),dp(2),dp(52));}
    private int stageHeaderHeight(StageHeaderView lead,int width){return measuredHeight(lead,width)-stageHeaderOverlap(lead);}
    private LinearLayout footer(String nextLabel,Program p,int index,Song song,StageViewportPlan.Edge edge){
        LinearLayout foot=col();
        // Retain the separate, optional next-song display exactly as before.
        if(nextLabel!=null){
            LinearLayout next=col();next.setPadding(0,dp(5),0,0);
            TextView f=text(nextLabel,13,stagePalette().muted,false);f.setGravity(Gravity.CENTER);f.setMaxLines(2);f.setEllipsize(TextUtils.TruncateAt.END);full(next,f);full(foot,next);
        }
        String position=p==null?null:StageViewportPlan.positionLabel(p.sections.partAt(index),p.sections.numberInPart(index));
        String compact=p==null?null:p.sections.positionLabel(index);
        String note=song==null?null:song.stageNote;
        full(foot,new StageInfoView(this,position,compact,note,stagePalette().muted,stagePalette().note,edge,dp(2),dp(24),dp(18),dp(8)));
        return foot;
    }
    private LinearLayout makeStageFooter(int index){
        Program p=repertoireStage()?null:program();boolean sections=p!=null&&p.sections.count()>1;
        String value=null;
        if(showNext){
            int nextIndex=stageStep(index,1);boolean more=nextIndex>=0&&nextIndex!=index;
            Song nextSong=more?stageSongAt(nextIndex):null;more=nextSong!=null;
            if(repertoireStage())value=more?"Следующая: "+nextSong.title:"Конец списка песен";
            else if(more){
                boolean nextPart=p.sections.partAt(nextIndex)!=p.sections.partAt(index);
                value=(nextPart?partName(p.sections.partAt(nextIndex))+" · ":"Следующая: ")+p.sections.numberInPart(nextIndex)+". "+nextSong.title;
            }else value=stageSection!=StageNavigation.ALL_SECTIONS&&sections?"Конец отделения":"Конец концерта";
        }
        return footer(value,p,index,stageSongAt(index),stageEdge);
    }
    private void updateStageFooter(int index){stageFoot.removeAllViews();stageFoot.addView(makeStageFooter(index),new FrameLayout.LayoutParams(-1,-2));}
    private void clearStageShell(){
        if(stageRoot==null)return;
        cancelStageTurn();if(stageTurn!=null)stageTurn.dropBuffers();stageTurn=null;
        gestureStage=false;gestureConsumed=false;stageGestureDirection=0;
        stageGeneration++;stageNavigationTicket++;stageWarmTicket++;stagePendingIndex=-1;stageCurrentKey=null;
        stagePages.cancelQueued();stageRoot=null;stageHeader=null;stageFoot=null;stageEdge=null;stageScroll=null;stageLyrics=null;stageLoading=null;
    }
    private void renderStage(){
        if(!repertoireStage()&&program()!=null){
            Program p=program();stageSection=StageNavigation.restoredScope(p.sections,stageSection,stageIndex);stageIndex=StageNavigation.clamp(p.sections,stageSection,stageIndex);
        }
        if(stageSong()==null){exitStage();return;}
        stageWarmTicket++;stagePages.cancelQueued();clearStageShell();applyUiTheme();immersive();
        StageColumn stageColumn=new StageColumn(this,dp(10),dp(2),dp(52));
        stageRoot=stageColumn;root=stageRoot;root.setBackgroundColor(stagePalette().background);
        stageEdge=stageEdges();
        final LinearLayout insetRoot=stageRoot;
        insetRoot.setOnApplyWindowInsetsListener((v,insets)->{
            StageViewportPlan.Edge edge=stageEdges(insets);
            if(v==stageRoot&&!edge.same(stageEdge)){cancelStageTurn();stageEdge=edge;if(stageFoot!=null)updateStageFooter(stageIndex);}
            return v.onApplyWindowInsets(insets);
        });
        stageHeader=newStageHeader();fillStageHeader(stageHeader,stageIndex);full(root,stageHeader);
        FrameLayout viewport=new FrameLayout(this);
        stageScroll=new ScrollView(this);stageScroll.setFillViewport(false);stageScroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);stageScroll.setVerticalScrollBarEnabled(false);
        stageLyrics=new StageLyricsView(this);stageScroll.addView(stageLyrics,new ScrollView.LayoutParams(-1,-2));
        viewport.addView(stageScroll,new FrameLayout.LayoutParams(-1,-1));
        stageLoading=text("Подготовка текста…",14,stagePalette().muted,false);stageLoading.setGravity(Gravity.CENTER);
        viewport.addView(stageLoading,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
        stageLoading.setOnClickListener(v->{stageCurrentKey=null;requestCurrentStagePage();});
        LinearLayout.LayoutParams viewportParams=new LinearLayout.LayoutParams(-1,0,1);
        viewportParams.setMargins(stageSide(),0,stageSide(),0);root.addView(viewport,viewportParams);
        stageFoot=new FrameLayout(this);updateStageFooter(stageIndex);
        LinearLayout.LayoutParams footerParams=new LinearLayout.LayoutParams(-1,-2);
        footerParams.setMargins(stageSide(),0,stageSide(),0);root.addView(stageFoot,footerParams);
        stageColumn.compact(stageHeader,viewport,stageFoot);
        final ScrollView sc=stageScroll;
        sc.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(sc==stageScroll&&(r-l!=or-ol||b-t!=ob-ot))requestCurrentStagePage();
        });
        installCrossingSurface();insetRoot.requestApplyInsets();updateSyncBanner();sc.post(()->{if(sc==stageScroll)requestCurrentStagePage();});
    }
    private StagePageKey stageKey(int index,boolean actual){
        if(stageRoot==null||stageScroll==null)return null;
        Song s=stageSongAt(index);if(s==null)return null;
        int w=stageScroll.getWidth(),h=stageScroll.getHeight();
        if(!actual&&w>0&&h>0){
            StageHeaderView lead=newStageHeader();configureStageHeader(lead,s);
            h+=stageHeader.getHeight()-stageHeaderOverlap(stageHeader)-stageHeaderHeight(lead,stageRoot.getWidth());
            h+=stageFoot.getHeight()-measuredHeight(makeStageFooter(index),w);
        }
        return keyForSong(s,w,h);
    }
    private StagePageKey keyForSong(Song s,int w,int h){
        if(s==null||w<=0||h<=0)return null;
        android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
        int min=Math.max(1,Math.round(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,FONT_MIN,dm)));
        int max=Math.max(min,Math.round(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,FONT_MAX,dm)));
        float manual=android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,fontSize,dm);
        return new StagePageKey(s.id,s.text,stageFontFamily,autoFit,stageFontBold,stageFontItalic,w,h,min,max,manual,lineSpacing,dm.density,stagePalette().foreground,0,dp(autoFit?2:20));
    }
    private static int measuredHeight(View view,int width){
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        return view.getMeasuredHeight();
    }
    private void scheduleOffstageWarmup(){
        if(!"repertoire".equals(page)&&!"program".equals(page))return;
        final long ticket=++stageWarmTicket;
        stagePages.cancelWarmups();
        foregroundHandler.postDelayed(()->{
            if(ticket!=stageWarmTicket||"stage".equals(page)||isDestroyed()||isFinishing()||isInMultiWindowMode())return;
            android.util.DisplayMetrics real=new android.util.DisplayMetrics();
            getWindowManager().getDefaultDisplay().getRealMetrics(real);
            int w=real.widthPixels-2*stageSide(),h=real.heightPixels;
            StageViewportPlan.Edge warmEdge=stageEdges();
            if(w<=0||h<=0)return;
            Program p="program".equals(page)?program():null;
            ArrayList<Song> list=p==null?visibleSongs(orderedSongs()):new ArrayList<>();
            if(p!=null)for(String id:p.sections.flat())list.add(song(id));
            if(list.isEmpty())return;
            int first=p==null?0:Math.max(0,p.sections.offset(p.sections.clamp(editingPart)));
            int count=Math.min(list.size(),p==null?24:48);
            Typeface face=currentStageTypeface();
            Runnable batch=new Runnable(){int prepared=0;public void run(){
                if(ticket!=stageWarmTicket||"stage".equals(page)||isDestroyed()||isFinishing())return;
                for(int n=0;n<4&&prepared<count;n++,prepared++){
                    int index=(first+prepared)%list.size();Song current=list.get(index);if(current==null)continue;
                    Song next=index+1<list.size()?list.get(index+1):null;
                    StageHeaderView lead=newStageHeader();configureStageHeader(lead,current);
                    String label=null;
                    if(showNext)label=p==null?(next==null?"Конец списка песен":"Следующая: "+next.title):
                        (next==null?"Конец концерта":(p.sections.partAt(index)!=p.sections.partAt(index+1)?partName(p.sections.partAt(index+1))+" · ":"Следующая: ")+p.sections.numberInPart(index+1)+". "+next.title);
                    StagePageKey key=keyForSong(current,w,h-stageHeaderHeight(lead,real.widthPixels)-measuredHeight(footer(label,p,index,current,warmEdge),w));
                    if(key!=null)stagePages.prepare(key,face,false,null);
                }
                if(prepared<count)foregroundHandler.postDelayed(this,32);
            }};
            batch.run();
        },180);
    }
    private Typeface currentStageTypeface(){return stageTypeface(stageFontFamily,stageFontBold,stageFontItalic);}
    private void showPreparedPage(StagePage prepared){
        if(prepared==null||stageLyrics==null)return;
        stageLyrics.present(prepared);stageLoading.setVisibility(View.GONE);
        stageScroll.setVerticalScrollBarEnabled(autoFit&&!prepared.fits);
        stageScroll.scrollTo(0,0);
    }
    private void requestCurrentStagePage(){
        if(!"stage".equals(page)||stageRoot==null)return;
        StagePageKey key=stageKey(stageIndex,true);
        if(key==null||key.equals(stageCurrentKey))return;
        cancelStageTurn();
        stageCurrentKey=key;stagePendingIndex=-1;stageNavigationTicket++;stageWarmTicket++;stagePages.cancelWarmups();
        final long ticket=++stageGeneration;
        StagePage ready=stagePages.get(key);
        if(ready!=null)showPreparedPage(ready);
        else{
            stageLyrics.present(null);stageLoading.setText("Подготовка текста…");stageLoading.setVisibility(View.VISIBLE);
            stagePages.prepare(key,currentStageTypeface(),true,prepared->{
                if(ticket!=stageGeneration||stageRoot==null||!key.equals(stageCurrentKey))return;
                if(prepared==null){stageLoading.setText("Не удалось подготовить текст. Нажмите для повтора.");return;}
                showPreparedPage(prepared);
            });
        }
        warmStagePages();
    }
    private void warmStagePages(){
        if(stageRoot==null)return;
        final long ticket=++stageWarmTicket;
        LinkedHashSet<Integer> nearby=new LinkedHashSet<>();int before=stageIndex,after=stageIndex;
        // Limit the active window to the cache capacity. On advancing the window
        // follows the musician; small concerts and the ordinary repertoire fit fully.
        for(int i=0;i<90;i++){
            int next=stageStep(after,1),prev=stageStep(before,-1);boolean more=false;
            if(next>=0&&next!=after){nearby.add(next);after=next;more=true;}
            if(prev>=0&&prev!=before){nearby.add(prev);before=prev;more=true;}
            if(!more||nearby.size()>=90)break;
        }
        Iterator<Integer> queue=nearby.iterator();Typeface face=currentStageTypeface();
        Runnable batch=new Runnable(){public void run(){
            if(ticket!=stageWarmTicket||stageRoot==null||!"stage".equals(page)||isDestroyed())return;
            for(int i=0;i<6&&queue.hasNext();i++){
                StagePageKey key=stageKey(queue.next(),false);if(key!=null)stagePages.prepare(key,face,false,null);
            }
            if(queue.hasNext())foregroundHandler.postDelayed(this,24);
        }};
        batch.run();
    }
    private void showStageIndex(int index,StagePage prepared){
        if(stageRoot==null||stageSongAt(index)==null)return;
        stagePendingIndex=-1;stageIndex=index;
        if(repertoireStage())standaloneSong=stageRepertoire.get(index);
        stageCurrentKey=prepared.key;
        stageNavigationTicket++;
        fillStageHeader(stageHeader,index);updateStageFooter(index);showPreparedPage(prepared);
        // Current page, header and footer change together, without rebuilding the Activity.
        final ScrollView sc=stageScroll;
        sc.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener(){
            public void onGlobalLayout(){
                if(sc.getViewTreeObserver().isAlive())sc.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                if(sc==stageScroll&&stageIndex==index)requestCurrentStagePage();
            }
        });
        warmStagePages();
    }
    private void requestStageIndex(int index){
        if(stageRoot==null||index<0||stageSongAt(index)==null)return;
        if(index==stageIndex){stagePendingIndex=-1;stageNavigationTicket++;return;}
        StagePageKey key=stageKey(index,false);
        if(key==null)return;
        stagePendingIndex=index;long ticket=++stageNavigationTicket;
        StagePage ready=stagePages.get(key);
        if(ready!=null){showStageIndex(index,ready);return;}
        // Keep the entire current page visible until the target is completely prepared.
        stagePages.prepare(key,currentStageTypeface(),true,prepared->{
            if(ticket!=stageNavigationTicket||stagePendingIndex!=index||stageRoot==null)return;
            if(prepared==null){stagePendingIndex=-1;return;}
            StagePageKey now=stageKey(index,false);
            if(!key.equals(now)){requestStageIndex(index);return;}
            showStageIndex(index,prepared);
        });
    }
    @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(level==android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW||level==android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL||level>=android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND){finishStageTurnNow();if(stageTurn!=null)stageTurn.dropBuffers();stagePages.trimMemory();}}
    private void editStageText(){Song s=stageSong();if(s!=null)openLyricEditor(s,this::stageMenu,true);}
    private void stageMenu(){finishStageTurnNow();Song current=stageSong();if(current==null)return;
        stageNavigationTicket++;stagePendingIndex=-1;
        final boolean fromList=repertoireStage();
        final Program viewedProgram=fromList?null:program();final int viewedIndex=stageIndex;
        songOptions(current,showTitle?"":current.title,new String[]{"Редактировать текст","Настройки сцены",fromList?"Добавить в концерт":"Убрать из концерта"},(d,i)->{
            if(i==0)editStageText();else if(i==1)settingsDialog(true);
            else if(fromList)addToProgram(current);else removeStageOccurrence(viewedProgram,viewedIndex,current);
        });
    }
    private void removeStageOccurrence(Program p,int index,Song current){
        if(!"stage".equals(page)||repertoireStage()||p==null||p!=program()||index<0||index>=p.sections.total()||!current.id.equals(p.sections.songAt(index)))return;
        int part=p.sections.partAt(index),row=index-p.sections.offset(part);
        ArrayList<String> ids=p.sections.part(part);String removed=ids.remove(row);
        if(!save()){ids.add(row,removed);return;}
        stageIndex=StageNavigation.afterRemoval(p.sections,stageSection,index);
        if(stageIndex<0){editingPart=part;exitStage();}else renderStage();
    }
    private void exitStage(){page=NavigationPlan.stageReturn(stageReturnPage);standaloneSong="";stageRepertoire.clear();stageSection=StageNavigation.ALL_SECTIONS;if("program".equals(page)&&program()==null)page="programs";nextListAnchor=stageReturnAnchor;stageReturnAnchor=null;render();retryWhenSafe();
        if(!deferredStageMessage.isEmpty()){String message=deferredStageMessage;deferredStageMessage="";toast(message);}
        foregroundHandler.post(()->{if("stage".equals(page))return;maybeChooseInitialCloud();maybeDocumentIssue(false);});}
    /** Use the real stage geometry and cached text for a detached neighbor snapshot.
     * The live screen, original scroll position, and page cache are not changed. */
    private View stageTurnTarget(int index,StagePage prepared){
        int w=stageRoot.getWidth(),h=stageRoot.getHeight();
        StageColumn target=new StageColumn(this,dp(10),dp(2),dp(52));
        target.setBackgroundColor(stagePalette().background);
        StageHeaderView lead=newStageHeader();fillStageHeader(lead,index);full(target,lead);
        FrameLayout viewport=new FrameLayout(this);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);scroll.setVerticalScrollBarEnabled(false);
        StageLyricsView lyrics=new StageLyricsView(this);lyrics.present(prepared);
        scroll.addView(lyrics,new ScrollView.LayoutParams(-1,-2));viewport.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,0,1);vp.setMargins(stageSide(),0,stageSide(),0);target.addView(viewport,vp);
        FrameLayout foot=new FrameLayout(this);foot.addView(makeStageFooter(index),new FrameLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.setMargins(stageSide(),0,stageSide(),0);target.addView(foot,fp);
        target.compact(lead,viewport,foot);
        target.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        target.layout(0,0,w,h);
        return scroll.getWidth()==prepared.key.width&&scroll.getHeight()==prepared.key.height?target:null;
    }
    private void cancelStageTurn(){
        stageTurnPage=null;stageTurnIndex=-1;stageTurnDirection=0;stageTurnCommitted=false;
        if(stageTurn!=null&&stageTurn.active())stageTurn.cancel();
    }
    private boolean beginStageTurn(int direction){
        cancelStageTurn();
        if(stageTurn==null||stageRoot==null||stagePendingIndex>=0||stageLyrics==null||stageScroll==null)return false;
        if(stageRoot.isLayoutRequested()||stageHeader.isLayoutRequested()||stageFoot.isLayoutRequested()||stageScroll.isLayoutRequested())return false;
        int next=stageStep(stageIndex,direction);
        if(next<0||next==stageIndex||stageSongAt(next)==null)return false;
        StagePage shown=stageLyrics.current();StagePageKey live=stageKey(stageIndex,true);
        if(shown==null||live==null||!shown.key.equals(live)||stageLoading.getVisibility()!=View.GONE)return false;
        StagePageKey key=stageKey(next,false);if(key==null)return false;
        StagePage ready=stagePages.get(key);if(ready==null)return false; // original async navigation is the fallback
        try{
            View target=stageTurnTarget(next,ready);
            if(target==null||!stageTurn.start(stageRoot,target,direction,stageLight))return false;
        }catch(RuntimeException|OutOfMemoryError unavailable){stageTurn.dropBuffers();return false;}
        stageTurnPage=ready;stageTurnIndex=next;stageTurnDirection=direction;return true;
    }
    private void finishStageTurnNow(){
        if(stageTurnPage==null)return;
        boolean commit=stageTurnCommitted;int index=stageTurnIndex;StagePage ready=stageTurnPage;
        cancelStageTurn();
        if(!commit||stageRoot==null||!"stage".equals(page)||stageSongAt(index)==null)return;
        StagePageKey now=stageKey(index,false);
        if(ready.key.equals(now))showStageIndex(index,ready);else requestStageIndex(index);
    }
    private void settleStageTurn(boolean commit){
        if(stageTurnPage==null||stageTurn==null)return;
        stageTurnCommitted=commit;stageTurn.settle(commit,this::finishStageTurnNow);
    }
    private void moveStageTurn(float x){
        if(Math.abs(x)<dp(8)){
            if(stageTurnPage!=null)stageTurn.progress(0);return;
        }
        int direction=x<0?1:-1;
        if(direction!=stageGestureDirection){
            stageGestureDirection=direction;beginStageTurn(direction);
        }
        if(stageTurnPage!=null&&stageTurnDirection==direction)stageTurn.progress(StageTurnPlan.progress(x,direction,stageRoot.getWidth()));
    }
    private void advance(int direction){
        if(!hasStage())return;
        finishStageTurnNow();
        int from=stagePendingIndex>=0?stagePendingIndex:stageIndex;
        int next=stageStep(from,direction);if(next<0||next==from)return;
        if(stagePendingIndex<0&&beginStageTurn(direction)){settleStageTurn(true);return;}
        requestStageIndex(next);
    }
    private void stageSwipe(int direction){
        if(stageTurnPage!=null&&stageTurnDirection==direction){settleStageTurn(true);return;}
        cancelStageTurn();
        // An unavailable snapshot is not retried on release: use the original
        // prepared-page navigation, including its pending-index behavior.
        int from=stagePendingIndex>=0?stagePendingIndex:stageIndex;
        int next=stageStep(from,direction);if(next>=0&&next!=from)requestStageIndex(next);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        if(exiting&&exitUpdateChosen)return true;
        if(!"stage".equals(page))return super.dispatchTouchEvent(e);
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){finishStageTurnNow();downX=e.getX();downY=e.getY();gestureStage=true;gestureConsumed=false;stageGestureDirection=0;return super.dispatchTouchEvent(e);}
        if(action==MotionEvent.ACTION_POINTER_DOWN){gestureStage=false;if(gestureConsumed){cancelStageTurn();return true;}return super.dispatchTouchEvent(e);}
        float x=e.getX()-downX,y=e.getY()-downY;
        if(action==MotionEvent.ACTION_MOVE&&gestureStage){
            if(gestureConsumed){moveStageTurn(x);return true;}
            if(Math.abs(y)>dp(18)&&Math.abs(y)>Math.abs(x)*1.25f)gestureStage=false;
            else if(Math.abs(x)>dp(22)&&Math.abs(x)>Math.abs(y)*1.4f){
                gestureConsumed=true;MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();
                moveStageTurn(x);return true;
            }
        }
        if(action==MotionEvent.ACTION_UP&&gestureStage&&(gestureConsumed||Math.abs(x)>dp(56)&&Math.abs(x)>Math.abs(y)*1.4f)){
            if(!gestureConsumed){MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();}
            gestureStage=false;gestureConsumed=false;
            if(StageTurnPlan.commits(x,y,dp(56))){moveStageTurn(x);stageSwipe(x<0?1:-1);}
            else settleStageTurn(false);
            stageGestureDirection=0;return true;
        }
        if(gestureConsumed){
            if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP){cancelStageTurn();gestureConsumed=false;gestureStage=false;stageGestureDirection=0;}
            return true;
        }
        if(action==MotionEvent.ACTION_CANCEL){gestureStage=false;stageGestureDirection=0;}
        return super.dispatchTouchEvent(e);
    }
    @Override public boolean onKeyDown(int code,KeyEvent e){if(page.equals("stage")){if(code==KeyEvent.KEYCODE_DPAD_RIGHT||code==KeyEvent.KEYCODE_PAGE_DOWN||code==KeyEvent.KEYCODE_MEDIA_NEXT){advance(1);return true;}if(code==KeyEvent.KEYCODE_DPAD_LEFT||code==KeyEvent.KEYCODE_PAGE_UP||code==KeyEvent.KEYCODE_MEDIA_PREVIOUS){advance(-1);return true;}}return super.onKeyDown(code,e);}
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);if(!focused)return;
        if("stage".equals(page)){immersive();if(CloudSync.visual().manual){maybeDocumentIssue(false);}}
        else{
            startLaunchSync();retryWhenSafe();maybeDocumentIssue(false);maybeChooseInitialCloud();
        }
    }
    @Override public void onBackPressed(){
        if(exiting&&exitUpdateChosen)return;
        if("stage".equals(page)){exitStage();return;}
        if("program".equals(page)){returnToConcerts();return;}
        String target=NavigationPlan.back(page,stageReturnPage);
        if(target!=null){page=target;render();}else{exitWithSync();}
    }
    private void openSyncStatus(){
        if(CloudSync.active())return;
        if(CloudSync.docIssue!=null)maybeDocumentIssue(true);
        else if(!CloudSync.conflicts.isEmpty())showCloudConflict();
        else manualSync();
    }
    private void updateSyncBanner(){
        if(crossingView==null)return;
        boolean online=CloudAccess.online(this),active=online&&CloudSync.active(),connected=CloudSync.connected(this);
        SyncVisualPlan.Snapshot visual=CloudSync.visual();
        boolean stage="stage".equals(page),searching=visual.searchingFolder();
        boolean exitAnimation=exiting&&exitUpdateChosen;
        crossingView.update(visual,stageLight,online&&connected&&CloudUiPlan.showExchange(stage,visual.manual,searching,exitAnimation),exitAnimation);
        if(stage||syncBanner==null||syncSpinner==null)return;
        boolean decision=CloudSync.docIssue!=null||!CloudSync.conflicts.isEmpty();
        boolean show=!exitAnimation&&online&&connected&&(active?(CloudUiPlan.showSearch(active,searching,exitAnimation)||!crossingView.usable()):decision||!CloudSync.error(this).isEmpty()&&(searching||!crossingView.usable()));
        syncStrip.setVisibility(show?View.VISIBLE:View.GONE);
        syncSpinner.setVisibility(show&&CloudUiPlan.showSearch(active,searching,exitAnimation)?View.VISIBLE:View.GONE);
        if(show)syncBanner.setText(active?CloudSync.userStatus(this):decision?"Требуется решение · Открыть":CloudSync.error(this)+" · Повторить");
    }
    private void finishExit(){
        if(exitFinished)return;exitFinished=true;exiting=false;exitUpdateChosen=false;
        if(exitDialog!=null)exitDialog.dismiss();finishAndRemoveTask();
    }
    private void finishExitLocal(){
        if(exitFinished)return;
        // A failed or interrupted update is not a successful exchange. Keep the local data,
        // defer further cloud work to the next launch, and do not reopen the choice dialog.
        CloudSync.skipExitUpdate(this);
        Toast.makeText(this,"Облачная копия не обновлена. Локальные данные сохранены.",Toast.LENGTH_SHORT).show();
        finishExit();
    }
    private void exitWithSync(){
        if(exiting)return;
        if(!songDrafts.isEmpty()){
            backDialog("Несохранённые изменения").setMessage("Есть несохранённый текст песни. Вернуться к редактированию или выйти без сохранения?")
                .setNegativeButton("Вернуться",null).setPositiveButton("Выйти без сохранения",(d,w)->{songDrafts.clear();exitWithSync();}).show();return;
        }
        if(!CloudAccess.online(this)||!CloudSync.connected(this)||!CloudSync.needsExitSync(this)){finishExit();return;}
        exiting=true;exitUpdateChosen=false;exitVisualFinishing=false;exitApplyRetried=false;
        LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(16));
        full(c,text("Обновить облачную копию перед выходом?",16,FG,false));gap(c,10);
        full(c,action("Обновить облачную копию",true,()->{
            exitUpdateChosen=true;
            if(exitDialog!=null)exitDialog.dismiss();
            CloudSync.resumeExchange(this);CloudSync.scheduleExit(this);CloudSync.request(this,0);
            updateSyncBanner();updateExitUi();
        }));gap(c,8);
        full(c,action("Не обновлять",false,()->{CloudSync.skipExitUpdate(this);finishExit();}));
        exitDialog=backDialog("Выход").setView(c).create();
        exitDialog.setOnDismissListener(d->{exitDialog=null;if(!exitUpdateChosen){exiting=false;exitVisualFinishing=false;}});
        exitDialog.show();
    }
    private void updateExitUi(){
        if(!exiting||!exitUpdateChosen||exitFinished||exitVisualFinishing)return;
        String status=CloudSync.status(this);
        boolean active=CloudSync.active();
        boolean confirmed=!active&&status.startsWith("Синхронизировано ")&&!CloudSync.needsExitSync(this);
        boolean decision=CloudSync.docIssue!=null||!CloudSync.conflicts.isEmpty();
        switch(ExitPresentationPlan.next(CloudAccess.online(this),active,confirmed,CloudSync.needsSafeApply(),decision,!active&&!exitApplyRetried&&cloudCanApply())){
            case WAIT:return;
            case COMPLETE:
                exitVisualFinishing=true;
                if(crossingView!=null&&crossingView.usable())crossingView.afterComplete(this::finishExit);else finishExit();
                // If Android pauses drawing (e.g. screen turns off), completion still closes.
                foregroundHandler.postDelayed(()->{if(exiting&&exitUpdateChosen&&exitVisualFinishing)finishExit();},2500);
                return;
            case RETRY_SAFE:
                exitApplyRetried=true;CloudSync.request(this,0);return;
            case CLOSE_LOCAL:finishExitLocal();return;
        }
    }
    private void menu(){
        String[] items={"Синхронизировать","Добавить песню","Добавить концерт","Сохранить резервную копию","Восстановить резервную копию","Настройки синхронизации","Настройки приложения","Корзина","О приложении"};
        Runnable[] actions={this::manualSync,this::addSongMenu,this::addConcertMenu,this::chooseExport,this::chooseRestore,this::showCloud,()->settingsDialog(false),this::showTrash,
            ()->backDialog("Мой концерт 2.2.1").setMessage("Автор проекта: Сергей Цысс.\n\nПриложение для концертных программ. Приложение хранит локальную копию и при подключении синхронизирует её с облаком. Для переноса также доступна резервная копия.").setPositiveButton("OK",null).show()};
        if(!CloudAccess.online(this)){
            ArrayList<String> local=new ArrayList<>();ArrayList<Runnable> handlers=new ArrayList<>();
            for(int i=0;i<items.length;i++){if("Синхронизировать".equals(items[i])||"Настройки синхронизации".equals(items[i]))continue;local.add(items[i]);handlers.add(actions[i]);}
            backDialog("").setItems(local.toArray(new String[0]),(d,i)->handlers.get(i).run()).show();
        }else backDialog("").setItems(items,(d,i)->actions[i].run()).show();
    }
    private void addSongMenu(){songOptions(null,"Добавить песню",new String[]{"Написать песню","Загрузить с устройства"},(d,i)->{if(i==0)editSong(null);else chooseImport();});}
    private void addConcertMenu(){
        final ListScrollAnchor prior="programs".equals(page)?currentAnchor():null;
        nameProgram(null,p->{concertListAnchor=prior;page="program";render();},this::menu);
    }
    private void manualSync(){
        if(!CloudAccess.online(this))return;
        if(!CloudSync.connected(this)){showCloud();return;}
        shownDocumentIssue="";
        CloudSync.requestManual(this,0);
        updateSyncBanner();
    }
    private void initialAfterConnect(){
        if("stage".equals(page))CloudSync.markManual();
        updateSyncBanner();
    }
    private void showCloud(){
        if(!CloudAccess.online(this))return;
        if(cloudDialog!=null&&cloudDialog.isShowing())cloudDialog.dismiss();
        cloudStatusView=null;cloudSettingsProgress=null;cloudLastSyncView=null;cloudConflictButton=null;cloudPathView=null;
        CloudConfig cfg=null;try{cfg=CloudConfig.load(this);}catch(Exception e){}
        LinearLayout c=col();c.setPadding(dp(18),dp(10),dp(18),dp(12));
        if(cfg!=null){
            full(c,text(cfg.label(),19,FG,true));
            if(!cfg.saf()){cloudPathView=text(cfg.folder,13,MUTED,false);full(c,cloudPathView);}gap(c,6);
            cloudLastSyncView=text("",14,FG,true);full(c,cloudLastSyncView);
            cloudStatusView=text("",13,MUTED,false);full(c,cloudStatusView);
            cloudSettingsProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            cloudSettingsProgress.setMax(100);cloudSettingsProgress.setIndeterminate(false);
            c.addView(cloudSettingsProgress,new LinearLayout.LayoutParams(-1,dp(5)));
            updateCloudSettingsViews();gap(c,8);
        }
        if(cfg!=null&&cfg.yandex()){
            final CloudConfig ycfg=cfg;full(c,action(cfg.secret.isEmpty()?"Настроить автопродление Яндекс Диска":"Изменить ключ автопродления",false,()->{if(cloudDialog!=null)cloudDialog.dismiss();yandexRenewal(ycfg);}));gap(c,8);
        }
        if(cfg!=null){
        cloudConflictButton=action("Разрешить конфликт",true,()->{if(cloudDialog!=null)cloudDialog.dismiss();if(CloudSync.docIssue!=null)new Handler(Looper.getMainLooper()).postDelayed(()->maybeDocumentIssue(true),300);else showCloudConflict();});
        cloudConflictButton.setVisibility(CloudSync.conflicts.isEmpty()&&CloudSync.docIssue==null?View.GONE:View.VISIBLE);full(c,cloudConflictButton);
        }
        full(c,action(cfg==null?"Выбрать облачное хранилище":"Сменить хранилище / переподключиться",cfg==null,()->{if(cloudDialog!=null)cloudDialog.dismiss();chooseCloud(false,this::showCloud);}));gap(c,8);
        if(!CloudData.recovery(this).isEmpty()){full(c,action("Резервные копии синхронизации",false,()->{if(cloudDialog!=null)cloudDialog.dismiss();showSyncRecovery();}));gap(c,8);}
        if(cfg!=null)full(c,action("Отключить облако",false,()->backDialog("Отключить облако?").setMessage("Локальные песни и программы, а также облачные копии останутся. Автоматический обмен прекратится.").setNegativeButton("Отмена",null).setPositiveButton("Отключить",(d,w)->{CloudSync.disconnect(this);if(cloudDialog!=null)cloudDialog.dismiss();showCloud();}).show()));
        ScrollView sc=new ScrollView(this);sc.addView(c);
        cloudDialog=backDialog("Настройки синхронизации").withoutHeaderBack().parent("stage".equals(page)?this::stageMenu:this::menu).setView(sc)
            .setOnDismissListener(d->{if(cloudDialog==d){cloudStatusView=null;cloudSettingsProgress=null;cloudLastSyncView=null;cloudConflictButton=null;cloudPathView=null;cloudDialog=null;}if("stage".equals(page))immersive();retryWhenSafe();}).create();
        cloudDialog.show();
    }
    private void chooseCloud(){chooseCloud(false);}
    private void chooseCloud(boolean firstLaunch){chooseCloud(firstLaunch,null);}
    private void chooseCloud(boolean firstLaunch,Runnable parent){
        if(!CloudAccess.online(this))return;
        LinearLayout c=col();c.setPadding(dp(12),dp(8),dp(12),dp(8));
        String[] providers={"Яндекс Диск","Dropbox"};
        TextView[] choices=new TextView[providers.length];for(int i=0;i<providers.length;i++){
            TextView label=text(providers[i],17,FG,false);label.setMinHeight(dp(48));label.setGravity(Gravity.CENTER);full(c,label);choices[i]=label;
        }
        line(c);TextView close=text("Закрыть",16,FG,true);close.setMinHeight(dp(48));close.setGravity(Gravity.CENTER);full(c,close);
        final String fullTitle=firstLaunch?"Выберите облачное хранилище":"Облачное хранилище";
        TextView heading=new TextView(this){
            @Override protected void onMeasure(int ws,int hs){
                int available=MeasureSpec.getSize(ws)-getCompoundPaddingLeft()-getCompoundPaddingRight();
                String value=fullTitle;
                if(firstLaunch && MeasureSpec.getMode(ws)!=MeasureSpec.UNSPECIFIED &&
                        Math.ceil(getPaint().measureText(fullTitle))>available)
                    value="Выберите\nоблачное хранилище";
                if(!value.contentEquals(getText()))setText(value);
                super.onMeasure(ws,hs);
            }
        };
        heading.setText(fullTitle);heading.setTextSize(DIALOG_HEADER_SP);heading.setTextColor(FG);
        heading.setIncludeFontPadding(true);heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        heading.setPadding(dp(18),dp(14),dp(18),dp(4));
        heading.setGravity(Gravity.CENTER);heading.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        heading.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        heading.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
        FrameLayout titleBox=new FrameLayout(this);
        titleBox.addView(heading,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
        AlertDialog.Builder chooser=new AlertDialog.Builder(this);applyFontOverlay(chooser.getContext());
        AlertDialog d=chooser.setCustomTitle(titleBox).setCancelable(false).setView(c).create();cloudAuthDialog=d;
        d.setCanceledOnTouchOutside(false);close.setOnClickListener(v->d.dismiss());
        for(int i=0;i<choices.length;i++){final int index=i;choices[i].setOnClickListener(v->{d.dismiss();chooseCloudProvider(CloudUiPlan.provider(index),firstLaunch);});}
        d.show();
    }
    private void chooseCloudProvider(String provider,boolean firstLaunch){
        if(!CloudAccess.online(this))return;
        CloudConfig old=null;try{old=CloudConfig.load(this);}catch(Exception ignored){}
        if(!CloudSwitchPlan.replaces(old==null?CloudConfig.localOwner(this):old.provider,CloudConfig.replacementPending(this)||(old!=null&&old.replaceProject),provider)){setupCloud(provider,firstLaunch);return;}
        final CloudConfig previous=old;
        AlertDialog.Builder warning=backDialog("Сменить облачное хранилище?")
            .setMessage("Локальная копия песен, концертов и корзины будет заменена проектом из "+("yandex".equals(provider)?"Яндекс Диска":"Dropbox")+". Данные в прежнем облаке останутся. Перед сменой можно синхронизировать текущий проект.");
        LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(12));
        AlertDialog dialog=warning.setView(c).setNegativeButton("Отмена",null).create();
        if(previous!=null&&!previous.replaceProject){
            full(c,action("Синхронизировать и переключить",true,()->{dialog.dismiss();syncThenSwitch(previous,provider,firstLaunch);}));gap(c,8);
        }
        full(c,action("Переключить без синхронизации",false,()->{dialog.dismiss();setupCloud(provider,firstLaunch);}));
        dialog.show();
    }
    private void syncThenSwitch(CloudConfig previous,String provider,boolean firstLaunch){
        if(!CloudAccess.online(this))return;
        switchSyncDialog=backDialog("Синхронизация прежнего проекта").setMessage("Подождите, сохраняем изменения в "+previous.label()+"…").setCancelable(false).create();
        switchSyncDialog.show();
        CloudSync.syncBeforeSwitch(this,previous.session,ok->{
            if(isFinishing()||isDestroyed())return;
            if(switchSyncDialog!=null)switchSyncDialog.dismiss();switchSyncDialog=null;
            if(!CloudAccess.online(this))return;
            if(ok){setupCloud(provider,firstLaunch);return;}
            backDialog("Синхронизация не завершена").setMessage("Прежний проект не удалось полностью синхронизировать. Локальная копия пока сохранена. Можно отменить смену, повторить обмен или продолжить без синхронизации.")
                .setNegativeButton("Отмена",null).setNeutralButton("Без синхронизации",(d,w)->setupCloud(provider,firstLaunch))
                .setPositiveButton("Повторить",(d,w)->syncThenSwitch(previous,provider,firstLaunch)).show();
        });
    }
    private void cloudSection(LinearLayout parent,String title,String bodyText){
        TextView titleView=text(title,15,FG,true);full(parent,titleView);gap(parent,6);
        TextView description=text(bodyText,13,FG,false);description.setLineSpacing(dp(2),1.08f);full(parent,description);
    }
    private void setupCloud(String provider,boolean firstLaunch){
        if(!CloudAccess.online(this))return;
        boolean y="yandex".equals(provider);
        final CloudConfig cfg=new CloudConfig();cfg.provider=provider;cfg.client=y?CloudConfig.YANDEX_CLIENT:CloudConfig.DROPBOX_CLIENT;
        try{CloudConfig old=CloudConfig.load(this);if(old!=null&&old.provider.equals(provider)&&old.client.equals(cfg.client)){cfg.folder=old.folder;cfg.secret=old.secret;}}catch(Exception ignored){}
        LinearLayout c=col();c.setPadding(dp(22),dp(4),dp(22),dp(12));
        cloudSection(c,"1. Папка с песнями","По умолчанию — «Тексты песен». Оставьте это имя или введите другое.\n\nСуществующую папку приложение найдёт, отсутствующую — предложит создать.");
        gap(c,10);
        LinearLayout folderBlock=col();folderBlock.setPadding(dp(12),dp(10),dp(12),dp(12));folderBlock.setBackground(outlined(PANEL,LINE,10));
        full(folderBlock,text("Название или путь папки",12,FG,true));gap(folderBlock,6);
        String folderName=CloudConfig.DEFAULT_FOLDER.equals(cfg.folder)?"Тексты песен":cfg.folder;
        EditText folder=field("Название папки",folderName,false);
        folder.setContentDescription("Название или путь облачной папки");folder.setBackground(outlined(BG,MUTED,8));folder.setMinHeight(dp(44));full(folderBlock,folder);full(c,folderBlock);gap(c,14);
        line(c);gap(c,12);
        cloudSection(c,y?"2. Вход в Яндекс ID":"2. Вход в Dropbox",
            y?"Нажмите «Войти» и разрешите доступ. Вставьте полученный код подтверждения в приложение.":"Нажмите «Войти» и разрешите доступ к Dropbox. Ответ будет получен автоматически.");
        gap(c,14);line(c);gap(c,12);
        cloudSection(c,"3. Синхронизация и доступ","После входа начнётся синхронизация. Если найдётся несколько одноимённых папок, выберите нужную.\n\nПриложение работает только с выбранной папкой, хотя сервис предоставляет права на весь диск. Токены хранятся зашифрованными.");
        c.setFocusableInTouchMode(true);c.requestFocus();
        ScrollView sc=new ScrollView(this);sc.setFillViewport(false);sc.setClipToPadding(false);sc.addView(c);
        String title=y?"Подключить Яндекс Диск":"Подключить Dropbox";AlertDialog d=strictDialog(title).setView(sc).setNegativeButton("Отмена",null).setPositiveButton("Войти",null).create();cloudAuthDialog=d;
        d.setOnShowListener(v->{
            if(d.getWindow()!=null)d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            d.getButton(-1).setOnClickListener(w->{
                try{cfg.folder=CloudApi.normalizeFolder(folder.getText().toString());}catch(Exception e){folder.setError("Проверьте путь папки");return;}
                if(cfg.folder.equals("/")){folder.setError("Выберите отдельную папку, а не корень диска");return;}
                d.dismiss();if(y)authorizeCloud(cfg);else authorizeDropbox(cfg);
            });
        });d.show();
    }
    private void openAuthPage(String url){if(!CloudAccess.online(this))return;try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("Не удалось открыть браузер");}}
    private void authorizeDropbox(CloudConfig cfg){
        if(dropboxListener!=null){dropboxListener.close();dropboxListener=null;}
        try{
            String verifier=CloudApi.randomVerifier(),state=CloudApi.randomVerifier(),url=CloudApi.authUrl(cfg,verifier,DropboxLoopback.REDIRECT,state);
            LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(10));
            TextView status=text("Подготавливаем вход Dropbox…",15,FG,true);full(c,status);gap(c,12);
            TextView reopen=action("Открыть страницу входа снова",false,()->openAuthPage(url));reopen.setEnabled(false);full(c,reopen);gap(c,8);
            TextView manual=action("Получить код вручную",false,()->{});full(c,manual);
            AlertDialog d=strictDialog("Вход в Dropbox").setView(c).setNegativeButton("Отмена",null).create();cloudAuthDialog=d;
            final DropboxLoopback[] own={null};
            d.setOnDismissListener(x->{if(own[0]!=null){own[0].close();if(dropboxListener==own[0])dropboxListener=null;}});
            manual.setOnClickListener(w->{d.dismiss();authorizeCloud(cfg);});
            d.show();
            new Thread(()->{
                try{
                    DropboxLoopback receiver=new DropboxLoopback(state,(code,error)->runOnUiThread(()->{
                        if(isFinishing()||isDestroyed()||!d.isShowing())return;
                        if(error!=null){status.setText(error+" Можно получить код вручную.");reopen.setEnabled(false);return;}
                        status.setText("Ответ Dropbox получен.");reopen.setEnabled(false);manual.setEnabled(false);d.getButton(-2).setEnabled(false);d.setCancelable(false);
                        CloudSync.connect(getApplicationContext(),cfg,code,verifier,DropboxLoopback.REDIRECT,result->{
                            if(isFinishing()||isDestroyed()||!d.isShowing())return;
                            if(result==null){d.dismiss();initialAfterConnect();}
                            else{status.setText(result+" Попробуйте вход заново или вручную.");manual.setEnabled(true);d.getButton(-2).setEnabled(true);d.setCancelable(false);}
                        });
                    }));
                    runOnUiThread(()->{if(isFinishing()||isDestroyed()||!d.isShowing()){receiver.close();return;}own[0]=receiver;dropboxListener=receiver;receiver.start();status.setText("Завершите вход в браузере и вернитесь в «Мой концерт». Код копировать не нужно.");reopen.setEnabled(true);openAuthPage(url);});
                }catch(Exception e){runOnUiThread(()->{if(d.isShowing())status.setText("Автоматический возврат недоступен. Используйте получение кода вручную.");});}
            },"DropboxAuthStart").start();
        }catch(Exception e){authorizeCloud(cfg);}
    }
    private void yandexRenewal(CloudConfig cfg){
        LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(10));
        full(c,text("Яндекс требует секретный ключ приложения для автоматического продления доступа. Скопируйте Client secret из своего кабинета Яндекс OAuth прямо на этом телефоне. Ключ будет храниться только в защищённом хранилище Android; отправлять его в чат не нужно.",14,FG,false));gap(c,10);
        full(c,action("Открыть свой кабинет Яндекс OAuth",false,()->openAuthPage("https://oauth.yandex.ru/client/"+cfg.client)));gap(c,8);
        EditText secret=field("Client secret (секретный ключ)","",false);secret.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);full(c,secret);
        gap(c,8);full(c,text(cfg.secret.isEmpty()?"Без ключа приложение сможет синхронизировать данные до истечения токена; затем потребуется повторный вход.":"Автопродление настроено. Можно заменить ключ.",13,MUTED,false));
        AlertDialog d=strictDialog("Автопродление Яндекс Диска").setView(c).setNegativeButton("Отмена",null).setPositiveButton("Проверить и сохранить",null).create();cloudAuthDialog=d;
        d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{String value=secret.getText().toString().trim();if(value.isEmpty()){secret.setError("Вставьте ключ из кабинета Яндекса");return;}d.getButton(-1).setEnabled(false);secret.setEnabled(false);
            CloudSync.setYandexSecret(getApplicationContext(),cfg.session,value,error->{if(isFinishing()||isDestroyed())return;if(error==null){d.dismiss();toast("Автопродление настроено");showCloud();}else{secret.setError(error+" Проверьте ключ и срок действия токена.");d.getButton(-1).setEnabled(true);secret.setEnabled(true);}});
        }));d.show();
    }
    /** Clipboard is accessed only while the manual authorization dialog has focus.
     * Returning from the external browser may fill an empty field, never submit it. */
    private final class AuthClipboard {
        final AlertDialog dialog;final EditText field;
        boolean armed=false,away=false;
        long previous=Long.MIN_VALUE;
        final ViewTreeObserver.OnWindowFocusChangeListener focusListener=focused->{
            if(focused)tryAutomatic();else if(armed)away=true;
        };
        AuthClipboard(AlertDialog dialog,EditText field){this.dialog=dialog;this.field=field;}
        void attach(){field.getViewTreeObserver().addOnWindowFocusChangeListener(focusListener);field.setOnClickListener(v->pasteExplicit());}
        void detach(){ViewTreeObserver observer=field.getViewTreeObserver();if(observer.isAlive())observer.removeOnWindowFocusChangeListener(focusListener);field.setOnClickListener(null);armed=false;away=false;previous=Long.MIN_VALUE;}
        boolean active(){return authClipboard==this&&cloudAuthDialog==dialog&&dialog.isShowing()&&resumed&&field.hasWindowFocus()&&field.isEnabled();}
        String read(){
            if(!active())return null;
            try{
                android.content.ClipboardManager cb=(android.content.ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip=cb==null?null:cb.getPrimaryClip();
                // No URI/intent coercion or content provider access; only an actual text item.
                if(clip==null||clip.getItemCount()!=1)return null;
                return AuthClipboardPlan.candidate(clip.getItemAt(0).getText());
            }catch(RuntimeException denied){return null;}
        }
        void launch(String url){previous=AuthClipboardPlan.signature(read());armed=true;away=false;openAuthPage(url);}
        void departed(){if(armed)away=true;}
        void insert(String code){if(code!=null&&active()&&field.getText().length()==0){field.setText(code);field.setSelection(field.length());}}
        void tryAutomatic(){
            if(!armed||!away||!active())return;
            if(field.getText().length()!=0){armed=false;return;}
            String code=read();armed=false;
            if(AuthClipboardPlan.acceptAutomatic(away,true,previous,code))insert(code);
        }
        void pasteExplicit(){if(active()&&field.getText().length()==0){armed=false;insert(read());}}
    }
    private void authorizeCloud(CloudConfig cfg){
        try{
            String verifier=CloudApi.randomVerifier(),url=CloudApi.authUrl(cfg,verifier);
            LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(10));
            full(c,text("Разрешите доступ в браузере, скопируйте код и вернитесь сюда. Код вставится автоматически. Если поле пустое, нажмите на него.",14,FG,false));gap(c,10);
            EditText code=field("Код подтверждения","",false);code.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);full(c,code);
            gap(c,8);TextView reopen=action("Открыть страницу авторизации",false,()->{});full(c,reopen);
            AlertDialog d=strictDialog("Авторизация "+cfg.label()).setView(c).setNegativeButton("Отмена",null).setPositiveButton("Подключить",null).create();cloudAuthDialog=d;
            AuthClipboard clipboard=new AuthClipboard(d,code);authClipboard=clipboard;
            d.setOnDismissListener(x->{clipboard.detach();if(authClipboard==clipboard)authClipboard=null;});
            reopen.setOnClickListener(w->clipboard.launch(url));
            d.setOnShowListener(v->{clipboard.attach();d.getButton(-1).setOnClickListener(w->{
                String value=code.getText().toString().trim();if(value.isEmpty()){code.setError("Введите код");return;}
                d.getButton(-1).setEnabled(false);d.getButton(-2).setEnabled(false);d.setCancelable(false);code.setEnabled(false);
                CloudSync.connect(getApplicationContext(),cfg,value,verifier,error->{if(isFinishing()||isDestroyed()||!d.isShowing())return;if(error==null){d.dismiss();initialAfterConnect();}else{code.setError(error);d.getButton(-1).setEnabled(true);d.getButton(-2).setEnabled(true);d.setCancelable(false);code.setEnabled(true);}});
            });});d.show();
            // Wait briefly for the new authorization window to get focus so the old
            // clipboard can be distinguished from a newly copied code on return.
            code.postDelayed(()->{if(d.isShowing()&&authClipboard==clipboard&&!clipboard.armed)clipboard.launch(url);},120);
        }catch(Exception e){toast("Не удалось подготовить авторизацию");}
    }
    private void maybeDocumentIssue(boolean force){
        if(exiting&&exitUpdateChosen||!CloudAccess.online(this))return;
        FolderSync.Issue issue=CloudSync.docIssue;
        if(issue==null){shownDocumentIssue="";return;}
        boolean manualFolder="stage".equals(page)&&CloudSync.visual().manual&&CloudSync.folderQuestion(issue)&&resumed&&!busy&&hasWindowFocus();
        if((switchSyncDialog!=null&&switchSyncDialog.isShowing())||(!cloudCanApply()&&!manualFolder)||CloudSync.busy()||(documentDialog!=null&&documentDialog.isShowing()))return;
        String fingerprint=issue.fingerprint();if(!force&&fingerprint.equals(shownDocumentIssue))return;
        shownDocumentIssue=fingerprint;
        AlertDialog.Builder b=new BackDialogBuilder();
        String[] labels,choices;
        switch(issue.kind){
            case "FOLDER_FOUND":
                b.setTitle("Выберите папку").setMessage(issue.partialSearch?"Поиск не успел завершиться. Выберите найденную папку или укажите точный путь. Репертуар не удаляется.":"Выберите нужную папку. Репертуар не удаляется.");
                labels=new String[issue.paths.size()+2];choices=new String[labels.length];
                for(int i=0;i<issue.paths.size();i++){labels[i]=issue.paths.get(i);choices[i]="path:"+issue.paths.get(i);}
                labels[labels.length-2]="Указать другую папку";choices[choices.length-2]="choose";labels[labels.length-1]="Решить позже";choices[choices.length-1]="later";break;
            case "FOLDER_SEARCH_LIMIT":
                b.setTitle("Поиск папки не завершён").setMessage("Истекло время поиска. Локальные данные сохранены. Можно повторить поиск или указать точный путь любой глубины.");
                labels=new String[]{"Повторить поиск","Указать точный путь","Решить позже"};choices=new String[]{"retry","choose","later"};break;
            case "FOLDER":
                b.setTitle(issue.previousFolder?"Облачная папка исчезла":"Папка не найдена").setMessage("Папка «"+issue.name+"» не найдена при поиске до трёх уровней. Можно указать точный путь любой глубины. Локальные песни и программы сохранены.");
                labels=new String[]{issue.previousFolder?"Восстановить папку и содержимое":"Создать папку","Подключить другую папку","Решить позже"};choices=new String[]{"create","choose","later"};break;
            case "REMOTE_MISSING":
                b.setTitle("Песня удалена из облака").setMessage("«"+issue.name+"» — локальная копия сохранена. При удалении песня будет убрана и из программ, копия останется в корзине 30 дней.");
                labels=new String[]{"Восстановить в облаке","Удалить локальную копию","Решить позже"};choices=new String[]{"local","delete","later"};break;
            case "RENAME_COLLISION":
                b.setTitle("Имя файла уже занято").setMessage("«"+issue.name+"» уже существует в облаке. Оба файла сохранены. Измените название песни или освободите это имя в облаке.");
                labels=new String[]{"Повторить","Решить позже"};choices=new String[]{"retry","later"};break;
            case "RENAME_CONFLICT":
                b.setTitle("Названия изменились").setMessage("Название песни изменено и в приложении, и в облаке («"+issue.name+"»). Выберите, какое название сохранить. Текст и концерты не удаляются.");
                labels=new String[]{"Оставить моё название","Оставить название в облаке","Решить позже"};choices=new String[]{"local","remote","later"};break;
            case "RENAME_PENDING":
                b.setTitle("Переименование не подтверждено").setMessage("«"+issue.name+"» — исходный файл и локальная песня не удаляются. Проверьте облако и повторите синхронизацию.");
                labels=new String[]{"Повторить","Решить позже"};choices=new String[]{"retry","later"};break;
            case "LOCAL_MISSING":
                b.setTitle("Песня удалена локально").setMessage("«"+issue.name+"» — облачная копия сохранилась.");
                labels=new String[]{"Восстановить локально","Решить позже"};choices=new String[]{"remote","later"};break;
            default:
                b.setTitle("Конфликт версий").setMessage("«"+issue.name+"» изменена локально и в облаке.");
                labels=new String[]{"Оставить локальную версию","Оставить облачную версию","Сохранить обе","Решить позже"};choices=new String[]{"local","remote","both","later"};
        }
        // List dialog with a message and explicit actions uses a scrollable custom layout.
        LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(12));
        for(int i=0;i<labels.length;i++){final String answer=choices[i];full(c,action(labels[i],i==0,()->{
            if(documentDialog!=null)documentDialog.dismiss();
            if("choose".equals(answer)){if(cloudDialog!=null)cloudDialog.dismiss();chooseFolderPath(issue);return;}
            if(!"later".equals(answer)){CloudSync.resolveDocument(this,issue,answer);}
        }));gap(c,8);}
        b.setView(c);documentDialog=b.create();documentDialog.setOnDismissListener(d->documentDialog=null);documentDialog.show();
    }
    private void chooseFolderPath(FolderSync.Issue issue){
        LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(12));
        EditText path=field("Название или полный путь",issue.name,false);full(c,path);
        AlertDialog d=strictDialog("Папка с песнями").setView(c).setNegativeButton("Отмена",null).setPositiveButton("Выбрать",null).create();cloudAuthDialog=d;
        d.setOnShowListener(v->{
            d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            d.getButton(-1).setOnClickListener(w->{
                String value;try{value=CloudApi.normalizeFolder(path.getText().toString());if("/".equals(value))throw new IllegalArgumentException();}
                catch(Exception e){path.setError("Укажите отдельную папку");return;}
                d.dismiss();CloudSync.resolveDocument(this,issue,"manual:"+value);
            });
        });d.show();
    }
    private void showCloudConflict(){
        List<SyncPlan.Rev> revisions=new ArrayList<>(CloudSync.conflicts);
        String session=CloudSync.conflictSession;
        if(revisions.isEmpty()){toast("Конфликт уже устранён");return;}
        String[] options=new String[revisions.size()+1];options[0]="Оставить локальную копию";
        for(int i=0;i<revisions.size();i++){SyncPlan.Rev r=revisions.get(i);options[i+1]="Облачная копия "+(i+1)+(r.modified.isEmpty()?"":" · "+r.modified);}
        backDialog("Выберите основную копию").setItems(options,(d,i)->{
            String choice=i==0?"local":revisions.get(i-1).id;
            backDialog("Применить эту версию?").setMessage("Обе версии будут сохранены в истории облака. Выбранная станет основной.").setNegativeButton("Отмена",null).setPositiveButton("Применить",(a,b)->{CloudSync.resolve(this,choice,session,revisions);}).show();
        }).show();
    }
    private void fontSettings(boolean fromStage,Runnable onClose){
        applyUiTheme();
        LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(12));
        RadioGroup families=new RadioGroup(this);families.setOrientation(RadioGroup.VERTICAL);
        final int[] familyIds=new int[StageFontPlan.IDS.length];
        for(int i=0;i<familyIds.length;i++){
            RadioButton button=contrastRadio();familyIds[i]=View.generateViewId();button.setId(familyIds[i]);
            button.setText(StageFontPlan.LABELS[i]);button.setTextSize(15);button.setTextColor(FG);
            button.setTypeface(stageTypeface(StageFontPlan.IDS[i],false,false));button.setMinHeight(dp(44));families.addView(button,new RadioGroup.LayoutParams(-1,-2));
        }
        families.check(familyIds[StageFontPlan.index(stageFontFamily)]);
        full(c,families);gap(c,12);line(c);gap(c,8);
        Switch bold=new Switch(this);bold.setText("Жирный шрифт");bold.setTextColor(FG);bold.setChecked(stageFontBold);full(c,bold);gap(c,8);
        Switch italic=new Switch(this);italic.setText("Курсив");italic.setTextColor(FG);italic.setChecked(stageFontItalic);full(c,italic);gap(c,12);
        TextView sample=text("Пример текста песни\nВторая строка текста.",Math.min(fontSize,28),stagePalette().foreground,false);sample.setPadding(dp(10),dp(12),dp(10),dp(12));sample.setLineSpacing(0,lineSpacing);sample.setBackground(bg(stagePalette().background,10));applyStageFont(sample);full(c,sample);
        Runnable change=()->{applyStageFont(sample);saveSettings();if(fromStage&&"stage".equals(page)&&hasStage())renderStage();else scheduleOffstageWarmup();};
        families.setOnCheckedChangeListener((g,id)->{for(int i=0;i<familyIds.length;i++)if(familyIds[i]==id){stageFontFamily=StageFontPlan.IDS[i];change.run();break;}});
        bold.setOnCheckedChangeListener((v,checked)->{stageFontBold=checked;change.run();});
        italic.setOnCheckedChangeListener((v,checked)->{stageFontItalic=checked;change.run();});
        ScrollView sc=new ScrollView(this);sc.addView(c);
        backDialog("Настройки шрифта").parent(onClose).setView(sc).setOnDismissListener(d->{if(fromStage&&"stage".equals(page))immersive();retryWhenSafe();}).show();
    }
    private void settingsDialog(boolean fromStage){
        applyUiTheme();
        LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(10));
        Switch fit=new Switch(this);fit.setText("Автоматически уместить песню на экране");fit.setTextColor(FG);fit.setChecked(autoFit);full(c,fit);gap(c,10);
        TextView label=text("Размер текста: "+fontSize,15,FG,true);full(c,label);
        SeekBar fs=new SeekBar(this);fs.setMax(FONT_MAX-FONT_MIN);fs.setProgress(fontSize-FONT_MIN);full(c,fs);gap(c,8);
        TextView spacing=text("Межстрочный интервал: "+String.format(Locale.ROOT,"%.1f",lineSpacing),15,FG,true);full(c,spacing);
        SeekBar ss=new SeekBar(this);ss.setMax(10);ss.setProgress(Math.round((lineSpacing-1)*10));full(c,ss);
        TextView sample=text("Пример текста песни\nВторая строка текста.",fontSize,stagePalette().foreground,false);
        applyStageFont(sample);sample.setLineSpacing(0,lineSpacing);sample.setPadding(dp(8),dp(10),dp(8),dp(10));sample.setBackground(bg(stagePalette().background,10));full(c,sample);
        Switch title=new Switch(this);title.setText("Показывать название текущей песни");title.setTextColor(FG);title.setChecked(showTitle);full(c,title);
        Switch next=new Switch(this);next.setText("Показывать следующую песню");next.setTextColor(FG);next.setChecked(showNext);full(c,next);
        gap(c,12);TextView fontsButton=action("Настройки шрифта",false,()->{});full(c,fontsButton);
        TextView sortButton=action("Настройки песен",false,()->{});
        if(!fromStage){gap(c,8);full(c,sortButton);}
        gap(c,8);TextView colorButton=action("Настройки цвета",false,()->{});full(c,colorButton);

        // Update the in-memory values immediately. Debounce only disk writes while dragging.
        final boolean[] dirty={false};
        Runnable commit=()->{if(!dirty[0])return;if(saveSettings())dirty[0]=false;if(fromStage&&"stage".equals(page)&&hasStage())renderStage();else scheduleOffstageWarmup();};
        Runnable flush=()->{foregroundHandler.removeCallbacks(commit);commit.run();};
        Runnable changed=()->{dirty[0]=true;foregroundHandler.removeCallbacks(commit);foregroundHandler.postDelayed(commit,250);};
        Runnable manualState=()->{boolean manual=!autoFit;fs.setEnabled(manual);ss.setEnabled(manual);label.setAlpha(manual?1f:.45f);spacing.setAlpha(manual?1f:.45f);sample.setVisibility(manual?View.VISIBLE:View.GONE);};
        fit.setOnCheckedChangeListener((v,checked)->{autoFit=checked;manualState.run();dirty[0]=true;flush.run();});manualState.run();
        title.setOnCheckedChangeListener((v,checked)->{showTitle=checked;dirty[0]=true;flush.run();});
        next.setOnCheckedChangeListener((v,checked)->{showNext=checked;dirty[0]=true;flush.run();});
        fs.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int progress,boolean user){fontSize=FONT_MIN+progress;label.setText("Размер текста: "+fontSize);sample.setTextSize(fontSize);if(user)changed.run();}
            public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){flush.run();}
        });
        ss.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int progress,boolean user){lineSpacing=1+progress/10f;spacing.setText("Межстрочный интервал: "+String.format(Locale.ROOT,"%.1f",lineSpacing));sample.setLineSpacing(0,lineSpacing);if(user)changed.run();}
            public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){flush.run();}
        });

        ScrollView sc=new ScrollView(this);sc.addView(c);
        BackDialogBuilder settings=backDialog(fromStage?"Настройки сцены":"Настройки приложения").withoutHeaderBack()
            .parent(fromStage?this::stageMenu:this::menu);
        settings.setOnDismissListener(d->{flush.run();if(fromStage&&"stage".equals(page))immersive();retryWhenSafe();});
        AlertDialog dialog=settings.setView(sc).create();
        fontsButton.setOnClickListener(v->{dialog.dismiss();fontSettings(fromStage,()->settingsDialog(fromStage));});
        colorButton.setOnClickListener(v->{dialog.dismiss();colorSettings(fromStage);});
        if(!fromStage)sortButton.setOnClickListener(v->{dialog.dismiss();AlertDialog sortDialog=backDialog("Настройки песен").parent(()->settingsDialog(fromStage))
            .setSingleChoiceItems(SongSortPlan.LABELS,songSort,(d,i)->{
                int previous=songSort;ArrayList<String> previousOrder=freeOrder;
                songSort=SongSortPlan.normalize(i);if(songSort==SongSortPlan.FREE&&freeOrder==null)freeOrder=songIds(alphabeticSongs());
                if(!saveSettings()){songSort=previous;freeOrder=previousOrder;((AlertDialog)d).getListView().setItemChecked(previous,true);return;}
                getPreferences(0).edit().putInt("songSort",songSort).apply();
                if("repertoire".equals(page)&&songRows!=null){fillSongRows();if(activeListScroll!=null)activeListScroll.scrollTo(0,0);scheduleOffstageWarmup();}
                // Selection is saved immediately; keep this dialog open until Back.
            }).create();sortDialog.setCanceledOnTouchOutside(true);sortDialog.show();});
        dialog.show();
    }

    /** Settings color swatches use exactly the five approved palettes. */
    private LinearLayout colorSwatches(int family,boolean fullPalette,int height){
        LinearLayout colors=row();int[] swatches=ThemePalette.samples(family,fullPalette);
        for(int i=0;i<swatches.length;i++){
            View chip=new View(this);chip.setBackground(outlined(swatches[i],LINE,5));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(height),1);
            if(i>0)lp.leftMargin=dp(4);colors.addView(chip,lp);
        }
        return colors;
    }
    private void colorSettings(boolean fromStage){
        applyUiTheme();LinearLayout c=col();c.setPadding(dp(18),dp(6),dp(18),dp(12));
        Switch light=new Switch(this);light.setText("Светлая тема");light.setTextColor(FG);light.setChecked(stageLight);full(c,light);gap(c,10);
        final String[] labels={"Цвет приложения","Фон концертного режима","Цвет шрифта"};
        final int[] selected={colorTheme,stageColorTheme,fontColorTheme};
        final LinearLayout[] lists=new LinearLayout[3];final EditorChevron[] toggles=new EditorChevron[3];
        final AlertDialog[] holder={null};
        for(int i=0;i<3;i++){
            final int slot=i;boolean fullPalette=i==0;
            LinearLayout group=col();group.setBackground(outlined(PANEL,LINE,10));group.setPadding(dp(12),dp(8),dp(12),dp(8));
            LinearLayout header=col();LinearLayout top=row();TextView name=text(labels[i],16,FG,true);weight(top,name);
            EditorChevron toggle=new EditorChevron(this,FG);toggles[i]=toggle;toggle.setContentDescription("Выбрать: "+labels[i]);
            top.addView(toggle,new LinearLayout.LayoutParams(dp(40),dp(34)));full(header,top);
            full(header,text(ThemePalette.LABELS[selected[i]],15,FG,false));gap(header,5);full(header,colorSwatches(selected[i],fullPalette,22));
            full(group,header);
            LinearLayout options=col();lists[i]=options;options.setVisibility(View.GONE);gap(options,8);line(options);
            for(int j=0;j<ThemePalette.LABELS.length;j++){
                final int choice=j;LinearLayout choiceRow=col();choiceRow.setPadding(0,dp(3),0,dp(6));
                RadioButton radio=contrastRadio();radio.setText(ThemePalette.LABELS[j]);radio.setTextColor(FG);radio.setTextSize(15);radio.setChecked(j==selected[i]);
                radio.setMinHeight(dp(36));full(choiceRow,radio);full(choiceRow,colorSwatches(j,fullPalette,18));
                View.OnClickListener pick=v->changeColorChoice(slot,choice,fromStage,holder[0]);
                radio.setOnClickListener(pick);choiceRow.setOnClickListener(pick);full(options,choiceRow);
            }
            full(group,options);full(c,group);gap(c,8);
            View.OnClickListener expand=v->{boolean show=options.getVisibility()!=View.VISIBLE;
                for(int n=0;n<lists.length;n++)if(lists[n]!=null){boolean open=show&&n==slot;lists[n].setVisibility(open?View.VISIBLE:View.GONE);toggles[n].setExpanded(open);}
            };
            header.setOnClickListener(expand);toggle.setOnClickListener(expand);header.setContentDescription(labels[i]+": "+ThemePalette.LABELS[selected[i]]);
        }
        gap(c,6);full(c,text("Предпросмотр концертного режима",13,MUTED,false));gap(c,5);
        ThemePalette.StageColors colors=stagePalette();LinearLayout preview=col();preview.setPadding(dp(12),dp(10),dp(12),dp(10));preview.setBackground(outlined(colors.background,LINE,10));
        TextView heading=text("Название песни",17,colors.foreground,true);heading.setGravity(Gravity.CENTER);full(preview,heading);gap(preview,6);
        TextView lyric=text("Первая строка песни\nВторая строка песни\nТретья строка песни",Math.max(14,Math.min(fontSize,22)),colors.foreground,false);
        applyStageFont(lyric);lyric.setLineSpacing(0,lineSpacing);full(preview,lyric);full(c,preview);
        ScrollView sc=new ScrollView(this);sc.addView(c);
        BackDialogBuilder builder=backDialog("Настройки цвета").parent(()->settingsDialog(fromStage));
        builder.setOnDismissListener(d->{if(fromStage&&"stage".equals(page))immersive();retryWhenSafe();});
        AlertDialog dialog=builder.setView(sc).create();holder[0]=dialog;
        light.setOnCheckedChangeListener((v,checked)->{
            boolean old=stageLight;stageLight=checked;if(!saveSettings())stageLight=old;
            refreshColorSettings(fromStage,dialog);
        });
        dialog.show();
    }
    private void changeColorChoice(int slot,int choice,boolean fromStage,AlertDialog dialog){
        if(dialog==null||!dialog.isShowing()||slot<0||slot>2)return;
        choice=ThemePalette.normalize(choice);
        int oldApp=colorTheme,oldStage=stageColorTheme,oldFont=fontColorTheme;
        if(slot==0)colorTheme=choice;else if(slot==1)stageColorTheme=choice;else fontColorTheme=choice;
        if(saveSettings())rememberColors();
        else{colorTheme=oldApp;stageColorTheme=oldStage;fontColorTheme=oldFont;}
        refreshColorSettings(fromStage,dialog);
    }
    /** Rebuilds the same open settings window in its new colors, with the preview current. */
    private void refreshColorSettings(boolean fromStage,AlertDialog dialog){
        dialog.dismiss();render();if(!isFinishing()&&!isDestroyed())colorSettings(fromStage);
    }
    private void exportConcert(Program p){
        if(exportingConcert)return;
        List<List<String>> sections=new ArrayList<>();
        for(int part=0;part<p.sections.count();part++){
            List<String> names=new ArrayList<>();
            for(String id:p.sections.part(part)){Song s=song(id);if(s==null){toast("Не найдена песня концерта");return;}names.add(s.title);}
            sections.add(names);
        }
        ConcertExport export=new ConcertExport(p.title,sections);
        if(Build.VERSION.SDK_INT<29&&checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            pendingConcertExport=export;requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},CONCERT_EXPORT_PERMISSION);return;
        }
        saveConcertExport(export);
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request!=CONCERT_EXPORT_PERMISSION)return;
        ConcertExport export=pendingConcertExport;pendingConcertExport=null;
        if(results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED&&export!=null)saveConcertExport(export);
        else toast("Для сохранения в загрузки разрешите доступ к файлам");
    }
    private void saveConcertExport(ConcertExport export){
        if(exportingConcert)return;exportingConcert=true;Context app=getApplicationContext();
        new Thread(()->{
            String result;
            try{result="Сохранено в загрузки: "+ConcertDownloads.save(app,export);}
            catch(Exception e){result="Не удалось экспортировать концерт";}
            final String message=result;runOnUiThread(()->{exportingConcert=false;toast(message);});
        },"concert-export").start();
    }
    private void chooseImport(){if(busy)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);try{startActivityForResult(i,IMPORT);}catch(ActivityNotFoundException e){toast("Не найден файловый менеджер");}}
    private void showSyncRecovery(){
        List<File> files=CloudData.recovery(this);if(files.isEmpty()){toast("Резервных копий нет");return;}
        String[] names=new String[files.size()];java.text.SimpleDateFormat format=new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm:ss",Locale.getDefault());
        for(int i=0;i<files.size();i++)names[i]=format.format(new Date(files.get(i).lastModified()))+" · "+files.get(i).length()/1024+" КБ";
        backDialog("Резервные копии синхронизации").parent(this::showCloud).setItems(names,(d,i)->{
            recoveryExport=files.get(i);Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("application/json");intent.putExtra(Intent.EXTRA_TITLE,recoveryExport.getName());startActivityForResult(intent,RECOVERY_EXPORT);
        }).show();
    }
    private void chooseExport(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,"my-concert-backup.json");try{startActivityForResult(i,EXPORT);}catch(Exception e){toast("Не найден файловый менеджер");}}
    private void chooseRestore(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,RESTORE);}
    private String filename(Uri u){try(Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())return c.getString(0);}catch(Exception ignored){}return u.getLastPathSegment()==null?"Песня":u.getLastPathSegment();}
    private byte[] readUri(Uri u,int limit)throws IOException{try(InputStream in=getContentResolver().openInputStream(u)){if(in==null)throw new IOException("Файл недоступен");return Importer.readLimited(in,limit);}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null)return;
        if(request==IMPORT){ArrayList<Uri> uris=new ArrayList<>();if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)uris.add(data.getClipData().getItemAt(i).getUri());}else if(data.getData()!=null)uris.add(data.getData());importFiles(uris);}
        else if(request==RECOVERY_EXPORT&&data.getData()!=null&&recoveryExport!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt");InputStream in=new FileInputStream(recoveryExport)){if(out==null)throw new IOException();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);toast("Резервная копия сохранена");}catch(Exception e){toast("Не удалось сохранить копию");}finally{recoveryExport=null;}}
        else if(request==EXPORT&&data.getData()!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){if(out==null)throw new IOException();out.write(serialize().toString(2).getBytes(StandardCharsets.UTF_8));toast("Резервная копия сохранена");}catch(Exception e){toast("Не удалось сохранить копию");}}
        else if(request==RESTORE&&data.getData()!=null){Uri uri=data.getData();backDialog("Восстановить резервную копию?").setMessage("Текущие песни и программы будут заменены содержимым файла. Сначала сохрани текущую копию, если хочешь её оставить.").setNegativeButton("Отмена",null).setPositiveButton("Восстановить",(d,w)->{try{JSONObject o=new JSONObject(new String(readUri(uri,50*1024*1024),StandardCharsets.UTF_8));deserialize(o);saveSong();page="repertoire";search="";render();toast("Копия восстановлена");}catch(Exception ex){toast("Не удалось прочитать копию: "+ex.getMessage());}}).show();}
    }
    private void importFiles(ArrayList<Uri> uris){if(uris.isEmpty()||busy)return;busy=true;ProgressDialog progress=new ProgressDialog(this);progress.setMessage("Импорт песен…");progress.setCancelable(false);progress.show();
        new Thread(()->{ArrayList<Song> imported=new ArrayList<>();ArrayList<String> errors=new ArrayList<>();for(Uri u:uris){String name=filename(u);try{byte[] bytes=readUri(u,25*1024*1024);if(name.toLowerCase(Locale.ROOT).endsWith(".pdf"))com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(getApplicationContext());String content=Importer.extract(name,bytes);if(content.trim().isEmpty())throw new IOException("Текст не найден (скан?)");String title=name.replaceFirst("(?i)\\.(txt|doc|docx|rtf|pdf|odt)$","").trim();if(title.isEmpty())title="Песня";imported.add(new Song(uuid(),title,content));}catch(Exception|LinkageError ex){String detail=ex.getMessage();errors.add(name+": "+(detail==null?"Формат не удалось прочитать":detail));}}
            runOnUiThread(()->{if(isDestroyed()||isFinishing())return;busy=false;progress.dismiss();int duplicates=0;for(Song s:imported){boolean duplicate=false;for(Song old:songs)if(old.title.equals(s.title)&&old.text.equals(s.text)){duplicate=true;break;}if(!duplicate)songs.add(s);else duplicates++;}if(imported.size()>duplicates)saveSong();search="";page="repertoire";render();String msg="Добавлено: "+(imported.size()-duplicates)+(duplicates>0?"\nДубликатов пропущено: "+duplicates:"");if(!errors.isEmpty()){msg+="\n\nНе импортировано:\n"+TextUtils.join("\n",errors);backDialog("Результат импорта").setMessage(msg).setPositiveButton("Закрыть",null).show();}else toast(msg);});
        }).start();
    }
}
