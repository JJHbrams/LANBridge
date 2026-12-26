package io.lanbridge;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public class BridgeServerTest {
 static final BridgeServer.Entry ROOT=new BridgeServer.Entry("root","Movies","dir",true,0), VIDEO=new BridgeServer.Entry("vid","Test <video>.mp4","video/mp4",false,100), HTML=new BridgeServer.Entry("html","report.html","text/html",false,10);
 static final byte[] DATA=new byte[100];
 static class Store implements BridgeServer.Store{
  public BridgeServer.Entry root(){return ROOT;}
  public List<BridgeServer.Entry> list(BridgeServer.Entry e){return new ArrayList<>(Arrays.asList(VIDEO,HTML));}
  public BridgeServer.FileHandle open(BridgeServer.Entry e){
   byte[] content=e==VIDEO?DATA:"<b>abc</b>".getBytes(StandardCharsets.UTF_8);
   return new BridgeServer.FileHandle(){int offset; public long length(){return content.length;}public void seek(long o){offset=(int)o;}public int read(byte[] b,int o,int len){int n=Math.min(len,content.length-offset);if(n<=0)return -1;System.arraycopy(content,offset,b,o,n);offset+=n;return n;}public void close(){}};
  }
 }
 static String host;static int port;static int passed;
 static class Result{
  final String headers;final byte[] body;
  Result(byte[] all){int split=-1;for(int i=0;i+3<all.length;i++)if(all[i]==13&&all[i+1]==10&&all[i+2]==13&&all[i+3]==10){split=i;break;}if(split<0)throw new AssertionError("malformed response");headers=new String(all,0,split,StandardCharsets.ISO_8859_1);body=Arrays.copyOfRange(all,split+4,all.length);}
  String body(){return new String(body,StandardCharsets.UTF_8);}
  String header(String k){for(String l:headers.split("\r\n"))if(l.startsWith(k+": "))return l.substring(k.length()+2);return "";}
  boolean code(int c){return headers.startsWith("HTTP/1.1 "+c+" ");}
 }
 static Result req(String method,String path,String extra,String body)throws Exception{
  try(Socket s=new Socket("127.0.0.1",port)){
   s.setSoTimeout(3000);String message=method+" "+path+" HTTP/1.1\r\nHost: "+host+"\r\n"+extra+(body==null?"":"Content-Length: "+body.length()+"\r\n")+"\r\n"+(body==null?"":body);
   s.getOutputStream().write(message.getBytes(StandardCharsets.US_ASCII));s.getOutputStream().flush();
   return new Result(s.getInputStream().readAllBytes());
  }
 }
 static void check(boolean value,String message){if(!value)throw new AssertionError(message);passed++;System.out.println("PASS "+message);}
 public static void main(String[] args)throws Exception{
  for(int i=0;i<DATA.length;i++)DATA[i]=(byte)i;
  BridgeServer s=new BridgeServer(new Store(),InetAddress.getByName("127.0.0.1"),32,0);
  try{
   URI u=URI.create(s.url());host=u.getAuthority();port=u.getPort();
   check(s.token().matches("[0-9]{8}"),"8-digit numeric connection code");
   check(req("GET","/","",null).code(403),"unauthenticated access denied");
   check(req("GET","/api/list","",null).code(403),"native API unauthenticated denied");
   check(req("POST","/login","Content-Type: application/x-www-form-urlencoded\r\n","code="+(s.token().equals("00000000")?"11111111":"00000000")+"").code(403),"wrong code denied");
   check(req("POST","/login","Origin: http://foreign.example\r\nContent-Type: application/x-www-form-urlencoded\r\n","code="+s.token()).code(403),"foreign-origin login denied");
   Result login=req("POST","/login","Origin: http://"+host+"\r\nContent-Type: application/x-www-form-urlencoded\r\n","code="+s.token());
   check(login.code(303)&&login.header("Set-Cookie").contains("HttpOnly"),"valid login session cookie");
   String cookie="Cookie: "+login.header("Set-Cookie").split(";")[0]+"\r\n";
   Result dir=req("GET","/",cookie,null);
   check(dir.code(200)&&dir.body().contains("Test &lt;video&gt;.mp4")&&!dir.body().contains("Test <video>"),"directory list escapes names");
   Result api=req("GET","/api/list?page=0",cookie,null);
   check(api.code(200)&&api.header("Content-Type").startsWith("application/json")&&api.body().contains("Test <video>.mp4")&&api.body().contains("\"entries\""),"native file listing JSON");
   check(req("GET","/api/list/../../secret",cookie,null).code(404),"native path escape denied");
   check(dir.header("Referrer-Policy").equals("same-origin"),"browser form origin preserved");
   check(req("GET","/?page=1",cookie,null).code(200),"directory pagination route");
   java.util.regex.Matcher m=java.util.regex.Pattern.compile("/view/([a-f0-9]{24})'>[^<]*Test &lt;video&gt;").matcher(dir.body());if(!m.find())throw new AssertionError("missing video ID");
   String id=m.group(1);m=java.util.regex.Pattern.compile("/view/([a-f0-9]{24})'>[^<]*report.html").matcher(dir.body());if(!m.find())throw new AssertionError("missing HTML ID");String htmlid=m.group(1);
   check(req("GET","/view/"+id,cookie,null).body().contains("<video controls"),"browser video UI");
   check(req("GET","/file/"+id,cookie,null).code(200)&&Arrays.equals(req("GET","/file/"+id,cookie,null).body,DATA),"full media data");
   Result range=req("GET","/file/"+id,cookie+"Range: bytes=20-29\r\n",null);
   check(range.code(206)&&range.header("Content-Range").equals("bytes 20-29/100")&&Arrays.equals(range.body,Arrays.copyOfRange(DATA,20,30)),"byte range seeking exact");
   check(Arrays.equals(req("GET","/file/"+id,cookie+"Range: bytes=-7\r\n",null).body,Arrays.copyOfRange(DATA,93,100)),"suffix range");
   check(req("GET","/file/"+id,cookie+"Range: bytes=110-120\r\n",null).code(416),"invalid range rejected");
   Result head=req("HEAD","/file/"+id,cookie,null);
   check(head.code(200)&&head.body.length==0&&head.header("Content-Length").equals("100"),"HEAD correct");
   Result html=req("GET","/file/"+htmlid,cookie,null);
   check(html.header("Content-Type").equals("application/octet-stream")&&html.header("Content-Disposition").startsWith("attachment"),"active HTML only downloads");
   check(req("DELETE","/file/"+id,cookie,null).code(405),"write blocked");
   check(req("GET","/file/../../private",cookie,null).code(404),"path traversal blocked");
   check(req("GET","/file/"+id,"",null).code(403),"direct file link needs authorization");
   check(req("GET","/",cookie+"Host: foreign.example\r\n",null).code(400),"duplicate hostile host rejected");
   check(!BridgeServer.sameSubnet(InetAddress.getByName("192.168.1.5"),InetAddress.getByName("192.168.2.6"),24),"off-subnet address rejected");
  }finally{s.close();}
  try(Socket ignored=new Socket("127.0.0.1",port)){throw new AssertionError("still accepting");}catch(ConnectException expected){check(true,"stopped server rejects connections");}
  System.out.println("TOTAL "+passed+" passed");
 }
}
