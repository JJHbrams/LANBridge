package io.lanbridge;
import java.net.*;import java.util.*;import java.io.*;
public class BrowserFixture {
 public static void main(String[] args)throws Exception{
  final BridgeServer.Entry root=new BridgeServer.Entry("root","Fixture","dir",true,0);
  final byte[] content="sample".getBytes("UTF-8");
  BridgeServer.Store store=new BridgeServer.Store(){
   public BridgeServer.Entry root(){return root;}
   public List<BridgeServer.Entry> list(BridgeServer.Entry parent){return new ArrayList<>(Collections.singletonList(new BridgeServer.Entry("file","fixture.txt","text/plain",false,content.length)));}
   public BridgeServer.FileHandle open(BridgeServer.Entry e){return new BridgeServer.FileHandle(){int pos;public long length(){return content.length;}public void seek(long o){pos=(int)o;}public int read(byte[] b,int off,int len){int n=Math.min(len,content.length-pos);if(n==0)return -1;System.arraycopy(content,pos,b,off,n);pos+=n;return n;}public void close(){}};}
  };
  try(BridgeServer server=new BridgeServer(store,InetAddress.getByName("127.0.0.1"),32,0)){
   System.out.println(server.url());System.out.println(server.token());System.out.flush();Thread.sleep(60000);
  }
 }
}
