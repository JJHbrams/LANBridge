package io.lanbridge;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
/** Native-client protocol integration via HttpURLConnection, mirroring the Android implementation. */
public class NativeHttpFlowTest {
 static int total=0;
 static void check(boolean value,String title){if(!value)throw new AssertionError(title);total++;System.out.println("PASS "+title);}
 static HttpURLConnection connect(String url)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection(Proxy.NO_PROXY);
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(5000);c.setReadTimeout(5000);c.setRequestProperty("Accept-Encoding","identity");return c;
 }
 public static void main(String[] args)throws Exception{
  byte[] sample=new byte[200];for(int i=0;i<sample.length;i++)sample[i]=(byte)i;
  BridgeServer.Entry root=new BridgeServer.Entry("root","Root","dir",true,0),sub=new BridgeServer.Entry("sub","Movies","dir",true,0),video=new BridgeServer.Entry("vid","sample.mp4","video/mp4",false,sample.length);
  BridgeServer.Store store=new BridgeServer.Store(){
   public BridgeServer.Entry root(){return root;}
   public List<BridgeServer.Entry> list(BridgeServer.Entry parent){return new ArrayList<>(Collections.singletonList(parent==root?sub:video));}
   public BridgeServer.FileHandle open(BridgeServer.Entry e){return new BridgeServer.FileHandle(){int pos;public long length(){return sample.length;}public void seek(long o){pos=(int)o;}public int read(byte[] b,int off,int len){int n=Math.min(len,sample.length-pos);if(n==0)return -1;System.arraycopy(sample,pos,b,off,n);pos+=n;return n;}public void close(){}};}
  };
  try(BridgeServer s=new BridgeServer(store,InetAddress.getByName("127.0.0.1"),32,0)){
   String base=s.url().substring(0,s.url().length()-1);
   HttpURLConnection login=connect(base+"/login");login.setRequestMethod("POST");login.setRequestProperty("Content-Type","application/x-www-form-urlencoded");login.setRequestProperty("Origin",base);login.setDoOutput(true);byte[] code=("code="+s.token()).getBytes(StandardCharsets.US_ASCII);login.setFixedLengthStreamingMode(code.length);
   try(OutputStream out=login.getOutputStream()){out.write(code);}
   check(login.getResponseCode()==303,"native HTTP form login");String cookie=login.getHeaderField("Set-Cookie").split(";")[0];login.disconnect();
   HttpURLConnection list=connect(base+"/api/list?page=0");list.setRequestProperty("Cookie",cookie);
   String json=new String(list.getInputStream().readAllBytes(),StandardCharsets.UTF_8);list.disconnect();check(json.contains("\"name\":\"Movies\""),"native root lists directory");
   Matcher m=Pattern.compile("\"id\":\"([a-f0-9]{24})\"").matcher(json);if(!m.find())throw new AssertionError("directory ID");
   HttpURLConnection child=connect(base+"/api/list/"+m.group(1)+"?page=0");child.setRequestProperty("Cookie",cookie);
   String contents=new String(child.getInputStream().readAllBytes(),StandardCharsets.UTF_8);child.disconnect();check(contents.contains("\"name\":\"sample.mp4\""),"native child directory listed");
   m=Pattern.compile("\"id\":\"([a-f0-9]{24})\"").matcher(contents.substring(contents.indexOf("\"entries\":")));if(!m.find())throw new AssertionError("video ID");
   String id=m.group(1);HttpURLConnection seek=connect(base+"/file/"+id);seek.setRequestProperty("Cookie",cookie);seek.setRequestProperty("Range","bytes=120-149");check(seek.getResponseCode()==206,"native media range status");
   check(Arrays.equals(seek.getInputStream().readAllBytes(),Arrays.copyOfRange(sample,120,150)),"native media exact bytes");
   seek.disconnect();
   HttpURLConnection dl=connect(base+"/download/"+id);dl.setRequestProperty("Cookie",cookie);check(Arrays.equals(dl.getInputStream().readAllBytes(),sample),"native file download exact bytes");dl.disconnect();
   HttpURLConnection head=connect(base+"/file/"+id);head.setRequestMethod("HEAD");head.setRequestProperty("Cookie",cookie);check(head.getResponseCode()==200&&head.getContentLengthLong()==sample.length,"remote descriptor HEAD length");head.disconnect();
   HttpURLConnection reopened=connect(base+"/api/list?page=0");reopened.setRequestProperty("Cookie",cookie);check(reopened.getResponseCode()==200,"connection cookie valid after explorer closure");reopened.disconnect();
   HttpURLConnection logout=connect(base+"/logout");logout.setRequestMethod("POST");logout.setRequestProperty("Origin",base);logout.setRequestProperty("Cookie",cookie);logout.setDoOutput(true);logout.setFixedLengthStreamingMode(0);logout.getOutputStream().close();check(logout.getResponseCode()==200,"explicit disconnect");logout.disconnect();
   HttpURLConnection closed=connect(base+"/api/list");closed.setRequestProperty("Cookie",cookie);check(closed.getResponseCode()==403,"connection invalidated after logout");closed.disconnect();
  }
  System.out.println("TOTAL "+total+" passed");
 }
}
