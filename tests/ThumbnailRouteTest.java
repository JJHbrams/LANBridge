package io.lanbridge;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.*;

public class ThumbnailRouteTest {
 static int passed;
 static void ck(boolean b,String name){if(!b)throw new AssertionError(name);System.out.println("PASS "+name);passed++;}
 static final class Result {int code;byte[] body;String cookie,type,cache;}
 static Result http(String base,String route,String cookie,String pin)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(base+route).openConnection();
  c.setConnectTimeout(5000);c.setReadTimeout(7000);c.setInstanceFollowRedirects(false);
  try{
   if(cookie!=null)c.setRequestProperty("Cookie",cookie);
   if(pin!=null){c.setRequestMethod("POST");c.setRequestProperty("Origin",base);c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");c.setDoOutput(true);try(OutputStream out=c.getOutputStream()){out.write(("code="+pin).getBytes(StandardCharsets.US_ASCII));}}
   Result r=new Result();r.code=c.getResponseCode();r.cookie=c.getHeaderField("Set-Cookie");r.type=c.getContentType();r.cache=c.getHeaderField("Cache-Control");
   try(InputStream in=r.code>=400?c.getErrorStream():c.getInputStream()){r.body=in==null?new byte[0]:in.readAllBytes();}return r;
  }finally{c.disconnect();}
 }
 static String id(String json,String name){
  Matcher m=Pattern.compile("\"id\":\"([a-f0-9]{24})\",\"name\":\""+Pattern.quote(name)+"\"").matcher(json);
  if(!m.find())throw new AssertionError("missing "+name+": "+json);return m.group(1);
 }
 static byte[] jpeg(Color color)throws Exception{
  BufferedImage b=new BufferedImage(80,50,BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();g.setColor(color);g.fillRect(0,0,80,50);g.setColor(Color.WHITE);g.fillRect(25,10,30,30);g.dispose();
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();ImageIO.write(b,"JPEG",bytes);return bytes.toByteArray();
 }
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("lane-thumb");Path outside=Files.createTempFile("lane-outside",".jpg");
  byte[] sample=jpeg(Color.BLUE);
  try{
   Files.write(root.resolve("photo.jpg"),sample);Files.write(root.resolve("movie.mp4"),new byte[]{0,1,2});
   Files.write(root.resolve("bad.jpg"),new byte[]{2,3,4});Files.write(root.resolve("document.pdf"),new byte[]{1,2,3});
   Files.createDirectory(root.resolve("folder"));Files.write(outside,sample);
   FileStore store=new FileStore(Collections.singletonList(new FileStore.Volume(root.toFile(),"Fixture")));
   AtomicInteger rendered=new AtomicInteger();CountDownLatch entered=new CountDownLatch(2),release=new CountDownLatch(1);
   try(BridgeServer server=new BridgeServer(store,InetAddress.getByName("127.0.0.1"),32,0,null,e->{
    rendered.incrementAndGet();if(e.name.equals("bad.jpg"))return null;
    if(e.name.equals("movie.mp4")){entered.countDown();try{release.await(5,TimeUnit.SECONDS);}catch(InterruptedException ex){Thread.currentThread().interrupt();} }
    return sample;
   })){
    String base=server.url().replaceAll("/$","");
    String cookie=http(base,"/login",null,server.token()).cookie.split(";")[0];
    String volume=id(new String(http(base,"/api/list",cookie,null).body,StandardCharsets.UTF_8),"Fixture");
    String listing=new String(http(base,"/api/list/"+volume,cookie,null).body,StandardCharsets.UTF_8);
    String photo=id(listing,"photo.jpg"),movie=id(listing,"movie.mp4"),bad=id(listing,"bad.jpg"),doc=id(listing,"document.pdf"),folder=id(listing,"folder");
    ck(listing.contains("\"thumbnail\":true")&&listing.contains("\"thumbnail\":false"),"thumbnail capability metadata");
    ck(http(base,"/api/thumbnail/"+photo,null,null).code==403&&rendered.get()==0,"unauthenticated thumbnail denied before renderer");
    Result r=http(base,"/api/thumbnail/"+photo,cookie,null);
    ck(r.code==200&&r.type.equals("image/jpeg")&&Arrays.equals(r.body,sample)&&r.cache.equals("no-store"),"authenticated JPEG exact bytes no-store");
    ck(http(base,"/api/thumbnail/"+doc,cookie,null).code==404,"non-media refused");
    ck(http(base,"/api/thumbnail/"+folder,cookie,null).code==404,"folder refused");
    ck(http(base,"/api/thumbnail/"+bad,cookie,null).code==404,"decode failure uses fallback");
    ck(http(base,"/api/thumbnail/"+"0".repeat(24),cookie,null).code==404,"unknown opaque ID refused");
    ExecutorService pool=Executors.newFixedThreadPool(2);
    try{
     Future<Result> a=pool.submit(()->http(base,"/api/thumbnail/"+movie,cookie,null)),b=pool.submit(()->http(base,"/api/thumbnail/"+movie,cookie,null));
     ck(entered.await(3,TimeUnit.SECONDS),"two thumbnail slots entered");
     ck(http(base,"/api/thumbnail/"+movie,cookie,null).code==503,"third simultaneous thumbnail rejected");
     ck(http(base,"/api/list/"+volume,cookie,null).code==200,"folder listing available while decoders busy");
     release.countDown();ck(a.get().code==200&&b.get().code==200,"both accepted previews succeed");
    }finally{release.countDown();pool.shutdownNow();}
    Files.delete(root.resolve("photo.jpg"));Files.createSymbolicLink(root.resolve("photo.jpg"),outside);
    ck(http(base,"/api/thumbnail/"+photo,cookie,null).code==404,"registered path revalidated against outside symlink");
   }
   ck(FileKind.of(false,"paper.PDF","application/octet-stream")==FileKind.Kind.PDF,"PDF category");
   ck(FileKind.of(false,"survey.xlsx","application/octet-stream")==FileKind.Kind.SHEET,"spreadsheet category");
   ck(FileKind.of(false,"slides.pptx",null)==FileKind.Kind.SLIDES,"slides category");
   ck(FileKind.of(false,"project.zip",null)==FileKind.Kind.ARCHIVE,"archive category");
   ck(FileKind.of(false,"code.py",null)==FileKind.Kind.CODE,"code category");
   ck(FileKind.of(false,"phone.apk",null)==FileKind.Kind.APP,"application category");
   ck(FileKind.thumbnail(false,"photo.heic",null)&&FileKind.thumbnail(false,"clip.mp4",null)&&!FileKind.thumbnail(false,"report.pdf",null),"media thumbnail eligibility");
  }finally{try(var walk=Files.walk(root)){for(Path p:walk.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}Files.deleteIfExists(outside);}
  System.out.println("TOTAL "+passed+" passed");
 }
}
