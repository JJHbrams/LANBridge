package io.lanbridge;

import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class ClientActivity extends Activity {
 private final int ink=0xFFE9F3F2,muted=0xFF91A8AB,base=0xFF0B1619,panel=0xFF14262A,accent=0xFF49C5A5;
 private PeerClient peer;private PeerSessions sessions;private String peerName;
 private final Deque<Frame> folders=new ArrayDeque<>();
 private static final class Frame{String id;int page;Frame(String i,int p){id=i;page=p;}}
 private TextView title,subtitle,status;private LinearLayout body,header;private FrameLayout root;private ProgressBar progress;
 private VideoView player;private boolean media=false,busy=false,connected=false;
 private PeerClient.Item saveItem;private android.os.Handler main=new Handler(Looper.getMainLooper());private int generation;
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private LinearLayout column(){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);return p;}
 private TextView text(String s,int size,int color,boolean strong){
  TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(strong)t.setTypeface(null,1);return t;
 }
 private android.graphics.drawable.GradientDrawable shape(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private Button button(String s,boolean primary){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(14);b.setTextColor(primary?base:ink);b.setBackground(shape(primary?accent:panel,12));b.setPadding(dp(12),0,dp(12),0);return b;}
 private void add(LinearLayout p,View v,int top){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.topMargin=dp(top);p.addView(v,l);}
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  try{peer=new PeerClient(getIntent().getStringExtra("url"));}catch(Exception e){Toast.makeText(this,"올바른 로컬 서버를 선택하세요.",Toast.LENGTH_LONG).show();finish();return;}
  sessions=new PeerSessions(this);PeerSessions.Session existing=sessions.get(peer.host());peerName=getIntent().getStringExtra("name");if(existing!=null)peerName=existing.name;if(peerName==null||peerName.isEmpty())peerName=peer.host();
  getWindow().setStatusBarColor(base);getWindow().setNavigationBarColor(base);
  root=new FrameLayout(this);root.setBackgroundColor(base);root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(i.left,i.top,i.right,i.bottom);return insets;});
  LinearLayout layout=column();root.addView(layout,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
  header=column();header.setPadding(dp(18),dp(12),dp(18),dp(12));add(layout,header,0);
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  Button back=button("‹ 뒤로",false);top.addView(back,new LinearLayout.LayoutParams(dp(80),dp(44)));back.setOnClickListener(v->goBack());
  LinearLayout center=column();center.setPadding(dp(12),0,dp(8),0);top.addView(center,new LinearLayout.LayoutParams(0,-2,1));
  title=text("LAN 저장소",20,ink,true);subtitle=text(peer.host()+" · 로컬 연결",12,muted,false);add(center,title,0);add(center,subtitle,2);
  Button exit=button("닫기",false);top.addView(exit,new LinearLayout.LayoutParams(dp(72),dp(44)));exit.setOnClickListener(v->finish());add(header,top,0);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setIndeterminate(true);progress.setVisibility(View.GONE);header.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
  status=text("",13,muted,false);add(header,status,5);
  body=column();body.setPadding(dp(16),0,dp(16),dp(12));layout.addView(body,new LinearLayout.LayoutParams(-1,0,1));
  pairing("");if(existing!=null)restore(existing);
 }
 private void setBusy(boolean b,String s){busy=b;progress.setVisibility(b?View.VISIBLE:View.GONE);status.setText(s);}
 private void restore(PeerSessions.Session existing){
  peer.restoreSession(existing.cookie);setBusy(true,"저장된 연결로 접속 중…");int g=++generation;
  new Thread(()->{try{
    List<ExplorerSessions.Position> saved=ExplorerSessions.load(existing.host,existing.cookie);
    PeerClient.Page loaded;
    try{ExplorerSessions.Position current=saved.get(0);loaded=peer.list(current.id,current.page);}
    catch(PeerClient.AuthExpired expired){throw expired;}
    catch(Exception unavailable){saved=Collections.singletonList(new ExplorerSessions.Position("",0));loaded=peer.list("",0);}
    final List<ExplorerSessions.Position> stack=saved;final PeerClient.Page p=loaded;
    main.post(()->{if(current(g)){sessions.put(peer,existing.name);connected=true;folders.clear();for(ExplorerSessions.Position pos:stack)folders.addLast(new Frame(pos.id,pos.page));render(p);}});}
   catch(PeerClient.AuthExpired expired){main.post(()->{if(current(g)){sessions.remove(peer.host());pairing("서버 연결이 만료되어 새 코드가 필요합니다.");}});}
   catch(Exception e){main.post(()->{if(current(g)){pairing("저장된 연결을 확인하지 못했습니다. "+(e.getMessage()==null?"네트워크를 확인하세요.":e.getMessage()));Button retry=button("저장된 연결 다시 시도",false);add(body,retry,10);retry.setOnClickListener(v->{if(!busy)restore(existing);});}});}
  },"LANBridge-resume-peer").start();
 }
 private void pairing(String message){
  connected=false;media=false;folders.clear();body.removeAllViews();title.setText("기기 연결");subtitle.setText(peer.host()+" · 로컬 연결");setBusy(false,message);
  LinearLayout card=column();card.setPadding(dp(20),dp(20),dp(20),dp(20));card.setBackground(shape(panel,18));
  add(card,text("공유 기기의 연결 코드",22,ink,true),0);
  add(card,text("공유 중인 기기에 표시된 8자리 숫자를 입력하세요.",14,muted,false),10);
  EditText pin=new EditText(this);pin.setTextColor(ink);pin.setHintTextColor(muted);pin.setTextSize(25);pin.setSingleLine(true);pin.setHint("00000000");pin.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);pin.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8)});add(card,pin,12);
  Button connect=button("연결",true);add(card,connect,14);body.addView(card,new LinearLayout.LayoutParams(-1,-2));
  connect.setOnClickListener(v->{String value=pin.getText().toString().trim();if(!value.matches("[0-9]{8}")){pin.setError("8자리 숫자를 입력하세요.");return;}
   if(busy)return;connect.setEnabled(false);setBusy(true,"연결 중…");int g=++generation;
   new Thread(()->{try{peer.login(value);PeerClient.Page p=peer.list("",0);main.post(()->{if(!current(g))return;sessions.put(peer,peerName);connected=true;folders.push(new Frame("",0));render(p);});}
     catch(Exception e){main.post(()->{if(current(g)){connect.setEnabled(true);setBusy(false,e.getMessage()==null?"연결 실패":e.getMessage());}});}},"LANBridge-pair").start();
  });
 }
 private boolean current(int g){return !isFinishing()&&!isDestroyed()&&g==generation;}
 private void fetch(){
  if(folders.isEmpty()){pairing("");return;}
  Frame frame=folders.peek();stopMedia();media=false;setBusy(true,"폴더 읽는 중…");int g=++generation;
  new Thread(()->{try{PeerClient.Page page=peer.list(frame.id,frame.page);main.post(()->{if(current(g))render(page);});}
   catch(PeerClient.AuthExpired expired){main.post(()->{if(current(g)){sessions.remove(peer.host());pairing("서버 연결이 만료되었습니다. 새 코드를 입력하세요.");}});}
   catch(Exception e){main.post(()->{if(!current(g))return;setBusy(false,e.getMessage()==null?"폴더 읽기 실패":e.getMessage());});}},"LANBridge-list").start();
 }
 private String size(long n){if(n<0)return "";if(n<1024)return n+" B";if(n<1024L*1024)return String.format(Locale.ROOT,"%.1f KB",n/1024.0);if(n<1024L*1024*1024)return String.format(Locale.ROOT,"%.1f MB",n/(1024.0*1024));return String.format(Locale.ROOT,"%.1f GB",n/(1024.0*1024*1024));}
 private void render(PeerClient.Page page){
  connected=true;media=false;body.removeAllViews();title.setText(page.name);subtitle.setText(peer.host()+" · "+page.total+"개 항목");setBusy(false,"");
  if(!folders.isEmpty())folders.peek().page=page.page;
  List<ExplorerSessions.Position> path=new ArrayList<>();for(Frame f:folders)path.add(new ExplorerSessions.Position(f.id,f.page));ExplorerSessions.save(peer.host(),peer.sessionCookie(),path);
  LinearLayout actions=new LinearLayout(this);Button home=button("홈",false),refresh=button("새로고침",false);
  actions.addView(home,new LinearLayout.LayoutParams(0,dp(44),1));LinearLayout.LayoutParams rg=new LinearLayout.LayoutParams(0,dp(44),1);rg.leftMargin=dp(8);actions.addView(refresh,rg);add(body,actions,2);
  home.setOnClickListener(v->{if(busy)return;folders.clear();folders.push(new Frame("",0));fetch();});refresh.setOnClickListener(v->{if(!busy)fetch();});
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout list=column();scroll.addView(list);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,0,1);q.topMargin=dp(10);body.addView(scroll,q);
  if(page.items.isEmpty())add(list,text("이 폴더가 비어 있습니다.",16,muted,false),20);
  for(PeerClient.Item item:page.items){
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(10),dp(12),dp(10));row.setBackground(shape(panel,12));
   TextView icon=text(item.directory?"▣":item.mime.startsWith("video")?"▶":item.mime.startsWith("image")?"▧":item.mime.startsWith("audio")?"♪":"▤",24,accent,true);row.addView(icon,new LinearLayout.LayoutParams(dp(36),-2));
   LinearLayout labels=column();row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));TextView name=text(item.name,16,ink,true);name.setMaxLines(2);add(labels,name,0);add(labels,text(item.directory?"폴더":size(item.size),12,muted,false),3);
   if(item.directory){TextView arrow=text("›",24,muted,false);row.addView(arrow);row.setOnClickListener(v->{if(!busy){folders.push(new Frame(item.id,0));fetch();}});}
   else{Button dl=button("↓",false);row.addView(dl,new LinearLayout.LayoutParams(dp(46),dp(42)));dl.setContentDescription(item.name+" 저장");dl.setOnClickListener(v->save(item));row.setOnClickListener(v->{if(!busy)openExternal(item,false);});row.setOnLongClickListener(v->{if(!busy)fileActions(item);return true;});}
   add(list,row,6);
  }
  if(page.pages>1){LinearLayout pagination=new LinearLayout(this);Button prev=button("이전",false),next=button("다음",false);prev.setEnabled(page.page>0);next.setEnabled(page.page+1<page.pages);pagination.addView(prev,new LinearLayout.LayoutParams(0,dp(44),1));TextView number=text((page.page+1)+" / "+page.pages,14,muted,true);number.setGravity(Gravity.CENTER);pagination.addView(number,new LinearLayout.LayoutParams(0,dp(44),1));pagination.addView(next,new LinearLayout.LayoutParams(0,dp(44),1));add(body,pagination,8);prev.setOnClickListener(v->{if(!busy){folders.peek().page--;fetch();}});next.setOnClickListener(v->{if(!busy){folders.peek().page++;fetch();}});}
 }
 private String mime(PeerClient.Item item){
  String type=MimePolicy.type(item.name,item.mime);
  if(type.equals("application/octet-stream")){String guess=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(MimePolicy.extension(item.name));if(guess!=null&&guess.matches("[A-Za-z0-9.+_-]+/[A-Za-z0-9.+_-]+"))type=guess;}
  return type;
 }
 private void fileActions(PeerClient.Item item){
  String[] names={"기본 앱에서 열기","호환 앱 선택","내장 미리보기","기기에 저장"};
  new AlertDialog.Builder(this).setTitle(item.name).setItems(names,(d,w)->{if(w==0)openExternal(item,false);else if(w==1)openExternal(item,true);else if(w==2)openItem(item);else save(item);}).setNegativeButton("취소",null).show();
 }
 private void fallback(PeerClient.Item item,String reason){
  new AlertDialog.Builder(this).setTitle(item.name).setMessage(reason).setNeutralButton("취소",null).setNegativeButton("내장 미리보기",(d,w)->openItem(item)).setPositiveButton("기기에 저장",(d,w)->save(item)).show();
 }
 private void openExternal(PeerClient.Item item,boolean chooser){
  if(busy)return;
  String mime=mime(item);
  if(MimePolicy.installable(item.name)||"application/vnd.android.package-archive".equals(mime)){
   new AlertDialog.Builder(this).setTitle(item.name).setMessage("원격 APK는 보안을 위해 바로 설치 앱으로 전달하지 않습니다. 기기에 저장한 뒤 직접 열 수 있습니다.").setNegativeButton("취소",null).setPositiveButton("저장",(d,w)->save(item)).show();return;
  }
  int g=++generation;setBusy(true,"호환 앱 열기 준비 중…");
  new Thread(()->{
   try{long length=peer.remoteLength(item);
    main.post(()->{
     if(!current(g))return;setBusy(false,"");Uri uri=RemoteFileProvider.issue(peer,item,length,mime);
     Intent view=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
     view.setClipData(ClipData.newRawUri(item.name,uri));
     try{startActivity(chooser?Intent.createChooser(view,"파일을 열 앱 선택"):view);}
     catch(ActivityNotFoundException e){fallback(item,"이 파일 형식과 호환되는 앱을 찾지 못했습니다.");}
     catch(SecurityException e){fallback(item,"선택한 앱에 파일 읽기 권한을 전달하지 못했습니다.");}
    });
   }catch(PeerClient.AuthExpired e){main.post(()->{if(current(g)){sessions.remove(peer.host());pairing("서버 연결이 만료되었습니다.");}});}
   catch(Exception e){main.post(()->{if(current(g)){setBusy(false,"");fallback(item,e.getMessage()==null?"원격 파일 열기 실패":e.getMessage());}});}
  },"LANBridge-open-remote").start();
 }
 private void openItem(PeerClient.Item item){
  if(item.mime.startsWith("video/")||item.mime.startsWith("audio/")){
   stopMedia();media=true;title.setText(item.name);subtitle.setText(size(item.size)+" · 스트리밍");body.removeAllViews();setBusy(false,"");
   FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(Color.BLACK);body.addView(frame,new LinearLayout.LayoutParams(-1,0,1));player=new VideoView(this);frame.addView(player,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));MediaController control=new MediaController(this);player.setMediaController(control);
   player.setOnErrorListener((p,a,b)->{setBusy(false,"이 코덱은 기기에서 재생하지 못했습니다. 저장 후 다른 플레이어를 사용할 수 있어요.");return true;});
   player.setOnPreparedListener(p->{status.setText("");player.start();});status.setText("영상 연결 중…");
   player.setVideoURI(Uri.parse(peer.fileUrl(item)),peer.mediaHeaders());addMediaActions(item);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  }else if(item.mime.startsWith("image/")){
   stopMedia();media=true;title.setText(item.name);subtitle.setText(size(item.size));body.removeAllViews();
   ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);body.addView(image,new LinearLayout.LayoutParams(-1,0,1));addMediaActions(item);setBusy(true,"이미지 읽는 중…");int g=++generation;
   new Thread(()->{try{byte[] b=peer.image(item);BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(b,0,b.length,o);o.inJustDecodeBounds=false;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>4096)o.inSampleSize*=2;Bitmap bitmap=BitmapFactory.decodeByteArray(b,0,b.length,o);if(bitmap==null)throw new IOException("이미지 형식을 열 수 없습니다.");main.post(()->{if(current(g)){image.setImageBitmap(bitmap);setBusy(false,"");}else bitmap.recycle();});}
    catch(Exception e){main.post(()->{if(current(g))setBusy(false,e.getMessage()==null?"이미지 읽기 실패":e.getMessage());});}},"LANBridge-image").start();
  }else{new AlertDialog.Builder(this).setTitle(item.name).setMessage("이 형식은 앱에서 직접 미리보기를 지원하지 않습니다. 기기에 저장할까요?").setNegativeButton("취소",null).setPositiveButton("저장",(d,w)->save(item)).show();}
 }
 private void addMediaActions(PeerClient.Item item){Button b=button("이 파일 기기에 저장",false);add(body,b,10);b.setOnClickListener(v->save(item));}
 private void save(PeerClient.Item item){
  if(busy){Toast.makeText(this,"현재 작업이 끝난 뒤 다시 시도하세요.",Toast.LENGTH_SHORT).show();return;}
  saveItem=item;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime(item)).putExtra(Intent.EXTRA_TITLE,item.name.replace('/','_').replace('\\','_'));startActivityForResult(i,45);
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);if(request!=45||result!=RESULT_OK||data==null||data.getData()==null||saveItem==null)return;
  Uri destination=data.getData();PeerClient.Item item=saveItem;saveItem=null;setBusy(true,"파일 전송 중…");int g=++generation;
  new Thread(()->{try(OutputStream out=getContentResolver().openOutputStream(destination,"w")){if(out==null)throw new IOException("저장 경로를 열 수 없습니다.");long n=peer.copy(item,out,Long.MAX_VALUE);main.post(()->{if(current(g))setBusy(false,"저장 완료 · "+size(n));});}
   catch(Exception e){main.post(()->{if(current(g))setBusy(false,e.getMessage()==null?"전송 실패":e.getMessage());});}},"LANBridge-download").start();
 }
 private void stopMedia(){if(player!=null){player.stopPlayback();player=null;}getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}
 private void goBack(){
  if(!connected){finish();return;}
  if(media){++generation;stopMedia();media=false;fetch();return;}
  if(folders.size()>1){++generation;folders.pop();fetch();return;}finish();
 }
 @Override public void onBackPressed(){goBack();}
 @Override protected void onPause(){if(player!=null&&player.isPlaying())player.pause();super.onPause();}
 @Override protected void onDestroy(){generation++;stopMedia();super.onDestroy();}
}
