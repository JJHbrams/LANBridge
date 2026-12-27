package io.lanbridge;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.*;
import android.widget.*;
import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.*;

/** Activity-local thumbnails: visible rows only, two workers, bounded in-memory cache. */
final class ThumbnailLoader implements AutoCloseable {
 static final int MAX_EDGE=AndroidThumbnail.MAX_EDGE;
 static final class Tile extends FrameLayout {
  final ImageView image;final TextView play;final PeerClient.Item item;String key;boolean loaded;
  Tile(android.content.Context c,PeerClient.Item item,boolean grid){
   super(c);this.item=item;
   float density=getResources().getDisplayMetrics().density;
   FileKind.Kind kind=FileKind.of(item.directory,item.name,item.mime);
   image=new ImageView(c);image.setImageDrawable(new FileGlyph(kind,item.name,(int)((grid?64:44)*density+.5f)));
   image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   android.graphics.drawable.GradientDrawable clip=new android.graphics.drawable.GradientDrawable();clip.setColor(0xFFF3F5F8);clip.setCornerRadius(8*density);setBackground(clip);setClipToOutline(true);
   addView(image,new FrameLayout.LayoutParams(-1,-1));
   play=new TextView(c);play.setText("▶");play.setTextSize(12);play.setTextColor(0xFFFFFFFF);play.setGravity(Gravity.CENTER);
   android.graphics.drawable.GradientDrawable overlay=new android.graphics.drawable.GradientDrawable();overlay.setColor(0xB3202A38);overlay.setCornerRadius(5*density);play.setBackground(overlay);
   FrameLayout.LayoutParams p=new FrameLayout.LayoutParams((int)(25*density),(int)(19*density),Gravity.BOTTOM|Gravity.RIGHT);p.setMargins(3,3,3,3);addView(play,p);play.setVisibility(GONE);
   setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  }
  void show(Bitmap b){loaded=true;image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setImageBitmap(b);play.setVisibility(FileKind.of(false,item.name,item.mime)==FileKind.Kind.VIDEO?VISIBLE:GONE);}
 }
 private final Handler main=new Handler(Looper.getMainLooper());
 private final ThreadPoolExecutor pool=new ThreadPoolExecutor(2,2,10,TimeUnit.SECONDS,new ArrayBlockingQueue<>(20));
 private final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(6*1024*1024){@Override protected int sizeOf(String k,Bitmap v){return v.getAllocationByteCount();}};
 private final LruCache<String,Long> failed=new LruCache<>(128);
 private final Map<String,List<WeakReference<Tile>>> pending=new HashMap<>();
 private boolean closed;private int revision;
 private static Bitmap decode(byte[] bytes){
  if(bytes==null)return null;
  BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
  if(opts.outWidth<1||opts.outHeight<1||opts.outWidth>MAX_EDGE||opts.outHeight>MAX_EDGE)return null;
  opts.inJustDecodeBounds=false;opts.inPreferredConfig=Bitmap.Config.RGB_565;
  return BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
 }
 void visible(PeerClient peer,List<Tile> tiles){
  if(closed||peer==null||peer.sessionCookie()==null)return;
  Rect r=new Rect();
  for(Tile tile:tiles)if(tile.item.thumbnail&&!tile.loaded&&tile.isAttachedToWindow()&&tile.getGlobalVisibleRect(r))request(peer,tile);
 }
 private void request(PeerClient peer,Tile tile){
  final String key=peer.host()+"|"+peer.sessionCookie()+"|"+tile.item.id+"|"+tile.item.modified+"|"+tile.item.size;
  tile.key=key;Bitmap hit=cache.get(key);if(hit!=null){tile.show(hit);return;}
  Long last=failed.get(key);if(last!=null&&android.os.SystemClock.elapsedRealtime()-last<30000)return;
  List<WeakReference<Tile>> wait=pending.get(key);
  if(wait!=null){for(WeakReference<Tile> existing:wait)if(existing.get()==tile)return;wait.add(new WeakReference<>(tile));return;}
  wait=new ArrayList<>();wait.add(new WeakReference<>(tile));pending.put(key,wait);int active=revision;PeerClient.Item item=tile.item;
  try{pool.execute(()->{
   Bitmap result=null;
   try{result=decode(peer.thumbnail(item));}catch(Exception|OutOfMemoryError ignored){}
   final Bitmap b=result;
   main.post(()->{
    if(closed||active!=revision){if(b!=null)b.recycle();return;}
    List<WeakReference<Tile>> targets=pending.remove(key);
    if(b!=null){cache.put(key,b);if(targets!=null)for(WeakReference<Tile> ref:targets){Tile t=ref.get();if(t!=null&&t.isAttachedToWindow()&&key.equals(t.key))t.show(b);}}
    else failed.put(key,android.os.SystemClock.elapsedRealtime());
   });
  });}catch(RejectedExecutionException full){pending.remove(key);}
 }
 void cancelPending(){revision++;pending.clear();pool.getQueue().clear();}
 void reset(){cancelPending();cache.evictAll();failed.evictAll();}
 public void close(){closed=true;reset();pool.shutdownNow();}
}
