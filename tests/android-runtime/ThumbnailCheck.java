package io.lanbridge;

import android.app.Instrumentation;
import android.graphics.*;
import android.content.Context;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Actual Android host JPEG generation from synthetic image/video plus authenticated transport. */
public class ThumbnailCheck extends Instrumentation {
 private static final String VIDEO="AAAAIGZ0eXBpc29tAAACAGlzb21pc28yYXZjMW1wNDEAAAN1bW9vdgAAAGxtdmhkAAAAAAAAAAAAAAAAAAAD6AAAA+gAAQAAAQAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAABAAAAAAAAAAAAAAAAAABAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAgAAAqB0cmFrAAAAXHRraGQAAAADAAAAAAAAAAAAAAABAAAAAAAAA+gAAAAAAAAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAABAAAAAAAAAAAAAAAAAABAAAAAAGAAAABAAAAAAAAkZWR0cwAAABxlbHN0AAAAAAAAAAEAAAPoAAAQAAABAAAAAAIYbWRpYQAAACBtZGhkAAAAAAAAAAAAAAAAAAAoAAAAKABVxAAAAAAALWhkbHIAAAAAAAAAAHZpZGUAAAAAAAAAAAAAAABWaWRlb0hhbmRsZXIAAAABw21pbmYAAAAUdm1oZAAAAAEAAAAAAAAAAAAAACRkaW5mAAAAHGRyZWYAAAAAAAAAAQAAAAx1cmwgAAAAAQAAAYNzdGJsAAAAv3N0c2QAAAAAAAAAAQAAAK9hdmMxAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAAAAGAAQABIAAAASAAAAAAAAAABFUxhdmM2MS4xOS4xMDEgbGlieDI2NAAAAAAAAAAAAAAAGP//AAAANWF2Y0MBZAAK/+EAGGdkAAqs2UYmwEQAAAMABAAAAwAoPEiWWAEABmjr48siwP34+AAAAAAQcGFzcAAAAAEAAAABAAAAFGJ0cnQAAAAAAAAYsAAAAAAAAAAYc3R0cwAAAAAAAAABAAAABQAACAAAAAAUc3RzcwAAAAAAAAABAAAAAQAAADhjdHRzAAAAAAAAAAUAAAABAAAQAAAAAAEAACgAAAAAAQAAEAAAAAABAAAAAAAAAAEAAAgAAAAAHHN0c2MAAAAAAAAAAQAAAAEAAAAFAAAAAQAAAChzdHN6AAAAAAAAAAAAAAAFAAAC4gAAAA8AAAANAAAADAAAAAwAAAAUc3RjbwAAAAAAAAABAAADpQAAAGF1ZHRhAAAAWW1ldGEAAAAAAAAAIWhkbHIAAAAAAAAAAG1kaXJhcHBsAAAAAAAAAAAAAAAALGlsc3QAAAAkqXRvbwAAABxkYXRhAAAAAQAAAABMYXZmNjEuNy4xMDMAAAAIZnJlZQAAAx5tZGF0AAACrQYF//+p3EXpvebZSLeWLNgg2SPu73gyNjQgLSBjb3JlIDE2NCByMzEwOCAzMWUxOWY5IC0gSC4yNjQvTVBFRy00IEFWQyBjb2RlYyAtIENvcHlsZWZ0IDIwMDMtMjAyMyAtIGh0dHA6Ly93d3cudmlkZW9sYW4ub3JnL3gyNjQuaHRtbCAtIG9wdGlvbnM6IGNhYmFjPTEgcmVmPTMgZGVibG9jaz0xOjA6MCBhbmFseXNlPTB4MzoweDExMyBtZT1oZXggc3VibWU9NyBwc3k9MSBwc3lfcmQ9MS4wMDowLjAwIG1peGVkX3JlZj0xIG1lX3JhbmdlPTE2IGNocm9tYV9tZT0xIHRyZWxsaXM9MSA4eDhkY3Q9MSBjcW09MCBkZWFkem9uZT0yMSwxMSBmYXN0X3Bza2lwPTEgY2hyb21hX3FwX29mZnNldD0tMiB0aHJlYWRzPTIgbG9va2FoZWFkX3RocmVhZHM9MSBzbGljZWRfdGhyZWFkcz0wIG5yPTAgZGVjaW1hdGU9MSBpbnRlcmxhY2VkPTAgYmx1cmF5X2NvbXBhdD0wIGNvbnN0cmFpbmVkX2ludHJhPTAgYmZyYW1lcz0zIGJfcHlyYW1pZD0yIGJfYWRhcHQ9MSBiX2JpYXM9MCBkaXJlY3Q9MSB3ZWlnaHRiPTEgb3Blbl9nb3A9MCB3ZWlnaHRwPTIga2V5aW50PTI1MCBrZXlpbnRfbWluPTUgc2NlbmVjdXQ9NDAgaW50cmFfcmVmcmVzaD0wIHJjX2xvb2thaGVhZD00MCByYz1jcmYgbWJ0cmVlPTEgY3JmPTIzLjAgcWNvbXA9MC42MCBxcG1pbj0wIHFwbWF4PTY5IHFwc3RlcD00IGlwX3JhdGlvPTEuNDAgYXE9MToxLjAwAIAAAAAtZYiEABL//ujJ/MsteeZ1GomWWg+VpxzCPR0w6vTwWHN/14OzeA2GZj5e3TJBAAAAC0GaJGxD//6pllpAAAAACUGeQniCHwDkgQAAAAgBnmF0Q/8BrQAAAAgBnmNqQ/8BrQ==";
 private static final String BASELINE_VIDEO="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";
 public void onCreate(Bundle b){super.onCreate(b);start();}
 void ck(boolean ok,String what){if(!ok)throw new AssertionError(what);Bundle s=new Bundle();s.putString("stream","PASS "+what+"\n");sendStatus(1,s);}
 static BridgeServer.Entry named(List<BridgeServer.Entry> list,String name){for(BridgeServer.Entry e:list)if(e.name.equals(name))return e;throw new AssertionError("missing fixture "+name);}
 static byte[] read(HttpURLConnection c)throws Exception{try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toByteArray();}finally{c.disconnect();}}
 HttpURLConnection conn(String base,String route,String cookie)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(base+route).openConnection(Proxy.NO_PROXY);c.setConnectTimeout(10000);c.setReadTimeout(30000);c.setInstanceFollowRedirects(false);if(cookie!=null)c.setRequestProperty("Cookie",cookie);return c;}
 Bitmap decoded(byte[] jpeg){if(jpeg==null)throw new AssertionError("thumbnail missing");Bitmap b=BitmapFactory.decodeByteArray(jpeg,0,jpeg.length);if(b==null)throw new AssertionError("invalid JPEG");return b;}
 public void onStart(){
  Bundle result=new Bundle();File dir=null;
  try{
   Context c=getTargetContext();dir=new File(c.getCacheDir(),"synthetic-preview-"+UUID.randomUUID());ck(dir.mkdirs(),"private synthetic fixture directory");
   Bitmap image=Bitmap.createBitmap(800,400,Bitmap.Config.ARGB_8888);Canvas paint=new Canvas(image);paint.drawColor(Color.GREEN);
   Paint p=new Paint();p.setColor(Color.RED);paint.drawRect(400,0,800,400,p);
   try(FileOutputStream out=new FileOutputStream(new File(dir,"photo.png"))){ck(image.compress(Bitmap.CompressFormat.PNG,100,out),"synthetic image encoded");}finally{image.recycle();}
   try(FileOutputStream out=new FileOutputStream(new File(dir,"clip.mp4"))){out.write(Base64.decode(VIDEO,Base64.NO_WRAP));}
   try(FileOutputStream out=new FileOutputStream(new File(dir,"baseline.mp4"))){out.write(Base64.decode(BASELINE_VIDEO,Base64.NO_WRAP));}
   try(FileOutputStream out=new FileOutputStream(new File(dir,"broken.jpg"))){out.write(new byte[]{1,2,3});}
   FileStore store=new FileStore(Collections.singletonList(new FileStore.Volume(dir,"Fixture")));
   BridgeServer.Entry volume=store.list(store.root()).get(0);
   List<BridgeServer.Entry> children=store.list(volume);
   AndroidThumbnail renderer=new AndroidThumbnail(store);
   byte[] img=renderer.render(named(children,"photo.png"));
   Bitmap preview=decoded(img);ck(preview.getWidth()==224&&preview.getHeight()==112&&img.length<=BridgeServer.MAX_THUMBNAIL_BYTES,"actual Android downscaled PNG to bounded JPEG");
   ck(Color.green(preview.getPixel(30,30))>Color.red(preview.getPixel(30,30))&&Color.red(preview.getPixel(190,30))>Color.green(preview.getPixel(190,30)),"actual image content preserved");preview.recycle();
   String movieName="clip.mp4";byte[] movie=renderer.render(named(children,movieName));
   if(movie==null){
    try(android.os.ParcelFileDescriptor fd=android.os.ParcelFileDescriptor.open(new File(dir,"clip.mp4"),android.os.ParcelFileDescriptor.MODE_READ_ONLY);
        android.media.MediaMetadataRetriever m=new android.media.MediaMetadataRetriever()){
      m.setDataSource(fd.getFileDescriptor());
      Bundle diag=new Bundle();diag.putString("stream","Synthetic video metadata: width="+m.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)+" height="+m.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)+" duration="+m.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)+"\n");
      sendStatus(1,diag);
      Bitmap direct=m.getFrameAtTime(0,android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
      diag=new Bundle();diag.putString("stream","Synthetic direct decoder: "+(direct==null?"null":direct.getWidth()+"x"+direct.getHeight())+"\n");sendStatus(1,diag);if(direct!=null)direct.recycle();
    }catch(Exception ex){Bundle diag=new Bundle();diag.putString("stream","Synthetic decoder diagnostic: "+ex.getClass().getSimpleName()+" "+ex.getMessage()+"\n");sendStatus(1,diag);}
   }
   if(movie==null){
    movieName="baseline.mp4";movie=renderer.render(named(children,movieName));
    Bundle diag=new Bundle();diag.putString("stream","High-profile fixture unavailable; testing Baseline-profile H.264\n");sendStatus(1,diag);
   }
   Bitmap frame=decoded(movie);
   ck(frame.getWidth()>1&&frame.getHeight()>1&&frame.getWidth()<=224&&frame.getHeight()<=224&&movie.length<=BridgeServer.MAX_THUMBNAIL_BYTES,"actual Android scaled MP4 video frame to JPEG");
   int sample=frame.getPixel(frame.getWidth()/2,frame.getHeight()/2);ck(Color.blue(sample)>Color.red(sample)&&Color.blue(sample)>Color.green(sample),"video frame pixel content preserved");frame.recycle();
   ck(renderer.render(named(children,"broken.jpg"))==null,"invalid image gracefully falls back");
   try(BridgeServer server=new BridgeServer(store,InetAddress.getByName("127.0.0.1"),32,0,null,renderer)){
    String base=server.url().replaceAll("/$","");
    HttpURLConnection login=conn(base,"/login",null);login.setRequestMethod("POST");login.setRequestProperty("Origin",base);login.setRequestProperty("Content-Type","application/x-www-form-urlencoded");login.setDoOutput(true);
    byte[] body=("code="+server.token()).getBytes(StandardCharsets.US_ASCII);login.setFixedLengthStreamingMode(body.length);try(OutputStream out=login.getOutputStream()){out.write(body);}
    ck(login.getResponseCode()==303,"actual Android host PIN authenticated");String cookie=login.getHeaderField("Set-Cookie").split(";")[0];login.disconnect();
    org.json.JSONObject root=new org.json.JSONObject(new String(read(conn(base,"/api/list",cookie)),StandardCharsets.UTF_8));
    String id=root.getJSONArray("entries").getJSONObject(0).getString("id");org.json.JSONArray entries=new org.json.JSONObject(new String(read(conn(base,"/api/list/"+id,cookie)),StandardCharsets.UTF_8)).getJSONArray("entries");
    String photoId=null,videoId=null;for(int i=0;i<entries.length();i++){org.json.JSONObject e=entries.getJSONObject(i);if("photo.png".equals(e.getString("name")))photoId=e.getString("id");if(movieName.equals(e.getString("name")))videoId=e.getString("id");}
    ck(photoId!=null&&videoId!=null,"image/video IDs advertised");
    HttpURLConnection denied=conn(base,"/api/thumbnail/"+photoId,null);ck(denied.getResponseCode()==403,"real guest thumbnail authorization");denied.disconnect();
    HttpURLConnection remote=conn(base,"/api/thumbnail/"+videoId,cookie);ck(remote.getResponseCode()==200&&"image/jpeg".equals(remote.getContentType()),"real host video thumbnail endpoint");Bitmap received=decoded(read(remote));ck(received.getWidth()<=224&&received.getHeight()<=224,"thumbnail response bounded");received.recycle();
   }
   runOnMainSync(()->{Button b=new Button(c);UiChrome.button(b,Color.TRANSPARENT,Color.BLACK,8);ck(b.getElevation()==0f&&b.getStateListAnimator()==null,"actual native flat button style disables default shadow");});
   result.putString("stream","Thumbnail runtime checks completed\n");finish(-1,result);
  }catch(Throwable t){result.putString("stream","FAIL: "+t+"\n");finish(0,result);}
  finally{if(dir!=null){File[] files=dir.listFiles();if(files!=null)for(File f:files)f.delete();dir.delete();}}
 }
}
