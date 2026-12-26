package io.lanbridge;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import java.io.*;
import java.util.concurrent.atomic.AtomicReference;
/** Exercise actual Android view click handlers; not a simulated touchscreen gesture. */
public class NavigationCheck extends Instrumentation {
 Bundle args;
 public void onCreate(Bundle b){super.onCreate(b);args=b;start();}
 void ck(boolean ok,String what){if(!ok)throw new AssertionError(what);Bundle s=new Bundle();s.putString("stream","PASS "+what+"\n");sendStatus(1,s);}
 View find(View v,String name,boolean desc){
  if(v.isShown()&&(desc?name.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()):v instanceof TextView&&name.contentEquals(((TextView)v).getText())))return v;
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View found=find(g.getChildAt(i),name,desc);if(found!=null)return found;}}return null;
 }
 View waitView(Activity a,String name,boolean desc)throws Exception{
  long end=System.currentTimeMillis()+120000;while(System.currentTimeMillis()<end){
   AtomicReference<View> r=new AtomicReference<>();runOnMainSync(()->r.set(find(a.getWindow().getDecorView(),name,desc)));
   if(r.get()!=null)return r.get();Thread.sleep(500);
  }throw new AssertionError("UI element unavailable: "+name);
 }
 void click(Activity a,String name,boolean desc)throws Exception{View v=waitView(a,name,desc);runOnMainSync(()->{View target=v;while(!target.isClickable()&&target.getParent() instanceof View)target=(View)target.getParent();if(!target.performClick())throw new AssertionError("Not clickable: "+name);});}
 EditText edit(View v){if(v instanceof EditText)return (EditText)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){EditText e=edit(g.getChildAt(i));if(e!=null)return e;}}return null;}
 Activity launch(Context c){return startActivitySync(new Intent(c,ClientActivity.class).putExtra("url","http://10.0.2.2:8765/").putExtra("name","Synthetic fixture device").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
 void capture(Activity a,String name)throws Exception{
  AtomicReference<Bitmap> b=new AtomicReference<>();runOnMainSync(()->{View v=a.getWindow().getDecorView();Bitmap image=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);v.draw(new Canvas(image));b.set(image);});
  File destination=new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),name);
  try(FileOutputStream out=new FileOutputStream(destination)){b.get().compress(Bitmap.CompressFormat.PNG,100,out);}finally{b.get().recycle();}
 }
 public void onStart(){Bundle out=new Bundle();try{
  Context c=getTargetContext();PeerClient peer=new PeerClient("http://10.0.2.2:8765/");peer.login(args.getString("pin"));PeerSessions sessions=new PeerSessions(c);sessions.put(peer,"Synthetic fixture device");
  Activity a=launch(c);waitView(a,"Fixture",false);ck(true,"Android explorer renders root on restored connection");
  click(a,"Fixture",false);waitView(a,"Movies",false);click(a,"Movies",false);waitView(a,"fixture.txt",false);ck(true,"Android explorer folder row navigation");
  capture(a,a.getResources().getConfiguration().screenWidthDp>=700?"LANE_nav_wide.png":"LANE_nav_view.png");
  click(a,"Travel",false);waitView(a,"notes.txt",false);click(a,"이전 폴더",true);waitView(a,"fixture.txt",false);ck(true,"Android actual back control");
  click(a,"다음 폴더",true);waitView(a,"notes.txt",false);ck(true,"Android actual forward control");
  click(a,"상위 폴더",true);waitView(a,"fixture.txt",false);ck(true,"Android actual up control");
  boolean wide=a.getResources().getConfiguration().screenWidthDp>=700;
  if(wide){waitView(a,"공용 저장소 하위 폴더",true);ck(true,"Android expanded-width side tree");click(a,"폴더 트리",true);}
  click(a,"폴더 트리",true);waitView(a,"공용 저장소 하위 폴더",true);waitView(a,"Travel 하위 폴더",true);
  click(a,"Movies 하위 폴더",true);click(a,"Movies 하위 폴더",true);waitView(a,"Travel 하위 폴더",true);
  capture(a,wide?"LANE_tree_wide.png":"LANE_tree_view.png");ck(true,"Android actual collapsible and lazy-loaded folder tree");
  View travel=waitView(a,"Travel 하위 폴더",true);runOnMainSync(()->((ViewGroup)travel.getParent()).getChildAt(1).performClick());waitView(a,"notes.txt",false);ck(true,"Android actual folder tree navigation");
  click(a,"상위 폴더",true);waitView(a,"fixture.txt",false);
  if(wide)click(a,"폴더 트리",true);
  click(a,"격자",false);waitView(a,"목록",false);ck(true,"Android grid toggle");click(a,"목록",false);
  runOnMainSync(()->edit(a.getWindow().getDecorView()).setText("fixture"));waitView(a,"Movies · 1개 항목",false);ck(true,"Android search filter result");
  runOnMainSync(()->edit(a.getWindow().getDecorView()).setText(""));waitView(a,"Movies · 2개 항목",false);
  click(a,"새로고침",true);waitView(a,"fixture.txt",false);click(a,"닫기",false);Thread.sleep(1000);Activity reopened=launch(c);waitView(reopened,"fixture.txt",false);ck(true,"Android actual explorer close and reopen restores folder");
  runOnMainSync(()->reopened.finish());peer.logout();sessions.remove(peer.host());
  out.putString("stream","UI view checks completed\n");finish(-1,out);
 }catch(Throwable t){out.putString("stream","FAIL: "+t+"\n");finish(0,out);}}
}
