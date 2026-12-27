package io.lanbridge;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import java.io.*;
import java.util.concurrent.atomic.AtomicReference;

/** Resize the actual emulator display while an authenticated workspace remains open. */
public class ResizeCheck extends NavigationCheck {
 private final AtomicReference<Activity> active = new AtomicReference<>();
 private final Application.ActivityLifecycleCallbacks callbacks = new Application.ActivityLifecycleCallbacks() {
  public void onActivityCreated(Activity a, Bundle b) { if (a instanceof ClientActivity) active.set(a); }
  public void onActivityResumed(Activity a) { if (a instanceof ClientActivity) active.set(a); }
  public void onActivityStarted(Activity a) {}
  public void onActivityPaused(Activity a) {}
  public void onActivityStopped(Activity a) {}
  public void onActivitySaveInstanceState(Activity a, Bundle b) {}
  public void onActivityDestroyed(Activity a) { active.compareAndSet(a, null); }
 };
 private void shell(String command) throws IOException {
  try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(getUiAutomation().executeShellCommand(command))) {
   ByteArrayOutputStream bytes = new ByteArrayOutputStream();
   byte[] buf = new byte[4096]; int n;
   while ((n = in.read(buf)) != -1) bytes.write(buf,0,n);
  }
 }
 private int width(Activity a) { return a.getResources().getConfiguration().screenWidthDp; }
 private Activity await(boolean wide, String contents, boolean tree, boolean forward) throws Exception {
  long end = SystemClock.uptimeMillis()+180000;
  while (SystemClock.uptimeMillis()<end) {
   AtomicReference<Activity> result = new AtomicReference<>();
   runOnMainSync(()->{
    Activity a=active.get();
    if (a==null||a.isDestroyed()||a.isFinishing()||(width(a)>=700)!=wide) return;
    View v=a.getWindow().getDecorView();
    View f=find(v,"다음 폴더",true);
    boolean treeShown=find(v,"공용 저장소 하위 폴더",true)!=null;
    if(find(v,contents,false)!=null && treeShown==tree &&
       find(v,"공유 기기의 연결 코드",false)==null && f!=null && f.isEnabled()==forward) result.set(a);
   });
   if(result.get()!=null) return result.get();
   Thread.sleep(500);
  }
  throw new AssertionError("Workspace not restored: wide="+wide+" folder content="+contents+" tree="+tree+" forward="+forward);
 }
 public void onStart() {
  Bundle out=new Bundle(); PeerClient peer=null; PeerSessions sessions=null; Application app=null; boolean resize=false;
  try {
   if(!"1".equals(args.getString("disposable")) ||
      !("ranchu".equals(Build.HARDWARE)||"goldfish".equals(Build.HARDWARE)))
    throw new AssertionError("Run only on an explicitly marked disposable Android emulator.");
   if(!Discovery.local(Discovery.parseIpv4("10.0.2.2")))
    throw new AssertionError("Prerequisite: emulator has a usable local IPv4 interface for the synthetic host.");
   resize=true;
   shell("wm density 160"); shell("wm size 480x900");
   Context c=getTargetContext();
   peer=new PeerClient("http://10.0.2.2:8765/"); peer.login(args.getString("pin"));
   sessions=new PeerSessions(c); sessions.put(peer,"Synthetic fixture device");
   String cookie=peer.sessionCookie();
   Activity first=launch(c); active.set(first); app=first.getApplication();
   app.registerActivityLifecycleCallbacks(callbacks);
   Activity a=await(false,"Fixture",false,false);
   click(a,"Fixture",false); waitView(a,"Movies",false);
   click(a,"Movies",false); waitView(a,"fixture.txt",false);
   click(a,"Travel",false); waitView(a,"notes.txt",false);
   click(a,"이전 폴더",true);
   a=await(false,"fixture.txt",false,true);
   ck(true,"narrow authenticated Movies, Forward to Travel, widthDp="+width(a));
   shell("wm size 1200x900");
   a=await(true,"fixture.txt",true,true);
   ck(cookie.equals(sessions.get(peer.host()).cookie),"expanded tree and folder retained without new session, widthDp="+width(a));
   click(a,"다음 폴더",true);
   a=await(true,"notes.txt",true,false);
   ck(true,"expanded Forward reaches Travel");
   click(a,"이전 폴더",true);
   a=await(true,"fixture.txt",true,true);
   shell("wm size 480x900");
   a=await(false,"fixture.txt",false,true);
   ck(cookie.equals(sessions.get(peer.host()).cookie),"narrow again: Movies and Forward retained, widthDp="+width(a));
   click(a,"다음 폴더",true);
   a=await(false,"notes.txt",false,false);
   ck(true,"narrow Forward reaches Travel");
   out.putString("stream","Actual display resize checks completed; Android API "+Build.VERSION.SDK_INT+"\n");
  } catch(Throwable t) { out.putString("stream","FAIL: "+t+"\n"); }
  finally {
   Activity a=active.get(); if(a!=null) runOnMainSync(()->{if(!a.isFinishing())a.finish();});
   if(app!=null) app.unregisterActivityLifecycleCallbacks(callbacks);
   if(peer!=null) try {peer.logout();}catch(Exception ignored){}
   if(sessions!=null && peer!=null) sessions.remove(peer.host());
   if(resize) try {shell("wm size reset");shell("wm density reset");}catch(Exception e) {out.putString("stream","FAIL: display reset: "+e+"\n");}
  }
  finish(out.getString("stream","").startsWith("FAIL")?0:-1,out);
 }
}
