package io.lanbridge;
import java.net.URI;
import java.util.*;
final class UpdatePolicy {
 static final String API="https://api.github.com/repos/JJHbrams/LANBridge";
 static final String RELEASES="https://github.com/JJHbrams/LANBridge/releases";
 static boolean version(String v){return v!=null&&v.matches("v?[0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4}");}
 static String normalized(String v){return v.startsWith("v")?v.substring(1):v;}
 static int compare(String a,String b){
  if(!version(a)||!version(b))throw new IllegalArgumentException("Version format");
  String[] aa=normalized(a).split("\\."),bb=normalized(b).split("\\.");
  for(int i=0;i<3;i++){int c=Integer.compare(Integer.parseInt(aa[i]),Integer.parseInt(bb[i]));if(c!=0)return c;}return 0;
 }
 static boolean isApi(URI u){
  return u!=null&&"https".equals(u.getScheme())&&"api.github.com".equals(u.getHost())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&u.getPath().startsWith("/repos/JJHbrams/LANBridge/");
 }
 static boolean releaseAssetUrl(String u,String version){try{URI x=URI.create(u);return version(version)&&u.equals(RELEASES+"/download/"+(version.startsWith("v")?version:"v"+version)+"/LANBridge-"+normalized(version)+".apk");}catch(Exception e){return false;}}
 static boolean allowedDownload(URI u){
  if(isApi(u))return true;
  if(u==null||!"https".equals(u.getScheme())||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443))return false;
  String host=u.getHost();if("github.com".equals(host)&&u.getQuery()==null&&u.getFragment()==null&&u.getPath().matches("/JJHbrams/LANBridge/releases/download/v?[0-9]+\\.[0-9]+\\.[0-9]+/LANBridge-[0-9]+\\.[0-9]+\\.[0-9]+\\.apk"))return true;
  return "release-assets.githubusercontent.com".equals(host)||"objects.githubusercontent.com".equals(host)||"github-releases.githubusercontent.com".equals(host)||"objects-origin.githubusercontent.com".equals(host);
 }
 static boolean digest(String d){return d!=null&&d.matches("sha256:[a-fA-F0-9]{64}");}
 static boolean assetName(String tag,String name){return version(tag)&&("LANBridge-"+normalized(tag)+".apk").equals(name);}
}
