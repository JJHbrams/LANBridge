package io.lanbridge;
import java.net.*;
import java.util.*;
final class Networks {
 static final class Address{
  final InetAddress ip; final int prefix; final String iface;
  Address(InetAddress ip,int prefix,String iface){this.ip=ip;this.prefix=prefix;this.iface=iface;}
  public String toString(){return ip.getHostAddress()+"  ("+iface+")";}
 }
 static List<Address> list(){
  List<Address> result=new ArrayList<>();
  try{
   Enumeration<NetworkInterface> es=NetworkInterface.getNetworkInterfaces();
   if(es==null)return result;
   while(es.hasMoreElements()){
    NetworkInterface ni=es.nextElement();String n=ni.getName().toLowerCase(Locale.ROOT);
    if(!ni.isUp()||ni.isLoopback()||!n.matches("(wlan|swlan|ap|softap|wifi|eth|rndis|bt-pan|bnep|usb|bridge|br)[a-z0-9_.-]*"))continue;
    for(InterfaceAddress a:ni.getInterfaceAddresses()){
     InetAddress ip=a.getAddress();int prefix=a.getNetworkPrefixLength();
     if(ip instanceof Inet4Address&&(ip.isSiteLocalAddress()||ip.isLinkLocalAddress())&&prefix>0&&prefix<=32)
      result.add(new Address(ip,prefix,n));
    }
   }
  }catch(SocketException ignored){}
  return result;
 }
}
