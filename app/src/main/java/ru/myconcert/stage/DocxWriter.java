package ru.myconcert.stage;
import java.io.*;
import java.util.zip.*;
import java.nio.charset.StandardCharsets;
final class DocxWriter {
    static String xml(String s){
        StringBuilder b=new StringBuilder();for(int i=0;i<s.length();i++){char c=s.charAt(i);switch(c){case '&':b.append("&amp;");break;case '<':b.append("&lt;");break;case '>':b.append("&gt;");break;case '"':b.append("&quot;");break;default:if(c>=32||c=='\t'||c=='\n')b.append(c);}}
        return b.toString();
    }
    static void entry(ZipOutputStream z,String name,String text)throws Exception{z.putNextEntry(new ZipEntry(name));z.write(text.getBytes(StandardCharsets.UTF_8));z.closeEntry();}
    static byte[] write(String text)throws Exception{
            StringBuilder d=new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>");
            for(String line:text.replace("\r\n","\n").replace('\r','\n').split("\n",-1)){
                d.append("<w:p><w:r>");String[] parts=line.split("\\t",-1);
                for(int i=0;i<parts.length;i++){if(i>0)d.append("<w:tab/>");d.append("<w:t xml:space=\"preserve\">").append(xml(parts[i])).append("</w:t>");}
                d.append("</w:r></w:p>");
            }
            d.append("<w:sectPr/></w:body></w:document>");
        return packageDocument(d.toString());
    }
    static byte[] packageDocument(String documentXml)throws Exception{
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        try(ZipOutputStream z=new ZipOutputStream(buf)){
            entry(z,"[Content_Types].xml","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>");
            entry(z,"_rels/.rels","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>");
            entry(z,"word/document.xml",documentXml);
        }
        return buf.toByteArray();
    }
}
