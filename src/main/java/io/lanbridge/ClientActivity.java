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
 private final int ink=0xFF17253A,muted=0xFF607289,base=0xFFF4F7FB,panel=0xFFFFFFFF,accent=0xFF2861D9;
 private PeerClient peer;private PeerSessions sessions;private String peerName;
 private final ThumbnailLoader thumbnails=new ThumbnailLoader();
 private WorkspaceState ws;private PeerClient.Page last;private final Map<String,List<PeerClient.Item>> treeCache=new HashMap<>();private final Set<String> pendingTree=new HashSet<>();private LinearLayout treeRows;private boolean drawer=false;private int treeRevision;private Runnable searchDelay;
 private TextView title,subtitle,status;private LinearLayout body,header;private FrameLayout root;private ProgressBar progress;
 private VideoView player;private boolean media=false,busy=false,connected=false;
 private PeerClient.Item saveItem;private android.os.Handler main=new Handler(Looper.getMainLooper());private int generation;
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private LinearLayout column(){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);return p;}
 private TextView text(String s,int size,int color,boolean strong){
  TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(strong)t.setTypeface(null,1);return t;
 }
 private android.graphics.drawable.GradientDrawable shape(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private Button button(String s,boolean primary){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(14);UiChrome.button(b,primary?accent:Color.TRANSPARENT,primary?Color.WHITE:ink,10);b.setPadding(dp(12),0,dp(12),0);b.setMinimumHeight(dp(44));return b;}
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
  Button back=button("‹ 기기",false);top.addView(back,new LinearLayout.LayoutParams(dp(80),dp(44)));back.setOnClickListener(v->finish());
  LinearLayout center=column();center.setPadding(dp(12),0,dp(8),0);top.addView(center,new LinearLayout.LayoutParams(0,-2,1));
  title=text("LAN 저장소",20,ink,true);subtitle=text(peer.host()+" · 로컬 연결",12,muted,false);add(center,title,0);add(center,subtitle,2);
  Button exit=button("닫기",false);top.addView(exit,new LinearLayout.LayoutParams(dp(72),dp(44)));exit.setOnClickListener(v->finish());add(header,top,0);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setIndeterminate(true);progress.setVisibility(View.GONE);header.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
  status=text("",13,muted,false);add(header,status,5);
  body=column();body.setPadding(dp(16),0,dp(16),dp(12));layout.addView(body,new LinearLayout.LayoutParams(-1,0,1));
  pairing("");if(existing!=null)restore(existing);
 }
 private void setStatus(String s){status.setText(s);status.setVisibility(s==null||s.isEmpty()?View.GONE:View.VISIBLE);}
 private void setBusy(boolean b,String s){busy=b;progress.setVisibility(b?View.VISIBLE:View.GONE);setStatus(s);}
 private void restore(PeerSessions.Session existing){
  peer.restoreSession(existing.cookie);setBusy(true,"저장된 연결로 접속 중…");int g=++generation;
  new Thread(()->{try{
    WorkspaceState saved=WorkspaceState.load(existing.host,existing.cookie);PeerClient.Page loaded;
    try{loaded=peer.list(saved.history.current(),saved.page,"all",saved.filter,saved.sort,saved.order);}
    catch(PeerClient.AuthExpired expired){throw expired;}
    catch(Exception unavailable){saved=WorkspaceState.load(existing.host,"");loaded=peer.list("",0);}
    final WorkspaceState restored=saved;final PeerClient.Page p=loaded;
    main.post(()->{if(current(g)){sessions.put(peer,existing.name);connected=true;ws=restored;render(p);}});}
   catch(PeerClient.AuthExpired expired){main.post(()->{if(current(g)){sessions.remove(peer.host());pairing("서버 연결이 만료되어 새 코드가 필요합니다.");}});}
   catch(Exception e){main.post(()->{if(current(g)){pairing("저장된 연결을 확인하지 못했습니다. "+(e.getMessage()==null?"네트워크를 확인하세요.":e.getMessage()));Button retry=button("저장된 연결 다시 시도",false);add(body,retry,10);retry.setOnClickListener(v->{if(!busy)restore(existing);});}});}
  },"LANBridge-resume-peer").start();
 }
 private void pairing(String message){
  thumbnails.reset();connected=false;media=false;ws=null;last=null;treeCache.clear();pendingTree.clear();treeRevision++;body.removeAllViews();title.setText("기기 연결");subtitle.setText(peer.host()+" · 로컬 연결");setBusy(false,message);
  LinearLayout card=column();card.setPadding(dp(20),dp(20),dp(20),dp(20));card.setBackground(shape(panel,18));
  add(card,text("공유 기기의 연결 코드",22,ink,true),0);
  add(card,text("공유 중인 기기에 표시된 8자리 숫자를 입력하세요.",14,muted,false),10);
  EditText pin=new EditText(this);pin.setTextColor(ink);pin.setHintTextColor(muted);pin.setTextSize(25);pin.setSingleLine(true);pin.setHint("00000000");pin.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);pin.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8)});UiChrome.input(pin,ink,muted);add(card,pin,12);
  Button connect=button("연결",true);add(card,connect,14);body.addView(card,new LinearLayout.LayoutParams(-1,-2));
  connect.setOnClickListener(v->{String value=pin.getText().toString().trim();if(!value.matches("[0-9]{8}")){pin.setError("8자리 숫자를 입력하세요.");return;}
   if(busy)return;connect.setEnabled(false);setBusy(true,"연결 중…");int g=++generation;
   new Thread(()->{try{peer.login(value);PeerClient.Page p=peer.list("",0);main.post(()->{if(!current(g))return;sessions.put(peer,peerName);connected=true;ws=WorkspaceState.load(peer.host(),peer.sessionCookie());render(p);});}
     catch(Exception e){main.post(()->{if(current(g)){connect.setEnabled(true);setBusy(false,e.getMessage()==null?"연결 실패":e.getMessage());}});}},"LANBridge-pair").start();
  });
 }
 private boolean current(int g){return !isFinishing()&&!isDestroyed()&&g==generation;}
 private void fetch(){if(ws!=null)load(NavigationHistory.Action.KEEP,ws.history.current(),ws.page,ws.filter);}
 private void navigate(NavigationHistory.Action a,String id){if(ws==null)return;if(searchDelay!=null)main.removeCallbacks(searchDelay);drawer=false;load(a,ws.history.target(a,id),0,"");}
 private void load(NavigationHistory.Action action,String id,int page,String filter){
  stopMedia();media=false;setBusy(true,"폴더 읽는 중…");int g=++generation;
  String sort=ws.sort,order=ws.order;
  new Thread(()->{try{PeerClient.Page result=peer.list(id,page,"all",filter,sort,order);main.post(()->{if(current(g)){ws.history.commit(action,id);ws.page=result.page;ws.filter=filter;render(result);}});}
   catch(PeerClient.AuthExpired expired){main.post(()->{if(current(g)){sessions.remove(peer.host());pairing("서버 연결이 만료되었습니다. 새 코드를 입력하세요.");}});}
   catch(Exception e){main.post(()->{if(current(g))setBusy(false,(e.getMessage()==null?"폴더 읽기 실패":e.getMessage())+" · 새로고침으로 다시 시도");});}},"LANE-list").start();
 }
 private String size(long n){if(n<0)return "";if(n<1024)return n+" B";if(n<1024L*1024)return String.format(Locale.ROOT,"%.1f KB",n/1024.0);if(n<1024L*1024*1024)return String.format(Locale.ROOT,"%.1f MB",n/(1024.0*1024));return String.format(Locale.ROOT,"%.1f GB",n/(1024.0*1024*1024));}
 private Button tool(LinearLayout row,String glyph,String label,Runnable action,boolean enabled){
  Button b=button(glyph,false);b.setTextSize(18);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(0,0,0,0);b.setContentDescription(label);b.setEnabled(enabled);
  LinearLayout.LayoutParams lp=(wide()?new LinearLayout.LayoutParams(dp(44),dp(44)):new LinearLayout.LayoutParams(0,dp(44),1));row.addView(b,lp);b.setOnClickListener(v->action.run());return b;
 }
 private boolean wide(){return getResources().getConfiguration().screenWidthDp>=700;}
 private void render(PeerClient.Page page){
  thumbnails.cancelPending();boolean changed=last==null||!page.id.equals(last.id);last=page;connected=true;media=false;body.removeAllViews();title.setText(peerName);subtitle.setText("● 연결됨 · "+peer.host());setBusy(false,"");
  ws.page=page.page;if(changed)for(PeerClient.Crumb c:page.ancestors)ws.expanded.add(c.id);WorkspaceState.save(peer.host(),peer.sessionCookie(),ws);
  LinearLayout tools=new LinearLayout(this);tools.setBackground(shape(UiChrome.SOFT,10));tools.setPadding(dp(3),0,dp(3),0);
  Button treeTool=tool(tools,"☰","폴더 트리",()->{if(wide())ws.tree=!ws.tree;else drawer=!drawer;render(last);},true);if(wide()?ws.tree:drawer)UiChrome.button(treeTool,UiChrome.SELECTED,accent,8);
  tool(tools,"⌂","홈",()->navigate(NavigationHistory.Action.NEW,""),!ws.history.current().isEmpty());
  tool(tools,"‹","이전 폴더",()->navigate(NavigationHistory.Action.BACK,null),ws.history.canBack());
  tool(tools,"›","다음 폴더",()->navigate(NavigationHistory.Action.FORWARD,null),ws.history.canForward());
  tool(tools,"↑","상위 폴더",()->navigate(NavigationHistory.Action.NEW,page.parent),page.parent!=null);
  tool(tools,"↻","새로고침",()->{treeCache.clear();pendingTree.clear();treeRevision++;thumbnails.reset();fetch();},true);
  LinearLayout navigationRow=null;
  if(wide()){navigationRow=new LinearLayout(this);navigationRow.setGravity(Gravity.CENTER_VERTICAL);navigationRow.addView(tools,new LinearLayout.LayoutParams(-2,dp(44)));}
  else add(body,tools,2);
  HorizontalScrollView crumbs=new HorizontalScrollView(this);crumbs.setHorizontalScrollBarEnabled(false);crumbs.setBackground(shape(panel,10));LinearLayout path=new LinearLayout(this);path.setGravity(Gravity.CENTER_VERTICAL);path.setPadding(dp(5),0,dp(5),0);crumbs.addView(path);
  for(int i=0;i<page.ancestors.size();i++){PeerClient.Crumb c=page.ancestors.get(i);Button b=button(c.name,false);b.setTextSize(13);b.setMinimumHeight(0);b.setPadding(dp(7),0,dp(7),0);UiChrome.button(b,Color.TRANSPARENT,i+1==page.ancestors.size()?ink:muted,8);b.setTypeface(null,i+1==page.ancestors.size()?1:0);path.addView(b,new LinearLayout.LayoutParams(-2,dp(42)));b.setOnClickListener(v->navigate(NavigationHistory.Action.NEW,c.id));if(i+1<page.ancestors.size()){TextView sep=text(" / ",15,muted,false);sep.setGravity(Gravity.CENTER);path.addView(sep);}}
  if(page.ancestors.isEmpty())path.addView(text(page.name,15,ink,true));
  if(navigationRow!=null){LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,dp(44),1);cp.leftMargin=dp(8);navigationRow.addView(crumbs,cp);add(body,navigationRow,2);}else add(body,crumbs,3);
  crumbs.post(()->crumbs.fullScroll(View.FOCUS_RIGHT));
  LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER_VERTICAL);
  EditText search=new EditText(this);search.setTextSize(14);search.setSingleLine(true);search.setHint("이 폴더 검색");search.setText(ws.filter);search.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(128)});UiChrome.input(search,ink,muted);LinearLayout.LayoutParams searchParams=new LinearLayout.LayoutParams(0,dp(48),1);searchParams.rightMargin=dp(4);controls.addView(search,searchParams);
  Button sort=button("정렬",false);controls.addView(sort,new LinearLayout.LayoutParams(dp(63),dp(44)));sort.setOnClickListener(v->{String[] labels={"이름 ↑","이름 ↓","날짜 ↑","날짜 ↓","크기 ↑","크기 ↓","종류 ↑","종류 ↓"};String[] keys={"name","modified","size","type"};new AlertDialog.Builder(this).setTitle("정렬 (폴더 우선)").setItems(labels,(d,i)->{ws.sort=keys[i/2];ws.order=i%2==0?"asc":"desc";load(NavigationHistory.Action.KEEP,ws.history.current(),0,ws.filter);}).show();});
  Button grid=button(ws.grid?"목록":"격자",false);controls.addView(grid,new LinearLayout.LayoutParams(dp(63),dp(44)));grid.setOnClickListener(v->{ws.grid=!ws.grid;render(last);});
  if(wide()){LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(dp(Math.min(680,getResources().getConfiguration().screenWidthDp-32)),-2);cp.topMargin=dp(3);body.addView(controls,cp);}else add(body,controls,3);
  search.setOnEditorActionListener((v,i,event)->{String q=search.getText().toString();if(!q.equals(ws.filter))load(NavigationHistory.Action.KEEP,ws.history.current(),0,q);((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);return true;});
  search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
  search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){if(searchDelay!=null)main.removeCallbacks(searchDelay);String q=s.toString();String folder=ws.history.current();searchDelay=()->{if(connected&&ws.history.current().equals(folder)&&!q.equals(ws.filter))load(NavigationHistory.Action.KEEP,folder,0,q);};main.postDelayed(searchDelay,500);}public void afterTextChanged(android.text.Editable e){}});
  TextView info=text(page.name+" · "+page.total+"개 항목",14,muted,true);add(body,info,5);
  FrameLayout area=new FrameLayout(this);body.addView(area,new LinearLayout.LayoutParams(-1,0,1));LinearLayout split=new LinearLayout(this);area.addView(split,new FrameLayout.LayoutParams(-1,-1));treeRows=null;
  if(wide()&&ws.tree){ScrollView side=treeView();LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(dp(230),-1);l.rightMargin=dp(8);split.addView(side,l);}
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout list=column();scroll.addView(list);split.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
  if(page.items.isEmpty())add(list,text("이 폴더에 표시할 항목이 없습니다.",16,muted,false),20);
  List<ThumbnailLoader.Tile> previews=new ArrayList<>();
  LinearLayout gridRow=null;int columns=wide()?3:2;
  for(int i=0;i<page.items.size();i++){
   PeerClient.Item item=page.items.get(i);LinearLayout row=new LinearLayout(this);row.setOrientation(ws.grid?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(10),dp(12),dp(10));row.setBackground(shape(panel,10));
   ThumbnailLoader.Tile tile=new ThumbnailLoader.Tile(this,item,ws.grid);LinearLayout.LayoutParams previewParams=new LinearLayout.LayoutParams(ws.grid?-1:dp(56),dp(ws.grid?108:48));if(!ws.grid)previewParams.rightMargin=dp(10);else previewParams.bottomMargin=dp(8);row.addView(tile,previewParams);previews.add(tile);
   LinearLayout labels=column();row.addView(labels,ws.grid?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1));TextView name=text(item.name,15,ink,true);name.setMaxLines(2);add(labels,name,0);
   String date=item.modified>0?new java.text.SimpleDateFormat("yyyy.MM.dd",Locale.ROOT).format(new Date(item.modified)):"";
   add(labels,text(item.directory?"폴더"+(date.isEmpty()?"":" · "+date):size(item.size)+" · "+MimePolicy.extension(item.name)+(date.isEmpty()?"":" · "+date),12,muted,false),3);
   if(item.directory)row.setOnClickListener(v->navigate(NavigationHistory.Action.NEW,item.id));
   else{Button more=button("⋮",false);more.setContentDescription(item.name+" 작업");row.addView(more,ws.grid?new LinearLayout.LayoutParams(-1,dp(40)):new LinearLayout.LayoutParams(dp(44),dp(44)));more.setOnClickListener(v->fileActions(item));row.setOnClickListener(v->{if(!busy)openExternal(item,false);});row.setOnLongClickListener(v->{fileActions(item);return true;});}
   if(ws.grid){if(i%columns==0){gridRow=new LinearLayout(this);add(list,gridRow,6);}LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.rightMargin=dp(4);gridRow.addView(row,lp);if(i==page.items.size()-1)for(int j=i%columns+1;j<columns;j++)gridRow.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));}else add(list,row,6);
  }
  scroll.setOnScrollChangeListener((v,x,y,ox,oy)->thumbnails.visible(peer,previews));scroll.post(()->thumbnails.visible(peer,previews));
  if(!wide()&&drawer){View shade=new View(this);shade.setBackgroundColor(0x4517293F);area.addView(shade,new FrameLayout.LayoutParams(-1,-1));shade.setOnClickListener(v->{drawer=false;render(last);});ScrollView side=treeView();area.addView(side,new FrameLayout.LayoutParams(dp(Math.min(280,getResources().getConfiguration().screenWidthDp-50)),-1,Gravity.LEFT));}
  if(treeRows!=null)drawTree();
  if(page.pages>1){LinearLayout pagination=new LinearLayout(this);tool(pagination,"‹","이전 페이지",()->load(NavigationHistory.Action.KEEP,ws.history.current(),page.page-1,ws.filter),page.page>0);TextView number=text((page.page+1)+" / "+page.pages,14,muted,true);number.setGravity(Gravity.CENTER);pagination.addView(number,new LinearLayout.LayoutParams(0,dp(44),1));tool(pagination,"›","다음 페이지",()->load(NavigationHistory.Action.KEEP,ws.history.current(),page.page+1,ws.filter),page.page+1<page.pages);add(body,pagination,8);}
 }
 private ScrollView treeView(){ScrollView v=new ScrollView(this);v.setBackground(shape(panel,10));treeRows=column();treeRows.setPadding(dp(8),dp(10),dp(8),dp(12));v.addView(treeRows);return v;}
 private void drawTree(){if(treeRows==null||ws==null)return;treeRows.removeAllViews();add(treeRows,text("폴더",13,muted,true),4);treeNode("","공용 저장소",0,new HashSet<>());}
 private void treeNode(String id,String name,int depth,Set<String> path){
  if(depth>24||!path.add(id))return;
  boolean selected=id.equals(ws.history.current());LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(Math.min(56,depth*12)),0,0,0);if(selected)r.setBackground(shape(UiChrome.SELECTED,8));
  Button toggle=button(ws.expanded.contains(id)?"▾":"▸",false);UiChrome.button(toggle,Color.TRANSPARENT,selected?accent:muted,8);toggle.setContentDescription(name+" 하위 폴더");toggle.setPadding(0,0,0,0);r.addView(toggle,new LinearLayout.LayoutParams(dp(40),dp(44)));
  TextView t=text(name,14,selected?accent:ink,selected);t.setMaxLines(2);t.setPadding(0,0,dp(5),0);t.setBackground(UiChrome.touch(this,Color.TRANSPARENT,8));r.addView(t,new LinearLayout.LayoutParams(0,dp(44),1));t.setGravity(Gravity.CENTER_VERTICAL);t.setOnClickListener(v->navigate(NavigationHistory.Action.NEW,id));toggle.setOnClickListener(v->{if(!ws.expanded.remove(id))ws.expanded.add(id);WorkspaceState.save(peer.host(),peer.sessionCookie(),ws);drawTree();});add(treeRows,r,1);
  if(ws.expanded.contains(id)){List<PeerClient.Item> children=treeCache.get(id);if(children==null){treeLoad(id);TextView loading=text("불러오는 중…",12,muted,false);loading.setPadding(dp(depth*12+24),0,0,0);add(treeRows,loading,2);}else for(PeerClient.Item c:children)treeNode(c.id,c.name,depth+1,new HashSet<>(path));}
 }
 private void treeLoad(String id){if(!pendingTree.add(id))return;int revision=treeRevision;
  new Thread(()->{try{List<PeerClient.Item> nodes=new ArrayList<>();int n=0;PeerClient.Page p;do{p=peer.list(id,n++,"dirs","","name","asc");nodes.addAll(p.items);}while(n<p.pages&&n<100);main.post(()->{if(revision!=treeRevision||!connected||isDestroyed())return;pendingTree.remove(id);treeCache.put(id,nodes);drawTree();});}
   catch(Exception e){main.post(()->{if(revision==treeRevision){pendingTree.remove(id);treeCache.put(id,Collections.emptyList());setStatus("일부 폴더 트리를 읽지 못했습니다. 새로고침하세요.");drawTree();}});}},"LANE-tree").start();
 }
 @Override public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(connected&&!media&&last!=null)render(last);}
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
   player.setOnPreparedListener(p->{setStatus("");player.start();});setStatus("영상 연결 중…");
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
  if(drawer){drawer=false;render(last);return;}if(ws!=null&&ws.history.canBack()){navigate(NavigationHistory.Action.BACK,null);return;}finish();
 }
 @Override public void onBackPressed(){goBack();}
 @Override protected void onPause(){if(player!=null&&player.isPlaying())player.pause();super.onPause();}
 @Override protected void onDestroy(){generation++;thumbnails.close();stopMedia();super.onDestroy();}
}
