package ru.myconcert.stage;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

public final class Importer {
    private static final int XML_LIMIT=12*1024*1024;
    private static final int TEXT_LIMIT=2*1024*1024;
    private Importer(){}
    public static byte[] readLimited(InputStream in,int max)throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int count,n=0;
        while((count=in.read(buf))!=-1){n+=count;if(n>max)throw new IOException("Слишком большой файл");out.write(buf,0,count);}return out.toByteArray();
    }
    public static String extract(String filename, byte[] input)throws Exception{
        String low=filename.toLowerCase(Locale.ROOT),result;
        if(low.endsWith(".txt"))result=decodeText(input);
        else if(low.endsWith(".docx"))result=readXmlPackage(input,"word/document.xml",true);
        else if(low.endsWith(".odt"))result=readXmlPackage(input,"content.xml",false);
        else if(low.endsWith(".rtf"))result=rtf(input);
        else if(low.endsWith(".doc")){
            if(input.length>5&&new String(input,0,5,StandardCharsets.US_ASCII).equals("{\\rtf"))result=rtf(input);
            else try(HWPFDocument doc=new HWPFDocument(new ByteArrayInputStream(input));WordExtractor ex=new WordExtractor(doc)){result=ex.getText();}
        }
        else if(low.endsWith(".pdf")){try(PDDocument doc=PDDocument.load(input)){if(doc.isEncrypted()&&!doc.getCurrentAccessPermission().canExtractContent())throw new IOException("PDF защищён от извлечения текста");PDFTextStripper stripper=new PDFTextStripper();stripper.setSortByPosition(true);result=stripper.getText(doc);}}
        else throw new IOException("Поддерживаются TXT, DOC, DOCX, RTF, ODT, PDF");
        result=result.replace("\r\n","\n").replace('\r','\n').replace("\u0000","").replace("\f","\n").replace("\u0007","\n").trim();
        if(result.length()>TEXT_LIMIT)throw new IOException("Слишком большой объём текста");
        return result;
    }
    /** Unlike ordinary imports, a synchronized editable DOCX must preserve author
     * whitespace. The XML reader inserts one separator after the final paragraph. */
    static String extractEditableDocument(String filename,byte[] input)throws Exception{
        if(!filename.toLowerCase(Locale.ROOT).endsWith(".docx"))return extract(filename,input);
        String result=readXmlPackage(input,"word/document.xml",true);
        if(result.endsWith("\n"))result=result.substring(0,result.length()-1);
        result=result.replace("\r\n","\n").replace('\r','\n').replace("\u0000","");
        if(result.length()>TEXT_LIMIT)throw new IOException("Слишком большой объём текста");
        return result;
    }
    static String decodeText(byte[] b)throws CharacterCodingException{
        if(b.length>=3&&(b[0]&255)==239&&(b[1]&255)==187&&(b[2]&255)==191)return new String(b,3,b.length-3,StandardCharsets.UTF_8);
        if(b.length>=2&&(b[0]&255)==255&&(b[1]&255)==254)return new String(b,2,b.length-2,StandardCharsets.UTF_16LE);
        if(b.length>=2&&(b[0]&255)==254&&(b[1]&255)==255)return new String(b,2,b.length-2,StandardCharsets.UTF_16BE);
        int odd=0,even=0,sample=Math.min(b.length,256);for(int i=0;i<sample;i++)if(b[i]==0){if(i%2==0)even++;else odd++;}
        if(sample>=8&&odd>sample/8&&even==0)return new String(b,StandardCharsets.UTF_16LE);
        if(sample>=8&&even>sample/8&&odd==0)return new String(b,StandardCharsets.UTF_16BE);
        try{return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b)).toString();}
        catch(CharacterCodingException e){return new String(b,Charset.forName("windows-1251"));}
    }
    private static String readXmlPackage(byte[] input,String wanted,boolean word)throws Exception{
        byte[] xml=null;try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(input))){ZipEntry entry;int count=0;long read=0;byte[] buffer=new byte[8192];while((entry=zip.getNextEntry())!=null){if(++count>3000)throw new IOException("Слишком много частей документа");if(entry.getName().equals(wanted)){xml=readLimited(zip,XML_LIMIT);break;}int n;while((n=zip.read(buffer))!=-1){read+=n;if(read>50*1024*1024)throw new IOException("Слишком большой архив");}}}
        if(xml==null)throw new IOException("Не найден текстовый раздел документа");
        String prefix=new String(xml,StandardCharsets.UTF_8).toUpperCase(Locale.ROOT);if(prefix.contains("<!DOCTYPE")||prefix.contains("<!ENTITY"))throw new IOException("Небезопасный XML");
        SAXParserFactory factory=SAXParserFactory.newInstance();factory.setNamespaceAware(true);factory.setValidating(false);
        try{factory.setFeature("http://xml.org/sax/features/external-general-entities",false);}catch(Exception ignored){}
        try{factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);}catch(Exception ignored){}
        try{factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);}catch(Exception ignored){}
        XMLReader reader=factory.newSAXParser().getXMLReader();
        reader.setEntityResolver((pub,sys)->{throw new SAXException("Внешние XML-ссылки не разрешены");});
        final StringBuilder out=new StringBuilder();
        reader.setContentHandler(new DefaultHandler(){
            int textDepth=0,paragraphDepth=0;boolean inOfficeText=word;int officeDepth=0;int ignoredDepth=0;
            private boolean Word(String uri){return uri.equals("http://schemas.openxmlformats.org/wordprocessingml/2006/main")||uri.equals("http://purl.oclc.org/ooxml/wordprocessingml/main");}
            private boolean Odt(String uri){return uri.equals("urn:oasis:names:tc:opendocument:xmlns:text:1.0");}
            @Override public void startElement(String uri,String local,String q,Attributes a)throws SAXException{
                // Word section columns (w:cols) affect page layout only: paragraphs
                // already occur in reading order. Flatten that flow into one stream;
                // explicit column breaks are line breaks, just like other w:br.
                if(word){if(Word(uri)){if(local.equals("t"))textDepth++;if(local.equals("tab"))out.append('\t');if(local.equals("br")||local.equals("cr"))out.append('\n');}}
                else{if(uri.equals("urn:oasis:names:tc:opendocument:xmlns:office:1.0")&&local.equals("text")){officeDepth++;inOfficeText=true;}if(inOfficeText&&Odt(uri)){if(local.equals("p")||local.equals("h"))paragraphDepth++;if(local.equals("line-break"))out.append('\n');if(local.equals("tab"))out.append('\t');if(local.equals("s")&&paragraphDepth>0){int n=1;try{n=Integer.parseInt(a.getValue("urn:oasis:names:tc:opendocument:xmlns:text:1.0","c"));}catch(Exception ignored){}for(int i=0;i<Math.min(n,1000);i++)out.append(' ');}}}
                if(out.length()>TEXT_LIMIT)throw new SAXException("Слишком большой текст");
            }
            @Override public void characters(char[] ch,int start,int length)throws SAXException{if((word&&textDepth>0)||(!word&&inOfficeText&&paragraphDepth>0)){if(out.length()+length>TEXT_LIMIT)throw new SAXException("Слишком большой текст");out.append(ch,start,length);}}
            @Override public void endElement(String uri,String local,String q){if(word&&Word(uri)){if(local.equals("t"))textDepth--;if(local.equals("p"))out.append('\n');}
                else if(!word&&Odt(uri)&&(local.equals("p")||local.equals("h"))&&paragraphDepth>0){paragraphDepth--;out.append('\n');}
                else if(!word&&uri.equals("urn:oasis:names:tc:opendocument:xmlns:office:1.0")&&local.equals("text")){if(--officeDepth<=0)inOfficeText=false;}
            }
        });
        reader.parse(new InputSource(new ByteArrayInputStream(xml)));return out.toString();
    }
    private static class RtfState{boolean skip=false;int uc=1,cp=1252;RtfState cloneState(){RtfState s=new RtfState();s.skip=skip;s.uc=uc;s.cp=cp;return s;}}
    private static final Set<String> DEST=new HashSet<>(Arrays.asList("fonttbl","colortbl","stylesheet","info","pict","object","header","footer","headerl","headerr","footerl","footerr","filetbl","listtable","listoverridetable","generator","datastore","themedata","xmlnstbl","fldinst","annotation","shp","shppict","nonshppict","pntext","listtext"));
    static String rtf(byte[] b)throws IOException{
        String src=new String(b,StandardCharsets.ISO_8859_1);if(!src.startsWith("{\\rtf"))throw new IOException("Не распознан RTF");
        StringBuilder out=new StringBuilder();ArrayDeque<RtfState> stack=new ArrayDeque<>();RtfState state=new RtfState();int skipChars=0;
        for(int i=0;i<src.length();){char c=src.charAt(i++);if(c=='{'){if(stack.size()>500)throw new IOException("Слишком сложный RTF");stack.push(state);state=state.cloneState();continue;}if(c=='}'){if(!stack.isEmpty())state=stack.pop();continue;}if(c=='\r'||c=='\n')continue;
            if(c!='\\'){if(!state.skip){if(skipChars>0)skipChars--;else if(c<128)out.append(c);else out.append(decodeByte((byte)c,state.cp));}continue;}
            if(i>=src.length())break;char next=src.charAt(i++);
            if(next=='*'){state.skip=true;continue;}
            if(next=='\''){if(i+1>=src.length())break;try{byte val=(byte)Integer.parseInt(src.substring(i,i+2),16);if(!state.skip){if(skipChars>0)skipChars--;else out.append(decodeByte(val,state.cp));}}catch(NumberFormatException ignored){}i+=2;continue;}
            if(!Character.isLetter(next)){if(!state.skip){if(skipChars>0)skipChars--;else if(next=='\\'||next=='{'||next=='}')out.append(next);else if(next=='~')out.append(' ');else if(next=='_')out.append('-');}continue;}
            int start=i-1;while(i<src.length()&&Character.isLetter(src.charAt(i)))i++;String word=src.substring(start,i);int sign=1,num=0;boolean has=false;if(i<src.length()&&src.charAt(i)=='-'){sign=-1;i++;}while(i<src.length()&&Character.isDigit(src.charAt(i))){has=true;num=Math.min(100000000,num*10+(src.charAt(i++)-'0'));}num*=sign;if(i<src.length()&&src.charAt(i)==' ')i++;
            if(word.equals("bin")&&has){i=Math.min(src.length(),i+Math.max(0,num));continue;}
            if(DEST.contains(word)){state.skip=true;continue;}if(word.equals("ansicpg")&&has){state.cp=num;continue;}if(word.equals("uc")&&has){state.uc=Math.max(0,Math.min(num,10));continue;}if(state.skip)continue;
            if(word.equals("u")&&has){out.append((char)num);skipChars=state.uc;continue;}
            if(skipChars>0){skipChars=0;}
            switch(word){case "par":case "line":out.append('\n');break;case "tab":out.append('\t');break;case "emdash":out.append('—');break;case "endash":out.append('–');break;case "lquote":out.append('‘');break;case "rquote":out.append('’');break;case "ldblquote":out.append('“');break;case "rdblquote":out.append('”');break;case "bullet":out.append('•');break;}
            if(out.length()>TEXT_LIMIT)throw new IOException("Слишком большой текст");
        }return out.toString();
    }
    private static String decodeByte(byte b,int codepage){try{return new String(new byte[]{b},Charset.forName("windows-"+codepage));}catch(Exception e){return new String(new byte[]{b},Charset.forName("windows-1252"));}}
}
