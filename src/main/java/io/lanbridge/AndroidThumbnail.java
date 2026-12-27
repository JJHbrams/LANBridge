package io.lanbridge;

import android.graphics.*;
import android.media.MediaMetadataRetriever;
import android.media.ThumbnailUtils;
import android.util.Size;
import android.os.ParcelFileDescriptor;
import java.io.*;

/** Host-local scaled JPEG previews. Never transfers or persists an original file. */
final class AndroidThumbnail implements BridgeServer.ThumbnailSource {
 static final int MAX_EDGE=224;
 private final BridgeServer.Store store;
 AndroidThumbnail(BridgeServer.Store store){this.store=store;}
 static int[] fits(int w,int h){
  if(w<=0||h<=0)return new int[]{MAX_EDGE,MAX_EDGE};
  double scale=Math.min(1.0,MAX_EDGE/(double)Math.max(w,h));
  return new int[]{Math.max(1,(int)Math.round(w*scale)),Math.max(1,(int)Math.round(h*scale))};
 }
 private static Bitmap image(ImageDecoder.Source source)throws IOException{
  return ImageDecoder.decodeBitmap(source,(decoder,info,ignored)->{
   int[] size=fits(info.getSize().getWidth(),info.getSize().getHeight());
   decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);decoder.setTargetSize(size[0],size[1]);
  });
 }
 private static int number(String value){try{return Integer.parseInt(value);}catch(RuntimeException ex){return 0;}}
 private static Bitmap video(MediaMetadataRetriever reader){
  int w=number(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
  int h=number(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
  int rotation=number(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION));
  if(rotation==90||rotation==270){int t=w;w=h;h=t;}
  int[] size=fits(w,h);
  long duration=number(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
  long middle=Math.max(0,duration/2)*1000L;
  // Android's bounded native frame decode first. Small video streams are often
  // returned more reliably by the unscaled path (no large frame allocation).
  boolean small=w>0&&h>0&&(long)w*h<=1024L*1024;
  if(w>0&&h>0&&Math.max(w,h)<=MAX_EDGE){
   try{Bitmap b=reader.getFrameAtTime(middle,MediaMetadataRetriever.OPTION_CLOSEST_SYNC);if(b!=null)return b;}catch(RuntimeException ignored){}
  }
  for(long time:new long[]{middle,0L,-1L}){
   try{Bitmap b=reader.getScaledFrameAtTime(time,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,size[0],size[1]);if(b!=null)return b;}catch(RuntimeException ignored){}
  }
  if(small)for(long time:new long[]{0L,middle,-1L}){
   try{Bitmap b=reader.getFrameAtTime(time,MediaMetadataRetriever.OPTION_CLOSEST_SYNC);if(b!=null)return b;}catch(RuntimeException ignored){}
  }
  return null;
 }
 public byte[] render(BridgeServer.Entry entry)throws IOException{
  FileKind.Kind kind=FileKind.of(entry.dir,entry.name,entry.mime);
  if(kind!=FileKind.Kind.IMAGE&&kind!=FileKind.Kind.VIDEO)return null;
  Bitmap bitmap=null;
  try{
   if(store instanceof FileStore){
    File file=((FileStore)store).checkedFile(entry);
    if(kind==FileKind.Kind.IMAGE)bitmap=image(ImageDecoder.createSource(file));
    else{
     // FD-backed access works with app-private paths and local shared files.
     try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);MediaMetadataRetriever reader=new MediaMetadataRetriever()){reader.setDataSource(fd.getFileDescriptor());bitmap=video(reader);}catch(IOException|RuntimeException ignored){}
     // Android's purpose-built scaled thumbnail path is an alternate framework
     // implementation, with the same checked local-file scope.
     if(bitmap==null)try{bitmap=ThumbnailUtils.createVideoThumbnail(file,new Size(MAX_EDGE,MAX_EDGE),null);}catch(IOException|RuntimeException ignored){}
    }
   }else if(store instanceof AndroidStore){
    AndroidStore saf=(AndroidStore)store;
    if(kind==FileKind.Kind.IMAGE)bitmap=image(ImageDecoder.createSource(saf.resolver(),saf.uri(entry.key)));
    else{
     try{bitmap=saf.resolver().loadThumbnail(saf.uri(entry.key),new Size(MAX_EDGE,MAX_EDGE),null);}catch(IOException|RuntimeException ignored){}
     if(bitmap==null)try(ParcelFileDescriptor fd=saf.descriptor(entry);MediaMetadataRetriever reader=new MediaMetadataRetriever()){reader.setDataSource(fd.getFileDescriptor());bitmap=video(reader);}
    }
   }
   if(bitmap==null)return null;
   if(bitmap.getConfig()==Bitmap.Config.HARDWARE){Bitmap software=bitmap.copy(Bitmap.Config.ARGB_8888,false);bitmap.recycle();bitmap=software;if(bitmap==null)return null;}
   int[] size=fits(bitmap.getWidth(),bitmap.getHeight());
   Bitmap scaled=Bitmap.createScaledBitmap(bitmap,size[0],size[1],true);
   try{
    // Convert transparency to a neutral white backdrop for JPEG.
    Bitmap rgb=Bitmap.createBitmap(size[0],size[1],Bitmap.Config.ARGB_8888);
    try{
     Canvas canvas=new Canvas(rgb);canvas.drawColor(Color.WHITE);canvas.drawBitmap(scaled,0,0,null);
     ByteArrayOutputStream bytes=new ByteArrayOutputStream();
     if(!rgb.compress(Bitmap.CompressFormat.JPEG,78,bytes)||bytes.size()>BridgeServer.MAX_THUMBNAIL_BYTES)return null;
     return bytes.toByteArray();
    }finally{rgb.recycle();}
   }finally{if(scaled!=bitmap)scaled.recycle();}
  }catch(RuntimeException|OutOfMemoryError|IOException unavailable){return null;}
  finally{if(bitmap!=null)bitmap.recycle();}
 }
}
