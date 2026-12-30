package it.leonardagoro.quizpatentiecqc.tv;
import android.app.Activity;import android.os.Bundle;import android.os.Build;
import android.webkit.*;import android.content.*;import android.net.Uri;
import android.util.Base64;import android.widget.Toast;import android.speech.tts.*;
import android.provider.MediaStore;import android.view.KeyEvent;import android.media.AudioAttributes;
import java.io.*;import java.util.*;
public class MainActivity extends Activity{
 WebView w;TextToSpeech tts;ValueCallback<Uri[]> fileCb;
 volatile boolean ttsReady=false,italianVoice=false;
 volatile String ttsStatus="⏳ Voce in preparazione…";
 void jsStatus(){runOnUiThread(()->{if(w!=null)w.evaluateJavascript(
   "window.__ttsStatus&&window.__ttsStatus("+org.json.JSONObject.quote(ttsStatus)+")",null);});}
 void configureTts(){
  try{
   tts.setAudioAttributes(new AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
   Voice chosen=null;
   try{for(Voice v:tts.getVoices()){Locale l=v.getLocale();
     if(l!=null&&"it".equals(l.getLanguage())){
      if(chosen==null)chosen=v;
      String n=v.getName().toLowerCase(Locale.ROOT);
      if("IT".equals(l.getCountry())&&(n.contains("female")||n.contains("femmin")||n.contains("elsa")||n.contains("alice")))chosen=v;
     }}}catch(Exception ignored){}
   int lang;
   if(chosen!=null){tts.setVoice(chosen);lang=tts.setLanguage(chosen.getLocale());italianVoice=true;}
   else{lang=tts.setLanguage(Locale.ITALIAN);
    italianVoice=lang!=TextToSpeech.LANG_MISSING_DATA&&lang!=TextToSpeech.LANG_NOT_SUPPORTED;}
   if(!italianVoice){tts.setLanguage(Locale.getDefault());
    ttsStatus="⚠️ Voce italiana non presente su questo dispositivo: uso la voce predefinita. Su Fire TV installa/attiva una voce italiana nelle impostazioni di accessibilità/TTS, se disponibile.";
   }else ttsStatus="✅ Voce italiana pronta. Premi Prova la voce per ascoltarla.";
   tts.setSpeechRate(0.95f);tts.setPitch(1.0f);ttsReady=true;
   tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
    public void onStart(String id){ttsStatus="🔊 Lettura in corso…";jsStatus();}
    public void onDone(String id){ttsStatus=italianVoice?"✅ Voce italiana pronta.":"⚠️ Lettura terminata con voce predefinita: voce italiana non presente.";jsStatus();}
    public void onError(String id){ttsStatus="⚠️ Errore audio TTS: controlla volume e motore vocale del dispositivo.";jsStatus();}
   });
  }catch(Exception e){ttsStatus="⚠️ Audio TTS non disponibile: "+e.getMessage();}
  jsStatus();
 }
 String speakNow(final String text){
  if(tts==null||!ttsReady)return "⏳ Voce ancora in preparazione, riprova tra pochi secondi.";
  runOnUiThread(()->{try{tts.stop();
    Bundle p=new Bundle();p.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,1.0f);
    int r=tts.speak(text,TextToSpeech.QUEUE_FLUSH,p,"quiz-"+System.currentTimeMillis());
    if(r==TextToSpeech.ERROR){ttsStatus="⚠️ Il motore vocale ha rifiutato la lettura.";jsStatus();}
   }catch(Exception e){ttsStatus="⚠️ Errore audio: "+e.getMessage();jsStatus();}});
  return italianVoice?"🔊 Prova audio con voce italiana…":"⚠️ Voce italiana non presente: provo con la voce predefinita.";
 }
 public class Bridge{
  @JavascriptInterface public String speak(final String text){return speakNow(text);}
  @JavascriptInterface public String testAudio(final String text){return speakNow(text);}
  @JavascriptInterface public void speakQueued(final String text){
   runOnUiThread(()->{try{if(tts!=null&&ttsReady){Bundle p=new Bundle();
     p.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,1.0f);
     tts.speak(text,TextToSpeech.QUEUE_ADD,p,"quiz-q-"+System.nanoTime());}}
    catch(Exception ignored){}});}
  @JavascriptInterface public String getTtsStatus(){return ttsStatus;}
  @JavascriptInterface public void stopSpeak(){runOnUiThread(()->{if(tts!=null)tts.stop();});}
  @JavascriptInterface public void setOrientation(final boolean landscape){
   /* TV: sempre orizzontale */
  }
  @JavascriptInterface public void openUrl(final String url){
   runOnUiThread(()->{try{Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(url));
     if(url.contains("google.")&&url.contains("maps"))i.setPackage("com.google.android.apps.maps");
     startActivity(i);
    }catch(Exception e){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
     catch(Exception e2){Toast.makeText(MainActivity.this,"Impossibile aprire il collegamento: usa il QR con il telefono",Toast.LENGTH_LONG).show();}}});
  }
  @JavascriptInterface public void savePdf(String b64,String name){
   try{byte[] data=Base64.decode(b64,0);String where;
    if(Build.VERSION.SDK_INT>=29){ContentValues v=new ContentValues();
     v.put(MediaStore.Downloads.DISPLAY_NAME,name);v.put(MediaStore.Downloads.MIME_TYPE,"application/pdf");
     v.put(MediaStore.Downloads.RELATIVE_PATH,"Download");
     Uri uri=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
     OutputStream o=getContentResolver().openOutputStream(uri);o.write(data);o.close();where="Download/"+name;
    }else{File dir=android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS);
     File f=new File(dir,name);FileOutputStream o=new FileOutputStream(f);o.write(data);o.close();where=f.getAbsolutePath();}
    runOnUiThread(()->Toast.makeText(MainActivity.this,"PDF salvato in "+where,Toast.LENGTH_LONG).show());
   }catch(Exception e){runOnUiThread(()->Toast.makeText(MainActivity.this,"Errore PDF: "+e.getMessage(),Toast.LENGTH_LONG).show());}
  }
 }
 protected void onCreate(Bundle b){super.onCreate(b);
  tts=new TextToSpeech(this,st->{if(st==TextToSpeech.SUCCESS)configureTts();
   else{ttsStatus="⚠️ Motore vocale non disponibile su questo dispositivo.";jsStatus();}});
  w=new WebView(this);setContentView(w);
  w.setFocusable(true);w.setFocusableInTouchMode(false);w.requestFocus();
  WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
  s.setAllowFileAccess(true);s.setMediaPlaybackRequiresUserGesture(false);
  w.addJavascriptInterface(new Bridge(),"AndroidBridge");
  w.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams params){fileCb=cb;
    Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);
    try{startActivityForResult(Intent.createChooser(i,"Scegli foto"),77);return true;}
    catch(Exception e){fileCb=null;return false;}}
  });
  w.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){String u=r.getUrl().toString();
    if(u.startsWith("file://"))return false;
    try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(Exception e){}return true;}
   public void onPageFinished(WebView v,String u){jsStatus();
    v.evaluateJavascript("setTimeout(function(){{window.__tvKey&&window.__tvKey('ArrowDown')}},400)",null);}
  });
  w.loadUrl("file:///android_asset/index.html");
 }
 protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);
  if(req==77&&fileCb!=null){Uri[] r=null;
   if(res==RESULT_OK&&data!=null&&data.getData()!=null)r=new Uri[]{data.getData()};
   fileCb.onReceiveValue(r);fileCb=null;}}
 public boolean dispatchKeyEvent(KeyEvent e){if(e.getAction()!=KeyEvent.ACTION_DOWN)return super.dispatchKeyEvent(e);String k=null;switch(e.getKeyCode()){case KeyEvent.KEYCODE_DPAD_UP:k="ArrowUp";break;case KeyEvent.KEYCODE_DPAD_DOWN:k="ArrowDown";break;case KeyEvent.KEYCODE_DPAD_LEFT:k="ArrowLeft";break;case KeyEvent.KEYCODE_DPAD_RIGHT:k="ArrowRight";break;case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:case KeyEvent.KEYCODE_NUMPAD_ENTER:k="Enter";break;case KeyEvent.KEYCODE_PAGE_DOWN:k="PageDown";break;case KeyEvent.KEYCODE_PAGE_UP:k="PageUp";break;case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:w.evaluateJavascript("window.testAudioCoffee&&window.testAudioCoffee()",null);return true;}if(k!=null){w.evaluateJavascript("window.__tvKey&&window.__tvKey('"+k+"')",null);return true;}return super.dispatchKeyEvent(e);}
 public void onBackPressed(){
  w.evaluateJavascript("(window.__tvBack&&window.__tvBack())?1:0",v->{if(!"1".equals(v))finish();});
 }
 protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
}
