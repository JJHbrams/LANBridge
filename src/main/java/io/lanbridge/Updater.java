package io.lanbridge;
import android.content.Context;
import android.content.pm.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Updater {
 static final long MAX_APK=100L*1024*1024;
 static final String FILE="lanbridge-verified-update.apk";
 static final class Release{
  final String version,digest,url;final long id,size;
  Release(String v,long id,long size,String d,String u){version=UpdatePolicy.normalized(v);this.id=id;this.size=size;digest=d;url=u;}
 }
 private final Context context;
 Updater(Context context){this.context=context.getApplicationContext();}
 String currentVersion()throws Exception{return context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionName;}
 private HttpsURLConnection connect(URI uri,String accept,String token)throws IOException{
  if(!UpdatePolicy.allowedDownload(uri))throw new IOException("허용되지 않은 업데이트 주소");
  HttpsURLConnection c=(HttpsURLConnection)uri.toURL().openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(20000);c.setRequestMethod("GET");
  c.setRequestProperty("Accept",accept);c.setRequestProperty("User-Agent","LANBridge-Android");
  if(UpdatePolicy.isApi(uri)){c.setRequestProperty("X-GitHub-Api-Version","2022-11-28");}
  return c;
 }
 private static String error(int status){
  if(status==401||status==403||status==404)return "GitHub 공개 릴리스 접근 또는 요청 제한을 확인하세요. ("+status+")";
  return "GitHub 응답 오류 ("+status+")";
 }
 Release check(String token)throws Exception{
  HttpsURLConnection c=connect(URI.create(UpdatePolicy.API+"/releases?per_page=30"),"application/vnd.github+json",token);
  try{
   int code=c.getResponseCode();if(code!=200)throw new IOException(error(code));
   ByteArrayOutputStream out=new ByteArrayOutputStream();
   try(InputStream in=c.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>4*1024*1024)throw new IOException("릴리스 응답이 너무 큽니다.");out.write(b,0,n);}}
   JSONArray arr=new JSONArray(new String(out.toByteArray(),StandardCharsets.UTF_8));Release best=null;String current=currentVersion();
   for(int i=0;i<arr.length();i++){
    JSONObject release=arr.getJSONObject(i);String tag=release.optString("tag_name");
    if(release.optBoolean("draft")||!UpdatePolicy.version(tag)||UpdatePolicy.compare(tag,current)<=0)continue;
    JSONArray assets=release.optJSONArray("assets");if(assets==null)continue;
    for(int k=0;k<assets.length();k++){
     JSONObject a=assets.getJSONObject(k);String digest=a.optString("digest");long size=a.optLong("size"),id=a.optLong("id");
     if(!UpdatePolicy.assetName(tag,a.optString("name"))||!"uploaded".equals(a.optString("state"))||id<=0||size<=0||size>MAX_APK||!UpdatePolicy.digest(digest))continue;
     String u=a.optString("browser_download_url");if(!UpdatePolicy.releaseAssetUrl(u,tag))continue;if(best==null||UpdatePolicy.compare(tag,best.version)>0)best=new Release(tag,id,size,digest,u);
    }
   }
   return best;
  }finally{c.disconnect();}
 }
 File download(Release release,String token)throws Exception{
  File result=new File(context.getCacheDir(),FILE),tmp=new File(context.getCacheDir(),FILE+".partial.apk");
  if(result.exists()&&!result.delete())throw new IOException("기존 다운로드 정리 실패");
  URI uri=URI.create(release.url);
  long count=0;MessageDigest md=MessageDigest.getInstance("SHA-256");boolean completed=false;
  try{
   for(int hop=0;hop<5;hop++){
    HttpsURLConnection c=connect(uri,"application/octet-stream",token);
    try{
     int status=c.getResponseCode();
     if(status==301||status==302||status==303||status==307||status==308){
      String location=c.getHeaderField("Location");if(location==null)throw new IOException("다운로드 리디렉션 오류");
      URI next=uri.resolve(location);
      if(!UpdatePolicy.allowedDownload(next)||UpdatePolicy.isApi(next))throw new IOException("허용되지 않은 다운로드 리디렉션");
      uri=next;continue;
     }
     if(status!=200)throw new IOException(error(status));
     try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
      byte[] b=new byte[65536];int n;
      while((n=in.read(b))!=-1){count+=n;if(count>release.size||count>MAX_APK)throw new IOException("APK 크기 불일치");md.update(b,0,n);out.write(b,0,n);}
     }
     completed=true;break;
    }finally{c.disconnect();}
   }
   if(!completed||count!=release.size)throw new IOException("APK 다운로드 크기 불일치");
   StringBuilder hex=new StringBuilder("sha256:");for(byte v:md.digest())hex.append(String.format(Locale.ROOT,"%02x",v&255));
   if(!hex.toString().equalsIgnoreCase(release.digest))throw new IOException("APK SHA-256 검증 실패");
   validateApk(tmp,release.version);
   if(!tmp.renameTo(result))throw new IOException("APK 저장 실패");return result;
  }finally{if(tmp.exists())tmp.delete();}
 }
 void validateApk(File file,String expected)throws Exception{
  PackageManager pm=context.getPackageManager();PackageInfo old=pm.getPackageInfo(context.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
  PackageInfo next=pm.getPackageArchiveInfo(file.getAbsolutePath(),PackageManager.GET_SIGNING_CERTIFICATES);
  if(next==null||!context.getPackageName().equals(next.packageName)||next.getLongVersionCode()<=old.getLongVersionCode()||
     (expected!=null&&!expected.equals(next.versionName)))throw new IOException("앱 패키지 또는 버전 검증 실패");
  if(old.signingInfo==null||next.signingInfo==null||!sameSigners(old.signingInfo.getApkContentsSigners(),next.signingInfo.getApkContentsSigners()))throw new IOException("APK 서명 인증서가 현재 앱과 다릅니다.");
 }
 private boolean sameSigners(Signature[] a,Signature[] b){
  if(a==null||b==null||a.length==0||a.length!=b.length)return false;
  return new HashSet<>(Arrays.asList(a)).equals(new HashSet<>(Arrays.asList(b)));
 }
}
