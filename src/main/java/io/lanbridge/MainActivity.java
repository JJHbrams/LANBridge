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
 private final int ink=0xFFE9F3F2,muted=0xFF91A8AB,water=0xFF0B1619,panel=0xFF14262A,accent=0xFF49C5A5;
 private Uri folder;
 private TextView selected,status,address,code,permission,discoveryStatus;
 private Button start,stop,choose,refresh,copy,clientTab,shareTab,grant,settingsTab,checkUpdate,installUpdate,saveToken,removeToken;
 private RadioButton all,one;
 private Spinner network;
 private LinearLayout sharePanel,clientPanel,peers,settingsPanel,connectedRows;
 private EditText manualIp;
 private List<Networks.Address> networks=new ArrayList<>();
 private Discovery discovery;private PeerSessions peerSessions;
 private TokenVault vault;private Updater updater;private Updater.Release available;private TextView updateStatus,tokenStatus;
 private boolean updateBusy=false,settings=false;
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
 private android.graphics.drawable.GradientDrawable bg(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private Button button(String text){Button b=new Button(this);b.setAllCaps(false);b.setText(text);b.setTextSize(14);b.setTextColor(ink);b.setBackground(bg(0xFF223A3E,12));b.setPadding(dp(12),dp(10),dp(12),dp(10));return b;}
 private void primary(Button b){b.setBackground(bg(accent,12));b.setTextColor(water);}
 private void tabStyle(Button b,boolean selected){b.setBackground(bg(selected?accent:panel,12));b.setTextColor(selected?water:ink);}
 private LinearLayout vertical(){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);return p;}
 private LinearLayout card(){
  LinearLayout p=vertical();p.setPadding(dp(16),dp(16),dp(16),dp(16));
  android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(panel);bg.setCornerRadius(dp(16));p.setBackground(bg);return p;
 }
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(water);getWindow().setNavigationBarColor(water);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(water);
  LinearLayout root=vertical();root.setPadding(dp(20),dp(16),dp(20),dp(22));
  root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(20)+i.left,dp(16)+i.top,dp(20)+i.right,dp(22)+i.bottom);return insets;});
  scroll.addView(root);setContentView(scroll);
  add(root,label("LAN Bridge",30,true),0);TextView caption=label("개인 네트워크 · 읽기 전용",15,false);caption.setTextColor(muted);add(root,caption,2);
  LinearLayout tabs=new LinearLayout(this);tabs.setOrientation(LinearLayout.HORIZONTAL);
  shareTab=button("공유");clientTab=button("접속");settingsTab=button("설정");
  tabs.addView(shareTab,new LinearLayout.LayoutParams(0,dp(48),1));LinearLayout.LayoutParams tabMiddle=new LinearLayout.LayoutParams(0,dp(48),1);tabMiddle.leftMargin=dp(6);tabMiddle.rightMargin=dp(6);tabs.addView(clientTab,tabMiddle);tabs.addView(settingsTab,new LinearLayout.LayoutParams(0,dp(48),1));add(root,tabs,12);
  sharePanel=vertical();add(root,sharePanel,6);clientPanel=vertical();add(root,clientPanel,6);settingsPanel=vertical();add(root,settingsPanel,6);
  // Always show the code above all settings while the server is running.
  LinearLayout s=card();add(sharePanel,s,6);add(s,label("내 기기 공유",22,true),0);
  status=label("서버 중지",15,true);add(s,status,6);
  code=label("—",34,true);code.setTextColor(accent);code.setTextIsSelectable(true);code.setLetterSpacing(.06f);add(s,code,4);
  address=label("",17,true);address.setTextIsSelectable(true);add(s,address,6);
  copy=button("접속 정보 복사");add(s,copy,6);copy.setOnClickListener(v->{
   ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("LAN Bridge",ShareService.url+"\n"+ShareService.code));Toast.makeText(this,"접속 정보를 복사했어요",Toast.LENGTH_SHORT).show();
  });
  stop=button("공유 중지");add(s,stop,6);stop.setOnClickListener(v->stopService(new Intent(this,ShareService.class)));
  start=button("내 저장소 공유 시작");primary(start);add(s,start,8);start.setOnClickListener(v->startSharing());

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
  LinearLayout n=card();add(sharePanel,n,12);add(n,label("공유 네트워크",18,true),0);
  network=new Spinner(this);add(n,network,8);refresh=button("주소 새로고침");add(n,refresh,4);refresh.setOnClickListener(v->refreshAddresses());
  
  TextView note=label("HTTP는 암호화되지 않습니다. 개인 Wi-Fi/핫스팟에서만 사용하고 공유를 마치면 중지하세요. Android/data·obb 및 시스템 데이터는 공유하지 않습니다.",13,false);note.setTextColor(muted);add(sharePanel,note,16);

  peerSessions=new PeerSessions(this);LinearLayout savedPeers=card();add(clientPanel,savedPeers,6);add(savedPeers,label("연결된 기기",20,true),0);
  add(savedPeers,label("파일 탐색을 닫아도 연결은 유지됩니다.",13,false),4);connectedRows=vertical();add(savedPeers,connectedRows,8);
  LinearLayout cc=card();add(clientPanel,cc,12);add(cc,label("새 서버 검색·연결",20,true),0);
  discoveryStatus=label("다른 기기에서 공유를 시작하세요.",14,false);add(cc,discoveryStatus,8);
  peers=vertical();add(cc,peers,8);Button scan=button("주변 서버 다시 검색");add(cc,scan,6);scan.setOnClickListener(v->discovery.start());
  LinearLayout mc=card();add(clientPanel,mc,12);add(mc,label("IP 주소 직접 입력",18,true),0);
  manualIp=new EditText(this);manualIp.setSingleLine(true);manualIp.setHint("예: 192.168.0.12");manualIp.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);add(mc,manualIp,8);
  Button connect=button("접속");primary(connect);add(mc,connect,6);connect.setOnClickListener(v->{
   String value=manualIp.getText().toString().trim();if(value.startsWith("http://"))value=value.substring(7);if(value.endsWith("/"))value=value.substring(0,value.length()-1);if(value.endsWith(":8765"))value=value.substring(0,value.length()-5);
   InetAddress ip=Discovery.parseIpv4(value);if(!Discovery.local(ip)){Toast.makeText(this,"같은 네트워크의 올바른 IPv4 주소를 입력하세요.",Toast.LENGTH_LONG).show();return;}
   openLanPeer("http://"+ip.getHostAddress()+":8765/");
  });
  TextView help=label("검색한 기기를 선택하면 앱 안에서 파일 탐색 화면이 열립니다. 공유 기기 화면에 표시된 연결 코드를 입력하세요. 일부 핫스팟에서는 자동 검색이 차단될 수 있으니 직접 IP 접속을 사용하세요.",14,false);help.setTextColor(muted);add(clientPanel,help,14);
  discovery=new Discovery(this,(results,message)->{
   discoveryStatus.setText(results.isEmpty()?message+" (IP 직접 접속 가능)":results.size()+"개 서버 발견 · 선택하여 접속");peers.removeAllViews();
   for(Discovery.Peer p:results){Button bt=button(p.toString());add(peers,bt,4);bt.setOnClickListener(v->openLanPeer(p.url(),p.name));}
  });
  vault=new TokenVault(this);updater=new Updater(this);
  LinearLayout settingsCard=card();add(settingsPanel,settingsCard,6);add(settingsCard,label("앱 정보 및 업데이트",20,true),0);
  String version="";try{version=updater.currentVersion();}catch(Exception ignored){}
  add(settingsCard,label("현재 버전: "+version,16,true),8);
  updateStatus=label("원할 때 업데이트를 확인할 수 있어요.",14,false);add(settingsCard,updateStatus,8);
  checkUpdate=button("최신 버전 확인");add(settingsCard,checkUpdate,8);checkUpdate.setOnClickListener(v->checkLatest());
  installUpdate=button("최신 APK 다운로드 및 설치");add(settingsCard,installUpdate,4);installUpdate.setOnClickListener(v->downloadLatest());
  Button releases=button("GitHub 릴리스 열기 (브라우저)");add(settingsCard,releases,4);releases.setOnClickListener(v->openPeer(UpdatePolicy.RELEASES));
  LinearLayout auth=card();add(settingsPanel,auth,12);add(auth,label("비공개 저장소 접속",18,true),0);
  tokenStatus=label("",14,false);add(auth,tokenStatus,8);
  saveToken=button("읽기 전용 GitHub 토큰 등록");add(auth,saveToken,5);saveToken.setOnClickListener(v->tokenDialog());
  removeToken=button("등록 토큰 삭제");add(auth,removeToken,4);removeToken.setOnClickListener(v->{try{vault.clear();available=null;updateStatus.setText("토큰을 삭제했습니다.");}catch(Exception e){updateStatus.setText("토큰 삭제 실패");}renderUpdate();});
  Button createToken=button("GitHub fine-grained 토큰 설정 열기");add(auth,createToken,4);createToken.setOnClickListener(v->openPeer("https://github.com/settings/personal-access-tokens/new"));
  TextView privacy=label("비공개 LANBridge 저장소만 선택하고 Repository permissions > Contents: Read-only로 설정하세요. 토큰은 이 기기의 Android Keystore로 암호화 저장하며 수동 업데이트 확인/설치 시 GitHub API에만 전달합니다. 자동 검사 및 외부 서버는 없습니다.",14,false);privacy.setTextColor(muted);add(auth,privacy,10);
  shareTab.setOnClickListener(v->switchScreen(0));clientTab.setOnClickListener(v->switchScreen(1));settingsTab.setOnClickListener(v->switchScreen(2));
  String saved=getPreferences(MODE_PRIVATE).getString("folder",null);
  if(saved!=null)folder=Uri.parse(saved);showFolder();switchScreen(0);refreshAddresses();renderUpdate();
 }
 private void switchScreen(int screen){
  client=screen==1;settings=screen==2;sharePanel.setVisibility(screen==0?View.VISIBLE:View.GONE);clientPanel.setVisibility(client?View.VISIBLE:View.GONE);settingsPanel.setVisibility(settings?View.VISIBLE:View.GONE);
  tabStyle(shareTab,screen==0);tabStyle(clientTab,client);tabStyle(settingsTab,settings);
  if(discovery!=null&&resumed){if(client)discovery.start();else discovery.stop();}
  if(settings)renderUpdate();if(client)renderConnected();
 }
 private void openLanPeer(String url){openLanPeer(url,null);}
 private void openLanPeer(String url,String name){startActivity(new Intent(this,ClientActivity.class).putExtra("url",url).putExtra("name",name));}
 private void renderConnected(){
  if(peerSessions==null||connectedRows==null)return;connectedRows.removeAllViews();
  List<PeerSessions.Session> peers=peerSessions.all();
  if(peers.isEmpty()){add(connectedRows,label("연결된 기기가 없습니다. 아래에서 새 기기를 연결하세요.",14,false),4);return;}
  for(PeerSessions.Session p:peers){
   LinearLayout row=vertical();row.setPadding(dp(12),dp(10),dp(12),dp(10));row.setBackground(bg(0xFF223A3E,12));add(row,label(p.name,17,true),0);boolean local=Discovery.local(Discovery.parseIpv4(p.host));TextView detail=label(p.host+(local?" · 저장된 연결":" · 현재 다른 네트워크"),12,false);detail.setTextColor(muted);add(row,detail,3);
   LinearLayout buttons=new LinearLayout(this);Button browse=button("파일 탐색");primary(browse);Button remove=button("연결 해제");
   buttons.addView(browse,new LinearLayout.LayoutParams(0,dp(44),1));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);lp.leftMargin=dp(8);buttons.addView(remove,lp);add(row,buttons,8);
   browse.setEnabled(local);browse.setOnClickListener(v->openLanPeer(p.url(),p.name));
   remove.setOnClickListener(v->{peerSessions.remove(p.host);renderConnected();if(local)new Thread(()->{try{PeerClient client=new PeerClient(p.url());client.restoreSession(p.cookie);client.logout();}catch(Exception ignored){}}, "LANBridge-disconnect").start();});
   add(connectedRows,row,6);
  }
 }
 private void openPeer(String url){
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){Toast.makeText(this,"웹 브라우저가 없습니다.",Toast.LENGTH_SHORT).show();}
 }
 @Override protected void onResume(){super.onResume();resumed=true;refreshAddresses();ui.removeCallbacks(tick);ui.post(tick);if(client){discovery.start();renderConnected();}renderUpdate();}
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
 private void renderUpdate(){
  if(vault==null||tokenStatus==null)return;
  boolean saved=vault.has();
  tokenStatus.setText(saved?"읽기 전용 토큰 등록됨 (암호화 저장)":"등록된 토큰 없음 · 브라우저로도 다운로드 가능");
  checkUpdate.setEnabled(!updateBusy);installUpdate.setEnabled(!updateBusy&&available!=null);
  saveToken.setEnabled(!updateBusy);removeToken.setEnabled(!updateBusy&&saved);
 }
 private void tokenDialog(){
  final EditText input=new EditText(this);input.setSingleLine(true);input.setHint("github_pat_…");input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
  input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
  LinearLayout wrapper=vertical();wrapper.setPadding(dp(20),dp(4),dp(20),dp(4));add(wrapper,input,6);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Fine-grained 읽기 전용 토큰").setMessage("LANBridge만 선택하고 Contents: Read-only 권한으로 발급한 토큰을 입력하세요. 채팅이나 파일에 토큰을 공유하지 마세요.").setView(wrapper).setNegativeButton("취소",null).setPositiveButton("기기에 저장",null).create();
  dialog.show();dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   try{vault.save(input.getText().toString().trim());input.setText("");available=null;updateStatus.setText("토큰 등록 완료. 최신 버전 확인을 눌러주세요.");dialog.dismiss();renderUpdate();}
   catch(IllegalArgumentException e){input.setError("fine-grained 토큰(github_pat_…)을 입력하세요.");}
   catch(Exception e){input.setError("안전한 저장에 실패했습니다.");}
  });
 }
 private void checkLatest(){
  if(updateBusy)return;
  if(!vault.has()){new AlertDialog.Builder(this).setTitle("비공개 저장소 인증").setMessage("앱 내 확인은 읽기 전용 토큰이 필요합니다. 토큰이 없으면 브라우저에서 GitHub 릴리스 페이지를 확인할 수 있어요.").setNegativeButton("브라우저",(d,w)->openPeer(UpdatePolicy.RELEASES)).setPositiveButton("토큰 등록",(d,w)->tokenDialog()).show();return;}
  updateBusy=true;available=null;updateStatus.setText("GitHub에서 새 버전 확인 중…");renderUpdate();
  new Thread(()->{
   try{String token=vault.read();if(token==null)throw new java.io.IOException("토큰 없음");Updater.Release r=updater.check(token);runOnUiThread(()->{
    if(isDestroyed())return;available=r;updateBusy=false;updateStatus.setText(r==null?"다운로드 가능한 새 버전이 없습니다.":"새 버전 "+r.version+" · "+r.size+" bytes");renderUpdate();
   });}catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;updateBusy=false;updateStatus.setText(e instanceof java.io.IOException?e.getMessage():"업데이트 확인 실패. 토큰과 네트워크를 확인하세요.");renderUpdate();});}
  },"LANBridge-update-check").start();
 }
 private void downloadLatest(){
  if(available==null||updateBusy)return;
  if(!getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(this).setTitle("APK 설치 허용").setMessage("Android 설정에서 LAN Bridge의 알 수 없는 앱 설치를 직접 허용한 뒤 다시 설치 버튼을 눌러주세요. Android 설치 확인 화면은 생략되지 않습니다.").setNegativeButton("취소",null).setPositiveButton("설정 열기",(d,w)->startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())))).show();return;
  }
  final Updater.Release release=available;
  new AlertDialog.Builder(this).setTitle("버전 "+release.version+" 설치").setMessage("공식 비공개 릴리스 APK를 다운로드하고 크기, SHA-256, 패키지 이름, 기존 앱의 서명 인증서를 검증한 후 Android 설치 화면을 띄웁니다. 설치 시 파일 공유는 종료됩니다.").setNegativeButton("취소",null).setPositiveButton("다운로드",(d,w)->{
   updateBusy=true;updateStatus.setText("APK 다운로드 및 검증 중…");renderUpdate();
   new Thread(()->{
    try{String token=vault.read();if(token==null)throw new java.io.IOException("토큰 없음");updater.download(release,token);runOnUiThread(()->{
     if(isDestroyed())return;updateBusy=false;updateStatus.setText("APK 검증 완료. Android 설치 화면에서 확인하세요.");renderUpdate();
     stopService(new Intent(this,ShareService.class));
     Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(UpdateApkProvider.URI,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
     i.setClipData(ClipData.newRawUri("APK",UpdateApkProvider.URI));
     try{startActivity(i);}catch(ActivityNotFoundException e){updateStatus.setText("설치 프로그램을 열 수 없습니다. 브라우저에서 릴리스를 받으세요.");}
    });}catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;updateBusy=false;updateStatus.setText(e instanceof java.io.IOException?e.getMessage():"다운로드/서명 검증 실패. 설치하지 않았습니다.");renderUpdate();});}
   },"LANBridge-update-download").start();
  }).show();
 }
 private void renderState(){
  if(network==null||all==null||start==null)return;
  boolean active=ShareService.running,whole=all.isChecked();
  String pin=ShareService.code,link=ShareService.url;
  status.setText(active?"● "+ShareService.status:ShareService.status);address.setText(link.isEmpty()?"같은 Wi-Fi·핫스팟의 기기와 연결하세요.":link);code.setText(pin.isEmpty()?"—":pin);code.setVisibility(active?View.VISIBLE:View.GONE);
  if(showCode&&resumed&&!pin.isEmpty()&&!pin.equals(shown)){
   showCode=false;shown=pin;
   new AlertDialog.Builder(this).setTitle("공유 준비 완료").setMessage("다른 기기에서 이 8자리 코드를 입력하세요.\n\n"+pin+"\n\n"+link).setPositiveButton("확인",null).show();
  }
  selected.setVisibility(whole?View.GONE:View.VISIBLE);choose.setVisibility(whole?View.GONE:View.VISIBLE);
  permission.setVisibility(whole?View.VISIBLE:View.GONE);grant.setVisibility(whole&&!Environment.isExternalStorageManager()?View.VISIBLE:View.GONE);
  permission.setText(Environment.isExternalStorageManager()?"전체 공용 저장소 접근 권한 허용됨 · 읽기 전용 공유":"시작 시 Android의 모든 파일 접근 권한을 요청합니다.");
  start.setEnabled(!active&&(whole||folder!=null)&&!networks.isEmpty());start.setVisibility(active?View.GONE:View.VISIBLE);stop.setEnabled(active);stop.setVisibility(active?View.VISIBLE:View.GONE);copy.setVisibility(active?View.VISIBLE:View.GONE);all.setEnabled(!active);one.setEnabled(!active);grant.setEnabled(!active);choose.setEnabled(!active);refresh.setEnabled(!active);network.setEnabled(!active);copy.setEnabled(active&&!link.isEmpty()&&!pin.isEmpty());
 }
}
