package ru.myconcert.stage;
import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
/** Three-way synchronization of Word documents with an explicit deletion/conflict gate. */
final class FolderSync {
    static final String META="my-concert-data.txt";
    static final String MIME_DOCX="application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    static byte[] canonical(JSONObject o)throws Exception{return o.toString().getBytes(StandardCharsets.UTF_8);}
    static String textKey(String s)throws Exception{return CloudData.hash(s.replace("\r\n","\n").replace('\r','\n').replace("\u0000","").trim().getBytes(StandardCharsets.UTF_8));}
    static boolean document(String name){String n=name.toLowerCase(Locale.ROOT);return !n.startsWith("~$")&&(n.endsWith(".docx")||n.endsWith(".doc"));}
    static String name(String title,String id){
        String clean=title.replaceAll("[\\\\/:*?\\\"<>|\\p{Cntrl}]","_").trim();
        if(clean.isEmpty()||clean.equals(".")||clean.equals(".."))clean="Песня";
        while(clean.getBytes(StandardCharsets.UTF_8).length>160)clean=clean.substring(0,clean.offsetByCodePoints(0,clean.codePointCount(0,clean.length())-1));
        return clean;
    }
    static final class Issue {
        final String session,kind,name,token;final boolean previousFolder;boolean partialSearch;List<String> paths=Collections.emptyList();
        Issue(CloudConfig cfg,String kind,String name,String token,boolean previousFolder){this.session=cfg.session;this.kind=kind;this.name=name;this.token=token;this.previousFolder=previousFolder;}
        String fingerprint(){return session+":"+kind+":"+name+":"+token;}
    }
    static JSONObject loadIndex(Context c,CloudConfig cfg)throws Exception{
        JSONObject o=new JSONObject(c.getSharedPreferences("mc-doc-index",0).getString("index","{}"));
        return cfg.session.equals(o.optString("session"))?o.getJSONObject("files"):new JSONObject();
    }
    static void saveIndex(Context c,CloudConfig cfg,JSONObject index)throws Exception{
        if(!CloudConfig.current(c,cfg))throw new IOException("Подключение изменилось");
        String encoded=new JSONObject().put("session",cfg.session).put("files",index).toString();
        android.content.SharedPreferences prefs=c.getSharedPreferences("mc-doc-index",0);
        if(encoded.equals(prefs.getString("index","")))return;
        if(!prefs.edit().putString("index",encoded).commit())throw new IOException("Не удалось сохранить журнал");
    }
    static JSONObject byId(JSONArray songs,String id)throws Exception{
        if(id.isEmpty())return null;for(int i=0;i<songs.length();i++){JSONObject s=songs.getJSONObject(i);if(id.equals(s.getString("id")))return s;}return null;
    }
    static JSONObject byKey(JSONArray songs,String key)throws Exception{
        if(key.isEmpty())return null;JSONObject found=null;
        for(int i=0;i<songs.length();i++){JSONObject s=songs.getJSONObject(i);if(key.equals(textKey(s.getString("text")))){if(found!=null)return null;found=s;}}return found;
    }
    static String title(String filename){return filename.replaceFirst("(?i)\\.(doc|docx)$","").trim();}
    static JSONObject byTitle(JSONArray songs,String title)throws Exception{
        JSONObject found=null;for(int i=0;i<songs.length();i++){JSONObject s=songs.getJSONObject(i);if(title.equalsIgnoreCase(s.getString("title"))){if(found!=null)return null;found=s;}}return found;
    }
    static JSONObject song(String id,String title,String words)throws Exception{return new JSONObject().put("id",id).put("title",title.isEmpty()?"Песня":title).put("text",words);}
    static void remove(JSONObject data,String id)throws Exception{
        JSONArray songs=data.getJSONArray("songs");for(int i=songs.length()-1;i>=0;i--)if(id.equals(songs.getJSONObject(i).getString("id")))songs.remove(i);
        JSONArray p=data.getJSONArray("programs");for(int i=0;i<p.length();i++){JSONObject concert=p.getJSONObject(i);ConcertParts parts=ConcertCodec.read(concert);parts.removeEvery(id);ConcertCodec.write(concert,parts);}
    }
    static boolean sameLocal(Context c,CloudConfig cfg,byte[] expected)throws Exception{return CloudConfig.current(c,cfg)&&Arrays.equals(CloudData.read(c),expected);}
    static File cache(Context c,String hash){File d=new File(c.getFilesDir(),"mc-document-cache");d.mkdirs();return new File(d,hash);}
    static final class Remote {
        CloudApi.Entry entry;String words,key,rawHash;
        Remote(Context c,CloudApi api,CloudApi.Entry e)throws Exception{this(c,api,e,null);}
        Remote(Context c,CloudApi api,CloudApi.Entry e,JSONObject known)throws Exception{
            entry=e;byte[] raw=null;
            if(known!=null&&SyncFingerprint.strong(api.cfg.provider,e.version)&&e.version.equals(known.optString("version"))&&known.optString("raw").matches("[a-f0-9]{64}")){
                File f=cache(c,known.optString("raw"));
                JSONObject previous=known.optJSONObject("song");
                if(f.isFile()&&previous!=null&&textKey(previous.optString("text")).equals(known.optString("key"))){
                    words=previous.getString("text");key=known.getString("key");rawHash=known.getString("raw");return;
                }
                if(f.isFile()){byte[] saved=new android.util.AtomicFile(f).readFully();if(CloudData.hash(saved).equals(known.optString("raw")))raw=saved;}
            }
            if(raw==null)raw=api.read(e,25*1024*1024);
            words=Importer.extractEditableDocument(e.name,raw);key=textKey(words);rawHash=CloudData.hash(raw);
            File f=cache(c,rawHash);if(!f.exists())SongTrash.atomic(f,raw);
        }
        byte[] raw(Context c)throws Exception{byte[] bytes=new android.util.AtomicFile(cache(c,rawHash)).readFully();if(!CloudData.hash(bytes).equals(rawHash))throw new IOException("Повреждена локальная копия документа");return bytes;}
        void remember(Context c)throws Exception{if(!cache(c,rawHash).isFile())throw new IOException("Копия документа не сохранена");}
    }
    static JSONObject record(Remote r,JSONObject s)throws Exception{return new JSONObject().put("version",r.entry.version).put("key",r.key).put("id",s.getString("id")).put("title",s.getString("title")).put("raw",r.rawHash).put("resourceId",r.entry.docId).put("song",s);}
    static Remote upload(Context c,CloudApi api,String file,JSONObject s,List<CloudApi.Entry> files,CloudApi.Entry replace)throws Exception{
        byte[] raw=DocxWriter.write(s.getString("text"));api.write(file,raw,MIME_DOCX,replace);
        CloudApi.Entry there=CloudApi.find(api.listFiles(),file);if(there==null)throw new IOException("Запись документа не подтверждена");
        Remote r=new Remote(c,api,there);if(!r.words.equals(s.getString("text").replace("\r\n","\n").replace('\r','\n')))throw new IOException("Запись документа не подтверждена");r.remember(c);return r;
    }
    /** Stage edits write only the already-linked DOCX, never pull songs or resolve conflicts on stage. */
    static boolean pushEditedSong(Context c,CloudConfig cfg,String id)throws Exception{
        byte[] snapshot=CloudData.read(c);JSONObject data=CloudData.validate(snapshot);
        JSONObject local=byId(data.getJSONArray("songs"),id);if(local==null)return false;
        JSONObject index=loadIndex(c,cfg);String name=null;JSONObject known=null;
        for(Iterator<String> it=index.keys();it.hasNext();){String file=it.next();JSONObject item=index.getJSONObject(file);if(id.equals(item.optString("id"))){if(name!=null)return false;name=file;known=item;}}
        if(name==null||!name.toLowerCase(Locale.ROOT).endsWith(".docx")||known.has("renameTarget")||RenamePlan.requested(known.optString("title",null),local.getString("title")))return false;
        CloudApi api=new CloudApi(c,cfg);List<CloudApi.Entry> files=api.listFiles();CloudApi.Entry entry=CloudApi.find(files,name);if(entry==null)return false;
        Remote remote=new Remote(c,api,entry,known);
        String base=known.getString("key"),localKey=textKey(local.getString("text"));
        JSONObject previous=known.optJSONObject("song");String previousText=previous==null?null:previous.optString("text");
        StageEditPlan.Action action=StageEditPlan.decide(base,localKey,remote.key,previousText,local.getString("text"));
        if(action==StageEditPlan.Action.DEFER||!sameLocal(c,cfg,snapshot))return false;
        if(action==StageEditPlan.Action.WRITE){
            SongTrash.put(c,song(id,title(name),remote.words),remote.raw(c));
            if(!sameLocal(c,cfg,snapshot))return false;
            remote=upload(c,api,name,local,files,entry);
        }
        remote.remember(c);index.put(name,record(remote,local));saveIndex(c,cfg,index);return true;
    }
    static String newName(JSONObject s,List<CloudApi.Entry> files)throws Exception{
        String base=name(s.getString("title"),s.getString("id")),file=base+".docx";
        for(int i=2;CloudApi.find(files,file)!=null;i++)file=base+" ("+i+").docx";return file;
    }
    // Returns true if it stopped the current revision pass (conflict, changed local data, or retry).
    // Build the replacement solely from the selected cloud, never from the previous project.
    static final class Replacement {
        final byte[] data; final JSONObject index;
        Replacement(byte[] data,JSONObject index){this.data=data;this.index=index;}
    }
    static Replacement replacement(Context c,CloudApi api,byte[] remote)throws Exception{
        JSONObject data=CloudData.validate(remote),index=new JSONObject();
        JSONArray songs=data.getJSONArray("songs");
        List<CloudApi.Entry> files=api.listFiles();
        Set<String> linked=new HashSet<>();int total=0,scanned=0;
        for(CloudApi.Entry e:files)if(document(e.name))total++;
        for(CloudApi.Entry e:files)if(document(e.name)){
            CloudSync.status(c,"Загружаем новый проект: "+(++scanned)+" из "+total);
            Remote r=new Remote(c,api,e); // Any failed document read aborts replacement.
            CloudSync.progress(SyncProgressPlan.documents(scanned,total));
            JSONObject match=null;
            for(int i=0;i<songs.length();i++){
                JSONObject candidate=songs.getJSONObject(i);
                if(!linked.contains(candidate.getString("id"))&&title(e.name).equalsIgnoreCase(candidate.getString("title"))){match=candidate;break;}
            }
            if(match==null)for(int i=0;i<songs.length();i++){
                JSONObject candidate=songs.getJSONObject(i);
                if(!linked.contains(candidate.getString("id"))&&r.key.equals(textKey(candidate.getString("text")))){match=candidate;break;}
            }
            if(match==null){String id="cloud-"+r.key;if(byId(songs,id)!=null)id=UUID.randomUUID().toString();match=song(id,title(e.name),r.words);songs.put(match);}
            else match.put("text",r.words);
            linked.add(match.getString("id"));index.put(e.name,record(r,match));r.remember(c);
        }
        byte[] content=canonical(data);CloudData.validate(content);
        return new Replacement(content,index);
    }
    static boolean unchangedDocument(Context c,CloudConfig cfg,CloudApi.Entry entry,JSONObject known,JSONObject local)throws Exception{
        if(entry==null||known==null||local==null||!SyncFingerprint.strong(cfg.provider,entry.version)||!entry.version.equals(known.optString("version")))return false;
        JSONObject previous=known.optJSONObject("song");String raw=known.optString("raw");
        return !known.has("renameTarget")&&previous!=null&&raw.matches("[a-f0-9]{64}")&&cache(c,raw).isFile()
                &&local.optString("id").equals(known.optString("id"))&&local.optString("title").equals(known.optString("title"))
                &&local.getString("text").equals(previous.optString("text"))
                &&textKey(local.getString("text")).equals(known.optString("key"));
    }
    private static String renamedName(JSONObject local,String source)throws Exception{
        return RenamePlan.target(name(local.getString("title"),local.getString("id")),source);
    }
    /** Move the journal key, not the song ID. Keep the pre-edit text baseline until
     * the following pass reconciles the actual contents. */
    private static void rekey(Context c,CloudConfig cfg,JSONObject index,String source,String destination,JSONObject known,String title,String resourceId)throws Exception{
        known.remove("renameTarget");known.remove("renameRaw");known.remove("renameTitle");known.remove("renameResourceId");
        known.put("title",title);if(!resourceId.isEmpty())known.put("resourceId",resourceId);
        JSONObject previous=known.optJSONObject("song");if(previous!=null)previous.put("title",title);
        index.remove(source);index.put(destination,known);saveIndex(c,cfg,index);CloudSync.request(c,350);
    }
    private static void renameIssue(Context c,CloudConfig cfg,String type,String target,byte[] original)throws Exception{
        CloudSync.documentIssue(c,new Issue(cfg,type,target,CloudData.hash(original)+":"+target,false));
    }
    static boolean documents(Context c,CloudConfig cfg,CloudApi api,byte[] original,boolean allowNew,Issue selected,String choice,List<CloudApi.Entry> files)throws Exception{
        JSONObject data=CloudData.validate(original);JSONArray songs=data.getJSONArray("songs");
        JSONObject index=loadIndex(c,cfg);if(!allowNew&&index.length()==0)return false;
        Map<String,Remote> remotes=new LinkedHashMap<>();
        Set<String> unchanged=new HashSet<>();Map<String,JSONObject> byId=new HashMap<>();
        for(int i=0;i<songs.length();i++){JSONObject song=songs.getJSONObject(i);byId.put(song.getString("id"),song);}
        boolean missingKnown=false;for(Iterator<String> it=index.keys();it.hasNext();)if(CloudApi.findExact(files,it.next())==null){missingKnown=true;break;}
        Set<String> unreadable=new LinkedHashSet<>();List<CloudApi.Entry> changed=new ArrayList<>();
        for(CloudApi.Entry e:files)if(document(e.name)&&(allowNew||missingKnown||index.has(e.name))){
            JSONObject known=index.optJSONObject(e.name);
            if(known!=null&&unchangedDocument(c,cfg,e,known,byId.get(known.optString("id"))))unchanged.add(e.name);
            else changed.add(e);
        }
        int scanned=0,total=changed.size();
        CloudSync.status(c,total==0?"Тексты песен не изменились":"Изменённых документов: "+total);
        for(CloudApi.Entry e:changed){
            if(++scanned==1||scanned%5==0||scanned==total)CloudSync.status(c,"Проверяем изменённые песни: "+scanned+" из "+total);
            try{remotes.put(e.name,new Remote(c,api,e,index.optJSONObject(e.name)));}catch(Exception|LinkageError bad){unreadable.add(e.name);}
            CloudSync.progress(SyncProgressPlan.documents(scanned,total));
        }
        if(total==0)CloudSync.progress(75);
        ArrayList<String> names=new ArrayList<>();for(Iterator<String> it=index.keys();it.hasNext();)names.add(it.next());Collections.sort(names);
        for(String file:names){
            if(unchanged.contains(file))continue;
            JSONObject known=index.getJSONObject(file);String base=known.getString("key");
            JSONObject local=byId(songs,known.optString("id"));
            if(local==null&&known.optString("id").isEmpty()){local=byKey(songs,base);if(local==null)local=byTitle(songs,title(file));}
            Remote r=remotes.get(file);
            if(unreadable.contains(file))continue; // leave linked song and journal intact
            // A journaled native move may finish even if the device lost its connection
            // before receiving the response. Recover by exact path and verified bytes/ID.
            String pending=known.optString("renameTarget","");
            if(!pending.isEmpty()&&r==null){
                Remote moved=remotes.get(pending);
                if(moved!=null&&!index.has(pending)&&RenamePlan.confirmed(file,pending,false,true,
                        known.optString("renameRaw"),moved.rawHash,known.optString("renameResourceId"),moved.entry.docId)){
                    rekey(c,cfg,index,file,pending,known,known.optString("renameTitle",title(pending)),moved.entry.docId);return true;
                }
                renameIssue(c,cfg,"RENAME_PENDING",pending,original);return true;
            }
            if(r==null&&!unreadable.isEmpty())continue; // never infer an ambiguous removal
            String lk=local==null?null:textKey(local.getString("text"));
            boolean localRename=local!=null&&RenamePlan.requested(known.optString("title",null),local.getString("title"));
            String desired=local==null?file:renamedName(local,file);
            if(r==null){
                Remote candidate=null;int count=0;
                // Prefer a stable provider resource ID, then an exact expected new
                // name plus a matching text, then the legacy unique-text heuristic.
                for(Remote x:remotes.values())if(!index.has(x.entry.name)&&RenamePlan.identity(known.optString("resourceId"),x.entry.docId)){candidate=x;count++;}
                if(count==1)r=candidate;
                if(count==0&&localRename){Remote expected=remotes.get(desired);if(expected!=null&&!index.has(desired)&&(base.equals(expected.key)||expected.key.equals(lk)))r=expected;}
                if(count==0&&r==null){for(Remote x:remotes.values())if(!index.has(x.entry.name)&&base.equals(x.key)){candidate=x;count++;}if(count==1)r=candidate;}
            }
            boolean renamed=r!=null&&!file.equals(r.entry.name);
            if(!sameLocal(c,cfg,original))return true;
            if(renamed){
                // First reconcile the filename, then compare text on the next pass.
                // This works for an external rename too, and never changes song ID.
                String targetTitle=title(r.entry.name);
                if(localRename){
                    if(desired.equals(r.entry.name))targetTitle=local.getString("title");
                    else{
                        Issue conflict=new Issue(cfg,"RENAME_CONFLICT",r.entry.name,CloudData.hash(original)+":"+file+":"+r.entry.name+":"+r.rawHash,false);
                        if(selected==null||!conflict.fingerprint().equals(selected.fingerprint())||!("local".equals(choice)||"remote".equals(choice))){
                            CloudSync.documentIssue(c,conflict);return true;
                        }
                        if("local".equals(choice)){rekey(c,cfg,index,file,r.entry.name,known,targetTitle,r.entry.docId);return true;}
                    }
                }
                if(local!=null&&!targetTitle.equals(local.getString("title"))){
                    local.put("title",targetTitle);
                    if(!CloudSync.apply(c,cfg,canonical(data),CloudData.hash(original)))return true;
                }
                rekey(c,cfg,index,file,r.entry.name,known,targetTitle,r.entry.docId);return true;
            }
            if(r!=null&&localRename&&!desired.equals(file)&&!cfg.saf()){
                ArrayList<String> filenames=new ArrayList<>();for(CloudApi.Entry e:files)filenames.add(e.name);
                if(RenamePlan.occupied(file,desired,filenames)){
                    renameIssue(c,cfg,"RENAME_COLLISION",desired,original);return true;
                }
                if(!pending.isEmpty()&&!pending.equals(desired)&&CloudApi.findExact(files,pending)!=null){
                    renameIssue(c,cfg,"RENAME_PENDING",pending,original);return true;
                }
                known.put("renameTarget",desired).put("renameRaw",r.rawHash).put("renameTitle",local.getString("title")).put("renameResourceId",r.entry.docId);
                saveIndex(c,cfg,index);
                if(!sameLocal(c,cfg,original))return true;
                CloudSync.status(c,"Переименовываем: "+local.getString("title"));
                CloudApi.Entry moved=api.moveSong(r.entry,desired,r.rawHash);
                rekey(c,cfg,index,file,desired,known,local.getString("title"),moved.docId);return true;
            }
            // Compare exact locally edited text as well as the legacy normalized key.
            // Older journal keys remain readable, but a change consisting only of
            // whitespace must still be written to the editable DOCX.
            String rk=r==null?null:r.key;
            DocumentPlan.Action act=DocumentPlan.decide(base,lk,rk);
            if(act==DocumentPlan.Action.SAME&&local!=null&&r!=null){
                JSONObject previous=known.optJSONObject("song");
                if(previous!=null){
                    String before=previous.optString("text"),after=local.getString("text");
                    boolean localExact=!before.equals(after);
                    boolean remoteExact=!r.rawHash.equals(known.optString("raw"))&&!before.equals(r.words);
                    if(!after.equals(r.words)){
                        if(localExact&&remoteExact)act=DocumentPlan.Action.CONFLICT;
                        else if(localExact)act=DocumentPlan.Action.LOCAL_EDIT;
                        else if(remoteExact)act=DocumentPlan.Action.REMOTE_EDIT;
                    }
                }
            }
            String k=act.name();boolean ask=act==DocumentPlan.Action.REMOTE_MISSING;
            String decision=act==DocumentPlan.Action.CONFLICT?"remote":choice;
            Issue issue=new Issue(cfg,k,file,CloudData.hash(original)+":"+base+":"+(r==null?"-":r.entry.name+":"+r.rawHash),false);
            if(ask&&(selected==null||!issue.fingerprint().equals(selected.fingerprint()))){CloudSync.documentIssue(c,issue);return true;}
            if(!sameLocal(c,cfg,original))return true;
            if(act==DocumentPlan.Action.BOTH_MISSING){index.remove(file);saveIndex(c,cfg,index);continue;}
            if(ask&&"delete".equals(decision)){
                if(act==DocumentPlan.Action.REMOTE_MISSING&&local!=null){
                    SongTrash.put(c,local,null);remove(data,local.getString("id"));
                    if(!CloudSync.apply(c,cfg,canonical(data),CloudData.hash(original)))return true;
                }else throw new IOException("Неприменимое решение");
                index.remove(file);saveIndex(c,cfg,index);CloudSync.request(c,350);return true;
            }
            if(act==DocumentPlan.Action.REMOTE_MISSING||act==DocumentPlan.Action.LOCAL_EDIT||(act==DocumentPlan.Action.CONFLICT&&"local".equals(decision))){
                // Preserve original Word bytes before replacing; old DOC converted to a new DOCX.
                if(r!=null)SongTrash.put(c,song(local.getString("id"),title(r.entry.name),r.words),r.raw(c));
                String target=r!=null?r.entry.name:file;CloudApi.Entry replace=r==null?null:r.entry;
                if(r==null&&known.has("raw")&&lk.equals(base)){
                    File cached=cache(c,known.optString("raw"));if(known.optString("raw").matches("[a-f0-9]{64}")&&cached.isFile()){
                        byte[] raw=new android.util.AtomicFile(cached).readFully();
                        if(CloudData.hash(raw).equals(known.optString("raw"))){
                            api.write(file,raw,file.toLowerCase(Locale.ROOT).endsWith(".doc")?"application/msword":MIME_DOCX,null);
                            CloudApi.Entry e=CloudApi.find(api.listFiles(),file);if(e==null)throw new IOException("Запись не подтверждена");
                            Remote restored=new Remote(c,api,e);index.put(file,record(restored,local));saveIndex(c,cfg,index);CloudSync.request(c,350);return true;
                        }
                    }
                }
                boolean convert=!target.toLowerCase(Locale.ROOT).endsWith(".docx");
                if(convert&&r!=null){
                    // The legacy DOC cannot be rewritten as DOCX in place. Keep the original
                    // as a separate song and publish the edited text as a new DOCX next pass.
                    JSONObject old=song(UUID.randomUUID().toString(),title(r.entry.name)+" (оригинал)",r.words);
                    songs.put(old);
                    if(!CloudSync.apply(c,cfg,canonical(data),CloudData.hash(original)))return true;
                    index.put(file,record(r,old));saveIndex(c,cfg,index);CloudSync.request(c,350);return true;
                }
                if(convert){target=newName(local,files);replace=null;}
                Remote out=upload(c,api,target,local,files,replace);
                index.remove(file);index.put(target,record(out,local));saveIndex(c,cfg,index);CloudSync.request(c,350);return true;
            }
            if(act==DocumentPlan.Action.LOCAL_MISSING||act==DocumentPlan.Action.REMOTE_EDIT||(act==DocumentPlan.Action.CONFLICT&&("remote".equals(decision)||"both".equals(decision)))||renamed){
                if(r==null)throw new IOException("Документ отсутствует");
                if(local==null){String id=known.optString("id");if(id.isEmpty())id="cloud-"+r.key;if(byId(songs,id)!=null)id=UUID.randomUUID().toString();local=song(id,title(r.entry.name),r.words);songs.put(local);}
                else{
                    if(act==DocumentPlan.Action.CONFLICT&&"both".equals(decision)){
                        JSONObject copy=song(UUID.randomUUID().toString(),local.getString("title")+" (локальная версия)",local.getString("text"));songs.put(copy);
                    }
                    if(act==DocumentPlan.Action.CONFLICT){CloudData.preserve(c,original);SongTrash.put(c,local,null);}
                    else if(!lk.equals(r.key))SongTrash.put(c,local,null);
                    local.put("text",r.words);if(renamed)local.put("title",title(r.entry.name));
                }
                r.remember(c);
                if(!CloudSync.apply(c,cfg,canonical(data),CloudData.hash(original)))return true;
                index.remove(file);index.put(r.entry.name,record(r,local));saveIndex(c,cfg,index);CloudSync.request(c,350);return true;
            }
            // A matching filename (including a sanitized title) needs only a journal update.
            if(r!=null&&local!=null){r.remember(c);index.put(file,record(r,local));}
        }
        saveIndex(c,cfg,index);
        if(!allowNew)return false;
        // Import all newly found songs in a single local commit. The previous loop restarted
        // a complete cloud scan for every song, making a large repertoire appear stuck.
        int imported=0;
        for(Remote r:remotes.values())if(!index.has(r.entry.name)){
            JSONObject local=byKey(songs,r.key);
            if(local!=null&&!title(r.entry.name).equalsIgnoreCase(local.getString("title"))){boolean alreadyLinked=false;for(Iterator<String> it=index.keys();it.hasNext();)if(local.getString("id").equals(index.getJSONObject(it.next()).optString("id")))alreadyLinked=true;if(alreadyLinked)local=null;}
            if(local==null){
                String id="cloud-"+r.key;if(byId(songs,id)!=null)id=UUID.randomUUID().toString();local=song(id,title(r.entry.name),r.words);songs.put(local);imported++;
            }
            r.remember(c);index.put(r.entry.name,record(r,local));
        }
        if(imported>0){
            CloudSync.status(c,"Загружаем новые песни: "+imported);
            if(!sameLocal(c,cfg,original)||!CloudSync.apply(c,cfg,canonical(data),CloudData.hash(original)))return true;
            saveIndex(c,cfg,index);CloudSync.request(c,350);return true;
        }
        saveIndex(c,cfg,index);
        if(!unreadable.isEmpty())throw new IOException("Не удалось прочитать "+unreadable.size()+" документ(ов): "+unreadable.iterator().next()+". Выгрузка новых песен приостановлена; прочитанные песни сохранены.");
        Set<String> linked=new HashSet<>();for(Iterator<String> it=index.keys();it.hasNext();)linked.add(index.getJSONObject(it.next()).optString("id"));
        for(int i=0;i<songs.length();i++){JSONObject local=songs.getJSONObject(i);
            if(linked.contains(local.getString("id"))||local.getString("text").trim().isEmpty())continue;
            if(!sameLocal(c,cfg,original))return true;
            CloudSync.status(c,"Сохраняем в облако: "+local.getString("title"));
            Remote r=upload(c,api,newName(local,files),local,files,null);index.put(r.entry.name,record(r,local));saveIndex(c,cfg,index);CloudSync.request(c,350);return true;
        }
        return false;
    }
    static void restoreFolder(Context c,CloudConfig cfg,CloudApi api,byte[] local)throws Exception{
        JSONObject old=loadIndex(c,cfg),restored=new JSONObject();JSONArray songs=CloudData.validate(local).getJSONArray("songs");
        for(Iterator<String> it=old.keys();it.hasNext();){
            String file=it.next();JSONObject known=old.getJSONObject(file);JSONObject song=byId(songs,known.optString("id"));
            if(song==null&&known.optString("id").isEmpty())song=byKey(songs,known.optString("key"));
            String hash=known.optString("raw");
            if(song==null||!textKey(song.getString("text")).equals(known.optString("key"))||!hash.matches("[a-f0-9]{64}"))continue;
            File f=cache(c,hash);if(!f.isFile())continue;
            byte[] raw=new android.util.AtomicFile(f).readFully();if(!CloudData.hash(raw).equals(hash))continue;
            if(!sameLocal(c,cfg,local))throw new IOException("Локальная копия изменилась");
            api.write(file,raw,file.toLowerCase(Locale.ROOT).endsWith(".doc")?"application/msword":MIME_DOCX,null);
            CloudApi.Entry e=CloudApi.find(api.listFiles(),file);if(e==null)throw new IOException("Запись не подтверждена");
            Remote r=new Remote(c,api,e);restored.put(file,record(r,song));
        }
        saveIndex(c,cfg,restored);
    }
    static final class Mirror {
        CloudApi.Entry entry;byte[] bytes;
    }
    static Mirror mirror(CloudApi api)throws Exception{
        return mirror(api,api.listFiles());
    }
    static Mirror mirror(CloudApi api,List<CloudApi.Entry> files)throws Exception{
        Mirror m=new Mirror();
        m.entry=CloudApi.find(files,META);
        if(m.entry==null)m.entry=CloudApi.find(files,"my-concert-data.json");
        if(m.entry==null)m.entry=CloudApi.find(files,"my-concert-backup.json");
        if(m.entry==null)m.entry=CloudApi.find(files,"setlist-backup.json");
        if(m.entry!=null)m.bytes=api.read(m.entry,CloudData.LIMIT);
        return m;
    }
    static String ingestMirror(CloudApi api,List<SyncPlan.Rev> revisions,Mirror mirror)throws Exception{
        if(mirror.bytes==null)return "";
        JSONObject o;
        try{o=new JSONObject(new String(mirror.bytes,StandardCharsets.UTF_8));}catch(Exception e){throw new IOException("Некорректная структура файла "+mirror.entry.name);}
        String base=o.optString("_mc_revision","");o.remove("_mc_revision");byte[] content=canonical(o);CloudData.validate(content);
        // Existing mirror of a known revision is only a projection, not a new edit.
        List<SyncPlan.Rev> heads=SyncPlan.heads(revisions);
        SyncPlan.Rev parent=null;for(SyncPlan.Rev r:revisions)if(r.id.equals(base)){parent=r;break;}
        String hash=CloudData.hash(content);
        if(parent!=null&&hash.equals(CloudData.hash(api.download(parent))))return "";
        for(SyncPlan.Rev h:heads)if((parent==null||!parent.id.equals(h.id))&&hash.equals(CloudData.hash(api.download(h))))return "";
        // Old named backup files may describe a non-head historical revision.
        if(ServiceData.alias(mirror.entry.name))for(SyncPlan.Rev r:revisions)if(hash.equals(CloudData.hash(api.download(r))))return "";
        SyncPlan.Rev imported=api.upload(content,parent==null?Collections.emptyList():Collections.singletonList(parent.id));
        revisions.add(imported);return imported.id;
    }
    static void publishMirror(CloudApi api,Mirror before,SyncPlan.Rev head,byte[] content)throws Exception{
        JSONObject o=CloudData.validate(content);o.put("_mc_revision",head.id);
        byte[] projected=o.toString(2).getBytes(StandardCharsets.UTF_8);
        CloudApi.Entry now=CloudApi.find(api.listFiles(),META);
        if(now==null){
            api.write(META,projected,"text/plain",null);return;
        }
        // Never overwrite a hand-edited file that appeared after the sync began.
        if(before.entry==null||!before.entry.name.equalsIgnoreCase(META))return;
        byte[] current=api.read(now,CloudData.LIMIT);
        if(!Arrays.equals(current,before.bytes))return;
        if(!Arrays.equals(current,projected))api.write(now.name,projected,"text/plain",now);
    }
}
