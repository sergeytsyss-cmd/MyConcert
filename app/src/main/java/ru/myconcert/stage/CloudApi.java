package ru.myconcert.stage;
import android.content.Context;
import android.net.Uri;
import android.database.Cursor;
import android.provider.DocumentsContract;
import android.content.ContentResolver;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
final class CloudApi {
    static final String Y="https://cloud-api.yandex.net/v1/disk/resources";
    static final String D="https://api.dropboxapi.com/2/files/";
    static final String CONTENT="https://content.dropboxapi.com/2/files/";
    static final String YREDIRECT="https://oauth.yandex.ru/verification_code";
    final Context ctx;final CloudConfig cfg;
    final String scopedFolder,scopedDocument;
    private List<Entry> lastListing,initialListing;
    private Entry cachedRevision;
    private byte[] cachedRevisionData;
    CloudApi(Context ctx,CloudConfig cfg){this(ctx,cfg,null,null);}
    private CloudApi(Context ctx,CloudConfig cfg,String folder,String document){this.ctx=ctx;this.cfg=cfg;scopedFolder=folder;scopedDocument=document;}
    String folder(){return scopedFolder==null?cfg.folder:scopedFolder;}
    String parentId(){return scopedDocument==null?DocumentsContract.getTreeDocumentId(tree()):scopedDocument;}
    CloudApi dataFolder()throws Exception{
        if(!CloudConfig.current(ctx,cfg))throw new IOException("Подключение изменилось");
        if(cfg.saf()){
            ContentResolver cr=ctx.getContentResolver();
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree(),parentId());
            String[] cols={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE};
            try(Cursor c=cr.query(children,cols,null,null,null)){
                if(c==null)throw new IOException("Папка недоступна");
                while(c.moveToNext())if("Data".equalsIgnoreCase(c.getString(1))){
                    if(!DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(2)))throw new IOException("Папка Data занята файлом");
                    return new CloudApi(ctx,cfg,null,c.getString(0));
                }
            }
            Uri created=DocumentsContract.createDocument(cr,doc(parentId()),DocumentsContract.Document.MIME_TYPE_DIR,"Data");
            if(created==null)throw new IOException("Папка Data не создана");
            try(Cursor c=cr.query(created,cols,null,null,null)){
                if(c==null||!c.moveToFirst()||!"Data".equalsIgnoreCase(c.getString(1))||!DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(2)))throw new IOException("Папка Data не подтверждена");
                return new CloudApi(ctx,cfg,null,c.getString(0));
            }
        }
        CloudApi child=new CloudApi(ctx,cfg,path("Data"),null);
        try{child.initialListing=child.listFiles();}
        catch(MissingFolder e){child.createFolder();child.initialListing=child.lastListing;}
        return child;
    }
    static String enc(String s)throws Exception{return URLEncoder.encode(s,"UTF-8");}
    static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    static String randomVerifier() {byte[] b=new byte[32];new SecureRandom().nextBytes(b);return Base64.encodeToString(b,Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);}
    static String challenge(String verifier)throws Exception{return Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(bytes(verifier)),Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);}
    static String authUrl(CloudConfig c,String verifier)throws Exception{return authUrl(c,verifier,"","");}
    static String authUrl(CloudConfig c,String verifier,String redirect,String state)throws Exception{
        String pk="&code_challenge="+enc(challenge(verifier))+"&code_challenge_method=S256";
        if(c.yandex())return "https://oauth.yandex.ru/authorize?response_type=code&client_id="+enc(c.client)+"&redirect_uri="+enc(YREDIRECT)+"&scope="+enc("cloud_api:disk.read cloud_api:disk.write")+pk+(state.isEmpty()?"":"&state="+enc(state));
        return "https://www.dropbox.com/oauth2/authorize?client_id="+enc(c.client)+"&response_type=code&token_access_type=offline&scope="+enc("files.metadata.read files.content.read files.content.write")+pk+(redirect.isEmpty()?"":"&redirect_uri="+enc(redirect)+"&state="+enc(state));
    }
    static class Response{int status;byte[] data;Response(int s,byte[] d){status=s;data=d;}JSONObject json()throws Exception{return new JSONObject(new String(data,StandardCharsets.UTF_8));}}
    static class HttpError extends IOException {final int status;final String detail;HttpError(int s){this(s,"");}HttpError(int s,String d){super("Сервис облака ответил HTTP "+s);status=s;detail=d;}}
    static Response request(String url,String method,Map<String,String> headers,byte[] data,int limit,boolean redirect)throws Exception{
        CloudAccess.check();URL u=new URL(url);if(!"https".equals(u.getProtocol())||u.getUserInfo()!=null)throw new IOException("Небезопасный адрес облака");
        HttpsURLConnection h=(HttpsURLConnection)u.openConnection();h.setConnectTimeout(FolderDiscovery.timeout(15000));h.setReadTimeout(FolderDiscovery.timeout(30000));h.setRequestMethod(method);h.setInstanceFollowRedirects(redirect);
        try{
            CloudAccess.attach(h);
            for(Map.Entry<String,String> e:headers.entrySet())h.setRequestProperty(e.getKey(),e.getValue());
            if(data!=null){h.setDoOutput(true);h.setFixedLengthStreamingMode(data.length);try(OutputStream out=h.getOutputStream()){out.write(data);}}
            CloudAccess.check();FolderDiscovery.check();int code=h.getResponseCode();CloudAccess.check();FolderDiscovery.check();InputStream in=code>=200&&code<300?h.getInputStream():h.getErrorStream();
            if(code>=300){if(in==null)return new Response(code,new byte[0]);try(InputStream err=in){return new Response(code,readWithinSearchBudget(err,65536));}}
            if(in==null)return new Response(code,new byte[0]);
            try(InputStream s=in){return new Response(code,readWithinSearchBudget(s,limit));}
        }finally{CloudAccess.detach(h);h.disconnect();}
    }
    private static byte[] readWithinSearchBudget(InputStream source,int limit)throws IOException{
        // A slow stream must not extend discovery forever by emitting occasional bytes.
        FilterInputStream guarded=new FilterInputStream(source){
            @Override public int read()throws IOException{CloudAccess.checkCancelled();FolderDiscovery.check();int value=super.read();CloudAccess.checkCancelled();FolderDiscovery.check();return value;}
            @Override public int read(byte[] b,int off,int len)throws IOException{CloudAccess.checkCancelled();FolderDiscovery.check();int n=in.read(b,off,len);CloudAccess.checkCancelled();FolderDiscovery.check();return n;}
        };
        byte[] bytes=Importer.readLimited(guarded,limit);CloudAccess.check();return bytes;
    }
    static JSONObject token(CloudConfig c,String form)throws Exception{
        String url=c.yandex()?"https://oauth.yandex.ru/token":"https://api.dropboxapi.com/oauth2/token";
        Map<String,String> h=Collections.singletonMap("Content-Type","application/x-www-form-urlencoded");
        Response r=request(url,"POST",h,bytes(form),1024*1024,false);if(r.status!=200)throw new HttpError(r.status);return r.json();
    }
    static void fillToken(CloudConfig c,JSONObject o)throws Exception{
        c.access=o.getString("access_token");c.refresh=o.optString("refresh_token",c.refresh);
        long seconds=o.optLong("expires_in",3600);c.expires=System.currentTimeMillis()+Math.min(seconds,315360000L)*1000L;
        if(c.access.isEmpty())throw new IOException("Сервис не выдал токен доступа");
    }
    static void exchange(CloudConfig c,String code,String verifier,String redirect)throws Exception{
        String f="grant_type=authorization_code&client_id="+enc(c.client)+"&code="+enc(code)+"&code_verifier="+enc(verifier);
        if(!redirect.isEmpty()&&!c.yandex())f+="&redirect_uri="+enc(redirect);
        fillToken(c,token(c,f));
    }
    void ensureToken(boolean force)throws Exception{
        long now=System.currentTimeMillis();
        boolean early=cfg.yandex()&&!cfg.secret.isEmpty()&&cfg.expires<=now+7L*24*3600*1000&&cfg.refreshChecked<now-12L*3600*1000;
        if(!force&&!early&&cfg.expires>now+120000)return;
        if(cfg.refresh.isEmpty())throw new IOException("Нужна повторная авторизация облака: срок действия токена истёк.");
        if(cfg.yandex()&&cfg.secret.isEmpty())throw new IOException("Нужна повторная авторизация Яндекс Диска. Для автопродления добавьте секретный ключ в настройках облака.");
        String form="grant_type=refresh_token&client_id="+enc(cfg.client)+"&refresh_token="+enc(cfg.refresh);
        if(cfg.yandex())form+="&client_secret="+enc(cfg.secret);
        try{fillToken(cfg,token(cfg,form));}catch(Exception e){
            if(!force&&early&&cfg.expires>now+120000){cfg.refreshChecked=now;CloudConfig.saveCurrent(ctx,cfg);return;}throw e;
        }cfg.refreshChecked=now;
        if(!CloudConfig.saveCurrent(ctx,cfg))throw new IOException("Подключение было изменено");
    }
    Map<String,String> auth(){Map<String,String> h=new HashMap<>();h.put("Authorization",(cfg.yandex()?"OAuth ":"Bearer ")+cfg.access);return h;}
    Response authed(String method,String url,Map<String,String> extra,byte[] body,int limit)throws Exception{
        ensureToken(false);
        boolean refreshed=false,read="GET".equals(method)&&cfg.yandex();
        int retries=0;
        while(true){
            CloudAccess.check();FolderDiscovery.check();if(!CloudConfig.current(ctx,cfg))throw new IOException("Подключение изменилось");
            Map<String,String> h=auth();h.putAll(extra);
            Response r;
            try{r=request(url,method,h,body,limit,false);}
            catch(java.net.SocketTimeoutException|java.net.ConnectException|java.net.UnknownHostException e){
                CloudAccess.check();if(!read||retries>=2)throw e;
                CloudSync.status(ctx,"Нет ответа Яндекс Диска. Повторяем чтение ("+(retries+2)+" из 3)…");
                Thread.sleep(FolderDiscovery.timeout(1000*(++retries)));FolderDiscovery.check();continue;
            }
            if(r.status==401&&!refreshed){refreshed=true;ensureToken(true);continue;}
            if(read&&YandexReadPolicy.transientStatus(r.status)&&retries<2){
                CloudSync.status(ctx,"Яндекс Диск: HTTP "+r.status+". Повторяем запрос ("+(retries+2)+" из 3)…");
                Thread.sleep(FolderDiscovery.timeout(1000*(++retries)));FolderDiscovery.check();continue;
            }
            if(r.status<200||r.status>=300)throw new HttpError(r.status,new String(r.data,StandardCharsets.UTF_8));
            return r;
        }
    }
    JSONObject rpc(String endpoint,JSONObject o)throws Exception{return authed("POST",D+endpoint,Collections.singletonMap("Content-Type","application/json"),bytes(o.toString()),8*1024*1024).json();}
    static final class Entry {
        final String name,modified,version,docId;final long size;
        Entry(String n,String m,String v,long s,String id){name=n;modified=m;version=v;size=s;docId=id;}
    }
    static String normalizeFolder(String path){
        String p=path.trim().replace('\\','/');if(p.startsWith("disk:"))p=p.substring(5);if(p.isEmpty()||"/".equals(p))return "/";
        if(!p.startsWith("/"))p="/"+p;while(p.endsWith("/")&&p.length()>1)p=p.substring(0,p.length()-1);
        for(String part:p.substring(1).split("/",-1))if(part.isEmpty()||part.equals(".")||part.equals(".."))throw new IllegalArgumentException("Некорректная папка");
        return p;
    }
    String path(String name){return folder().equals("/")?("/"+name):(folder()+"/"+name);}
    String folderPath(){return folder().equals("/")?"":folder();}
    static String headerJson(JSONObject o){String in=o.toString();StringBuilder b=new StringBuilder();for(int i=0;i<in.length();i++){char ch=in.charAt(i);if(ch>126)b.append(String.format(Locale.ROOT,"\\u%04x",(int)ch));else b.append(ch);}return b.toString();}
    Uri tree(){return Uri.parse(cfg.treeUri);}
    Uri doc(String id){return DocumentsContract.buildDocumentUriUsingTree(tree(),id);}
    List<Entry> listSaf()throws Exception{
        Uri t=tree(),children=DocumentsContract.buildChildDocumentsUriUsingTree(t,parentId());
        ContentResolver cr=ctx.getContentResolver();String[] columns={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_LAST_MODIFIED,DocumentsContract.Document.COLUMN_SIZE};
        ArrayList<Entry> a=new ArrayList<>();
        try(Cursor root=cr.query(doc(parentId()),new String[]{DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null)){
            if(root==null||!root.moveToFirst()||!DocumentsContract.Document.MIME_TYPE_DIR.equals(root.getString(0)))throw new IOException("Папка недоступна; подключите её заново");
        }
        try(Cursor cur=cr.query(children,columns,null,null,null)){
            if(cur==null)throw new IOException("Папка недоступна");
            while(cur.moveToNext()){
                if(DocumentsContract.Document.MIME_TYPE_DIR.equals(cur.getString(2)))continue;
                String id=cur.getString(0),n=cur.getString(1);long modified=cur.isNull(3)?0:cur.getLong(3),size=cur.isNull(4)?-1:cur.getLong(4);
                if(n!=null)a.add(new Entry(n,modified>0?new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.ROOT).format(new Date(modified)):"",id+":"+modified+":"+size,size,id));
            }
        }
        return a;
    }
    static final class MissingFolder extends IOException {}
    boolean missing(HttpError e){
        if(cfg.yandex())return e.status==404;
        if(e.status!=409)return false;
        try{JSONObject error=new JSONObject(e.detail).getJSONObject("error");
            return "path".equals(error.optString(".tag"))&&"not_found".equals(error.getJSONObject("path").optString(".tag"));
        }catch(Exception ignored){return false;}
    }
    List<Entry> listFiles()throws Exception{
        lastListing=null;
        if(cfg.saf()){lastListing=listSaf();return lastListing;}
        try{lastListing=listRemote();return lastListing;}catch(HttpError e){if(missing(e))throw new MissingFolder();throw e;}
    }
    List<Entry> takeInitialListing()throws Exception{
        List<Entry> initial=initialListing;initialListing=null;return initial==null?listFiles():initial;
    }
    void createFolder()throws Exception{
        if(cfg.saf())throw new IOException("Подключите папку заново");
        try{listFiles();return;}catch(MissingFolder expected){}
        if(cfg.yandex())authed("PUT",Y+"?path="+enc("disk:"+folder()),Collections.emptyMap(),new byte[0],1024*1024);
        else rpc("create_folder_v2",new JSONObject().put("path",folder()).put("autorename",false));
        listFiles();
    }
    void delete(Entry expected)throws Exception{
        if(!ServiceData.managed(expected.name))throw new IOException("Удаление документов из приложения запрещено");
        Entry now=find(listFiles(),expected.name);
        if(now==null||!now.version.equals(expected.version))throw new IOException("Файл изменился в облаке");
        if(!CloudConfig.current(ctx,cfg))throw new IOException("Подключение изменилось");
        if(cfg.saf()){if(!DocumentsContract.deleteDocument(ctx.getContentResolver(),doc(now.docId)))throw new IOException("Не удалось удалить файл");}
        else if(cfg.yandex())authed("DELETE",Y+"?path="+enc("disk:"+path(now.name))+"&permanently=false",Collections.emptyMap(),null,1024*1024);
        else rpc("delete_v2",new JSONObject().put("path",path(now.name)).put("parent_rev",now.version));
        if(find(listFiles(),now.name)!=null)throw new IOException("Удаление ещё не завершено");
    }
    static final class YPage{
        final JSONArray items;final int total,limit;
        YPage(JSONObject resource,String expected,int offset,int maximum)throws Exception{
            if(!"dir".equals(resource.optString("type")))throw new IOException("Папка: указанный путь не является папкой");
            String actual=resource.optString("path","");
            if(actual.isEmpty()||!normalizeFolder(actual).equals(normalizeFolder(expected)))throw new IOException("Папка: сервер вернул другой путь");
            JSONObject embedded=resource.optJSONObject("_embedded");
            // Yandex documents omission of _embedded for an empty directory in a full response.
            if(embedded==null){
                if(offset!=0||resource.has("_embedded"))throw new IOException("Папка: сервер вернул неполный список");
                items=new JSONArray();total=0;limit=maximum;return;
            }
            if(embedded.optInt("offset",offset)!=offset)throw new IOException("Папка: сервер вернул другую страницу");
            items=embedded.getJSONArray("items");total=embedded.optInt("total",-1);limit=embedded.optInt("limit",maximum);
            if(limit<=0||items.length()>limit)throw new IOException("Папка: сервер вернул некорректную страницу");
        }
    }
    YPage yandexPage(String path,int offset)throws Exception{
        // Full resource response avoids problems from partial field projections.
        try{return new YPage(authed("GET",YandexReadPolicy.listingUrl(Y,path,offset,100,false),Collections.emptyMap(),null,8*1024*1024).json(),path,offset,100);}
        catch(HttpError first){
            if(!YandexReadPolicy.fallbackStatus(first.status))throw first;
            CloudSync.status(ctx,"Проверяем папку другим способом: "+path+"…");
            try{return new YPage(authed("GET",YandexReadPolicy.listingUrl(Y,path,offset,50,true),Collections.emptyMap(),null,8*1024*1024).json(),path,offset,50);}
            catch(HttpError second){
                if(YandexReadPolicy.confirmedMissing(first.status,second.status))throw second;
                // Do not turn a server failure into a false absence.
                if(second.status==404)throw first;
                throw second;
            }
        }
    }
    List<String> directories(String folder)throws Exception{
        ArrayList<String> out=new ArrayList<>();
        if(cfg.yandex()){
            int offset=0;
            for(int page=0;page<50;page++){
                YPage result=yandexPage(folder,offset);JSONArray a=result.items;
                for(int i=0;i<a.length();i++){JSONObject f=a.getJSONObject(i);if(!"dir".equals(f.optString("type")))continue;
                    String path=f.optString("path");if(path.startsWith("disk:"))path=path.substring(5);
                    if(!path.startsWith("/"))path=(folder.equals("/")?"":folder)+"/"+f.getString("name");out.add(path);}
                if(YandexReadPolicy.complete(offset,a.length(),result.limit,result.total))return out;offset+=a.length();
            }
        }else{
            JSONObject o=rpc("list_folder",new JSONObject().put("path",folder.equals("/")?"":folder).put("recursive",false).put("include_deleted",false).put("limit",200));
            for(int page=0;page<50;page++){
                JSONArray a=o.getJSONArray("entries");for(int i=0;i<a.length();i++){JSONObject f=a.getJSONObject(i);if("folder".equals(f.optString(".tag")))out.add(f.getString("path_display"));}
                if(!o.optBoolean("has_more"))return out;o=rpc("list_folder/continue",new JSONObject().put("cursor",o.getString("cursor")));
            }
        }
        throw new IOException("Слишком много папок для автоматического поиска");
    }
    FolderDiscovery.Result discover()throws Exception{
        return FolderDiscovery.find(this::directories,FolderDiscovery.leaf(cfg.folder),3,Integer.MAX_VALUE);
    }
    List<Entry> listRemote()throws Exception{
        ArrayList<Entry> out=new ArrayList<>();
        if(cfg.yandex()){
            int offset=0;for(int page=0;page<200;page++){
                YPage result=yandexPage(folder(),offset);JSONArray a=result.items;for(int i=0;i<a.length();i++){JSONObject f=a.getJSONObject(i);if(!"file".equals(f.optString("type")))continue;out.add(new Entry(f.getString("name"),f.optString("modified"),f.optString("md5",f.optString("modified")),f.optLong("size",-1),f.optString("resource_id")));}
                if(YandexReadPolicy.complete(offset,a.length(),result.limit,result.total))return out;offset+=a.length();
            }
        }else{
            JSONObject o=rpc("list_folder",new JSONObject().put("path",folderPath()).put("recursive",false).put("include_deleted",false).put("limit",200));
            for(int page=0;page<200;page++){
                JSONArray a=o.getJSONArray("entries");for(int i=0;i<a.length();i++){JSONObject f=a.getJSONObject(i);if(!"file".equals(f.optString(".tag")))continue;out.add(new Entry(f.getString("name"),f.optString("server_modified"),f.optString("rev"),f.optLong("size",-1),f.optString("id")));}
                if(!o.optBoolean("has_more"))return out;o=rpc("list_folder/continue",new JSONObject().put("cursor",o.getString("cursor")));
            }
        }
        throw new IOException("Слишком большая выбранная папка");
    }
    static Entry find(List<Entry> files,String name){for(Entry e:files)if(e.name.equalsIgnoreCase(name))return e;return null;}
    static Entry findExact(List<Entry> files,String name){for(Entry e:files)if(e.name.equals(name))return e;return null;}
    /** Native same-folder move, never copy/delete or overwrite. The caller journals
     * the requested destination before sending this request. */
    Entry moveSong(Entry expected,String target,String rawHash)throws Exception{
        if(!FolderSync.document(expected.name)||!FolderSync.document(target)||target.contains("/")||target.contains("\\")||
                !RenamePlan.extension(expected.name).equals(RenamePlan.extension(target)))
            throw new IOException("Некорректное имя документа");
        List<Entry> files=listFiles();
        Entry now=findExact(files,expected.name);
        if(now==null||!now.version.equals(expected.version)||!CloudData.hash(read(now,25*1024*1024)).equals(rawHash))
            throw new IOException("Исходный файл изменился в облаке");
        for(Entry e:files)if(!e.name.equals(now.name)&&e.name.equalsIgnoreCase(target))throw new IOException("Имя файла уже занято: "+target);
        if(!CloudConfig.current(ctx,cfg))throw new IOException("Подключение изменилось");
        if(cfg.yandex()){
            authed("POST",Y+"/move?from="+enc("disk:"+path(now.name))+"&path="+enc("disk:"+path(target))+"&overwrite=false&force_async=false",Collections.emptyMap(),new byte[0],1024*1024);
        }else if(!cfg.saf()){
            rpc("move_v2",new JSONObject().put("from_path",path(now.name)).put("to_path",path(target)).put("autorename",false).put("allow_shared_folder",false).put("allow_ownership_transfer",false));
        }else throw new IOException("Переименование доступно для Яндекс Диска и Dropbox");
        for(int i=0;i<5;i++){
            CloudAccess.check();files=listFiles();Entry moved=findExact(files,target);
            if(moved!=null&&findExact(files,now.name)==null&&CloudData.hash(read(moved,25*1024*1024)).equals(rawHash))return moved;
            if(i<4)Thread.sleep(500L*(i+1));
        }
        throw new IOException("Переименование пока не подтверждено");
    }
    List<SyncPlan.Rev> list()throws Exception{return revisions(listFiles());}
    static List<SyncPlan.Rev> revisions(List<Entry> files){ArrayList<SyncPlan.Rev> rr=new ArrayList<>();for(Entry e:files){SyncPlan.Rev r=SyncPlan.parse(e.name,e.modified);if(r!=null)rr.add(r);}return rr;}
    byte[] read(Entry entry,int limit)throws Exception{
        if(entry.size>limit)throw new IOException("Слишком большой файл");
        if(cfg.saf()){
            try(InputStream in=ctx.getContentResolver().openInputStream(doc(entry.docId))){if(in==null)throw new IOException("Файл недоступен");return Importer.readLimited(in,limit);}
        }
        if(cfg.yandex()){
            String href=authed("GET",Y+"/download?path="+enc("disk:"+path(entry.name)),Collections.emptyMap(),null,1024*1024).json().getString("href");
            Response x=request(href,"GET",Collections.emptyMap(),null,limit,true);if(x.status!=200)throw new HttpError(x.status);return x.data;
        }else{
            Map<String,String> h=Collections.singletonMap("Dropbox-API-Arg",headerJson(new JSONObject().put("path",path(entry.name))));
            return authed("POST",CONTENT+"download",h,null,limit).data;
        }
    }
    byte[] download(SyncPlan.Rev r)throws Exception{
        Entry e=lastListing==null?null:find(lastListing,r.name);
        if(e==null)e=find(listFiles(),r.name);
        if(e==null)throw new IOException("Облачная копия отсутствует");
        if(cachedRevision!=null&&e.name.equals(cachedRevision.name)&&e.version.equals(cachedRevision.version)&&e.size==cachedRevision.size&&SyncFingerprint.strong(cfg.provider,e.version))return cachedRevisionData;
        byte[] data=read(e,CloudData.LIMIT);CloudData.validate(data);cachedRevision=e;cachedRevisionData=data;return data;
    }
    void write(String name,byte[] data,String mime,Entry expected)throws Exception{
        lastListing=null;
        if(!CloudConfig.current(ctx,cfg))throw new IOException("Подключение изменилось");
        if(cfg.saf()){
            ContentResolver cr=ctx.getContentResolver();Uri target;
            Entry now=find(listFiles(),name);
            if(expected==null){
                if(now!=null)throw new IOException("Файл уже существует");
                target=DocumentsContract.createDocument(cr,doc(parentId()),mime,name);
                if(target==null)throw new IOException("Не удалось создать файл в папке");
                try(Cursor cur=cr.query(target,new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){
                    if(cur!=null&&cur.moveToFirst()&&!name.equalsIgnoreCase(cur.getString(0))){
                        try{DocumentsContract.deleteDocument(cr,target);}catch(Exception ignored){}
                        throw new IOException("Имя файла изменено поставщиком хранилища");
                    }
                }
            }else{
                if(now==null||!now.version.equals(expected.version))throw new IOException("Файл изменился в облаке");
                target=doc(now.docId);
            }
            try(OutputStream out=cr.openOutputStream(target,"wt")){if(out==null)throw new IOException("Не удалось открыть файл на запись");out.write(data);}
            // Some providers append a suffix or change a name; verify the created item.
            return;
        }
        if(cfg.yandex()){
            if(expected!=null){Entry now=find(listFiles(),name);if(now==null||!now.version.equals(expected.version))throw new IOException("Файл изменился в облаке");}
            String href=authed("GET",Y+"/upload?path="+enc("disk:"+path(name))+"&overwrite="+(expected!=null),Collections.emptyMap(),null,1024*1024).json().getString("href");
            if(!CloudConfig.current(ctx,cfg))throw new IOException("Подключение изменилось");
            Response x=request(href,"PUT",Collections.singletonMap("Content-Type","application/octet-stream"),data,1024*1024,false);
            if(x.status!=201&&x.status!=200)throw new HttpError(x.status);lastListing=null;
        }else{
            Map<String,String> h=new HashMap<>();h.put("Content-Type","application/octet-stream");
            Object mode=expected==null?"add":new JSONObject().put(".tag","update").put("update",expected.version);
            h.put("Dropbox-API-Arg",headerJson(new JSONObject().put("path",path(name)).put("mode",mode).put("autorename",false).put("strict_conflict",true).put("mute",true)));
            authed("POST",CONTENT+"upload",h,data,1024*1024);lastListing=null;
        }
    }
    SyncPlan.Rev upload(byte[] data,List<String> parents)throws Exception{
        CloudData.validate(data);String id=UUID.randomUUID().toString().replace("-","").substring(0,16),name=SyncPlan.name(id,parents);
        write(name,data,"application/json",null);return SyncPlan.parse(name,"");
    }
}
