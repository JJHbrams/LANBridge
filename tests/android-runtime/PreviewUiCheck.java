package io.lanbridge;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.BitmapDrawable;
import java.util.concurrent.atomic.AtomicReference;

/** Actual native production list/grid views fetching fixture previews. */
public class PreviewUiCheck extends NavigationCheck {
 ThumbnailLoader.Tile findTile(View v,String name){if(v instanceof ThumbnailLoader.Tile&&((ThumbnailLoader.Tile)v).item.name.equals(name))return (ThumbnailLoader.Tile)v;
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){ThumbnailLoader.Tile t=findTile(g.getChildAt(i),name);if(t!=null)return t;}}return null;}
 ThumbnailLoader.Tile awaitTile(Activity a,String name,boolean loaded)throws Exception{
  long end=SystemClock.uptimeMillis()+150000;
  while(SystemClock.uptimeMillis()<end){
   AtomicReference<ThumbnailLoader.Tile> r=new AtomicReference<>();
   runOnMainSync(()->{ThumbnailLoader.Tile t=findTile(a.getWindow().getDecorView(),name);if(t!=null&&t.loaded==loaded)r.set(t);});
   if(r.get()!=null)return r.get();Thread.sleep(500);
  }throw new AssertionError("tile not ready: "+name+" loaded="+loaded);
 }
 public void onStart(){Bundle out=new Bundle();Activity a=null;PeerClient peer=null;PeerSessions sessions=null;
  try{
   Context c=getTargetContext();peer=new PeerClient("http://10.0.2.2:8765/");peer.login(args.getString("pin"));sessions=new PeerSessions(c);sessions.put(peer,"Synthetic fixture device");
   a=launch(c);waitView(a,"Fixture",false);click(a,"Fixture",false);waitView(a,"Previews",false);click(a,"Previews",false);
   ThumbnailLoader.Tile photo=awaitTile(a,"01-photo.jpg",true),video=awaitTile(a,"02-clip.mp4",true);
   runOnMainSync(()->{
    ck(photo.image.getDrawable() instanceof BitmapDrawable,"native actual photo image fetched");
    ck(video.image.getDrawable() instanceof BitmapDrawable&&video.play.getVisibility()==View.VISIBLE,"native actual video thumbnail + indicator");
   });
   ThumbnailLoader.Tile broken=awaitTile(a,"03-broken.png",false),pdf=awaitTile(a,"04-report.pdf",false);
   runOnMainSync(()->{ck(broken.image.getDrawable() instanceof FileGlyph&&pdf.image.getDrawable() instanceof FileGlyph,"native corrupt media and PDF fallback glyphs");});
   click(a,"격자",false);waitView(a,"목록",false);awaitTile(a,"01-photo.jpg",true);awaitTile(a,"02-clip.mp4",true);
   ck(true,"native grid keeps media previews");
   if(Environment.isExternalStorageManager())try{capture(a,"LANE_preview.png");ck(true,"native preview view captured");}catch(Exception ignored){}
   out.putString("stream","Native preview UI checks completed\n");finish(-1,out);
  }catch(Throwable t){out.putString("stream","FAIL: "+t+"\n");finish(0,out);}
  finally{if(a!=null){Activity activity=a;runOnMainSync(()->activity.finish());}if(peer!=null)try{peer.logout();}catch(Exception ignored){}if(sessions!=null&&peer!=null)sessions.remove(peer.host());}
 }
}
