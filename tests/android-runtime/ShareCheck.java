package io.lanbridge;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
/** Actual Android ShareService lifecycle with a synthetic file in disposable emulator storage. */
public class ShareCheck extends Instrumentation {
 public void onCreate(Bundle b){super.onCreate(b);start();}
 void ck(boolean ok,String what){if(!ok)throw new AssertionError(what);Bundle s=new Bundle();s.putString("stream","PASS "+what+"\n");sendStatus(1,s);}
 HttpURLConnection connect(String base,String path,String cookie)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(base+path).openConnection(Proxy.NO_PROXY);c.setConnectTimeout(30000);c.setReadTimeout(30000);c.setInstanceFollowRedirects(false);if(cookie!=null)c.setRequestProperty("Cookie",cookie);return c;
 }
 byte[] get(String base,String path,String cookie)throws Exception{
  HttpURLConnection c=connect(base,path,cookie);
  try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream();ByteArrayOutputStream b=new ByteArrayOutputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)b.write(buf,0,n);return b.toByteArray();}}finally{c.disconnect();}
 }
 JSONArray entries(String base,String id,String cookie)throws Exception{return new JSONObject(new String(get(base,"/api/list"+(id==null?"":"/"+id),cookie),StandardCharsets.UTF_8)).getJSONArray("entries");}
 JSONObject item(JSONArray a,String n)throws Exception{for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);if(n.equals(o.getString("name")))return o;}throw new FileNotFoundException(n);}
 String id(JSONObject item)throws Exception{return item.getString("id");}
 public void onStart(){Bundle out=new Bundle();Context c=getTargetContext();File dir=null,probe=null;try{
  ck(Environment.isExternalStorageManager(),"Android all-files access granted for disposable emulator");
  File downloads=Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
  dir=new File(downloads,"LANE_test_"+UUID.randomUUID());ck(dir.mkdirs(),"synthetic fixture folder created");probe=new File(dir,"probe.txt");
  try(FileOutputStream f=new FileOutputStream(probe)){f.write("sample".getBytes(StandardCharsets.UTF_8));}
  List<Networks.Address> addresses=Networks.list();ck(!addresses.isEmpty(),"Android local network interface");
  Networks.Address selected=addresses.get(0);for(Networks.Address a:addresses)if(a.iface.startsWith("wlan"))selected=a;
  Intent activity=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(activity);Thread.sleep(10000);
  Intent service=new Intent(c,ShareService.class).putExtra("host",selected.ip.getHostAddress());
  c.startForegroundService(service);
  long end=System.currentTimeMillis()+120000;
  while(ShareService.url.isEmpty()&&System.currentTimeMillis()<end){if(ShareService.status.startsWith("오류:"))throw new IOException(ShareService.status);Thread.sleep(1000);}
  ck(ShareService.running&&!ShareService.url.isEmpty()&&ShareService.code.matches("[0-9]{8}"),"Android foreground share service URL and PIN");
  String base=ShareService.url.substring(0,ShareService.url.length()-1);
  HttpURLConnection denied=connect(base,"/api/list",null);ck(denied.getResponseCode()==403,"Android server rejects unauthenticated listing");denied.disconnect();
  HttpURLConnection login=connect(base,"/login",null);login.setRequestMethod("POST");login.setRequestProperty("Origin",base);login.setRequestProperty("Content-Type","application/x-www-form-urlencoded");login.setDoOutput(true);
  byte[] body=("code="+ShareService.code).getBytes(StandardCharsets.US_ASCII);login.setFixedLengthStreamingMode(body.length);try(OutputStream stream=login.getOutputStream()){stream.write(body);}
  ck(login.getResponseCode()==303,"Android server PIN authentication");String cookie=login.getHeaderField("Set-Cookie").split(";",2)[0];login.disconnect();
  JSONObject internal=item(entries(base,null,cookie),"내부 공유 저장소");
  JSONObject download=item(entries(base,id(internal),cookie),"Download");
  JSONObject fixture=item(entries(base,id(download),cookie),dir.getName());
  JSONObject file=item(entries(base,id(fixture),cookie),probe.getName());
  ck("sample".equals(new String(get(base,"/file/"+id(file),cookie),StandardCharsets.UTF_8)),"Android server exact synthetic shared file bytes");
  c.stopService(new Intent(c,ShareService.class));end=System.currentTimeMillis()+60000;while(ShareService.running&&System.currentTimeMillis()<end)Thread.sleep(1000);
  ck(!ShareService.running&&ShareService.url.isEmpty(),"Android foreground share service stops");
  out.putString("stream","Share runtime checks completed\n");finish(-1,out);
 }catch(Throwable t){out.putString("stream","FAIL: "+t+"\n");finish(0,out);}
 finally{c.stopService(new Intent(c,ShareService.class));if(probe!=null)probe.delete();if(dir!=null)dir.delete();}}
}
