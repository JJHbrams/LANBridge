package io.lanbridge;
import android.app.Instrumentation;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.system.Os;
import android.system.OsConstants;
import java.io.*;
import java.nio.charset.StandardCharsets;
public class RuntimeCheck extends Instrumentation {
 Bundle args;
 public void onCreate(Bundle b){super.onCreate(b);args=b;start();}
 void ck(boolean b,String what){if(!b)throw new AssertionError(what);Bundle s=new Bundle();s.putString("stream","PASS "+what+"\n");sendStatus(1,s);}
 PeerClient.Item item(PeerClient.Page p,String n){for(PeerClient.Item i:p.items)if(i.name.equals(n))return i;throw new AssertionError(n);}
 public void onStart(){Bundle result=new Bundle();try{
  Context c=getTargetContext();
  ck("0.2.0".equals(c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName),"installed Android 0.2.0");
  PeerClient peer=new PeerClient("http://10.0.2.2:8765/");
  peer.login(args.getString("pin"));ck(peer.sessionCookie()!=null,"Android native login");
  PeerClient.Page root=peer.list("",0);
  PeerClient.Item volume=item(root,"Fixture");
  PeerClient.Page folders=peer.list(volume.id,0);
  PeerClient.Item movies=item(folders,"Movies");
  PeerClient.Page listing=peer.list(movies.id,0);ck(item(listing,"Travel").directory,"Android folder enumeration");
  PeerClient.Item probe=item(listing,"fixture.txt");
  long len=peer.remoteLength(probe);ck(len==6,"Android HEAD length");
  ck("mple".equals(new String(peer.range(probe,2,4,len),StandardCharsets.UTF_8)),"Android native exact HTTP Range");
  Uri uri=RemoteFileProvider.issue(peer,probe,len,"text/plain");
  try(ParcelFileDescriptor fd=c.getContentResolver().openFileDescriptor(uri,"r")){
   Os.lseek(fd.getFileDescriptor(),2,OsConstants.SEEK_SET);byte[] bytes=new byte[4];int n=Os.read(fd.getFileDescriptor(),bytes,0,4);
   ck(n==4&&"mple".equals(new String(bytes,StandardCharsets.UTF_8)),"Android StorageManager proxy FD seek");
  }
  boolean writeAllowed=false;try(ParcelFileDescriptor fd=c.getContentResolver().openFileDescriptor(uri,"rw")){writeAllowed=fd!=null;}catch(Exception expected){}
  ck(!writeAllowed,"Android provider refuses write");
  if("1".equals(args.getString("external"))){
   android.content.Intent view=new android.content.Intent(android.content.Intent.ACTION_VIEW)
    .setDataAndType(uri,"text/plain").setPackage("io.lane.testviewer")
    .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION|android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
   view.setClipData(android.content.ClipData.newRawUri("fixture.txt",uri));
   c.startActivity(view);ck(true,"external reader requested with read-only URI grant");
   Thread.sleep(30000);
  }
  PeerSessions sessions=new PeerSessions(c);sessions.put(peer,"fixture");PeerSessions.Session restored=sessions.get(peer.host());ck(restored!=null&&restored.cookie.equals(peer.sessionCookie()),"Android saved peer session");
  peer.logout();sessions.remove(peer.host());ck(sessions.get(peer.host())==null,"Android disconnect");
  result.putString("stream","Runtime checks completed\n");finish(-1,result);
 }catch(Throwable t){result.putString("stream","FAIL: "+t+"\n");finish(0,result);}}
}
