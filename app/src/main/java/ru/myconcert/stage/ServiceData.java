package ru.myconcert.stage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

/** Only explicitly recognized My Concert files are managed; all song and unknown files are untouched. */
final class ServiceData {
    static boolean alias(String name){
        return name.equalsIgnoreCase("my-concert-data.json")||name.equalsIgnoreCase("my-concert-backup.json")||name.equalsIgnoreCase("setlist-backup.json");
    }
    static boolean managed(String name){return SyncPlan.parse(name,"")!=null||alias(name)||name.equalsIgnoreCase(FolderSync.META);}
    static boolean obsolete(String name,String current){
        return managed(name)&&!name.equalsIgnoreCase(current)&&!name.equalsIgnoreCase(FolderSync.META);
    }
    // Remove ancestors before their descendants; deleting a middle node first
    // would expose its still-present parent as a false conflicting head.
    static List<String> removalOrder(List<SyncPlan.Rev> revisions,String keep){
        Map<String,SyncPlan.Rev> remaining=new LinkedHashMap<>();
        for(SyncPlan.Rev r:revisions)remaining.put(r.id,r);
        List<String> out=new ArrayList<>();
        while(remaining.size()>1){
            SyncPlan.Rev oldest=null;
            for(SyncPlan.Rev r:remaining.values()){
                if(r.id.equals(keep))continue;
                boolean parentPresent=false;for(String parent:r.parents)if(remaining.containsKey(parent)){parentPresent=true;break;}
                if(!parentPresent){oldest=r;break;}
            }
            if(oldest==null)return Collections.emptyList();
            out.add(oldest.name);remaining.remove(oldest.id);
        }
        return out;
    }
    static void validate(String name,byte[] raw)throws Exception{
        if(SyncPlan.parse(name,"")!=null)CloudData.validate(raw);
        else{JSONObject o=new JSONObject(new String(raw,StandardCharsets.UTF_8));o.remove("_mc_revision");CloudData.validate(FolderSync.canonical(o));}
    }
    /** Copy before removing anything. Preserve even conflicting versions until resolution. */
    static boolean migrate(CloudApi root,CloudApi data,List<CloudApi.Entry> rootFiles,List<CloudApi.Entry> dst)throws Exception{
        boolean migrated=false;
        for(CloudApi.Entry e:rootFiles){
            if(!managed(e.name))continue;
            migrated=true;byte[] raw=root.read(e,CloudData.LIMIT);validate(e.name,raw);
            CloudApi.Entry there=CloudApi.find(dst,e.name);
            if(there==null){
                data.write(e.name,raw,e.name.endsWith(".json")?"application/json":"text/plain",null);
                dst=data.listFiles();there=CloudApi.find(dst,e.name);
            }
            if(there==null||!Arrays.equals(raw,data.read(there,CloudData.LIMIT))) {
                // A differing mirror may be an older copy or a hand edit. Preserve as a revision
                // only when its content is not already represented; never overwrite Data.
                if(SyncPlan.parse(e.name,"")!=null)throw new IOException("Файл "+e.name+" отличается в двух папках");
                JSONObject obj=new JSONObject(new String(raw,StandardCharsets.UTF_8));String base=obj.optString("_mc_revision","");obj.remove("_mc_revision");
                byte[] content=FolderSync.canonical(obj);List<SyncPlan.Rev> revisions=data.list();
                boolean known=false;for(SyncPlan.Rev r:revisions)if(Arrays.equals(content,data.download(r))){known=true;break;}
                if(!known){List<String> parents=new ArrayList<>();for(SyncPlan.Rev r:revisions)if(r.id.equals(base))parents.add(base);
                    data.upload(content,parents);}
            }
        }
        return migrated;
    }
    static void ingest(CloudApi data,List<SyncPlan.Rev> revisions,FolderSync.Mirror standard,List<CloudApi.Entry> dataFiles)throws Exception{
        FolderSync.ingestMirror(data,revisions,standard);
        for(CloudApi.Entry e:dataFiles){
            if(!alias(e.name)||standard.entry!=null&&e.name.equalsIgnoreCase(standard.entry.name))continue;
            FolderSync.Mirror m=new FolderSync.Mirror();m.entry=e;m.bytes=data.read(e,CloudData.LIMIT);
            FolderSync.ingestMirror(data,revisions,m);
        }
    }
    /** Delete only following a verified single head and projection, and after normal document sync. */
    static void clean(CloudApi root,CloudApi data,SyncPlan.Rev head,byte[] content)throws Exception{
        List<CloudApi.Entry> snapshot=data.listFiles();List<CloudApi.Entry> rootSnapshot=root.listFiles();
        boolean unnecessary=true;for(CloudApi.Entry e:snapshot)if(obsolete(e.name,head.name))unnecessary=false;
        for(CloudApi.Entry e:rootSnapshot)if(managed(e.name))unnecessary=false;
        if(unnecessary)return;
        List<SyncPlan.Rev> heads=SyncPlan.heads(CloudApi.revisions(snapshot));
        if(heads.size()!=1||!heads.get(0).id.equals(head.id)||!Arrays.equals(content,data.download(head)))return;
        CloudApi.Entry mirror=CloudApi.find(snapshot,FolderSync.META);
        JSONObject expected=CloudData.validate(content);expected.put("_mc_revision",head.id);
        if(mirror==null||!Arrays.equals(expected.toString(2).getBytes(StandardCharsets.UTF_8),data.read(mirror,CloudData.LIMIT)))return;
        // First remove legacy root files only if unchanged from a corresponding Data copy,
        // or if the same validated content is represented by a revision.
        for(CloudApi.Entry e:rootSnapshot){
            if(!managed(e.name))continue;
            byte[] raw=root.read(e,CloudData.LIMIT);CloudApi.Entry there=CloudApi.find(snapshot,e.name);
            boolean represented=there!=null&&Arrays.equals(raw,data.read(there,CloudData.LIMIT));
            if(!represented&&SyncPlan.parse(e.name,"")==null){
                JSONObject obj=new JSONObject(new String(raw,StandardCharsets.UTF_8));obj.remove("_mc_revision");byte[] canonical=FolderSync.canonical(obj);
                for(SyncPlan.Rev r:data.list())if(Arrays.equals(canonical,data.download(r))){represented=true;break;}
            }
            if(represented)root.delete(e);
        }
        // Never delete a version which might be needed by a root file left behind.
        for(CloudApi.Entry e:root.listFiles())if(managed(e.name))return;
        List<String> order=new ArrayList<>(removalOrder(data.list(),head.id));
        for(CloudApi.Entry e:snapshot)if(alias(e.name))order.add(e.name);
        for(String name:order){
            CloudApi.Entry e=CloudApi.find(snapshot,name);
            if(e==null||!obsolete(e.name,head.name))continue;
            // Do not touch new or modified files since the verified snapshot.
            List<SyncPlan.Rev> current=SyncPlan.heads(data.list());
            if(current.size()!=1||!current.get(0).id.equals(head.id))return;
            data.delete(e);
        }
    }
}
