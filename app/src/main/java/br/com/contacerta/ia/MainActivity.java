package br.com.contacerta.ia;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.database.Cursor;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.webkit.*;
import android.net.Uri;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.text.TextUtils;
import android.content.ClipData;
import java.text.NumberFormat;
import org.json.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.zip.*;

public class MainActivity extends Activity {
    private WebView web;
    private SQLiteDatabase db;
    private TextToSpeech tts;
    private boolean ready=false;
    private byte[] pendingZip;
    private static final int SPEECH=101, EXPORT=102;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        db=openOrCreateDatabase("financeiro_ia.db",MODE_PRIVATE,null);
        db.execSQL("CREATE TABLE IF NOT EXISTS ledger (id INTEGER PRIMARY KEY, data TEXT NOT NULL)");
        if(state!=null) pendingZip=state.getByteArray("zip");
        tts=new TextToSpeech(this,status->{ if(status==TextToSpeech.SUCCESS && tts!=null) ready=tts.setLanguage(new Locale("pt","BR"))>=0; });
        web=new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient(){ @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;} });
        web.addJavascriptInterface(new Bridge(),"Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b); /* avoid large bundle; regenerate export if process is killed */}
    private void js(String fn,String arg){runOnUiThread(()->web.evaluateJavascript(fn+"("+JSONObject.quote(arg)+")",null));}
    public class Bridge {
        @JavascriptInterface public String load(){try(Cursor c=db.rawQuery("SELECT data FROM ledger WHERE id=1",null)){return c.moveToFirst()?c.getString(0):"";}}
        @JavascriptInterface public String sourceId(){return UUID.randomUUID().toString();}
        @JavascriptInterface public boolean save(String value){try{new JSONObject(value);db.execSQL("INSERT OR REPLACE INTO ledger(id,data) VALUES(1,?)",new Object[]{value});return true;}catch(Exception e){return false;}}
        @JavascriptInterface public void speak(String text){runOnUiThread(()->{if(ready)tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"cc");});}
        @JavascriptInterface public void listen(){runOnUiThread(()->{try{if(tts!=null)tts.stop(); Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"pt-BR");i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);i.putExtra(RecognizerIntent.EXTRA_PROMPT,"Fale seu comando financeiro");startActivityForResult(i,SPEECH);}catch(Exception e){js("voiceError","Reconhecimento indisponível. Use o teclado ou instale um serviço de voz em português.");}});}
        @JavascriptInterface public void generatePdf(String json){runOnUiThread(()->{try{createPdf(new JSONObject(json));js("pdfDone","PDF gerado e salvo em Meus PDFs.");}catch(Exception e){js("voiceError","Falha ao gerar PDF: "+e.getMessage());}});}
        @JavascriptInterface public String listPdfs(){return listReports().toString();}
        @JavascriptInterface public void openPdf(String id){runOnUiThread(()->launchPdf(id,false));}
        @JavascriptInterface public void sharePdf(String id){runOnUiThread(()->launchPdf(id,true));}
        @JavascriptInterface public void exportZip(String json){runOnUiThread(()->{try{pendingZip=makeZip(json);Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/zip");i.putExtra(Intent.EXTRA_TITLE,"Conta_Certa_IA_V020_"+java.time.LocalDate.now()+".zip");startActivityForResult(i,EXPORT);}catch(Exception e){js("voiceError","Falha ao preparar exportação: "+e.getMessage());}});}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==SPEECH){if(result==RESULT_OK&&data!=null){ArrayList<String> a=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(a!=null&&!a.isEmpty())js("voiceResult",a.get(0));else js("voiceError","Não ouvi um comando.");}}else if(request==EXPORT){if(result==RESULT_OK&&data!=null&&data.getData()!=null){try{if(pendingZip==null)throw new IOException("Gere o ZIP novamente.");try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"w")){if(out==null)throw new IOException("Destino indisponível");out.write(pendingZip);}js("exportDone","ZIP salvo com sucesso.");}catch(Exception e){js("voiceError","Não foi possível salvar: "+e.getMessage());}}pendingZip=null;}}
    private File reportsDir(){File d=new File(getFilesDir(),"reports");d.mkdirs();return d;}
    private File reportFile(String id){if(!id.matches("[a-f0-9-]{36}"))throw new IllegalArgumentException("Identificador inválido");return new File(reportsDir(),id+".pdf");}
    private JSONArray listReports(){JSONArray result=new JSONArray();File[] files=reportsDir().listFiles((dir,name)->name.endsWith(".json"));if(files==null)return result;Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());for(File f:files){try{JSONObject j=new JSONObject(new String(java.nio.file.Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8));if(reportFile(j.getString("id")).isFile())result.put(j);}catch(Exception ignored){}}return result;}
    private void launchPdf(String id,boolean share){try{File f=reportFile(id);if(!f.isFile())throw new IOException("PDF não encontrado.");Uri u=Uri.parse("content://"+getPackageName()+".reports/"+id+".pdf");Intent i=new Intent(share?Intent.ACTION_SEND:Intent.ACTION_VIEW);if(share){i.setType("application/pdf");i.putExtra(Intent.EXTRA_STREAM,u);}else i.setDataAndType(u,"application/pdf");i.setClipData(ClipData.newRawUri("Relatório PDF",u));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,share?"Compartilhar PDF":"Abrir PDF para imprimir"));}catch(Exception e){js("voiceError","Não foi possível abrir. Instale um leitor de PDF ou use Compartilhar.");}}
    private String brl(long cents){return NumberFormat.getCurrencyInstance(new Locale("pt","BR")).format(java.math.BigDecimal.valueOf(cents,2));}
    private String brdate(String iso){return PdfFormatting.dates(iso);}
    private void pdfText(Canvas c,Paint p,String text,float x,float y,float size,int color,boolean bold){p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));c.drawText(PdfFormatting.dates(text),x,y,p);}
    private String fit(Paint p,String t,float width,float size){p.setTextSize(size);return TextUtils.ellipsize(t,new android.text.TextPaint(p),width,TextUtils.TruncateAt.END).toString();}
    private float headerSize(Paint p,String text){p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(12);float w=p.measureText(text);return w>540?12*540/w:12;}
    private List<String> wrapPdf(Paint p,String text,float width,float size,boolean bold){
        p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        return PdfFormatting.wrap(text,width,p::measureText);
    }
    private JSONArray expandPdfRows(JSONArray source,Paint p,int mode)throws JSONException{
        JSONArray result=new JSONArray();
        for(int i=0;i<source.length();i++){
            JSONObject e=source.getJSONObject(i);boolean section=e.optString("tone").equals("section");
            List<String> a,b;
            if(mode==1){a=wrapPdf(p,e.getString("label"),251,9,false);b=Collections.singletonList("");}
            else if(mode==2){a=wrapPdf(p,e.getString("label"),section?530:249,10,section||!e.isNull("value"));b=wrapPdf(p,e.optString("detail"),174,9,false);}
            else{a=wrapPdf(p,e.getString("account_name"),105,9,false);b=wrapPdf(p,e.getString("description")+" • "+e.optString("method","Não informada"),188,9,false);}
            for(int k=0;k<Math.max(a.size(),b.size());k++){
                JSONObject line=new JSONObject(e.toString());line.put("continuation",k>0);line.put("sourceRow",i);
                if(mode==1){line.put("label",k<a.size()?a.get(k):"");}
                else if(mode==2){line.put("label",k<a.size()?a.get(k):"");line.put("detail",k<b.size()?b.get(k):"");}
                else{line.put("account_name",k<a.size()?a.get(k):"");line.put("description",k<b.size()?b.get(k):"");}
                result.put(line);
            }
        }
        return result;
    }
    private void createPdf(JSONObject r)throws Exception{
        if(r.optBoolean("customerStatement")){createCustomerPdf(r);return;}
        if(r.has("lines")){createGroupedPdf(r);return;}
        String id=UUID.randomUUID().toString();File target=reportFile(id),tmp=new File(reportsDir(),id+".tmp");JSONArray rows=expandPdfRows(r.getJSONArray("rows"),new Paint(Paint.ANTI_ALIAS_FLAG),0);int n=rows.length(),pageSize=25,pages=Math.max(1,(n+pageSize-1)/pageSize);int blue=Color.rgb(13,43,91),green=Color.rgb(8,125,67),red=Color.rgb(197,44,54),black=Color.rgb(25,35,48);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        PdfDocument pdf=new PdfDocument();try{
            for(int pg=0;pg<pages;pg++){PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(595,842,pg+1).create());Canvas c=page.getCanvas();p.setColor(blue);c.drawRect(0,0,595,78,p);Bitmap logo=BitmapFactory.decodeResource(getResources(),br.com.contacerta.ia.R.drawable.conta_certa_logo);if(logo!=null){c.drawBitmap(logo,null,new Rect(24,13,78,67),p);logo.recycle();}pdfText(c,p,"Conta Certa IA • Finanças",90,34,20,Color.WHITE,true);pdfText(c,p,"Relatório de entradas e saídas",90,56,12,Color.WHITE,false);
                pdfText(c,p,fit(p,"Conta(s): "+r.getString("account"),540,12),26,101,12,blue,true);pdfText(c,p,"Período: "+PdfFormatting.period(r.getString("from"),r.getString("to"))+" • "+r.getString("filter"),26,119,11,black,false);
                pdfText(c,p,"Saldo anterior: "+brl(r.getLong("opening")),26,143,11,black,true);pdfText(c,p,"Receitas: "+brl(r.getLong("income")),26,161,11,green,true);pdfText(c,p,"Despesas: "+brl(r.getLong("expense")),303,161,11,red,true);pdfText(c,p,"Saldo final: "+brl(r.getLong("closing")),303,143,11,r.getLong("closing")<0?red:blue,true);pdfText(c,p,"Transferências: + "+brl(r.optLong("transferIn"))+" / - "+brl(r.optLong("transferOut"))+"",26,179,9,black,false);if(r.optLong("financingIn")!=0||r.optLong("financingOut")!=0)pdfText(c,p,"Financiamentos: + "+brl(r.optLong("financingIn"))+" / - "+brl(r.optLong("financingOut")),26,188,8,black,false);
                p.setColor(blue);c.drawRect(26,190,569,212,p);String[] head={"Nº","Data","Conta","Descrição","Valor (R$)"};float[] x={31,75,145,258,454};for(int j=0;j<head.length;j++)pdfText(c,p,head[j],x[j],205,10,Color.WHITE,true);
                if(n==0)pdfText(c,p,"Nenhum lançamento neste período.",31,236,12,black,false);
                for(int j=pg*pageSize;j<Math.min(n,(pg+1)*pageSize);j++){JSONObject e=rows.getJSONObject(j);int k=j-pg*pageSize;float y=225+k*22; if(e.optInt("sourceRow")%2==0){p.setColor(Color.rgb(241,245,249));c.drawRect(26,y-11,569,y+8,p);}if(!e.optBoolean("continuation")){pdfText(c,p,String.valueOf(e.getInt("id")),31,y+3,9,black,false);pdfText(c,p,brdate(e.getString("day")),75,y+3,9,black,false);}pdfText(c,p,e.getString("account_name"),145,y+3,9,black,false);pdfText(c,p,e.getString("description"),258,y+3,9,black,false);boolean inc=e.getString("kind").equals("Entrada");String val=(inc?"+ ":"- ")+brl(e.getLong("amount"));if(!e.optBoolean("continuation"))pdfRight(c,p,val,564,y+3,9,inc?green:red,true);}
                pdfText(c,p,"Conta Certa IA V020 • Página "+(pg+1)+" de "+pages,26,817,10,blue,false);pdf.finishPage(page);
            }
            try(FileOutputStream out=new FileOutputStream(tmp)){pdf.writeTo(out);}if(!tmp.renameTo(target))throw new IOException("Não foi possível salvar o relatório.");JSONObject meta=new JSONObject();meta.put("id",id);meta.put("title","Relatório • "+r.getString("account"));meta.put("detail",PdfFormatting.period(r.getString("from"),r.getString("to"))+" • "+r.getString("filter"));try(FileOutputStream out=new FileOutputStream(new File(reportsDir(),id+".json"))){out.write(meta.toString().getBytes(StandardCharsets.UTF_8));}
        }catch(Exception e){tmp.delete();target.delete();new File(reportsDir(),id+".json").delete();throw e;}finally{pdf.close();}
    }
    // The customer document deliberately never prints the internal journal or bank names.
    private void createCustomerPdf(JSONObject r)throws Exception {
        String id=UUID.randomUUID().toString(); File target=reportFile(id),tmp=new File(reportsDir(),id+".tmp");
        JSONArray rows=expandPdfRows(r.getJSONArray("customerRows"),new Paint(Paint.ANTI_ALIAS_FLAG),1); int n=rows.length(), pageSize=22, pages=Math.max(1,(n+pageSize-1)/pageSize);
        int blue=Color.rgb(13,43,91),green=Color.rgb(8,125,67),red=Color.rgb(197,44,54),black=Color.rgb(25,35,48);
        String period=PdfFormatting.period(r.getString("from"),r.getString("to"));
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); PdfDocument pdf=new PdfDocument();
        try {
            for(int pg=0;pg<pages;pg++){
                PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(595,842,pg+1).create()); Canvas c=page.getCanvas();
                p.setColor(blue);c.drawRect(0,0,595,78,p);Bitmap logo=BitmapFactory.decodeResource(getResources(),br.com.contacerta.ia.R.drawable.conta_certa_logo);
                if(logo!=null){c.drawBitmap(logo,null,new Rect(24,13,78,67),p);logo.recycle();}
                pdfText(c,p,"Conta Certa IA • Finanças",90,34,20,Color.WHITE,true);pdfText(c,p,r.getString("title"),90,56,12,Color.WHITE,false);
                pdfText(c,p,(r.optBoolean("generalStatement")?"Contas: ":"Cliente: ")+r.getString("account"),26,101,headerSize(p,(r.optBoolean("generalStatement")?"Contas: ":"Cliente: ")+r.getString("account")),blue,true);
                pdfText(c,p,"Período: "+period,26,121,10,black,false);
                long opening=r.getLong("opening"), closing=r.getLong("closing");
                pdfText(c,p,"Saldo anterior: "+brl(opening),26,143,11,opening>0?red:opening<0?green:black,true);
                p.setColor(blue);c.drawRect(26,155,569,178,p);
                pdfText(c,p,"Data",31,170,10,Color.WHITE,true);pdfText(c,p,"Histórico",102,170,10,Color.WHITE,true);
                pdfText(c,p,"Débito (R$)",369,170,10,Color.WHITE,true);pdfText(c,p,"Crédito (R$)",476,170,10,Color.WHITE,true);
                for(int i=pg*pageSize;i<Math.min(n,(pg+1)*pageSize);i++){
                    JSONObject e=rows.getJSONObject(i);float y=194+(i-pg*pageSize)*24;
                    if(e.optInt("sourceRow")%2==0){p.setColor(Color.rgb(241,245,249));c.drawRect(26,y-12,569,y+9,p);}
                    if(!e.optBoolean("continuation")&&!e.optString("day").isEmpty())pdfText(c,p,brdate(e.getString("day")),31,y,9,black,false);
                    pdfText(c,p,e.getString("label"),102,y,9,e.optBoolean("section")?blue:e.has("balance")?(e.optLong("balance")>0?red:e.optLong("balance")<0?green:black):black,e.optBoolean("section")||e.has("balance"));
                    if(!e.optBoolean("continuation")&&e.getLong("debit")!=0)pdfRight(c,p,brl(e.getLong("debit")),456,y,10,red,true);
                    if(!e.optBoolean("continuation")&&e.getLong("credit")!=0)pdfRight(c,p,brl(e.getLong("credit")),564,y,10,green,true);
                }
                if(n==0)pdfText(c,p,"Nenhuma movimentação no período.",31,199,11,black,false);
                if(pg==pages-1){float y=734;p.setColor(blue);c.drawLine(26,y-15,569,y-15,p);
                    pdfText(c,p,(r.optBoolean("generalStatement")?"TOTAL GERAL DO FIADO":"TOTAL DO PERÍODO"),31,y,11,blue,true);pdfRight(c,p,brl(r.getLong("debit")),456,y,10,red,true);pdfRight(c,p,brl(r.getLong("credit")),564,y,10,green,true);
                    pdfText(c,p,closing>0?"SALDO DEVEDOR ATUAL":closing<0?"CRÉDITO A FAVOR DO CLIENTE":"SALDO QUITADO",31,y+25,12,black,true);
                    pdfRight(c,p,brl(Math.abs(closing)),564,y+25,13,closing>0?red:closing<0?green:black,true);
                }
                pdfText(c,p,"Conta Certa IA V020 • Página "+(pg+1)+" de "+pages,26,817,10,blue,false);pdf.finishPage(page);
            }
            try(FileOutputStream out=new FileOutputStream(tmp)){pdf.writeTo(out);}if(!tmp.renameTo(target))throw new IOException("Não foi possível salvar o relatório.");
            JSONObject meta=new JSONObject();meta.put("id",id);meta.put("title",r.getString("title")+" • "+r.getString("account"));meta.put("detail",period);
            try(FileOutputStream out=new FileOutputStream(new File(reportsDir(),id+".json"))){out.write(meta.toString().getBytes(StandardCharsets.UTF_8));}
        }catch(Exception e){tmp.delete();target.delete();new File(reportsDir(),id+".json").delete();throw e;}finally{pdf.close();}
    }
    private void pdfRight(Canvas c,Paint p,String value,float right,float y,float size,int color,boolean bold){p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));pdfText(c,p,value,right-p.measureText(value),y,size,color,bold);}
    private void createGroupedPdf(JSONObject r)throws Exception {
        String id=UUID.randomUUID().toString(); File target=reportFile(id),tmp=new File(reportsDir(),id+".tmp");
        JSONArray lines=expandPdfRows(r.getJSONArray("lines"),new Paint(Paint.ANTI_ALIAS_FLAG),2); int n=lines.length(), pageSize=28, pages=Math.max(1,(n+pageSize-1)/pageSize);
        int blue=Color.rgb(13,43,91), green=Color.rgb(8,125,67), red=Color.rgb(197,44,54), black=Color.rgb(25,35,48);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); PdfDocument pdf=new PdfDocument();
        try {
            for(int pg=0;pg<pages;pg++){
                PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(595,842,pg+1).create());Canvas c=page.getCanvas();
                p.setColor(blue);c.drawRect(0,0,595,78,p); Bitmap logo=BitmapFactory.decodeResource(getResources(),br.com.contacerta.ia.R.drawable.conta_certa_logo);
                if(logo!=null){c.drawBitmap(logo,null,new Rect(24,13,78,67),p);logo.recycle();}
                pdfText(c,p,"Conta Certa IA • Finanças",90,34,20,Color.WHITE,true);
                pdfText(c,p,fit(p,r.getString("title"),480,12),90,56,12,Color.WHITE,false);
                pdfText(c,p,fit(p,"Conta(s): "+r.getString("account"),540,12),26,103,12,blue,true);
                pdfText(c,p,"Período: "+PdfFormatting.period(r.getString("from"),r.getString("to")),26,122,11,black,false);
                p.setColor(blue);c.drawRect(26,135,569,157,p);pdfText(c,p,"Categoria / descrição",31,150,10,Color.WHITE,true);pdfText(c,p,"Detalhe",286,150,10,Color.WHITE,true);pdfText(c,p,"Valor",476,150,10,Color.WHITE,true);
                for(int j=pg*pageSize;j<Math.min(n,(pg+1)*pageSize);j++){
                    JSONObject l=lines.getJSONObject(j);float y=174+(j-pg*pageSize)*22;String tone=l.optString("tone");boolean section=tone.equals("section");int col=tone.equals("income")?green:tone.equals("expense")?red:black;
                    p.setColor(section?Color.rgb(220,231,246):((l.optInt("sourceRow")%2==0)?Color.rgb(241,245,249):Color.WHITE));c.drawRect(26,y-12,569,y+8,p);
                    pdfText(c,p,l.getString("label"),31,y+2,10,section?blue:col,section||!l.isNull("value"));
                    if(!section){pdfText(c,p,l.optString("detail"),286,y+2,9,black,false);if(!l.optBoolean("continuation")&&!l.isNull("value")){String v=brl(l.getLong("value"));p.setTextSize(10);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));pdfText(c,p,v,564-p.measureText(v),y+2,10,col,true);}}
                }
                pdfText(c,p,"Conta Certa IA V020 • Página "+(pg+1)+" de "+pages,26,817,10,blue,false);pdf.finishPage(page);
            }
            try(FileOutputStream out=new FileOutputStream(tmp)){pdf.writeTo(out);}if(!tmp.renameTo(target))throw new IOException("Não foi possível salvar o relatório.");
            JSONObject meta=new JSONObject();meta.put("id",id);meta.put("title",r.getString("title")+" • "+r.getString("account"));meta.put("detail",PdfFormatting.period(r.getString("from"),r.getString("to")));
            try(FileOutputStream out=new FileOutputStream(new File(reportsDir(),id+".json"))){out.write(meta.toString().getBytes(StandardCharsets.UTF_8));}
        }catch(Exception e){tmp.delete();target.delete();new File(reportsDir(),id+".json").delete();throw e;}finally{pdf.close();}
    }
    private byte[] makeZip(String json)throws Exception {
        JSONObject p=new JSONObject(json);byte[] raw=json.getBytes(StandardCharsets.UTF_8);StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hex.append(String.format(Locale.ROOT,"%02x",b&255));
        JSONArray a=p.getJSONArray("accounts"),e=p.getJSONArray("entries");int active=0;for(int i=0;i<e.length();i++)if(e.getJSONObject(i).getInt("deleted")==0)active++;
        JSONObject m=new JSONObject();m.put("schema",p.getString("schema"));m.put("schema_version",1);m.put("source_id",p.getString("source_id"));m.put("export_id",p.getString("export_id"));m.put("sha256_dados_json",hex.toString());m.put("accounts",a.length());m.put("entries",e.length());m.put("active_entries",active);
        ByteArrayOutputStream buffer=new ByteArrayOutputStream();try(ZipOutputStream z=new ZipOutputStream(buffer)){add(z,"manifesto.json",m.toString(2).getBytes(StandardCharsets.UTF_8));add(z,"dados.json",raw);add(z,"contas.csv",csv(a,new String[]{"external_id","id","name","opening","balance","created"}));add(z,"lancamentos.csv",csv(e,new String[]{"external_id","id","account_external_id","account_name","kind","amount","description","category","method","transfer_id","recv_id","finance_group","principal","contract","customer","document","day","deleted","status","created"}));add(z,"LEIA-ME.txt","Conta Certa IA Android V020. Valores em centavos; deleted=1 indica exclusão. Importador V051 ainda precisa ser implementado. ZIP não criptografado; proteja seus dados.".getBytes(StandardCharsets.UTF_8));}return buffer.toByteArray();
    }
    private byte[] csv(JSONArray a,String[] fields)throws JSONException {StringBuilder s=new StringBuilder("\uFEFF").append(String.join(";",fields)).append("\r\n");for(int i=0;i<a.length();i++){JSONObject r=a.getJSONObject(i);for(int j=0;j<fields.length;j++){if(j>0)s.append(';');Object o=r.opt(fields[j]);String v=o==null?"":o.toString();if(o instanceof String&&!v.isEmpty()&&"=+-@\t\r".indexOf(v.charAt(0))>=0)v="'"+v;s.append('"').append(v.replace("\"","\"\"")).append('"');}s.append("\r\n");}return s.toString().getBytes(StandardCharsets.UTF_8);}
    private void add(ZipOutputStream z,String name,byte[] b)throws IOException{z.putNextEntry(new ZipEntry(name));z.write(b);z.closeEntry();}
    @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}if(web!=null){web.removeJavascriptInterface("Android");web.destroy();}if(db!=null)db.close();super.onDestroy();}
}
