package ru.myconcert.stage;
import java.util.*;
import org.json.*;
/** JSON adapter for a three-way merge. No cloud format or object IDs change. */
final class ProjectMerge {
    static String canonical(Object v)throws JSONException{
        if(v==null||v==JSONObject.NULL)return "null";
        if(v instanceof JSONObject){
            JSONObject o=(JSONObject)v;ArrayList<String> keys=new ArrayList<>();for(Iterator<String> it=o.keys();it.hasNext();)keys.add(it.next());Collections.sort(keys);
            StringBuilder b=new StringBuilder("{");for(String k:keys){if(b.length()>1)b.append(',');b.append(JSONObject.quote(k)).append(':').append(canonical(o.get(k)));}return b.append('}').toString();
        }
        if(v instanceof JSONArray){JSONArray a=(JSONArray)v;StringBuilder b=new StringBuilder("[");for(int i=0;i<a.length();i++){if(i>0)b.append(',');b.append(canonical(a.get(i)));}return b.append(']').toString();}
        if(v instanceof String)return JSONObject.quote((String)v);
        if(v instanceof Number)return JSONObject.numberToString((Number)v);
        return v.toString();
    }
    static LinkedHashMap<String,String> records(JSONObject o,String key)throws Exception{
        LinkedHashMap<String,String> map=new LinkedHashMap<>();JSONArray a=o.getJSONArray(key);
        for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);map.put(x.getString("id"),canonical(x));}
        return map;
    }
    static boolean equivalent(byte[] local,byte[] remote)throws Exception{
        JSONObject l=CloudData.validate(local),r=CloudData.validate(remote);
        l.remove("active");r.remove("active");
        return canonical(l).equals(canonical(r));
    }
    static byte[] merge(byte[] ancestor,byte[] local,byte[] remote)throws Exception{
        return merge(ancestor,local,remote,false);
    }
    static byte[] merge(byte[] ancestor,byte[] local,byte[] remote,boolean preferRemote)throws Exception{
        JSONObject b=CloudData.validate(ancestor),l=CloudData.validate(local),r=CloudData.validate(remote);
        JSONObject out=new JSONObject(new String(remote,java.nio.charset.StandardCharsets.UTF_8));
        try{
            for(String key:Arrays.asList("songs","programs")){
                LinkedHashMap<String,String> merged=RevisionMerge.records(records(b,key),records(l,key),records(r,key),preferRemote);
                JSONArray a=new JSONArray();
                Map<String,JSONObject> originals=new HashMap<>();
                for(JSONObject side:Arrays.asList(l,r)){JSONArray rows=side.getJSONArray(key);for(int i=0;i<rows.length();i++){JSONObject x=rows.getJSONObject(i);originals.put(canonical(x),x);}}
                for(String v:merged.values())a.put(originals.get(v));
                out.put(key,a);
            }
            // Display preferences are not user-created content. In case of a simultaneous
            // preference change, the last published cloud value takes precedence.
            Set<String> keys=new LinkedHashSet<>();for(JSONObject o:Arrays.asList(b,l,r))for(Iterator<String> it=o.keys();it.hasNext();)keys.add(it.next());
            keys.removeAll(Arrays.asList("songs","programs","format","version","active"));
            for(String k:keys){
                String bv=b.has(k)?canonical(b.get(k)):null,lv=l.has(k)?canonical(l.get(k)):null,rv=r.has(k)?canonical(r.get(k)):null;
                String chosen;try{chosen=RevisionMerge.choose(bv,lv,rv);}catch(RevisionMerge.Collision overlap){chosen=rv;}
                if(Objects.equals(chosen,rv))continue;
                if(l.has(k))out.put(k,l.get(k));else out.remove(k);
            }
            byte[] bytes=FolderSync.canonical(out);CloudData.validate(bytes);return bytes;
        }catch(RevisionMerge.Collision|JSONException|java.io.IOException overlap){return null;}
    }
}
