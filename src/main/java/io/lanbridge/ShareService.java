package io.lanbridge;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import java.net.*;
import java.io.*;

public class ShareService extends Service {
 static final String STOP="io.lanbridge.STOP";
 static volatile String url="",code="",status="서버 중지";
 static volatile boolean running=false;
 private BridgeServer server;
 private Discovery.Advertiser advertiser;
 private final Object lock=new Object();
 private volatile int generation=0;
 private Thread monitor;
 private void notifyState(String text){
  NotificationManager nm=getSystemService(NotificationManager.class);
  nm.notify(41,notification(text));
 }
 private Notification notification(String text){
  Intent activity=new Intent(this,MainActivity.class);
  PendingIntent open=PendingIntent.getActivity(this,1,activity,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,ShareService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  return new Notification.Builder(this,"sharing").setSmallIcon(io.lanbridge.R.drawable.ic_bridge).setContentTitle("LANE").setContentText(text).setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,"공유 중지",stop).build()).build();
 }
 @Override public void onCreate(){
  super.onCreate();
  advertiser=new Discovery.Advertiser(this);
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("sharing","로컬 파일 공유",NotificationManager.IMPORTANCE_LOW));
 }
 @Override public IBinder onBind(Intent i){return null;}
 @Override public int onStartCommand(Intent i,int flags,int startId){
  if(i==null||STOP.equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  stopServer();
  final int g=++generation;
  running=true;status="서버 시작 중…";startForeground(41,notification(status));
  String tree=i.getStringExtra("tree"),host=i.getStringExtra("host");
  monitor=new Thread(()->{
   try{
    Networks.Address selected=null;
    for(Networks.Address a:Networks.list())if(a.ip.getHostAddress().equals(host)){selected=a;break;}
    if(selected==null)throw new IOException("Wi-Fi 또는 핫스팟 연결을 확인하세요.");
    BridgeServer.Store store=tree==null?AndroidVolumes.open(this):new AndroidStore(getContentResolver(),Uri.parse(tree));store.root();
    BridgeServer created=new BridgeServer(store,selected.ip,selected.prefix,8765,name->{try(InputStream in=getAssets().open("explorer/"+name)){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int k;while((k=in.read(b))!=-1)out.write(b,0,k);return out.toByteArray();}},new AndroidThumbnail(store));
    synchronized(lock){if(g!=generation){created.close();return;}server=created;url=created.url();code=created.token();status="공유 중";advertiser.start(selected.ip.getHostAddress(),8765);notifyState(url);}
    while(g==generation&&!created.isClosed()){
     Thread.sleep(2000);boolean present=false;
     for(Networks.Address a:Networks.list())if(a.ip.equals(selected.ip)&&a.prefix==selected.prefix){present=true;break;}
     if(!present)throw new IOException("네트워크가 변경되어 공유를 중지했습니다.");
    }
    if(g==generation&&created.isClosed())throw new IOException("서버 연결이 종료되었습니다.");
   }catch(InterruptedException ignored){return;}catch(Exception e){
    if(g==generation){status="오류: "+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());stopSelf();}
   }
  },"LANBridge-service");
  monitor.start();return START_NOT_STICKY;
 }
 private void stopServer(){
  ++generation;if(monitor!=null){monitor.interrupt();monitor=null;}
  synchronized(lock){if(advertiser!=null)advertiser.stop();if(server!=null){server.close();server=null;}url="";code="";running=false;}
 }
 @Override public void onDestroy(){
  stopServer();if(!status.startsWith("오류:"))status="서버 중지";
  stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
 }
}
