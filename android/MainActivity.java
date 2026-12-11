package com.junework.scan;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.ClipData;
import org.json.JSONObject;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
public class MainActivity extends Activity {
 private WebView web;
 private ValueCallback<Uri[]> picker;
 private PermissionRequest cameraRequest;
 private byte[] pending;
 private String pendingMime;
 private boolean pendingShare;
 private Uri lastSaved;
 private String lastMime;
 private static final String HOST="appassets.androidplatform.net";
 @Override public void onCreate(Bundle state){super.onCreate(state);web=new WebView(this);setContentView(web);
 WebSettings cfg=web.getSettings();cfg.setJavaScriptEnabled(true);cfg.setDomStorageEnabled(true);cfg.setAllowFileAccess(false);cfg.setAllowContentAccess(true);cfg.setMediaPlaybackRequiresUserGesture(false);cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
 web.setWebViewClient(new WebViewClient(){
 @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest request){Uri u=request.getUrl();if("https".equals(u.getScheme())&&HOST.equals(u.getHost())){try{return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));}catch(IOException e){return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));}}return null;}
 @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){Uri u=req.getUrl();return !("https".equals(u.getScheme())&&HOST.equals(u.getHost()));}
 });
 web.setWebChromeClient(new WebChromeClient(){
 @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){if(picker!=null)picker.onReceiveValue(null);picker=cb;try{Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,p.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);startActivityForResult(i,101);return true;}catch(Exception e){picker=null;cb.onReceiveValue(null);return false;}}
 @Override public void onPermissionRequest(final PermissionRequest req){runOnUiThread(new Runnable(){@Override public void run(){if(!HOST.equals(req.getOrigin().getHost())||!"https".equals(req.getOrigin().getScheme())||!java.util.Arrays.asList(req.getResources()).contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)){req.deny();return;}if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED){req.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});}else{if(cameraRequest!=null)cameraRequest.deny();cameraRequest=req;requestPermissions(new String[]{Manifest.permission.CAMERA},102);}}});}
 @Override public void onPermissionRequestCanceled(PermissionRequest req){if(cameraRequest==req)cameraRequest=null;}
 });
 web.addJavascriptInterface(new Object(){
 @JavascriptInterface public void save(final String name,final String mime,final String payload){beginSave(name,mime,payload,false);}
 @JavascriptInterface public void saveAndShare(final String name,final String mime,final String payload){beginSave(name,mime,payload,true);}
 @JavascriptInterface public void shareLast(){runOnUiThread(new Runnable(){@Override public void run(){if(lastSaved==null){chooseSaved();return;}shareUri(lastSaved,lastMime);}});}
 @JavascriptInterface public void pickShare(){runOnUiThread(new Runnable(){@Override public void run(){chooseSaved();}});}
 },"JuneAndroid");
 web.loadUrl("https://"+HOST+"/index.html");}
 private void exportStatus(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();if(web!=null)web.evaluateJavascript("window.dispatchEvent(new CustomEvent('june-export',{detail:"+JSONObject.quote(msg)+"}))",null);}
 private void beginSave(final String name,final String mime,final String payload,final boolean share){runOnUiThread(new Runnable(){@Override public void run(){if(pending!=null||payload==null||payload.length()>80000000||!java.util.Arrays.asList("application/pdf","image/png","image/jpeg","text/plain","text/plain;charset=utf-8").contains(mime)){exportStatus("저장 불가: 파일 크기 또는 형식 확인");return;}try{pending=Base64.decode(payload,Base64.DEFAULT);pendingMime=mime.split(";")[0];pendingShare=share;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(pendingMime);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);i.putExtra(Intent.EXTRA_TITLE,(name==null?"JUNE-Scan":name).replaceAll("[^\\p{L}\\p{N}._ -]","_"));startActivityForResult(i,103);}catch(Exception e){pending=null;pendingShare=false;exportStatus("저장 실패");}}});}
 private void chooseSaved(){try{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/pdf","image/png","image/jpeg","text/plain"});i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivityForResult(i,104);}catch(Exception e){exportStatus("파일 선택 실패");}}
 private void shareUri(Uri uri,String mime){if(uri==null||!"content".equals(uri.getScheme())){exportStatus("공유 가능한 파일을 선택하세요.");return;}try{if(mime==null)mime=getContentResolver().getType(uri);if(mime==null)mime="application/octet-stream";Intent send=new Intent(Intent.ACTION_SEND);send.setType(mime);send.putExtra(Intent.EXTRA_STREAM,uri);send.setClipData(ClipData.newRawUri("JUNE Scan",uri));send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);Intent chooser=Intent.createChooser(send,"파일 공유");chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(chooser);exportStatus("공유할 앱을 선택하세요.");}catch(Exception e){exportStatus("공유 실패: 파일을 다시 선택하세요.");}}
 @Override public void onRequestPermissionsResult(int req,String[] p,int[] grant){super.onRequestPermissionsResult(req,p,grant);if(req==102&&cameraRequest!=null){if(grant.length>0&&grant[0]==PackageManager.PERMISSION_GRANTED)cameraRequest.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});else cameraRequest.deny();cameraRequest=null;}}
 @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==101&&picker!=null){Uri[] values=null;if(result==RESULT_OK&&data!=null){if(data.getClipData()!=null){int n=data.getClipData().getItemCount();values=new Uri[n];for(int i=0;i<n;i++)values[i]=data.getClipData().getItemAt(i).getUri();}else if(data.getData()!=null)values=new Uri[]{data.getData()};}picker.onReceiveValue(values);picker=null;}if(req==103){Uri saved=null;String mime=pendingMime;boolean share=pendingShare;try{if(result==RESULT_OK&&data!=null&&data.getData()!=null&&pending!=null){Uri uri=data.getData();try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(pending);}saved=uri;lastSaved=uri;lastMime=mime;exportStatus("휴대폰 파일 저장 완료");}else exportStatus("저장 취소");}catch(Exception e){exportStatus("파일 저장 실패");}finally{pending=null;pendingShare=false;pendingMime=null;}if(saved!=null&&share)shareUri(saved,mime);}if(req==104&&result==RESULT_OK&&data!=null&&data.getData()!=null){lastSaved=data.getData();lastMime=getContentResolver().getType(lastSaved);shareUri(lastSaved,lastMime);}}

 @Override protected void onPause(){super.onPause();if(web!=null)web.evaluateJavascript("document.dispatchEvent(new Event('june-camera-stop'))",null);}
 @Override protected void onDestroy(){if(web!=null)web.destroy();super.onDestroy();}
}