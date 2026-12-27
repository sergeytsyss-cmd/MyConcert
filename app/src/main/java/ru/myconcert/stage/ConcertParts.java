package ru.myconcert.stage;
import java.util.*;
/** One concert, one to five ordered sections. Flat order is the stage sequence. */
final class ConcertParts {
    static final int MAX=5;
    private final ArrayList<ArrayList<String>> parts=new ArrayList<>();
    ConcertParts(){parts.add(new ArrayList<>());}
    int count(){return parts.size();}
    ArrayList<String> part(int i){return parts.get(i);}
    int clamp(int i){return Math.max(0,Math.min(count()-1,i));}
    int total(){int n=0;for(List<String> p:parts)n+=p.size();return n;}
    int offset(int i){int n=0;for(int j=0;j<i;j++)n+=part(j).size();return n;}
    ArrayList<String> flat(){ArrayList<String> out=new ArrayList<>();for(List<String> p:parts)out.addAll(p);return out;}
    ArrayList<Integer> sizes(){ArrayList<Integer> out=new ArrayList<>();for(List<String> p:parts)out.add(p.size());return out;}
    int partAt(int index){if(index<0||index>=total())throw new IndexOutOfBoundsException();for(int i=0;i<count();i++){if(index<part(i).size())return i;index-=part(i).size();}throw new IndexOutOfBoundsException();}
    /** One-based display number, reset for each section; flat index remains the playback cursor. */
    int numberInPart(int index){return index-offset(partAt(index))+1;}
    String positionLabel(int index){return (partAt(index)+1)+" отд / "+numberInPart(index);}
    int flatIndex(int section,int row){if(section<0||section>=count()||row<0||row>=part(section).size())throw new IndexOutOfBoundsException();return offset(section)+row;}
    String songAt(int index){int p=partAt(index);return part(p).get(index-offset(p));}
    int firstIn(int section){return part(section).isEmpty()?-1:offset(section);}
    int firstAtOrAfter(int section){for(int i=clamp(section);i<count();i++)if(!part(i).isEmpty())return offset(i);return -1;}
    void resize(int n){
        if(n<1||n>MAX)throw new IllegalArgumentException("Число отделений от 1 до 5");
        while(parts.size()<n)parts.add(new ArrayList<>());
        if(parts.size()>n){ArrayList<String> last=part(n-1);for(int i=n;i<parts.size();i++)last.addAll(part(i));while(parts.size()>n)parts.remove(parts.size()-1);}
    }
    void removeEvery(String id){for(ArrayList<String> p:parts)p.removeIf(id::equals);}
    void move(int source,int item,int target){if(source==target)return;String id=part(source).remove(item);part(target).add(id);}
    static ConcertParts fromFlat(List<String> songs,List<Integer> sizes){
        ConcertParts result=new ConcertParts();
        if(sizes==null){result.part(0).addAll(songs);return result;}
        if(sizes.isEmpty()||sizes.size()>MAX)throw new IllegalArgumentException("Некорректное число отделений");
        result.resize(sizes.size());int pos=0;
        for(int i=0;i<sizes.size();i++){int size=sizes.get(i);if(size<0||size>songs.size()-pos)throw new IllegalArgumentException("Некорректный состав отделения");result.part(i).addAll(songs.subList(pos,pos+size));pos+=size;}
        if(pos!=songs.size())throw new IllegalArgumentException("Несовпадение состава концерта");
        return result;
    }
}
