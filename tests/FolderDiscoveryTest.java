package ru.myconcert.stage;
import java.util.*;
public class FolderDiscoveryTest {
    static void ok(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        Map<String,List<String>> dirs=new HashMap<>();
        dirs.put("/",Arrays.asList("/Музыка","/Другое"));
        dirs.put("/Музыка",Arrays.asList("/Музыка/Тексты песен"));
        dirs.put("/Другое",Collections.emptyList());
        FolderDiscovery.Source source=p->dirs.getOrDefault(p,Collections.emptyList());
        FolderDiscovery.Result r=FolderDiscovery.find(source,"Тексты песен",4,60);
        ok(r.complete&&r.matches.equals(Arrays.asList("/Музыка/Тексты песен")));
        dirs.put("/Другое",Arrays.asList("/Другое/ТЕКСТЫ  ПЕСЕН"));
        r=FolderDiscovery.find(source,"Тексты песен",4,60);
        ok(r.complete&&r.matches.size()==2);
        r=FolderDiscovery.find(source,"Тексты песен",4,1);ok(!r.complete);
        boolean failed=false;try{FolderDiscovery.find(p->{throw new java.io.IOException("offline");},"Тексты песен",4,60);}catch(java.io.IOException e){failed=true;}ok(failed);
        ok(FolderDiscovery.key("Тексты\u00a0песен").equals(FolderDiscovery.key("тексты песен")));
        dirs.clear();dirs.put("/",Arrays.asList("/A","/B"));dirs.put("/A",Arrays.asList("/A/C"));dirs.put("/A/C",Arrays.asList("/A/C/Тексты песен"));dirs.put("/B",Arrays.asList("/B/C"));dirs.put("/B/C",Arrays.asList("/B/C/D"));dirs.put("/B/C/D",Arrays.asList("/B/C/D/Тексты песен"));
        r=FolderDiscovery.find(source,"Тексты песен",3,Integer.MAX_VALUE);
        ok(r.complete&&r.matches.equals(Arrays.asList("/A/C/Тексты песен")));
        dirs.clear();dirs.put("/",Arrays.asList("/A","/B"));dirs.put("/A",Arrays.asList("/A/Тексты песен","/A/deeper"));dirs.put("/B",Arrays.asList("/B/other"));
        final List<String> visited=new ArrayList<>();
        r=FolderDiscovery.find(path->{visited.add(path);return source.children(path);},"Тексты песен",3,100);
        ok(r.complete&&r.matches.equals(Arrays.asList("/A/Тексты песен"))&&visited.equals(Arrays.asList("/","/A","/B")));
        dirs.put("/B",Arrays.asList("/B/Тексты песен"));
        r=FolderDiscovery.find(source,"Тексты песен",3,2);
        ok(!r.complete&&r.matches.equals(Arrays.asList("/A/Тексты песен")));
        final long[] now={0};
        try(FolderDiscovery.Budget b=new FolderDiscovery.Budget(100,()->now[0])){
            ok(FolderDiscovery.timeout(200)==100);now[0]=100;
            r=FolderDiscovery.find(source,"Тексты песен",3,100);ok(!r.complete&&r.matches.isEmpty());
            b.close();ok(FolderDiscovery.timeout(200)==200);
        }
        ok(FolderDiscovery.timeout(200)==200);
        System.out.println("FolderDiscoveryTest: nearest level, ambiguity, timeout and budget checks passed");
    }
}
