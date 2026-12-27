package io.lanbridge;
import java.io.*;
import java.util.*;

/** Read only access to a declared set of shared storage volumes. */
final class FileStore implements BridgeServer.Store {
 static final String ROOT="virtual:shared";
 static final class Volume {
  final File root; final String name;
  Volume(File root,String name)throws IOException{this.root=root.getCanonicalFile();this.name=name;}
 }
 private final List<Volume> volumes;
 FileStore(List<Volume> volumes){this.volumes=new ArrayList<>(volumes);}
 public BridgeServer.Entry root(){return new BridgeServer.Entry(ROOT,"공용 저장소","dir",true,0);}
 private Volume owner(File file)throws IOException{
  File canonical=file.getCanonicalFile();
  // Disallow symbolic links/path aliases relative to registered canonical roots.
  if(!canonical.equals(file.getAbsoluteFile()))throw new FileNotFoundException("Non-canonical path");
  for(Volume v:volumes){
   String path=canonical.getPath(),base=v.root.getPath();
   if(path.equals(base))return v;
   if(!path.startsWith(base+File.separator))continue;
   String rel=path.substring(base.length()+1).replace(File.separatorChar,'/').toLowerCase(Locale.ROOT);
   if(rel.equals("android/data")||rel.startsWith("android/data/")||rel.equals("android/obb")||rel.startsWith("android/obb/"))throw new FileNotFoundException("Private app area");
   return v;
  }
  throw new FileNotFoundException("Outside shared volumes");
 }
 public List<BridgeServer.Entry> list(BridgeServer.Entry e)throws IOException{
  List<BridgeServer.Entry> list=new ArrayList<>();
  if(e.key.equals(ROOT)){
   for(Volume v:volumes)if(v.root.isDirectory()&&v.root.canRead())list.add(entry(v.root,v.name));
   return list;
  }
  File dir=new File(e.key);owner(dir);if(!dir.isDirectory())throw new FileNotFoundException();
  File[] files=dir.listFiles();if(files==null)throw new FileNotFoundException("Folder unavailable");
  for(File child:files){
   try{owner(child);if(child.canRead()&&(child.isDirectory()||child.isFile()))list.add(entry(child,child.getName()));}catch(IOException ignored){}
  }
  return list;
 }
 private static BridgeServer.Entry entry(File f,String name){
  boolean dir=f.isDirectory();String mime=dir?"dir":type(name);
  return new BridgeServer.Entry(f.getAbsolutePath(),name,mime,dir,dir?0:f.length(),f.lastModified());
 }
 static String type(String name){
  String n=name.toLowerCase(Locale.ROOT);
  if(n.endsWith(".mp4")||n.endsWith(".m4v"))return "video/mp4";
  if(n.endsWith(".webm"))return "video/webm";
  if(n.endsWith(".mkv"))return "video/x-matroska";
  if(n.endsWith(".mov"))return "video/quicktime";
  if(n.endsWith(".3gp"))return "video/3gpp";
  if(n.endsWith(".avi"))return "video/x-msvideo";
  if(n.endsWith(".ts"))return "video/mp2t";
  if(n.endsWith(".ogv"))return "video/ogg";
  if(n.endsWith(".mp3"))return "audio/mpeg";
  if(n.endsWith(".m4a"))return "audio/mp4";
  if(n.endsWith(".ogg"))return "audio/ogg";
  if(n.endsWith(".wav"))return "audio/wav";
  if(n.endsWith(".flac"))return "audio/flac";
  if(n.endsWith(".jpg")||n.endsWith(".jpeg"))return "image/jpeg";
  if(n.endsWith(".png"))return "image/png";
  if(n.endsWith(".gif"))return "image/gif";
  if(n.endsWith(".webp"))return "image/webp";
  return "application/octet-stream";
 }
 File checkedFile(BridgeServer.Entry e)throws IOException{
  File file=new File(e.key);owner(file);if(e.dir||!file.isFile()||!file.canRead())throw new FileNotFoundException();return file;
 }
 public BridgeServer.FileHandle open(BridgeServer.Entry e)throws IOException{
  File file=checkedFile(e);
  final RandomAccessFile f=new RandomAccessFile(file,"r");
  return new BridgeServer.FileHandle(){
   public long length()throws IOException{return f.length();}
   public void seek(long offset)throws IOException{f.seek(offset);}
   public int read(byte[] b,int o,int n)throws IOException{return f.read(b,o,n);}
   public void close()throws IOException{f.close();}
  };
 }
}
