package br.com.contacerta.ia;
import java.util.*;
public class PdfFormattingTest {
 public static void main(String[] args){
  if(!PdfFormatting.dates("Venda 2026-12-01 • 2026-12-02").equals("Venda 01/12/2026 • 02/12/2026"))throw new AssertionError("datas");
  if(!PdfFormatting.period("1900-01-01","2026-12-01").equals("Desde o início até 01/12/2026"))throw new AssertionError("periodo");
  String text="RECEBIMENTO DE FIADO — EMPRESA JBS SA COM NOME EXTENSO";
  List<String> lines=PdfFormatting.wrap(text,22,String::length);
  if(!String.join(" ",lines).equals(text)||lines.stream().anyMatch(x->x.length()>22))throw new AssertionError(lines);
  if(!String.join("",PdfFormatting.wrap("ABCDEFGHIJKLMNOPQRSTUVWXYZ",5,String::length)).equals("ABCDEFGHIJKLMNOPQRSTUVWXYZ"))throw new AssertionError("palavra longa");
  System.out.println("V016: datas, quebra de linhas e nome completo OK");
 }
}
