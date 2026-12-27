package ru.myconcert.stage;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
public class ConcertExportTest {
    static int n;
    static final String W="http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    static Document xml(byte[] bytes)throws Exception{
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(bytes))){
            ZipEntry e;while((e=zip.getNextEntry())!=null)if(e.getName().equals("word/document.xml")){
                ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int r;while((r=zip.read(b))!=-1)out.write(b,0,r);
                DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);
                return f.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
            }
        }
        throw new AssertionError("No document.xml");
    }
    static List<String> paragraphs(Document d){List<String> result=new ArrayList<>();NodeList p=d.getElementsByTagNameNS(W,"p");for(int i=0;i<p.getLength();i++)result.add(p.item(i).getTextContent());return result;}
    public static void main(String[] args)throws Exception{
        ConcertExport one=new ConcertExport("Концерт & встреча",Arrays.asList(Arrays.asList("A & B","Песня <2>","Повтор")));
        byte[] binary=one.docx();Document doc=xml(binary);
        ok(paragraphs(doc).equals(Arrays.asList("Концерт & встреча","1. A & B","2. Песня <2>","3. Повтор")));
        Element title=(Element)doc.getElementsByTagNameNS(W,"p").item(0);
        ok(((Element)title.getElementsByTagNameNS(W,"jc").item(0)).getAttributeNS(W,"val").equals("center"));
        ok(((Element)title.getElementsByTagNameNS(W,"sz").item(0)).getAttributeNS(W,"val").equals("44"));
        ok(Importer.extract("concert.docx",binary).contains("2. Песня <2>"));
        List<List<String>> parts=new ArrayList<>();parts.add(new ArrayList<>(Arrays.asList("А","Б")));parts.add(new ArrayList<>(Arrays.asList("С")));parts.add(new ArrayList<>());
        ConcertExport many=new ConcertExport("Пять звёзд",parts);parts.get(0).clear();
        ok(paragraphs(xml(many.docx())).equals(Arrays.asList("Пять звёзд","Первое отделение:","1. А","2. Б","Второе отделение:","1. С","Третье отделение:")));
        List<String> big=new ArrayList<>();for(int i=1;i<=180;i++)big.add("Песня "+i);
        Document large=xml(new ConcertExport("Большой концерт",Arrays.asList(big)).docx());
        List<String> ps=paragraphs(large);ok(ps.size()==181&&ps.get(180).equals("180. Песня 180"));
        ok(large.getElementsByTagNameNS(W,"br").getLength()==0);
        ok(((Element)large.getElementsByTagNameNS(W,"pgSz").item(0)).getAttributeNS(W,"w").equals("11906"));
        ok(ConcertExport.baseName("27 января Пушкарёв").equals("27 января Пушкарёв"));
        ok(ConcertExport.baseName("А/Б:В").equals("А_Б_В"));
        ok(ConcertExport.baseName("...").equals("Концерт"));
        ok(ConcertExport.filename("Концерт",1).equals("Концерт.docx"));
        ok(ConcertExport.filename("Концерт",2).equals("Концерт (2).docx"));
        ok(ConcertExport.nextIndex("Концерт",1,Arrays.asList("Концерт.docx","Концерт (2).docx","Другое.docx"))==3);
        ok(ConcertExport.nextIndex("Концерт",5,Arrays.asList("Концерт.docx"))==5);
        ok(ConcertExport.nextIndex("Концерт",1,Arrays.asList("Концерт (12).docx","Концерт (abc).docx"))==13);
        ok(ConcertExport.indexOf("Концерт","КОНЦЕРТ (3).DOCX")==3);
        System.out.println("ConcertExportTest: "+n+" checks passed");
    }
}
