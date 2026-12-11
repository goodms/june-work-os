package com.junework.scan;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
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
 web.addJavascriptInterface(new Object(){@JavascriptInterface public void save(final String name,final String mime,final String payload){runOnUiThread(new Runnable(){@Override public void run(){if(pending!=null||payload==null||payload.length()>80000000||!java.util.Arrays.asList("application/pdf","image/png","text/plain","text/plain;charset=utf-8").contains(mime)){Toast.makeText(MainActivity.this,"Export unavailable or file too large",Toast.LENGTH_LONG).show();return;}try{pending=Base64.decode(payload,Base64.DEFAULT);Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime.split(";")[0]);i.putExtra(Intent.EXTRA_TITLE,name.replaceAll("[^\\p{L}\\p{N}._ -]","_"));startActivityForResult(i,103);}catch(Exception e){pending=null;Toast.makeText(MainActivity.this,"Export failed",Toast.LENGTH_LONG).show();}}});}},"JuneAndroid");
 web.loadUrl("https://"+HOST+"/index.html");}
 @Override public void onRequestPermissionsResult(int req,String[] p,int[] grant){super.onRequestPermissionsResult(req,p,grant);if(req==102&&cameraRequest!=null){if(grant.length>0&&grant[0]==PackageManager.PERMISSION_GRANTED)cameraRequest.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});else cameraRequest.deny();cameraRequest=null;}}
 @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==101&&picker!=null){Uri[] values=null;if(result==RESULT_OK&&data!=null){if(data.getClipData()!=null){int n=data.getClipData().getItemCount();values=new Uri[n];for(int i=0;i<n;i++)values[i]=data.getClipData().getItemAt(i).getUri();}else if(data.getData()!=null)values=new Uri[]{data.getData()};}picker.onReceiveValue(values);picker=null;}if(req==103){try{if(result==RESULT_OK&&data!=null&&pending!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException();out.write(pending);}Toast.makeText(this,"File saved",Toast.LENGTH_SHORT).show();}}catch(Exception e){Toast.makeText(this,"Save failed",Toast.LENGTH_LONG).show();}finally{pending=null;}}}
 @Override protected void onPause(){super.onPause();if(web!=null)web.evaluateJavascript("document.querySelectorAll('video').forEach(v=>{if(v.srcObject)v.srcObject.getTracks().forEach(t=>t.stop())})",null);}
 @Override protected void onDestroy(){if(web!=null)web.destroy();super.onDestroy();}
}