package io.lanbridge;
import java.net.*;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** Native read-only LAN client. No WebView, no external navigator, no proxy or redirects. */
final class PeerClient {
 static final class Item{
  final String id,name,mime;final long size,modified;final boolean directory,thumbnail;
  Item(JSONObject o)throws JSONException{
   id=o.getString("id");if(!id.matches("[a-f0-9]{24}"))throw new JSONException("Invalid file ID");
   name=o.getString("name");mime=o.optString("mime","application/octet-stream");size=o.optLong("size",-1);directory=o.getBoolean("dir");modified=o.optLong("modified",0);thumbnail=o.optBoolean("thumbnail",false);
  }
 }
 static final class Crumb{final String id,name;Crumb(JSONObject o)throws JSONException{id=normalize(o.getString("id"));name=o.getString("name");}}
 static String normalize(String id){return id==null||id.isEmpty()||id.equals("root")?"":valid(id);}
 static final class Page{
  final String name,id,parent;final List<Crumb> ancestors=new ArrayList<>();final int page,pages,total;final List<Item> items;
  Page(JSONObject o)throws JSONException{
   name=o.getString("name");id=normalize(o.optString("id","root"));parent=o.isNull("parent")?null:normalize(o.optString("parent","root"));JSONArray crumbs=o.optJSONArray("ancestors");if(crumbs!=null)for(int j=0;j<crumbs.length();j++)ancestors.add(new Crumb(crumbs.getJSONObject(j)));page=o.getInt("page");pages=o.getInt("pages");total=o.getInt("total");items=new ArrayList<>();
   JSONArray arr=o.getJSONArray("entries");for(int i=0;i<arr.length();i++)items.add(new Item(arr.getJSONObject(i)));
  }
 }
 private final String host,base;private volatile String cookie;
 PeerClient(String url){
  URI u=URI.create(url);String ip=u.getHost();InetAddress a=Discovery.parseIpv4(ip);
  if(!"http".equals(u.getScheme())||u.getPort()!=8765||u.getUserInfo()!=null||a==null||!Discovery.local(a))throw new IllegalArgumentException("같은 네트워크의 LAN Bridge 주소만 연결할 수 있습니다.");
  host=a.getHostAddress();base="http://"+host+":8765";
 }
 String host(){return host;}
 String sessionCookie(){return cookie;}
 void restoreSession(String value){if(value==null||!value.matches("lb=[a-f0-9]{48}"))throw new IllegalArgumentException("Invalid session");cookie=value;}
 static final class AuthExpired extends IOException {AuthExpired(){super("연결 세션이 만료되었습니다. 다시 연결하세요.");}}
 void logout()throws IOException{
  HttpURLConnection c=connection("/logout",true);try{c.setRequestMethod("POST");c.setFixedLengthStreamingMode(0);c.setDoOutput(true);c.getOutputStream().close();c.getResponseCode();}finally{cookie=null;c.disconnect();}
 }
 private HttpURLConnection connection(String path,boolean auth)throws IOException{
  if(!Discovery.local(Discovery.parseIpv4(host)))throw new IOException("기기가 같은 네트워크에 연결되어 있지 않습니다.");
  HttpURLConnection c=(HttpURLConnection)new URL(base+path).openConnection(Proxy.NO_PROXY);c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(15000);
  c.setRequestProperty("Accept-Encoding","identity");
  if(auth){if(cookie==null){c.disconnect();throw new IOException("연결 코드가 필요합니다.");}c.setRequestProperty("Cookie",cookie);}
  return c;
 }
 void login(String pin)throws IOException{
  if(!pin.matches("[0-9]{8}"))throw new IOException("8자리 숫자를 입력하세요.");
  HttpURLConnection c=connection("/login",false);
  try{
   c.setRequestMethod("POST");c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");c.setRequestProperty("Origin",base);c.setDoOutput(true);
   byte[] b=("code="+pin).getBytes(StandardCharsets.US_ASCII);c.setFixedLengthStreamingMode(b.length);
   try(OutputStream out=c.getOutputStream()){out.write(b);}
   int status=c.getResponseCode();
   if(status==403)throw new IOException("연결 코드가 틀렸거나 시도 제한에 도달했습니다. 공유 기기 코드를 확인하세요.");
   if(status!=303)throw new IOException("연결 응답 오류 ("+status+")");
   String value=c.getHeaderField("Set-Cookie");if(value==null)throw new IOException("세션 인증 응답이 없습니다.");
   String first=value.split(";",2)[0].trim();
   if(!first.matches("lb=[a-f0-9]{48}"))throw new IOException("잘못된 세션 응답");
   cookie=first;
  }finally{c.disconnect();}
 }
 Page list(String id,int page)throws Exception{
  return list(id,page,"all","","name","asc");
 }
 Page list(String id,int page,String kind,String filter,String sort,String order)throws Exception{
  String path="/api/list"+(id.isEmpty()?"":"/"+valid(id))+"?page="+Math.max(0,page)+"&kind="+kind+"&q="+URLEncoder.encode(filter,"UTF-8")+"&sort="+sort+"&order="+order;
  HttpURLConnection c=connection(path,true);
  try{
   int status=c.getResponseCode();
   if(status==403)throw new AuthExpired();
   if(status==404)throw new IOException("서버 앱도 v0.1.3 이상으로 업데이트하세요. 또는 폴더가 삭제되었습니다.");
   if(status!=200)throw new IOException("폴더 읽기 오류 ("+status+")");
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(bytes.size()+n>2*1024*1024)throw new IOException("폴더 목록이 너무 큽니다.");bytes.write(b,0,n);}}
   return new Page(new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8)));
  }finally{c.disconnect();}
 }
 private static String valid(String id){if(id==null||!id.matches("[a-f0-9]{24}"))throw new IllegalArgumentException("Invalid file");return id;}
 long remoteLength(Item item)throws IOException{
  HttpURLConnection c=connection("/file/"+valid(item.id),true);
  try{c.setRequestMethod("HEAD");int code=c.getResponseCode();if(code==403)throw new AuthExpired();if(code!=200)throw new IOException("파일을 열 수 없습니다. ("+code+")");
   long length=c.getContentLengthLong();if(length<0||!"bytes".equalsIgnoreCase(c.getHeaderField("Accept-Ranges")))throw new IOException("파일 길이/탐색 지원을 확인할 수 없습니다.");return length;
  }finally{c.disconnect();}
 }
 byte[] range(Item item,long offset,int amount,long total)throws IOException{
  if(offset<0||amount<=0||offset>total-amount)throw new IOException("잘못된 읽기 범위");
  long end=offset+amount-1;
  HttpURLConnection c=connection("/file/"+valid(item.id),true);c.setRequestProperty("Range","bytes="+offset+"-"+end);
  try{
   int code=c.getResponseCode();if(code==403)throw new AuthExpired();
   if(code!=206||!RangeCache.validRange(c.getHeaderField("Content-Range"),offset,amount,total)||c.getContentLengthLong()!=amount)throw new IOException("서버 파일 구간 응답 불일치");
   byte[] buffer=new byte[amount];try(DataInputStream in=new DataInputStream(c.getInputStream())){in.readFully(buffer);if(in.read()!=-1)throw new IOException("파일 구간 크기 불일치");}return buffer;
  }finally{c.disconnect();}
 }
 byte[] thumbnail(Item item)throws IOException{
  if(item.directory||!item.thumbnail)return null;
  HttpURLConnection c=connection("/api/thumbnail/"+valid(item.id),true);
  c.setConnectTimeout(4000);c.setReadTimeout(8000);
  try{
   int status=c.getResponseCode();
   if(status==404||status==403)return null;
   if(status!=200)throw new IOException("Thumbnail unavailable");
   long n=c.getContentLengthLong();
   if(!"image/jpeg".equalsIgnoreCase(c.getContentType())||n<4||n>BridgeServer.MAX_THUMBNAIL_BYTES)return null;
   byte[] bytes=new byte[(int)n];try(DataInputStream in=new DataInputStream(c.getInputStream())){in.readFully(bytes);if(in.read()!=-1)return null;}
   return bytes;
  }finally{c.disconnect();}
 }
 String fileUrl(Item item){return base+"/file/"+valid(item.id);}
 Map<String,String> mediaHeaders(){return Collections.singletonMap("Cookie",cookie);}
 byte[] image(Item item)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();copy(item,out,30L*1024*1024);return out.toByteArray();
 }
 long copy(Item item,OutputStream out,long max)throws IOException{
  HttpURLConnection c=connection("/download/"+valid(item.id),true);
  try{
   int status=c.getResponseCode();if(status==403)throw new IOException("인증이 만료되었습니다. 다시 연결하세요.");if(status!=200)throw new IOException("다운로드 오류 ("+status+")");
   long expected=c.getContentLengthLong();if(expected>max||(item.size>=0&&expected>=0&&item.size!=expected))throw new IOException("파일 크기가 지원 한도를 넘거나 변경되었습니다.");
   try(InputStream in=c.getInputStream()){
    long count=0;byte[] b=new byte[65536];int n;
    while((n=in.read(b))!=-1){count+=n;if(count>max)throw new IOException("파일 크기 제한을 초과했습니다.");out.write(b,0,n);}
    if(expected>=0&&count!=expected)throw new IOException("전송이 중단되었습니다.");return count;
   }
  }finally{c.disconnect();}
 }
}
