package com.altaf.web2apk;
import android.app.*; import android.os.*; import android.content.*; import android.net.*; import android.view.*; import android.webkit.*; import android.widget.*; import android.graphics.Color; import android.graphics.Bitmap; import android.provider.MediaStore;
import java.io.*;
import org.json.JSONObject;
import org.json.JSONTokener;
public class MainActivity extends Activity {
 static final String HOME="__WEB2APK_URL__", BG="__SPLASH_BG__", ACCENT="__ACCENT__"; static final int SPLASH_MS=__SPLASH_MS__; WebView web; ProgressBar progress; FrameLayout root; TextView splash; ValueCallback<Uri[]> chooser; final int PICK=71;
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.parseColor(ACCENT));getWindow().setNavigationBarColor(Color.parseColor(ACCENT));root=new FrameLayout(this);web=new WebView(this);progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);root.addView(web,new FrameLayout.LayoutParams(-1,-1));FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(-1,6);pp.gravity=Gravity.TOP;root.addView(progress,pp);splash=new TextView(this);splash.setText("__APP_NAME_JAVA__");splash.setTextSize(28);splash.setTextColor(Color.WHITE);splash.setGravity(Gravity.CENTER);splash.setBackgroundColor(Color.parseColor(BG));root.addView(splash,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
 WebSettings s=web.getSettings();s.setJavaScriptEnabled(__JS_ENABLED__);s.setDomStorageEnabled(true);s.setDatabaseEnabled(true);s.setLoadsImagesAutomatically(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);s.setCacheMode(WebSettings.LOAD_DEFAULT);s.setMediaPlaybackRequiresUserGesture(false);s.setBuiltInZoomControls(__ZOOM_ENABLED__);s.setDisplayZoomControls(false);s.setSupportZoom(__ZOOM_ENABLED__);s.setAllowFileAccess(true);CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(web,true);
 web.setDownloadListener((url,ua,cd,mime,len)->download(url,cd,mime));
 web.setWebChromeClient(new WebChromeClient(){public void onProgressChanged(WebView v,int p){progress.setProgress(p);progress.setVisibility(p>=100?View.GONE:View.VISIBLE);} @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams fp){if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;try{startActivityForResult(fp.createIntent(),PICK);}catch(Exception e){chooser=null;return false;}return true;}});
 web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){Uri u=r.getUrl();String q=u.getScheme();if("http".equals(q)||"https".equals(q)){if(__EXTERNAL_LINKS__ && !sameHost(u)){startActivity(new Intent(Intent.ACTION_VIEW,u));return true;}return false;}try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){}return true;} @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame())showError("Internet ya website load nahi hui.");}});
 web.loadUrl(HOME);new Handler(Looper.getMainLooper()).postDelayed(()->{splash.animate().alpha(0f).setDuration(250).withEndAction(()->root.removeView(splash)).start();},SPLASH_MS);}
 boolean sameHost(Uri u){String a=u.getHost(),b=Uri.parse(HOME).getHost();return a!=null&&a.equalsIgnoreCase(b);}
 void showError(String m){String h="<html><meta name='viewport' content='width=device-width'><body style='font-family:sans-serif;text-align:center;padding:60px 24px'><h2>You're offline</h2><p>"+m+"</p><button style='padding:12px 24px' onclick='location.href=\""+HOME+"\"'>Retry</button></body></html>";web.loadDataWithBaseURL(HOME,h,"text/html","UTF-8",null);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==SAVE_EXPORT){finishSave(c,d);return;}if(r==PICK&&chooser!=null){chooser.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(c,d));chooser=null;}}
 @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}

 static final int SAVE_EXPORT=72, EXPORT_CHUNK=96*1024;
 static final long EXPORT_LIMIT=32L*1024*1024, EXPORT_TIMEOUT=120000;
 final Handler exportHandler=new Handler(Looper.getMainLooper());
 File pendingExport;
 OutputStream exportStream;
 String exportKey, exportName, exportType;
 long exportDeadline, exportSize, exportOffset;
 boolean pickerOpen;

 void notifyExport(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
 String origin(String url){
   if(url==null)return "";
   Uri u=Uri.parse(url);
   String host=u.getHost();
   int port=u.getPort();
   return "https".equals(u.getScheme())&&host!=null
     ? "https://"+host.toLowerCase(java.util.Locale.ROOT)+(port<0||port==443?"":":"+port) : "";
 }
 void download(String url,String disposition,String mime){
   if(url==null)return;
   Uri uri=Uri.parse(url);
   if(!"blob".equals(uri.getScheme())){
     if("https".equals(uri.getScheme())||"http".equals(uri.getScheme())){
       try{startActivity(new Intent(Intent.ACTION_VIEW,uri));}
       catch(ActivityNotFoundException ex){notifyExport("No browser is available for this link.");}
     }
     return;
   }
   String trusted=origin(HOME);
   if(trusted.isEmpty()||!trusted.equals(origin(web.getUrl()))||!trusted.equals(origin(url.substring(5)))){
      notifyExport("Open the app's original website to save this file.");
      return;
   }
   if(exportKey!=null||pickerOpen){notifyExport("Finish the current save first.");return;}
   if(!web.getSettings().getJavaScriptEnabled()){notifyExport("This download needs JavaScript.");return;}
   String name=URLUtil.guessFileName(url,disposition,mime);
   exportName=name.replaceAll("[\\p{Cntrl}/\\\\:*?\"<>|]","_").trim();
   if(exportName.isEmpty()||exportName.startsWith("."))exportName="AT-Export-"+exportName;
   if(exportName.length()>125)exportName=exportName.substring(0,100)+exportName.substring(exportName.length()-24);
   exportType=mime!=null&&mime.matches("[A-Za-z0-9.+_-]+/[A-Za-z0-9.+_-]+")?mime:"application/octet-stream";
   exportKey="__altaf_export_"+java.util.UUID.randomUUID().toString().replace("-","");
   exportDeadline=SystemClock.elapsedRealtime()+EXPORT_TIMEOUT;
   exportOffset=0; exportSize=0;
   final String key=exportKey;
   String script="(()=>{const k="+JSONObject.quote(key)+",limit="+EXPORT_LIMIT+
     ";window[k]={state:'waiting'};fetch("+JSONObject.quote(url)+").then(r=>{if(!r.ok)throw Error();return r.blob()})"+
     ".then(b=>{if(!window[k])return;if(b.size<1||b.size>limit){window[k]={state:'size'};return}"+
     "window[k]={state:'ready',blob:b};}).catch(()=>{if(window[k])window[k]={state:'error'};});return true})()";
   web.evaluateJavascript(script,v->{if(key.equals(exportKey))pollExport(key);});
 }
 void pollExport(String key){
   if(!isExportActive(key))return;
   String obj="window["+JSONObject.quote(key)+"]";
   web.evaluateJavascript("(()=>{const x="+obj+";return !x?'missing':x.state==='ready'?String(x.blob.size):x.state})()",raw->{
     if(!isExportActive(key))return;
     String v=readJs(raw);
     if("waiting".equals(v)){exportHandler.postDelayed(()->pollExport(key),100);return;}
     if("size".equals(v)){exportFailed("This test build saves files up to 32 MB.");return;}
     try{
       exportSize=Long.parseLong(v);
       if(exportSize<1||exportSize>EXPORT_LIMIT)throw new IOException();
       pendingExport=File.createTempFile("web2apk-export-",".part",getCacheDir());
       exportStream=new BufferedOutputStream(new FileOutputStream(pendingExport));
     }catch(Exception ex){exportFailed("Could not prepare the download.");return;}
     readExportChunk(key);
   });
 }
 boolean isExportActive(String key){
   if(!key.equals(exportKey))return false;
   if(SystemClock.elapsedRealtime()>exportDeadline||!origin(HOME).equals(origin(web.getUrl()))){
     exportFailed("Download interrupted. Please try again.");return false;
   }
   return true;
 }
 String readJs(String raw){
   try{Object v=new JSONTokener(raw).nextValue();return v instanceof String?(String)v:"";}
   catch(Exception e){return "";}
 }
 void readExportChunk(String key){
   if(!isExportActive(key))return;
   if(exportOffset==exportSize){offerSave();return;}
   long until=Math.min(exportOffset+EXPORT_CHUNK,exportSize);
   String obj="window["+JSONObject.quote(key)+"]";
   String script="(()=>{const x="+obj+";if(!x||!x.blob)return false;x.chunk=null;"+
     "const f=new FileReader();f.onload=()=>x.chunk=String(f.result).split(',')[1];"+
     "f.onerror=()=>x.chunk='error';f.readAsDataURL(x.blob.slice("+exportOffset+","+until+"));return true})()";
   web.evaluateJavascript(script,raw->{if(!isExportActive(key))return;
      if(!"true".equals(raw)){exportFailed("Could not read the download.");return;}
      pollChunk(key,until);
   });
 }
 void pollChunk(String key,long until){
   if(!isExportActive(key))return;
   String obj="window["+JSONObject.quote(key)+"]";
   web.evaluateJavascript("(()=>{const x="+obj+";return !x?'error':x.chunk===null?'waiting':x.chunk})()",raw->{
     if(!isExportActive(key))return;
     String v=readJs(raw);
     if("waiting".equals(v)){exportHandler.postDelayed(()->pollChunk(key,until),30);return;}
     try{
       if("error".equals(v)||v.isEmpty()||v.length()>((EXPORT_CHUNK+2)/3)*4)throw new IOException();
       byte[] data=android.util.Base64.decode(v,android.util.Base64.DEFAULT);
       if(data.length!=until-exportOffset)throw new IOException();
       exportStream.write(data);exportOffset=until;
       readExportChunk(key);
     }catch(Exception e){exportFailed("Could not read the download.");}
   });
 }
 void clearExportState(){
   if(exportKey!=null&&web!=null&&origin(HOME).equals(origin(web.getUrl())))
       web.evaluateJavascript("delete window["+JSONObject.quote(exportKey)+"]",null);
   exportKey=null;
   if(exportStream!=null){try{exportStream.close();}catch(IOException ignored){}exportStream=null;}
 }
 void exportFailed(String message){
   clearExportState();
   if(pendingExport!=null){pendingExport.delete();pendingExport=null;}
   pickerOpen=false;
   notifyExport(message);
 }
 void offerSave(){
   try{exportStream.close();exportStream=null;}
   catch(IOException e){exportFailed("Could not prepare the download.");return;}
   clearExportState();
   Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
      .setType(exportType).putExtra(Intent.EXTRA_TITLE,exportName);
   pickerOpen=true;
   try{startActivityForResult(save,SAVE_EXPORT);}
   catch(ActivityNotFoundException e){exportFailed("No Android file picker is available.");}
 }
 void finishSave(int result,Intent data){
   File source=pendingExport;
   pendingExport=null; pickerOpen=false;
   if(source==null)return;
   Uri destination=data==null?null:data.getData();
   if(result!=RESULT_OK||destination==null){source.delete();return;}
   new Thread(()->{
     boolean saved=false;
     try(InputStream in=new BufferedInputStream(new FileInputStream(source));
         OutputStream out=getContentResolver().openOutputStream(destination,"w")){
       if(out!=null){
         byte[] block=new byte[65536];int n;
         while((n=in.read(block))!=-1)out.write(block,0,n);
         out.flush();
         saved=true;
       }
     }catch(IOException|SecurityException ignored){saved=false;}
     finally{source.delete();}
     final boolean ok=saved;
     runOnUiThread(()->{if(!isDestroyed())notifyExport(ok?"File saved":"Could not save the file.");});
   },"web2apk-save").start();
 }
 @Override protected void onDestroy(){
   exportHandler.removeCallbacksAndMessages(null);
   clearExportState();
   if(pendingExport!=null){pendingExport.delete();pendingExport=null;}
   super.onDestroy();
 }
}
