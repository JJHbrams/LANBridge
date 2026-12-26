package io.lanbridge;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class FileStoreTest{
 static int total=0;
 static void check(boolean ok,String title){if(!ok)throw new AssertionError(title);total++;System.out.println("PASS "+title);}
 static BridgeServer.Entry find(List<BridgeServer.Entry> list,String name){for(BridgeServer.Entry e:list)if(e.name.equals(name))return e;throw new AssertionError(name);}
 public static void main(String[] args)throws Exception{
  Path t=Files.createTempDirectory("lanbridge-volumes"),root=t.resolve("shared"),sd=t.resolve("sd"),privatePath=t.resolve("outside.txt");
  try{
   Files.createDirectories(root.resolve("Android/data/pkg"));Files.createDirectories(root.resolve("Android/obb/pkg"));Files.createDirectories(root.resolve("Movies"));Files.createDirectories(sd);
   Files.write(root.resolve("Movies/demo.mp4"),new byte[]{1,2,3,4});Files.write(privatePath,new byte[]{42});
   Files.createSymbolicLink(root.resolve("leak"),privatePath);
   FileStore s=new FileStore(Arrays.asList(new FileStore.Volume(root.toFile(),"Internal"),new FileStore.Volume(sd.toFile(),"SD")));
   List<BridgeServer.Entry> volumes=s.list(s.root());check(volumes.size()==2,"all authorized volumes listed");
   List<BridgeServer.Entry> children=s.list(find(volumes,"Internal"));check(children.stream().noneMatch(e->e.name.equals("leak")),"symbolic escape omitted");
   List<BridgeServer.Entry> android=s.list(find(children,"Android"));check(android.stream().noneMatch(e->e.name.equals("data")||e.name.equals("obb")),"protected app paths omitted");
   BridgeServer.Entry demo=find(s.list(find(children,"Movies")),"demo.mp4");check(demo.mime.equals("video/mp4"),"video type recognized");
   try(BridgeServer.FileHandle f=s.open(demo)){byte[] bytes=new byte[2];f.seek(1);check(f.read(bytes,0,2)==2&&Arrays.equals(bytes,new byte[]{2,3}),"read-only seek exact");}
   try{s.open(new BridgeServer.Entry(privatePath.toString(),"outside","text/plain",false,1));throw new AssertionError("outside opened");}catch(FileNotFoundException expected){check(true,"outside storage rejected");}
   try{s.list(new BridgeServer.Entry(root.resolve("Android/data").toString(),"data","dir",true,0));throw new AssertionError("private opened");}catch(FileNotFoundException expected){check(true,"direct private path rejected");}
   System.out.println("TOTAL "+total+" passed");
  }finally{try(java.util.stream.Stream<Path> st=Files.walk(t)){st.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.delete(p);}catch(IOException ignored){}});}}
 }
}
