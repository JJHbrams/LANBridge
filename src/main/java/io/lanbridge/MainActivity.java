package io.lanbridge;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
 private final int ink=0xFF143F45,muted=0xFF4F7774,water=0xFFE8F3EF;
 private Uri folder;
 private TextView selected,status,address,code;
 private Button start,stop,choose,refresh,copy;
 private Spinner network;
 private List<Networks.Address> networks=new ArrayList<>();
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final Runnable tick=new Runnable(){public void run(){renderState();ui.postDelayed(this,800);}};
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private TextView label(String text,int size,boolean bold){
  TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(ink);if(bold)t.setTypeface(null,1);return t;
 }
 private void add(LinearLayout p,View v,int top){
  LinearLayout.LayoutParams x=new LinearLayout.LayoutParams(-1,-2);x.topMargin=dp(top);p.addView(v,x);
 }
 private Button button(String text){Button b=new Button(this);b.setAllCaps(false);b.setText(text);return b;}
 private LinearLayout card(){
  LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(16),dp(16),dp(16),dp(16));
  android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(Color.WHITE);bg.setCornerRadius(dp(16));p.setBackground(bg);return p;
 }
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(water);getWindow().setNavigationBarColor(water);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(water);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(22),dp(20),dp(22));
  root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(20)+i.left,dp(22)+i.top,dp(20)+i.right,dp(22)+i.bottom);return insets;});
  scroll.addView(root);setContentView(scroll);
  add(root,label("LAN Bridge",32,true),0);TextView caption=label("내 기기끼리, 인터넷 없이.",16,false);caption.setTextColor(muted);add(root,caption,5);
  LinearLayout c=card();add(root,c,20);add(c,label("1  공유 폴더",19,true),0);
  selected=label("폴더를 선택하세요",15,false);add(c,selected,10);
  choose=button("내 기기 폴더 선택");add(c,choose,8);
  choose.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);startActivityForResult(i,21);});
  LinearLayout n=card();add(root,n,12);add(n,label("2  동일 로컬 네트워크",19,true),0);
  network=new Spinner(this);add(n,network,8);refresh=button("주소 새로고침");add(n,refresh,4);refresh.setOnClickListener(v->refreshAddresses());
  start=button("읽기 전용 공유 시작");add(n,start,8);start.setOnClickListener(v->startSharing());
  stop=button("공유 중지");add(n,stop,2);stop.setOnClickListener(v->stopService(new Intent(this,ShareService.class)));
  LinearLayout s=card();add(root,s,12);add(s,label("3  다른 기기에서 접속",19,true),0);
  status=label("서버 중지",15,true);add(s,status,8);
  address=label("",17,true);address.setTextIsSelectable(true);add(s,address,8);
  code=label("",15,false);code.setTextIsSelectable(true);add(s,code,8);
  copy=button("접속 정보 복사");add(s,copy,8);copy.setOnClickListener(v->{
   ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("LAN Bridge",ShareService.url+"\n"+ShareService.code));Toast.makeText(this,"복사했어요",Toast.LENGTH_SHORT).show();
  });
  TextView note=label("신뢰할 수 있는 Wi-Fi 또는 개인 핫스팟에서만 사용하세요. HTTP 연결은 암호화되지 않습니다. 공유를 마치면 중지하세요. 외부 서버, 광고, 분석 SDK 없음.",14,false);note.setTextColor(muted);add(root,note,16);
  String saved=getPreferences(MODE_PRIVATE).getString("folder",null);
  if(saved!=null)folder=Uri.parse(saved);showFolder();refreshAddresses();
 }
 @Override protected void onResume(){super.onResume();refreshAddresses();ui.post(tick);}
 @Override protected void onPause(){ui.removeCallbacks(tick);super.onPause();}
 private void showFolder(){selected.setText(folder==null?"폴더를 선택하세요":DocumentsContract.getTreeDocumentId(folder));}
 @Override protected void onActivityResult(int r,int result,Intent data){
  super.onActivityResult(r,result,data);if(r!=21||result!=RESULT_OK||data==null||data.getData()==null)return;
  Uri u=data.getData();
  if(!AndroidStore.AUTHORITY.equals(u.getAuthority())){new AlertDialog.Builder(this).setMessage("클라우드 저장소 대신 내부 저장소 또는 SD 카드의 로컬 폴더를 선택하세요.").setPositiveButton("확인",null).show();return;}
  try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);
   if(folder!=null&&!folder.equals(u))try{getContentResolver().releasePersistableUriPermission(folder,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(SecurityException ignored){}
   folder=u;getPreferences(MODE_PRIVATE).edit().putString("folder",u.toString()).apply();showFolder();renderState();
  }catch(SecurityException e){Toast.makeText(this,"폴더 접근 권한을 가져오지 못했어요.",Toast.LENGTH_LONG).show();}
 }
 private void refreshAddresses(){
  String old=null;int p=network.getSelectedItemPosition();if(p>=0&&p<networks.size())old=networks.get(p).ip.getHostAddress();
  networks=Networks.list();List<String> names=new ArrayList<>();int select=0;
  for(int i=0;i<networks.size();i++){Networks.Address a=networks.get(i);names.add(a.toString());if(a.ip.getHostAddress().equals(old))select=i;}
  if(names.isEmpty())names.add("Wi-Fi / 핫스팟 주소 없음");
  ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);network.setAdapter(adapter);network.setSelection(select);renderState();
 }
 private void startSharing(){
  int pos=network.getSelectedItemPosition();if(folder==null||pos<0||pos>=networks.size())return;
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
   // Notification permission is optional; Android still surfaces a foreground service in active apps.
   if(!getPreferences(MODE_PRIVATE).getBoolean("askedNotification",false)){
    getPreferences(MODE_PRIVATE).edit().putBoolean("askedNotification",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},22);return;
   }
  }
  launchShare();
 }
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==22)launchShare();}
 private void launchShare(){
  int pos=network.getSelectedItemPosition();if(folder==null||pos<0||pos>=networks.size())return;
  Intent i=new Intent(this,ShareService.class).putExtra("tree",folder.toString()).putExtra("host",networks.get(pos).ip.getHostAddress());startForegroundService(i);
 }
 private void renderState(){
  boolean active=ShareService.running;
  status.setText(ShareService.status);address.setText(ShareService.url);code.setText(ShareService.code.isEmpty()?"":"연결 코드: "+ShareService.code);
  start.setEnabled(!active&&folder!=null&&!networks.isEmpty());stop.setEnabled(active);choose.setEnabled(!active);refresh.setEnabled(!active);network.setEnabled(!active);copy.setEnabled(!ShareService.url.isEmpty());
 }
}
