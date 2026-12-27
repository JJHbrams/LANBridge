package io.lanbridge;
import java.net.*;import java.util.*;import java.io.*;import java.nio.file.*;
public class ExplorerFixture {
 public static void main(String[] args)throws Exception{
  Path dir=Files.createTempDirectory("lane-explorer");
  try{
   Files.createDirectories(dir.resolve("Movies/Travel"));Files.createDirectories(dir.resolve("Documents"));Files.createDirectories(dir.resolve("Pictures"));Files.createDirectories(dir.resolve("Previews"));Files.writeString(dir.resolve("Movies/Travel/notes.txt"),"fixture data");
   for(int i=0;i<215;i++)Files.writeString(dir.resolve(String.format("Documents/report-%03d.txt",i)),"fixture "+i);
   Files.writeString(dir.resolve("Movies/fixture.txt"),"sample");
   byte[] photo=ThumbnailRouteTest.jpeg(new java.awt.Color(30,136,177));
   byte[] clip=ThumbnailRouteTest.jpeg(new java.awt.Color(100,75,170));
   Files.write(dir.resolve("Previews/01-photo.jpg"),photo);
   Files.write(dir.resolve("Previews/02-clip.mp4"),new byte[]{1,2,3});
   Files.write(dir.resolve("Previews/03-broken.png"),new byte[]{1,2,3});
   for(String n:Arrays.asList("04-report.pdf","05-sheet.xlsx","06-slides.pptx","07-archive.zip","08-audio.mp3","09-app.apk","10-code.py","11-notes.txt"))Files.writeString(dir.resolve("Previews/"+n),"synthetic fixture");
   FileStore store=new FileStore(Collections.singletonList(new FileStore.Volume(dir.toFile(),"Fixture")));
   Path assets=Paths.get("src/main/assets/explorer");
   try(BridgeServer server=new BridgeServer(store,InetAddress.getByName("127.0.0.1"),32,0,n->Files.readAllBytes(assets.resolve(n)),e->e.name.equals("01-photo.jpg")?photo:e.name.equals("02-clip.mp4")?clip:null)){
    System.out.println(server.url());System.out.println(server.token());System.out.flush();Thread.sleep(Long.getLong("lane.fixture.ms",180000L));
   }
  }finally{try(var files=Files.walk(dir)){files.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.deleteIfExists(p);}catch(IOException ignored){}});}}
 }
}
