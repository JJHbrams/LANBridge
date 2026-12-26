package io.lanbridge;
import java.net.*;import java.util.*;import java.io.*;import java.nio.file.*;
public class ExplorerFixture {
 public static void main(String[] args)throws Exception{
  Path dir=Files.createTempDirectory("lane-explorer");
  try{
   Files.createDirectories(dir.resolve("Movies/Travel"));Files.createDirectories(dir.resolve("Documents"));Files.createDirectories(dir.resolve("Pictures"));Files.writeString(dir.resolve("Movies/Travel/notes.txt"),"fixture data");
   for(int i=0;i<215;i++)Files.writeString(dir.resolve(String.format("Documents/report-%03d.txt",i)),"fixture "+i);
   Files.writeString(dir.resolve("Movies/fixture.txt"),"sample");
   FileStore store=new FileStore(Collections.singletonList(new FileStore.Volume(dir.toFile(),"Fixture")));
   Path assets=Paths.get("src/main/assets/explorer");
   try(BridgeServer server=new BridgeServer(store,InetAddress.getByName("127.0.0.1"),32,0,n->Files.readAllBytes(assets.resolve(n)))){
    System.out.println(server.url());System.out.println(server.token());System.out.flush();Thread.sleep(Long.getLong("lane.fixture.ms",180000L));
   }
  }finally{try(var files=Files.walk(dir)){files.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.deleteIfExists(p);}catch(IOException ignored){}});}}
 }
}
