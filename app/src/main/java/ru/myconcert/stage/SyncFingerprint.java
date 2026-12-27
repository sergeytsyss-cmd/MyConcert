package ru.myconcert.stage;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** A directory snapshot is usable only with trustworthy content versions for every managed entry.
 * File names are included, so additions, removals and renames always invalidate it. */
final class SyncFingerprint {
    static boolean strong(String provider,String version) {
        if("yandex".equals(provider))return version!=null&&version.matches("[0-9a-fA-F]{32}");
        return "dropbox".equals(provider)&&version!=null&&!version.isEmpty();
    }
    static String hex(byte[] bytes){
        char[] out=new char[bytes.length*2];String digits="0123456789abcdef";
        for(int i=0;i<bytes.length;i++){out[i*2]=digits.charAt((bytes[i]&255)>>>4);out[i*2+1]=digits.charAt(bytes[i]&15);}
        return new String(out);
    }
    static final class Row {
        final String name,version,modified;final long size;
        Row(String name,String version,String modified,long size){this.name=name;this.version=version;this.modified=modified;this.size=size;}
    }
    static String of(String provider,Collection<Row> rows)throws Exception{
        List<Row> ordered=new ArrayList<>(rows);ordered.sort(Comparator.comparing(r->r.name));
        Set<String> names=new HashSet<>();StringBuilder b=new StringBuilder();
        for(Row r:ordered){
            if(!strong(provider,r.version)||r.size<0||!names.add(r.name.toLowerCase(Locale.ROOT)))return "";
            field(b,r.name);field(b,r.version);field(b,r.modified);field(b,Long.toString(r.size));
        }
        return hex(MessageDigest.getInstance("SHA-256").digest(b.toString().getBytes(StandardCharsets.UTF_8)));
    }
    private static void field(StringBuilder b,String s){b.append(s.length()).append(':').append(s);}
    static boolean matches(String current,String previous){return current!=null&&!current.isEmpty()&&current.equals(previous);}
}
