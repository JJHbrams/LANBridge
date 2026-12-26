package io.lanbridge;
import android.content.Context;
import android.net.nsd.*;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Build;
import java.net.*;
import java.util.*;

/** Android system DNS-SD. The advertised metadata never includes a PIN. */
final class Discovery {
 static final String TYPE="_lanbridge._tcp.";
 interface Listener { void update(List<Peer> peers,String message); }
 static final class Peer {
  final String name,ip; final int port;
  Peer(String name,String ip,int port){this.name=name;this.ip=ip;this.port=port;}
  String url(){return "http://"+ip+":"+port+"/";}
  @Override public String toString(){return name+" · "+ip;}
 }
 static boolean local(InetAddress ip){
  if(!(ip instanceof Inet4Address)||(!ip.isSiteLocalAddress()&&!ip.isLinkLocalAddress()))return false;
  for(Networks.Address a:Networks.list())if(BridgeServer.sameSubnet(a.ip,ip,a.prefix)&&!ip.equals(a.ip))return true;
  return false;
 }
 static final class Advertiser {
  private final NsdManager manager;
  private NsdManager.RegistrationListener reg;
  Advertiser(Context c){manager=c.getSystemService(NsdManager.class);}
  synchronized void start(String ip,int port){
   stop();
   NsdServiceInfo i=new NsdServiceInfo();i.setServiceName("LAN Bridge - "+Build.MODEL);i.setServiceType(TYPE);i.setPort(port);i.setAttribute("ip",ip);
   reg=new NsdManager.RegistrationListener(){
    public void onRegistrationFailed(NsdServiceInfo s,int e){}
    public void onUnregistrationFailed(NsdServiceInfo s,int e){}
    public void onServiceRegistered(NsdServiceInfo s){}
    public void onServiceUnregistered(NsdServiceInfo s){}
   };
   try{manager.registerService(i,NsdManager.PROTOCOL_DNS_SD,reg);}catch(RuntimeException ignored){reg=null;}
  }
  synchronized void stop(){if(reg!=null){try{manager.unregisterService(reg);}catch(RuntimeException ignored){}reg=null;}}
 }
 private final NsdManager manager;private final WifiManager wifi;
 private final Listener listener;private final Handler h=new Handler(Looper.getMainLooper());
 private WifiManager.MulticastLock multicast;
 private NsdManager.DiscoveryListener active;private final Map<String,Peer> peers=new LinkedHashMap<>();
 private final Deque<NsdServiceInfo> pending=new ArrayDeque<>();private final Set<String> found=new HashSet<>();
 private boolean resolving;private int generation;
 Discovery(Context context,Listener l){manager=context.getSystemService(NsdManager.class);wifi=context.getApplicationContext().getSystemService(WifiManager.class);listener=l;}
 void start(){
  stop();int g=++generation;peers.clear();found.clear();pending.clear();resolving=false;publish("같은 네트워크의 서버를 검색 중…");
  try{if(wifi!=null){multicast=wifi.createMulticastLock("LANBridgeDiscovery");multicast.setReferenceCounted(false);multicast.acquire();}}catch(RuntimeException ignored){}
  active=new NsdManager.DiscoveryListener(){
   public void onDiscoveryStarted(String t){}
   public void onDiscoveryStopped(String t){}
   public void onStartDiscoveryFailed(String t,int e){h.post(()->{if(g==generation){stop();publish("자동 검색 실패. IP 주소를 직접 입력하세요.");}});}
   public void onStopDiscoveryFailed(String t,int e){}
   public void onServiceFound(NsdServiceInfo s){h.post(()->{if(g!=generation||!found.add(s.getServiceName()))return;pending.add(s);resolve(g);});}
   public void onServiceLost(NsdServiceInfo s){h.post(()->{if(g!=generation)return;found.remove(s.getServiceName());peers.remove(s.getServiceName());publish("서버 선택");});}
  };
  try{manager.discoverServices(TYPE,NsdManager.PROTOCOL_DNS_SD,active);}catch(RuntimeException e){stop();publish("자동 검색 실패. IP 주소를 직접 입력하세요.");}
 }
 void stop(){
  generation++;if(active!=null){try{manager.stopServiceDiscovery(active);}catch(RuntimeException ignored){}active=null;}
  if(multicast!=null){try{if(multicast.isHeld())multicast.release();}catch(RuntimeException ignored){}multicast=null;}
  peers.clear();pending.clear();found.clear();resolving=false;
 }
 private void resolve(int g){
  if(g!=generation||resolving||pending.isEmpty())return;
  NsdServiceInfo s=pending.remove();resolving=true;
  try{manager.resolveService(s,new NsdManager.ResolveListener(){
    public void onResolveFailed(NsdServiceInfo i,int e){h.post(()->complete(g,null));}
    public void onServiceResolved(NsdServiceInfo i){h.post(()->complete(g,i));}
  });}catch(RuntimeException e){complete(g,null);}
 }
 private void complete(int g,NsdServiceInfo info){
  if(g!=generation)return;
  if(info!=null&&found.contains(info.getServiceName())&&info.getPort()==8765){
   InetAddress addr=null;
   try{
    byte[] a=info.getAttributes().get("ip");
    if(a!=null){String ip=new String(a,java.nio.charset.StandardCharsets.US_ASCII);addr=parseIpv4(ip);}
    if(addr==null||!local(addr)){addr=null;if(Build.VERSION.SDK_INT>=34){for(InetAddress candidate:info.getHostAddresses())if(local(candidate)){addr=candidate;break;}}else if(local(info.getHost()))addr=info.getHost();}
   }catch(RuntimeException ignored){}
   if(addr!=null&&local(addr)){peers.put(info.getServiceName(),new Peer(info.getServiceName(),addr.getHostAddress(),info.getPort()));publish("서버 선택");}
  }
  resolving=false;resolve(g);
 }
 static InetAddress parseIpv4(String value){
  if(value==null||!value.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))return null;
  String[] p=value.split("\\.");byte[] b=new byte[4];
  try{for(int i=0;i<4;i++){int v=Integer.parseInt(p[i]);if(v>255)return null;b[i]=(byte)v;}return InetAddress.getByAddress(b);}catch(Exception e){return null;}
 }
 private void publish(String message){listener.update(new ArrayList<>(peers.values()),message);}
}
