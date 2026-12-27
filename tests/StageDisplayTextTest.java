package ru.myconcert.stage;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class StageDisplayTextTest {
    private static void equal(String want,String actual,String message){
        if(!want.equals(actual))throw new AssertionError(message+" expected:"+want+" got:"+actual);
    }
    private static byte[] doc(int columns)throws Exception{
        String xml="<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>"
            +"<w:p><w:r><w:t xml:space=\"preserve\">  Строка  1   </w:t></w:r></w:p>"
            +"<w:p><w:r><w:tab/><w:t>Строка 2</w:t><w:br w:type=\"column\"/><w:t>Строка 3</w:t></w:r></w:p>"
            +"<w:p/>"+"<w:p><w:r><w:t>Строка 4</w:t></w:r></w:p>"
            +"<w:sectPr><w:cols w:num=\""+columns+"\" w:space=\"720\"/></w:sectPr></w:body></w:document>";
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(bytes)){
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write(xml.getBytes(StandardCharsets.UTF_8));zip.closeEntry();
        }
        return bytes.toByteArray();
    }
    public static void main(String[] args)throws Exception{
        String source="  строка  один"+"                                 "+"\r\n\t  следом\t \r \n\nпоследняя\u00a0\n";
        equal("  строка  один\n\t  следом\n\n\nпоследняя\n",StageDisplayText.prepare(source),"display strips invisible line tails only");
        equal("",StageDisplayText.prepare(""),"empty");
        equal("\n\n",StageDisplayText.prepare(" \t\n\t \n"),"blank rows");
        for(int n=2;n<=4;n++){
            String editable=Importer.extractEditableDocument("columns.docx",doc(n));
            equal("  Строка  1   \n\tСтрока 2\nСтрока 3\n\nСтрока 4",editable,"ordered Word flow "+n+" columns");
            equal("  Строка  1\n\tСтрока 2\nСтрока 3\n\nСтрока 4",StageDisplayText.prepare(editable),"flattened stage layout "+n+" columns");
        }
        if(args.length>0){
            String sample=Importer.extractEditableDocument("sample.docx",Files.readAllBytes(Paths.get(args[0])));
            String display=StageDisplayText.prepare(sample);
            String[] lines=sample.split("\n",-1), shown=display.split("\n",-1);
            if(lines.length!=shown.length)throw new AssertionError("sample line structure changed");
            int rawMax=0,displayMax=0;
            for(int i=0;i<lines.length;i++){
                if(!lines[i].startsWith(shown[i]))throw new AssertionError("sample non-tail characters changed");
                rawMax=Math.max(rawMax,lines[i].length());displayMax=Math.max(displayMax,shown[i].length());
            }
            if(rawMax<=displayMax)throw new AssertionError("sample tail spaces were not removed");
            System.out.println("User sample: "+lines.length+" lines unchanged; maximum line length "+rawMax+" -> "+displayMax);
        }
        System.out.println("StageDisplayTextTest passed: preserved indentation, whitespace in storage, 2/3/4 Word columns");
    }
}
