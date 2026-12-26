package io.lanbridge;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.net.InetAddress;
import java.util.*;

public class MainActivity extends Activity {
 private final int ink=0xFF143F45,muted=0xFF4F7774,water=0xFFE8F3EF;
 private Uri folder;
 private TextView selected,status,address,code,permission,discoveryStatus;
 private Button start,stop,choose,refresh,copy,clientTab,shareTab,grant;
 private RadioButton all,one;
 private Spinner network;
 private LinearLayout sharePanel,clientPanel,peers;
 private EditText manualIp;
 private List<Networks.Address> networks=new ArrayList<>();
 private Discovery discovery;
 private boolean client=false,resumed=false,showCode=false;
 private String shown="";
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final Runnable tick=new Runnable(){public void run(){renderState();ui.postDelayed(this,500);}};
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private TextView label(String text,int size,boolean bold){
  TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(ink);if(bold)t.setTypeface(null,1);return t;
 }
 private void add(LinearLayout p,View v,int top){
  LinearLayout.LayoutParams x=new LinearLayout.LayoutParams(-1,-2);x.topMargin=dp(top);p.addView(v,x);
 }
 private Button button(String text){Button b=new Button(this);b.setAllCaps(false);b.setText(text);return b;}
 private LinearLayout vertical(){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);return p;}
 private LinearLayout card(){
  LinearLayout p=vertical();p.setPadding(dp(16),dp(16),dp(16),dp(16));
  android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(Color.WHITE);bg.setCornerRadius(dp(16));p.setBackground(bg);return p;
 }
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(water);getWindow().setNavigationBarColor(water);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(water);
  LinearLayout root=vertical();root.setPadding(dp(20),dp(16),dp(20),dp(22));
  root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(20)+i.left,dp(16)+i.top,dp(20)+i.right,dp(22)+i.bottom);return insets;});
  scroll.addView(root);setContentView(scroll);
  add(root,label("LAN Bridge",30,true),0);TextView caption=label("내 기기끼리, 인터넷 없이.",15,false);caption.setTextColor(muted);add(root,caption,2);
  LinearLayout tabs=new LinearLayout(this);tabs.setOrientation(LinearLayout.HORIZONTAL);
  shareTab=button("내 저장소 공유");clientTab=button("다른 기기 접속");
  tabs.addView(shareTab,new LinearLayout.LayoutParams(0,dp(56),1));tabs.addView(clientTab,new LinearLayout.LayoutParams(0,dp(56),1));add(root,tabs,12);
  sharePanel=vertical();add(root,sharePanel,6);clientPanel=vertical();add(root,clientPanel,6);
  // Always show the code above all settings while the server is running.
  LinearLayout s=card();add(sharePanel,s,6);add(s,label("다른 기기에서 입력할 연결 코드",18,true),0);
  status=label("서버 중지",15,true);add(s,status,6);
  code=label("—",31,true);code.setTextIsSelectable(true);code.setLetterSpacing(.06f);add(s,code,4);
  address=label("",17,true);address.setTextIsSelectable(true);add(s,address,6);
  copy=button("접속 정보 복사");add(s,copy,6);copy.setOnClickListener(v->{
   ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("LAN Bridge",ShareService.url+"\n"+ShareService.code));Toast.makeText(this,"접속 정보를 복사했어요",Toast.LENGTH_SHORT).show();
  });
  stop=button("공유 중지");add(s,stop,0);stop.setOnClickListener(v->stopService(new Intent(this,ShareService.class)));

  LinearLayout c=card();add(sharePanel,c,12);add(c,label("공유 범위",18,true),0);
  RadioGroup rg=new RadioGroup(this);rg.setOrientation(RadioGroup.VERTICAL);
  all=new RadioButton(this);one=new RadioButton(this);all.setId(View.generateViewId());one.setId(View.generateViewId());
  all.setText("전체 공용 저장소 (기본)");one.setText("지정한 폴더만");rg.addView(all);rg.addView(one);add(c,rg,4);
  selected=label("폴더를 선택하세요",15,false);add(c,selected,6);
  choose=button("폴더 선택");add(c,choose,4);choose.setOnClickListener(v->{
   Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);startActivityForResult(i,21);
  });
  permission=label("",14,false);permission.setTextColor(muted);add(c,permission,6);
  grant=button("전체 파일 접근 권한 설정");add(c,grant,4);grant.setOnClickListener(v->requestAllFiles());
  boolean preferAll=getPreferences(MODE_PRIVATE).getBoolean("all",true);rg.check(preferAll?all.getId():one.getId());
  rg.setOnCheckedChangeListener((group,id)->{getPreferences(MODE_PRIVATE).edit().putBoolean("all",id==all.getId()).apply();renderState();});
  LinearLayout n=card();add(sharePanel,n,12);add(n,label("네트워크 및 시작",18,true),0);
  network=new Spinner(this);add(n,network,8);refresh=button("주소 새로고침");add(n,refresh,4);refresh.setOnClickListener(v->refreshAddresses());
  start=button("읽기 전용 공유 시작");add(n,start,4);start.setOnClickListener(v->startSharing());
  TextView note=label("HTTP는 암호화되지 않습니다. 개인 Wi-Fi/핫스팟에서만 사용하고 공유를 마치면 중지하세요. Android/data·obb 및 시스템 데이터는 공유하지 않습니다.",13,false);note.setTextColor(muted);add(sharePanel,note,16);

  LinearLayout cc=card();add(clientPanel,cc,6);add(cc,label("주변 LAN Bridge 서버",20,true),0);
  discoveryStatus=label("다른 기기에서 공유를 시작하세요.",14,false);add(cc,discoveryStatus,8);
  peers=vertical();add(cc,peers,8);Button scan=button("주변 서버 다시 검색");add(cc,scan,6);scan.setOnClickListener(v->discovery.start());
  LinearLayout mc=card();add(clientPanel,mc,12);add(mc,label("IP 주소 직접 입력",18,true),0);
  manualIp=new EditText(this);manualIp.setSingleLine(true);manualIp.setHint("예: 192.168.0.12");manualIp.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);add(mc,manualIp,8);
  Button connect=button("접속");add(mc,connect,6);connect.setOnClickListener(v->{
   String value=manualIp.getText().toString().trim();if(value.startsWith("http://"))value=value.substring(7);if(value.endsWith("/"))value=value.substring(0,value.length()-1);if(value.endsWith(":8765"))value=value.substring(0,value.length()-5);
   InetAddress ip=Discovery.parseIpv4(value);if(!Discovery.local(ip)){Toast.makeText(this,"같은 네트워크의 올바른 IPv4 주소를 입력하세요.",Toast.LENGTH_LONG).show();return;}
   openPeer("http://"+ip.getHostAddress()+":8765/");
  });
  TextView help=label("검색한 기기를 선택하면 브라우저가 열립니다. 공유 기기 화면에 표시된 연결 코드를 입력하세요. 일부 핫스팟에서는 자동 검색이 차단될 수 있으니 직접 IP 접속을 사용하세요.",14,false);help.setTextColor(muted);add(clientPanel,help,14);
  discovery=new Discovery(this,(results,message)->{
   discoveryStatus.setText(results.isEmpty()?message+" (IP 직접 접속 가능)":results.size()+"개 서버 발견 · 선택하여 접속");peers.removeAllViews();
   for(Discovery.Peer p:results){Button bt=button(p.toString());add(peers,bt,4);bt.setOnClickListener(v->openPeer(p.url()));}
  });
  shareTab.setOnClickListener(v->switchScreen(false));clientTab.setOnClickListener(v->switchScreen(true));
  String saved=getPreferences(MODE_PRIVATE).getString("folder",null);
  if(saved!=null)folder=Uri.parse(saved);showFolder();switchScreen(false);refreshAddresses();
 }
 private void switchScreen(boolean b){
  client=b;sharePanel.setVisibility(b?View.GONE:View.VISIBLE);clientPanel.setVisibility(b?View.VISIBLE:View.GONE);
  shareTab.setEnabled(b);clientTab.setEnabled(!b);
  if(discovery!=null&&resumed){if(b)discovery.start();else discovery.stop();}
 }
 private void openPeer(String url){
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){Toast.makeText(this,"웹 브라우저가 없습니다.",Toast.LENGTH_SHORT).show();}
 }
 @Override protected void onResume(){super.onResume();resumed=true;refreshAddresses();ui.removeCallbacks(tick);ui.post(tick);if(client)discovery.start();}
 @Override protected void onPause(){resumed=false;ui.removeCallbacks(tick);if(discovery!=null)discovery.stop();super.onPause();}
 private void showFolder(){selected.setText(folder==null?"폴더를 선택하세요":DocumentsContract.getTreeDocumentId(folder));}
 private void requestAllFiles(){
  try{startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,Uri.parse("package:"+getPackageName())));}
  catch(ActivityNotFoundException e){startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));}
 }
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
  int pos=network.getSelectedItemPosition();if(pos<0||pos>=networks.size())return;
  if(all.isChecked()&&!Environment.isExternalStorageManager()){
   new AlertDialog.Builder(this).setTitle("전체 공용 저장소 공유").setMessage("내부 공유 저장소와 SD 카드의 접근 가능한 파일을 읽기 전용으로 보여주려면 모든 파일 접근 권한이 필요합니다. Android의 설정에서 직접 허용해야 합니다. 폴더 지정 모드는 이 권한을 요구하지 않습니다.").setNegativeButton("취소",null).setPositiveButton("설정 열기",(d,w)->requestAllFiles()).show();return;
  }
  if(one.isChecked()&&folder==null)return;
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
   if(!getPreferences(MODE_PRIVATE).getBoolean("askedNotification",false)){
    getPreferences(MODE_PRIVATE).edit().putBoolean("askedNotification",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},22);return;
   }
  }
  launchShare();
 }
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==22)launchShare();}
 private void launchShare(){
  int pos=network.getSelectedItemPosition();if(pos<0||pos>=networks.size()||(!all.isChecked()&&folder==null)||(all.isChecked()&&!Environment.isExternalStorageManager()))return;
  Intent i=new Intent(this,ShareService.class).putExtra("host",networks.get(pos).ip.getHostAddress());
  if(one.isChecked())i.putExtra("tree",folder.toString());
  showCode=true;startForegroundService(i);
 }
 private void renderState(){
  if(network==null||all==null||start==null)return;
  boolean active=ShareService.running,whole=all.isChecked();
  String pin=ShareService.code,link=ShareService.url;
  status.setText(ShareService.status);address.setText(link.isEmpty()?"공유 시작 후 주소가 표시됩니다.":link);code.setText(pin.isEmpty()?"—":pin);
  if(showCode&&resumed&&!pin.isEmpty()&&!pin.equals(shown)){
   showCode=false;shown=pin;
   new AlertDialog.Builder(this).setTitle("공유 준비 완료").setMessage("다른 기기에서 이 8자리 코드를 입력하세요.\n\n"+pin+"\n\n"+link).setPositiveButton("확인",null).show();
  }
  selected.setVisibility(whole?View.GONE:View.VISIBLE);choose.setVisibility(whole?View.GONE:View.VISIBLE);
  permission.setVisibility(whole?View.VISIBLE:View.GONE);grant.setVisibility(whole&&!Environment.isExternalStorageManager()?View.VISIBLE:View.GONE);
  permission.setText(Environment.isExternalStorageManager()?"전체 공용 저장소 접근 권한 허용됨 · 읽기 전용 공유":"시작 시 Android의 모든 파일 접근 권한을 요청합니다.");
  start.setEnabled(!active&&(whole||folder!=null)&&!networks.isEmpty());stop.setEnabled(active);all.setEnabled(!active);one.setEnabled(!active);grant.setEnabled(!active);choose.setEnabled(!active);refresh.setEnabled(!active);network.setEnabled(!active);copy.setEnabled(active&&!link.isEmpty()&&!pin.isEmpty());
 }
}
