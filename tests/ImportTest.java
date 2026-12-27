package ru.myconcert.stage;
import java.nio.file.*;
public class ImportTest {
    public static void main(String[] args) throws Exception {
        String roundtrip="Русский текст & <строка>\n\nВторая  строка\tтабуляция\n  Перенос с отступом";
        String written=Importer.extract("roundtrip.docx",DocxWriter.write(roundtrip));
        if(!roundtrip.equals(written))throw new AssertionError("DOCX export round trip: "+written);
        String exact="  ошиббка\n\n\t  строка  \n\n";
        if(!exact.equals(Importer.extractEditableDocument("exact.docx",DocxWriter.write(exact))))throw new AssertionError("Exact author whitespace lost");
        System.out.println("PASS exact editable DOCX whitespace and spelling");
        System.out.println("PASS DOCX export and re-import");
        String expected="Первая строка\n\nВторая строка";
        String[] cases={"test-utf8.txt","test-cp1251.txt","test-utf16.txt","test.docx","test.odt","test.rtf","test-unicode.rtf"};
        for(String file:cases){
            String extracted=Importer.extract(file,Files.readAllBytes(Paths.get("tests/fixtures",file)));
            if(!expected.equals(extracted))throw new AssertionError(file+": "+extracted);
            System.out.println("PASS "+file);
        }
        try{Importer.extract("test.bad",new byte[]{});throw new AssertionError("Unsupported format accepted");}catch(java.io.IOException expectedException){System.out.println("PASS unsupported extension");}
        if(Files.exists(Paths.get("tests/fixtures/test.doc"))){
           String extracted=Importer.extract("test.doc",Files.readAllBytes(Paths.get("tests/fixtures/test.doc")));
           if(!expected.equals(extracted))throw new AssertionError("DOC: "+extracted);
           System.out.println("PASS DOC");
        }
    }
}
