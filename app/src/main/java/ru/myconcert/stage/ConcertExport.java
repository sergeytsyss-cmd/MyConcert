package ru.myconcert.stage;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipOutputStream;

/** A document containing only a title and ordered song names; no cloud state or lyrics. */
final class ConcertExport {
    static final String MIME="application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    static final String[] PARTS={"Первое отделение:","Второе отделение:","Третье отделение:","Четвёртое отделение:","Пятое отделение:"};
    final String title;
    final List<List<String>> parts;
    ConcertExport(String title,List<? extends List<String>> sections){
        if(sections.isEmpty()||sections.size()>PARTS.length)throw new IllegalArgumentException("Число отделений от 1 до 5");
        this.title=singleLine(title);List<List<String>> copy=new ArrayList<>();
        for(List<String> section:sections){List<String> songs=new ArrayList<>();for(String song:section)songs.add(singleLine(song));copy.add(Collections.unmodifiableList(songs));}
        this.parts=Collections.unmodifiableList(copy);
    }
    static String singleLine(String value){return value.replace('\r',' ').replace('\n',' ').replace('\t',' ').trim();}
    static String baseName(String title){
        String name=singleLine(title).replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]","_").replaceAll("^[. ]+|[. ]+$","");
        if(name.isEmpty())name="Концерт";
        // Keep room for the extension and the numeric suffix even with Cyrillic filenames.
        StringBuilder out=new StringBuilder();int bytes=0;
        for(int i=0;i<name.length();){int cp=name.codePointAt(i);String piece=new String(Character.toChars(cp));int n=piece.getBytes(StandardCharsets.UTF_8).length;if(bytes+n>180)break;out.append(piece);bytes+=n;i+=Character.charCount(cp);}
        name=out.toString().replaceAll("[. ]+$","");return name.isEmpty()?"Концерт":name;
    }
    static String filename(String base,int index){return base+(index<=1?"":" ("+index+")")+".docx";}
    static int indexOf(String base,String name){
        String b=base.toLowerCase(Locale.ROOT),n=name.toLowerCase(Locale.ROOT);
        if(n.equals(b+".docx"))return 1;
        String prefix=b+" (",suffix=").docx";
        if(!n.startsWith(prefix)||!n.endsWith(suffix))return 0;
        try{int i=Integer.parseInt(n.substring(prefix.length(),n.length()-suffix.length()));return i>=2&&i<Integer.MAX_VALUE?i:0;}catch(NumberFormatException e){return 0;}
    }
    static int nextIndex(String base,int saved,Iterable<String> filenames){
        int next=Math.max(1,saved);
        for(String filename:filenames){int index=indexOf(base,filename);if(index>=next)next=index+1;}
        if(next>=Integer.MAX_VALUE)throw new IllegalArgumentException("Слишком много экспортов");
        return next;
    }
    private static void paragraph(StringBuilder d,String text,int halfPoints,boolean bold,boolean centered,int before,int after,boolean keepNext){
        d.append("<w:p><w:pPr>");
        if(keepNext)d.append("<w:keepNext/>");
        d.append("<w:keepLines/><w:spacing w:before=\"").append(before).append("\" w:after=\"").append(after).append("\" w:line=\"276\" w:lineRule=\"auto\"/>");
        d.append("<w:jc w:val=\"").append(centered?"center":"left").append("\"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii=\"Arial\" w:hAnsi=\"Arial\" w:cs=\"Arial\"/>");
        if(bold)d.append("<w:b/><w:bCs/>");
        d.append("<w:sz w:val=\"").append(halfPoints).append("\"/><w:szCs w:val=\"").append(halfPoints).append("\"/></w:rPr><w:t xml:space=\"preserve\">").append(DocxWriter.xml(text)).append("</w:t></w:r></w:p>");
    }
    byte[] docx()throws Exception{
        StringBuilder d=new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>");
        paragraph(d,title,44,true,true,0,360,true);
        for(int part=0;part<parts.size();part++){
            if(parts.size()>1)paragraph(d,PARTS[part],30,true,false,part==0?0:280,120,!parts.get(part).isEmpty());
            List<String> songs=parts.get(part);
            for(int i=0;i<songs.size();i++)paragraph(d,(i+1)+". "+songs.get(i),24,false,false,0,80,false);
        }
        d.append("<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1134\" w:header=\"567\" w:footer=\"567\" w:gutter=\"0\"/></w:sectPr></w:body></w:document>");
        return DocxWriter.packageDocument(d.toString());
    }
}
