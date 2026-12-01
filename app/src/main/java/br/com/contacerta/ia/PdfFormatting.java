package br.com.contacerta.ia;
import java.util.*;
import java.util.function.ToDoubleFunction;
import java.util.regex.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
final class PdfFormatting {
    private static final Pattern ISO=Pattern.compile("(?<![0-9])([0-9]{4}-[0-9]{2}-[0-9]{2})(?![0-9])");
    private static final DateTimeFormatter BR=DateTimeFormatter.ofPattern("dd/MM/uuuu");
    static String dates(String text){
        Matcher m=ISO.matcher(text); StringBuffer b=new StringBuffer();
        while(m.find()){String v=m.group();try{v=LocalDate.parse(v).format(BR);}catch(Exception ignored){}m.appendReplacement(b,Matcher.quoteReplacement(v));}m.appendTail(b);return b.toString();
    }
    static String period(String from,String to){return (from.equals("1900-01-01")?"Desde o início até ":dates(from)+" a ")+dates(to);}
    static List<String> wrap(String text,double width,ToDoubleFunction<String> measure){
        List<String> out=new ArrayList<>();String remaining=dates(text).trim();
        if(remaining.isEmpty()){out.add("");return out;}
        while(!remaining.isEmpty()){
            if(measure.applyAsDouble(remaining)<=width){out.add(remaining);break;}
            int end=0,lastSpace=-1;
            while(end<remaining.length()){
                int next=end+Character.charCount(remaining.codePointAt(end));
                if(measure.applyAsDouble(remaining.substring(0,next))>width)break;
                if(Character.isWhitespace(remaining.charAt(end)))lastSpace=end;
                end=next;
            }
            if(end==0)end=Character.charCount(remaining.codePointAt(0));
            if(lastSpace>0)end=lastSpace;
            out.add(remaining.substring(0,end).trim());remaining=remaining.substring(end).trim();
        }
        return out;
    }
}
