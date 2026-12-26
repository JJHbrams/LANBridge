package io.lanbridge;
import java.io.IOException;
import java.util.*;

/** Bounded memory cache for seekable remote file descriptors. */
final class RangeCache {
 interface Source {byte[] read(long position,int count)throws IOException;}
 private final long total;private final int blockSize,maxBlocks;private final Source source;private boolean closed;
 private final LinkedHashMap<Long,byte[]> blocks=new LinkedHashMap<>(8,.75f,true);
 RangeCache(long length,int block,int count,Source source){
  if(length<0||block<1||count<1)throw new IllegalArgumentException("Invalid cache parameters");
  total=length;blockSize=block;maxBlocks=count;this.source=source;
 }
 synchronized int read(long pos,int count,byte[] data)throws IOException{
  if(closed||pos<0||count<0||count>data.length)throw new IOException("Invalid read");
  if(pos>=total||count==0)return 0;
  int requested=(int)Math.min(count,total-pos),done=0;
  while(done<requested){
   long blockStart=(pos/blockSize)*blockSize;byte[] block=blocks.get(blockStart);
   if(block==null){
    int length=(int)Math.min(blockSize,total-blockStart);block=source.read(blockStart,length);
    if(block==null||block.length!=length)throw new IOException("Incomplete remote block");
    blocks.put(blockStart,block);while(blocks.size()>maxBlocks){Iterator<Long> i=blocks.keySet().iterator();i.next();i.remove();}
   }
   int offset=(int)(pos-blockStart),n=Math.min(requested-done,block.length-offset);
   System.arraycopy(block,offset,data,done,n);done+=n;pos+=n;
  }
  return done;
 }
 synchronized void close(){closed=true;blocks.clear();}
 static boolean validRange(String value,long start,int count,long total){
  if(value==null||start<0||count<=0||total<count||start>total-count)return false;
  return value.equals("bytes "+start+"-"+(start+count-1)+"/"+total);
 }
}
