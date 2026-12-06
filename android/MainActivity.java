package com.prisma.gallery;

import android.app.Activity;
import android.content.Intent;
import android.content.ClipData;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import android.util.Base64;
import android.widget.Toast;
import java.io.*;
import java.util.*;
import android.graphics.Color;

public final class MainActivity extends Activity {
    private static final String ORIGIN="https://appassets.androidplatform.net";
    private static final int PICK=101, SAVE=102;
    private WebView web;
    private ValueCallback<Uri[]> picker;
    private File pendingFile;
    private OutputStream pendingStream;
    private String pendingName, pendingMime;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(10,10,15));
        getWindow().setNavigationBarColor(Color.rgb(10,10,15));
        web=new WebView(this);
        setContentView(web);
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setSupportMultipleWindows(false);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                return !local(r.getUrl());
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                Uri u=r.getUrl();
                if(!"https".equals(u.getScheme())&&!"http".equals(u.getScheme()))return null;
                if(!local(u))return denied();
                String p=u.getPath().substring("/assets/".length());
                try {
                    String mime=p.endsWith(".html")?"text/html":p.endsWith(".js")?"application/javascript":p.endsWith(".json")?"application/json":"image/png";
                    return new WebResourceResponse(mime,mime.startsWith("image/")?null:"UTF-8",getAssets().open(p));
                } catch(IOException ex){return denied();}
            }
        });
        web.addJavascriptInterface(new Downloads(),"PrismaAndroid");
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(picker!=null)picker.onReceiveValue(null);
                picker=cb;
                Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                String[] types=params.getAcceptTypes();
                boolean json=false;
                for(String t:types)if(t!=null&&t.contains("json"))json=true;
                i.setType(json?"application/json":"*/*");
                if(!json)i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*"});
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,params.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);
                try{startActivityForResult(i,PICK);}catch(Exception e){picker.onReceiveValue(null);picker=null;}
                return true;
            }
        });
        web.loadUrl(ORIGIN+"/assets/index.html");
    }
    private boolean local(Uri u){
        if(!"https".equals(u.getScheme())||!"appassets.androidplatform.net".equals(u.getHost())||u.getPort()!=-1)return false;
        String p=u.getPath();
        return p!=null&&(p.equals("/assets/index.html")||p.equals("/assets/manifest.json")||p.matches("/assets/icons/icon-[0-9]+\\.png"));
    }
    private WebResourceResponse denied(){
        return new WebResourceResponse("text/plain","UTF-8",403,"Forbidden",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==PICK){
            ValueCallback<Uri[]> cb=picker;picker=null;
            if(cb==null)return;
            List<Uri> uris=new ArrayList<>();
            if(result==RESULT_OK&&data!=null){
                ClipData clips=data.getClipData();
                if(clips!=null)for(int j=0;j<clips.getItemCount();j++)uris.add(clips.getItemAt(j).getUri());
                else if(data.getData()!=null)uris.add(data.getData());
            }
            cb.onReceiveValue(uris.isEmpty()?null:uris.toArray(new Uri[0]));
        } else if(code==SAVE){
            final File file=pendingFile;
            if(result!=RESULT_OK||data==null||data.getData()==null||file==null){completeSave(false);return;}
            final Uri uri=data.getData();
            new Thread(()->{
                boolean ok=false;
                try(InputStream in=new FileInputStream(file);OutputStream out=getContentResolver().openOutputStream(uri,"w")){
                    if(out==null)throw new IOException("Destino no disponible");
                    byte[] buf=new byte[65536];int n;
                    while((n=in.read(buf))!=-1)out.write(buf,0,n);
                    ok=true;
                }catch(Exception ignored){}
                final boolean success=ok;
                runOnUiThread(()->completeSave(success));
            }).start();
        }
    }
    private synchronized void clearPending(){
        if(pendingStream!=null)try{pendingStream.close();}catch(IOException ignored){}
        pendingStream=null;
        if(pendingFile!=null)pendingFile.delete();
        pendingFile=null;
    }
    private void completeSave(boolean ok){
        clearPending();
        web.evaluateJavascript("window.prismaSaveDone && window.prismaSaveDone("+ok+")",null);
        Toast.makeText(this,ok?"Archivo guardado":"Guardado cancelado o fallido",Toast.LENGTH_SHORT).show();
    }
    private final class Downloads {
        @JavascriptInterface public synchronized boolean begin(String name,String mime){
            if(pendingFile!=null)return false;
            try{
                pendingName=name.replaceAll("[\\\\/\\p{Cntrl}]","_");
                if(pendingName.isEmpty())pendingName="archivo";
                pendingMime=mime.matches("[a-zA-Z0-9.+-]+/[a-zA-Z0-9.+-]+")?mime:"application/octet-stream";
                pendingFile=File.createTempFile("prisma-",".tmp",getCacheDir());
                pendingStream=new FileOutputStream(pendingFile);
                return true;
            }catch(Exception e){clearPending();return false;}
        }
        @JavascriptInterface public synchronized boolean append(String encoded){
            if(pendingStream==null||encoded.length()>400000)return false;
            try{pendingStream.write(Base64.decode(encoded,Base64.DEFAULT));return true;}
            catch(Exception e){clearPending();return false;}
        }
        @JavascriptInterface public synchronized void abort(){clearPending();}
        @JavascriptInterface public synchronized boolean finish(){
            if(pendingStream==null)return false;
            try{pendingStream.close();pendingStream=null;}catch(IOException e){clearPending();return false;}
            runOnUiThread(()->{
                Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType(pendingMime);
                i.putExtra(Intent.EXTRA_TITLE,pendingName);
                try{startActivityForResult(i,SAVE);}catch(Exception e){completeSave(false);}
            });
            return true;
        }
    }
    @Override public void onBackPressed(){
        web.evaluateJavascript("(function(){if(document.getElementById('viewer').classList.contains('open')){closeViewer();return true;}var m=[...document.querySelectorAll('.modal-overlay.open')].pop();if(m){m.classList.remove('open');return true;}return false;})()",r->{if(!"true".equals(r))finish();});
    }
    @Override protected void onDestroy(){
        if(picker!=null){picker.onReceiveValue(null);picker=null;}
        clearPending();web.destroy();super.onDestroy();
    }
}
