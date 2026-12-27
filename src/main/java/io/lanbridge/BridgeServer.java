package io.lanbridge;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;

/** Deliberately narrow, read-only HTTP/1.1 server. No outbound connections. */
public final class BridgeServer implements Closeable {
 public interface WebAssets {byte[] read(String name)throws IOException;}
 public interface ThumbnailSource {byte[] render(Entry entry)throws IOException;}
 public static final int MAX_THUMBNAIL_BYTES=128*1024;
 public interface Store {
  Entry root() throws IOException;
  List<Entry> list(Entry dir) throws IOException;
  FileHandle open(Entry entry) throws IOException;
 }
 public interface FileHandle extends Closeable {
  long length() throws IOException;
  void seek(long offset) throws IOException;
  int read(byte[] b,int off,int len) throws IOException;
 }
 public static final class Entry {
  public final String key,name,mime; public final boolean dir; public final long size,modified;
  public Entry(String key,String name,String mime,boolean dir,long size) {
   this(key,name,mime,dir,size,-1);
 }
  public Entry(String key,String name,String mime,boolean dir,long size,long modified) {
   this.key=key; this.name=name; this.mime=mime; this.dir=dir; this.size=size;this.modified=modified;
  }
 }
 private final Store store;
 private final WebAssets webAssets;
 private final ThumbnailSource thumbnailSource;
 private final Semaphore thumbnailSlots=new Semaphore(2);
 private final InetAddress ip;
 private final int prefix;
 private final ServerSocket listener;
 private final String host;
 private final String token=String.format(Locale.ROOT,"%08d",new SecureRandom().nextInt(100000000));
 private final Set<Socket> sockets=Collections.synchronizedSet(new HashSet<>());
 private final ExecutorService pool=new ThreadPoolExecutor(4,8,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(12));
 private final Map<String,Entry> entries=new HashMap<>();
 private final Map<String,String> ids=new HashMap<>();
 private final Map<String,String> parents=new HashMap<>();
 private final Map<String,String> sessions=new HashMap<>();
 private final Map<String,Attempt> attempts=new HashMap<>();
 private volatile boolean closed;
 private static class Attempt { int count; long time=System.currentTimeMillis(); }
 private static String secret(int n) {
  byte[] b=new byte[n];new SecureRandom().nextBytes(b);
  StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format(Locale.ROOT,"%02x",v&255));return s.toString();
 }
 public BridgeServer(Store store,InetAddress ip,int prefix,int port) throws IOException {this(store,ip,prefix,port,null);}
 public BridgeServer(Store store,InetAddress ip,int prefix,int port,WebAssets assets) throws IOException {
  this(store,ip,prefix,port,assets,null);
 }
 public BridgeServer(Store store,InetAddress ip,int prefix,int port,WebAssets assets,ThumbnailSource thumbnails) throws IOException {
  this.webAssets=assets;this.thumbnailSource=thumbnails;this.store=store;this.ip=ip;this.prefix=prefix;
  if(!(ip instanceof Inet4Address)||prefix<1||prefix>32)throw new IOException("IPv4 subnet required");
  listener=new ServerSocket();listener.setReuseAddress(true);listener.bind(new InetSocketAddress(ip,port),16);
  host=ip.getHostAddress()+":"+listener.getLocalPort();
  Thread thread=new Thread(this::accept,"LANBridge-listener");thread.setDaemon(true);thread.start();
 }
 public String url(){return "http://"+host+"/";}
 public String token(){return token;}
 public boolean isClosed(){return closed;}
 static boolean sameSubnet(InetAddress a,InetAddress b,int prefix){
  byte[] x=a.getAddress(),y=b.getAddress();if(x.length!=4||y.length!=4)return false;
  for(int i=0;i<prefix;i++) if(((x[i/8]^y[i/8])&(128>>(i%8)))!=0)return false;
  return true;
 }
 private void accept(){
  while(!closed)try{
   Socket s=listener.accept();
   if(!sameSubnet(ip,s.getInetAddress(),prefix)){s.close();continue;}
   sockets.add(s);
   try{pool.execute(()->serve(s));}catch(RejectedExecutionException e){sockets.remove(s);s.close();}
  }catch(IOException e){if(!closed)close();break;}
 }
 @Override public void close(){
  closed=true;try{listener.close();}catch(IOException ignored){}
  synchronized(sockets){for(Socket s:sockets)try{s.close();}catch(IOException ignored){}sockets.clear();}
  pool.shutdownNow();synchronized(this){sessions.clear();entries.clear();ids.clear();parents.clear();attempts.clear();}
 }
 private synchronized String register(Entry e) throws IOException {return register(e,"root");}
 private synchronized String register(Entry e,String parent) throws IOException {
  String known=ids.get(e.key);
  if(known!=null){entries.put(known,e);parents.put(known,parent);return known;}
  if(entries.size()>=100000)throw new IOException("Folder index limit reached. Share a smaller folder.");
  String id=secret(12);ids.put(e.key,id);entries.put(id,e);parents.put(id,parent);return id;
 }
 private synchronized Entry lookup(String id){return entries.get(id);}
 private synchronized String parent(String id){return "root".equals(id)?null:parents.get(id);}
 private synchronized String ancestors(String id,String rootName){
  LinkedList<String> path=new LinkedList<>();Set<String> seen=new HashSet<>();String current=id;
  while(current!=null&&!"root".equals(current)&&seen.add(current)&&path.size()<128){
   Entry e=entries.get(current);if(e==null)break;
   path.addFirst("{\"id\":"+json(current)+",\"name\":"+json(e.name)+"}");current=parents.get(current);
  }
  path.addFirst("{\"id\":\"root\",\"name\":"+json(rootName)+"}");return "["+String.join(",",path)+"]";
 }
 private synchronized boolean authorized(String cookies,String remote){
  if(cookies==null)return false;
  for(String part:cookies.split(";")){String p=part.trim();if(p.startsWith("lb=")&&remote.equals(sessions.get(p.substring(3))))return true;}
  return false;
 }
 private synchronized void logout(String cookies,String remote){
  if(cookies==null)return;for(String part:cookies.split(";")){String p=part.trim();if(p.startsWith("lb=")&&remote.equals(sessions.get(p.substring(3))))sessions.remove(p.substring(3));}
 }
 private synchronized String authenticate(String code,String remote){
  long now=System.currentTimeMillis();
  attempts.entrySet().removeIf(e->now-e.getValue().time>60000);
  if(attempts.size()>128&&!attempts.containsKey(remote))return null;
  Attempt a=attempts.computeIfAbsent(remote,k->new Attempt());
  if(++a.count>8)return null;
  if(!MessageDigest.isEqual(token.getBytes(StandardCharsets.US_ASCII),code.getBytes(StandardCharsets.US_ASCII)))return null;
  attempts.remove(remote);sessions.values().removeIf(remote::equals);
  if(sessions.size()>=32)return null;
  String session=secret(24);sessions.put(session,remote);return session;
 }
 static final class Bad extends IOException { final int code; Bad(int code){this.code=code;} }
 static String line(InputStream in,int max) throws IOException{
  ByteArrayOutputStream b=new ByteArrayOutputStream();
  while(b.size()<=max){int c=in.read();if(c<0)throw new EOFException();if(c=='\r'){if(in.read()!='\n')throw new Bad(400);return b.toString("ISO-8859-1");}if(c=='\n'||c==0||c<32&&c!='\t')throw new Bad(400);b.write(c);}
  throw new Bad(431);
 }
 static final class Request {
  String method,path; Map<String,String> headers=new HashMap<>();
  static Request read(InputStream in)throws IOException{
   Request r=new Request();String[] p=line(in,4096).split(" ",-1);
   if(p.length!=3||!p[2].equals("HTTP/1.1")||!p[1].startsWith("/")||p[1].contains("#"))throw new Bad(400);
   r.method=p[0];r.path=p[1];int total=0;
   for(int i=0;i<40;i++){String l=line(in,4096);total+=l.length();if(total>16384)throw new Bad(431);
    if(l.isEmpty()){if(r.headers.containsKey("transfer-encoding"))throw new Bad(400);return r;}
    int colon=l.indexOf(':');if(colon<=0)throw new Bad(400);
    String k=l.substring(0,colon).toLowerCase(Locale.ROOT);if(!k.matches("[a-z0-9-]+")||r.headers.put(k,l.substring(colon+1).trim())!=null)throw new Bad(400);
   }
   throw new Bad(431);
  }
 }
 static String esc(String s){if(s==null)return "";return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;");}
 private static String page(String title,String main){
  return "<!doctype html><html lang=ko><head><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><title>"+esc(title)+" · LAN Bridge</title><style>"
   +"*{box-sizing:border-box}body{margin:0;background:#eff5f2;color:#123c3e;font:16px system-ui,sans-serif}header{background:#143f45;color:white;padding:22px 6vw;font-size:20px;font-weight:700}main{max-width:1000px;margin:24px auto;padding:0 18px}h1{font-size:26px}a{color:#115d59;text-decoration:none}a:hover{text-decoration:underline}.sub{color:#47706c}.panel,.row{background:white;padding:16px;border:1px solid #d6e4df;border-radius:12px;margin:9px 0}.row{display:flex;gap:10px;align-items:center;justify-content:space-between}.name{flex:1;overflow-wrap:anywhere;font-weight:600}.action{font-size:14px;padding:8px;background:#e3f1eb;border-radius:7px}button,input{font:inherit;padding:12px;margin:5px 0;border-radius:8px;border:1px solid #b1ccc3}button{background:#143f45;color:white;border:0}input{width:100%}video,img{max-width:100%;max-height:75vh}audio{width:100%}footer{margin-top:20px;color:#47706c;font-size:13px}</style></head><body><header>LAN BRIDGE &nbsp;·&nbsp; LOCAL ONLY</header><main>"+main+"<footer>읽기 전용 · 동일한 신뢰 가능한 로컬 네트워크에서만 사용</footer></main></body></html>";
 }
 private static String login(String message){return page("연결","<h1>기기 연결</h1><div class=panel><p>"+esc(message)+"</p><form method=post action=/login><label for=c>폰에 표시된 연결 코드</label><input id=c name=code type=password autocomplete=off inputmode=numeric pattern='[0-9]{8}' maxlength=8 required><button>연결하기</button></form></div>");}
 static String reason(int code){switch(code){case 200:return "OK";case 206:return "Partial Content";case 303:return "See Other";case 400:return "Bad Request";case 403:return "Forbidden";case 404:return "Not Found";case 405:return "Method Not Allowed";case 416:return "Range Not Satisfiable";case 431:return "Request Header Fields Too Large";case 500:return "Internal Server Error";case 503:return "Service Unavailable";default:return "Error";}}
 static void headers(OutputStream out,int code,String type,long len,String extra)throws IOException{
  String s="HTTP/1.1 "+code+" "+reason(code)+"\r\nContent-Type: "+type+"\r\nContent-Length: "+len+"\r\nConnection: close\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\nX-Frame-Options: DENY\r\nReferrer-Policy: same-origin\r\nContent-Security-Policy: default-src 'none'; script-src 'self'; connect-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self'; media-src 'self'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'\r\n"+extra+"\r\n";
  out.write(s.getBytes(StandardCharsets.ISO_8859_1));
 }
 static void html(OutputStream out,int status,String content,boolean head,String extra)throws IOException{
  byte[] data=content.getBytes(StandardCharsets.UTF_8);headers(out,status,"text/html; charset=utf-8",data.length,extra);if(!head)out.write(data);out.flush();
 }
 private void serve(Socket s){
  try(Socket ignored=s){
   s.setSoTimeout(8000);InputStream in=new BufferedInputStream(s.getInputStream());OutputStream out=new BufferedOutputStream(s.getOutputStream());
   Request r;
   try{r=Request.read(in);}catch(Bad e){html(out,e.code,"Invalid request",false,"");return;}
   boolean head=r.method.equals("HEAD"),get=r.method.equals("GET")||head;
   if(!host.equals(r.headers.get("host"))){html(out,403,"Invalid host",head,"");return;}
   String remote=s.getInetAddress().getHostAddress();
   if(r.method.equals("POST")&&r.path.equals("/login")){
    String origin=r.headers.get("origin");
    if(origin!=null&&!origin.equals("http://"+host)){html(out,403,login("접속 출처 검증에 실패했습니다. 주소를 확인하고 다시 연결하세요."),false,"");return;}
    if(r.headers.get("content-type")==null||!r.headers.get("content-type").split(";",2)[0].trim().equalsIgnoreCase("application/x-www-form-urlencoded")){html(out,400,"Invalid form",false,"");return;}
    int n;try{n=Integer.parseInt(r.headers.getOrDefault("content-length","0"));}catch(NumberFormatException e){n=-1;}
    if(n<1||n>100){html(out,400,"Invalid form",false,"");return;}
    byte[] b=new byte[n];new DataInputStream(in).readFully(b);
    String form=new String(b,StandardCharsets.US_ASCII);
    String session=form.matches("code=[0-9]{8}")?authenticate(form.substring(5),remote):null;
    if(session==null){html(out,403,login("코드가 틀렸거나 연결 제한에 도달했습니다. 잠시 후 다시 시도하세요."),false,"");return;}
    html(out,303,"Connected",false,"Location: /\r\nSet-Cookie: lb="+session+"; HttpOnly; SameSite=Strict; Path=/\r\n");return;
   }
   if(r.method.equals("POST")&&r.path.equals("/logout")){
    String origin=r.headers.get("origin");if(origin!=null&&!origin.equals("http://"+host)){html(out,403,"Forbidden",false,"");return;}
    logout(r.headers.get("cookie"),remote);html(out,200,"Disconnected",false,"Set-Cookie: lb=; Max-Age=0; HttpOnly; SameSite=Strict; Path=/\r\n");return;
   }
   if(!get){html(out,405,"Read only",head,"Allow: GET, HEAD, POST\r\n");return;}
   if(!authorized(r.headers.get("cookie"),remote)){html(out,403,login("공유 기기에 표시된 8자리 연결 코드를 입력하세요."),head,"");return;}
   try {
    String path=r.path;String query=null;
    int qidx=path.indexOf('?');if(qidx>=0){query=path.substring(qidx+1);path=path.substring(0,qidx);}
    boolean listApi=path.equals("/api/list")||path.matches("/api/list/[a-f0-9]{24}");
    ListQuery list;
    try{list=ListQuery.parse(query);}catch(IOException invalid){html(out,400,"Invalid list query",head,"");return;}
    if(query!=null&&!listApi&&!path.equals("/")&&!path.startsWith("/browse/")){html(out,404,"Not found",head,"");return;}
    int pageIndex=list.page;
    if(webAssets!=null&&(path.equals("/")||path.equals("/style.css")||path.equals("/app.js"))){
     String name=path.equals("/")?"index.html":path.substring(1);String mime=path.equals("/")?"text/html; charset=utf-8":path.endsWith(".css")?"text/css; charset=utf-8":"application/javascript; charset=utf-8";
     byte[] bytes=webAssets.read(name);headers(out,200,mime,bytes.length,"");if(!head)out.write(bytes);out.flush();return;
    }
    if(path.equals("/")){directory(out,store.root(),head,"/",pageIndex);return;}
    if(listApi){
     String id=path.equals("/api/list")?"root":path.substring("/api/list/".length());
     Entry e="root".equals(id)?store.root():lookup(id);
     if(e!=null&&e.dir){try{apiDirectory(out,e,id,head,list);}catch(FileNotFoundException ex){html(out,404,"Folder unavailable",head,"");}catch(IOException ex){html(out,500,"Cannot read folder",head,"");}return;}
     html(out,404,"Folder unavailable",head,"");return;
    }
    if(path.matches("/api/thumbnail/[a-f0-9]{24}")){
     Entry e=lookup(path.substring("/api/thumbnail/".length()));
     if(thumbnailSource==null||e==null||e.dir||!FileKind.thumbnail(false,e.name,e.mime)){html(out,404,"Thumbnail unavailable",head,"");return;}
     if(!thumbnailSlots.tryAcquire()){html(out,503,"Thumbnail busy",head,"Retry-After: 1\r\n");return;}
     byte[] jpeg;
     try{
      // Revalidate the original file's scope/read permission before decoding.
      try(FileHandle f=store.open(e)){if(f.length()<=0){html(out,404,"Thumbnail unavailable",head,"");return;}}
      jpeg=thumbnailSource.render(e);
     }catch(IOException|RuntimeException ex){jpeg=null;}
     finally{thumbnailSlots.release();}
     if(!authorized(r.headers.get("cookie"),remote)){html(out,403,"Session expired",head,"");return;}
     if(jpeg==null||jpeg.length<4||jpeg.length>MAX_THUMBNAIL_BYTES||
        (jpeg[0]&255)!=255||(jpeg[1]&255)!=216||(jpeg[jpeg.length-2]&255)!=255||(jpeg[jpeg.length-1]&255)!=217){
      html(out,404,"Thumbnail unavailable",head,"");return;
     }
     headers(out,200,"image/jpeg",jpeg.length,"");if(!head)out.write(jpeg);out.flush();return;
    }
    if(path.matches("/browse/[a-f0-9]{24}")||path.matches("/view/[a-f0-9]{24}")||path.matches("/file/[a-f0-9]{24}")||path.matches("/download/[a-f0-9]{24}")){
     String[] p=path.split("/");Entry e=lookup(p[2]);if(e==null){html(out,404,"Not found",head,"");return;}
     if(p[1].equals("browse")&&e.dir){directory(out,e,head,path,pageIndex);return;}
     if(p[1].equals("view")&&!e.dir){viewer(out,e,p[2],head);return;}
     if((p[1].equals("file")||p[1].equals("download"))&&!e.dir){deliver(out,e,p[1].equals("download"),r.headers.get("range"),head);return;}
    }
   }catch(FileNotFoundException e){html(out,404,"File unavailable",head,"");return;}
   html(out,404,"Not found",head,"");
  }catch(IOException|RuntimeException ignored){}finally{sockets.remove(s);}
 }
 static String json(String value){
  if(value==null)return "null";
  StringBuilder out=new StringBuilder("\"");
  for(int i=0;i<value.length();i++){char c=value.charAt(i);if(c=='\\'||c=='"')out.append('\\').append(c);else if(c<32)out.append(String.format(Locale.ROOT,"\\u%04x",(int)c));else out.append(c);}
  return out.append('"').toString();
 }
 private void apiDirectory(OutputStream out,Entry dir,String dirId,boolean head,ListQuery query)throws IOException{
  List<Entry> children=query.apply(store.list(dir));int pageIndex=query.page;
  int maxPage=Math.max(0,(children.size()-1)/200);pageIndex=Math.min(pageIndex,maxPage);int from=pageIndex*200,to=Math.min(from+200,children.size());
  StringBuilder data=new StringBuilder("{\"id\":").append(json(dirId)).append(",\"name\":").append(json(dir.name)).append(",\"parent\":").append(json(parent(dirId))).append(",\"ancestors\":").append(ancestors(dirId,store.root().name)).append(",\"total\":").append(children.size()).append(",\"page\":").append(pageIndex).append(",\"pages\":").append(maxPage+1).append(",\"entries\":[");
  boolean first=true;
  for(Entry e:children.subList(from,to)){
   if(!first)data.append(',');first=false;
   data.append("{\"id\":").append(json(register(e,dirId))).append(",\"name\":").append(json(e.name)).append(",\"dir\":").append(e.dir).append(",\"size\":").append(e.size).append(",\"modified\":").append(e.modified).append(",\"mime\":").append(json(e.mime)).append(",\"thumbnail\":").append(thumbnailSource!=null&&FileKind.thumbnail(e.dir,e.name,e.mime)).append('}');
  }
  data.append("]}");byte[] body=data.toString().getBytes(StandardCharsets.UTF_8);
  headers(out,200,"application/json; charset=utf-8",body.length,"");if(!head)out.write(body);out.flush();
 }
 private void directory(OutputStream out,Entry dir,boolean head,String base,int pageIndex)throws IOException{
  List<Entry> children=store.list(dir);
  children.sort(Comparator.comparing((Entry e)->!e.dir).thenComparing(e->e.name,String.CASE_INSENSITIVE_ORDER));
  StringBuilder h=new StringBuilder("<p><a href='/'>⌂ 홈</a></p><h1>").append(esc(dir.name)).append("</h1><p class=sub>").append(children.size()).append("개 항목</p>");
  int maxPage=Math.max(0,(children.size()-1)/200);
  pageIndex=Math.min(pageIndex,maxPage);int from=pageIndex*200,to=Math.min(from+200,children.size());
  h.append("<p class=sub>").append(pageIndex+1).append(" / ").append(maxPage+1).append(" 페이지</p>");
  if(pageIndex>0)h.append("<a class=action href='").append(base).append("?page=").append(pageIndex-1).append("'>이전</a> ");
  if(pageIndex<maxPage)h.append("<a class=action href='").append(base).append("?page=").append(pageIndex+1).append("'>다음</a>");
  for(Entry e:children.subList(from,to)){String id=register(e,base.startsWith("/browse/")?base.substring(8):"root");String link=e.dir?"browse":"view";h.append("<div class=row><a class=name href='/").append(link).append("/").append(id).append("'>").append(e.dir?"📁 ":"📄 ").append(esc(e.name)).append("</a>");
    if(!e.dir)h.append("<a class=action href='/download/").append(id).append("'>다운로드</a>");h.append("</div>");}
  if(children.isEmpty())h.append("<div class=panel>빈 폴더입니다.</div>");
  html(out,200,page(dir.name,h.toString()),head,"");
 }
 private static String safeType(String mime){
  if(mime==null)return "application/octet-stream";
  switch(mime.toLowerCase(Locale.ROOT)){case "image/jpeg":case "image/png":case "image/webp":case "image/gif":case "video/mp4":case "video/x-matroska":case "video/quicktime":case "video/3gpp":case "video/x-msvideo":case "video/mp2t":case "video/webm":case "video/ogg":case "audio/mpeg":case "audio/mp4":case "audio/ogg":case "audio/wav":case "audio/flac":return mime.toLowerCase(Locale.ROOT);default:return "application/octet-stream";}
 }
 private void viewer(OutputStream out,Entry e,String id,boolean head)throws IOException{
  String type=safeType(e.mime),src="/file/"+id;String content="<p><a href='/'>⌂ 홈</a></p><h1>"+esc(e.name)+"</h1><div class=panel>";
  if(type.startsWith("image/"))content+="<img src='"+src+"' alt='이미지'>";
  else if(type.startsWith("video/"))content+="<video controls preload=metadata playsinline src='"+src+"'></video>";
  else if(type.startsWith("audio/"))content+="<audio controls preload=metadata src='"+src+"'></audio>";
  else content+="<p>이 형식은 브라우저 미리보기를 지원하지 않습니다.</p>";
  content+="</div><p><a class=action href='/download/"+id+"'>파일 다운로드</a></p>";
  html(out,200,page(e.name,content),head,"");
 }
 static long[] range(String header,long length)throws Bad{
  if(header==null)return new long[]{0,length-1};
  if(length<=0||!header.matches("bytes=(?:[0-9]+-[0-9]*|-[0-9]+)"))throw new Bad(416);
  try{
   String[] p=header.substring(6).split("-",-1);long start,end;
   if(p[0].isEmpty()){long count=Long.parseLong(p[1]);if(count<=0)throw new Bad(416);start=Math.max(0,length-count);end=length-1;}
   else{start=Long.parseLong(p[0]);end=p[1].isEmpty()?length-1:Math.min(Long.parseLong(p[1]),length-1);}
   if(start>=length||end<start)throw new Bad(416);return new long[]{start,end};
  }catch(NumberFormatException e){throw new Bad(416);}
 }
 private void deliver(OutputStream out,Entry e,boolean download,String requested,boolean head)throws IOException{
  try(FileHandle f=store.open(e)){
   long n=f.length();if(n<0){html(out,500,"Unknown file length",head,"");return;}
   long[] rr;
   try{rr=range(requested,n);}catch(Bad e2){headers(out,416,"text/plain",0,"Content-Range: bytes */"+n+"\r\n");out.flush();return;}
   long amount=rr[1]-rr[0]+1;
   String type=safeType(e.mime);boolean attachment=download||type.equals("application/octet-stream");
   String fileName=URLEncoder.encode(e.name,"UTF-8").replace("+","%20").replace("*","%2A");
   String extra="Accept-Ranges: bytes\r\nContent-Disposition: "+(attachment?"attachment":"inline")+"; filename*=UTF-8''"+fileName+"\r\n";
   if(requested!=null)extra+="Content-Range: bytes "+rr[0]+"-"+rr[1]+"/"+n+"\r\n";
   if(!head&&amount>0)f.seek(rr[0]);
   headers(out,requested==null?200:206,type,amount,extra);
   if(!head){byte[] b=new byte[65536];long remain=amount;while(remain>0&&!closed){int k=f.read(b,0,(int)Math.min(b.length,remain));if(k<=0)break;out.write(b,0,k);remain-=k;}}
   out.flush();
  }
 }
}
