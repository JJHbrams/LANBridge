'use strict';
(() => {
const $=id=>document.getElementById(id);
const ICONS={panel:'<rect x="3" y="4" width="18" height="16" rx="3"/><path d="M9 4v16"/>',home:'<path d="m3 11 9-8 9 8v8a2 2 0 0 1-2 2h-4v-6H9v6H5a2 2 0 0 1-2-2z"/>',back:'<path d="m15 5-7 7 7 7"/>',forward:'<path d="m9 5 7 7-7 7"/>',up:'<path d="M12 20V4m-7 7 7-7 7 7"/>',refresh:'<path d="M20 11a8 8 0 1 0-2 6m2-12v6h-6"/>',search:'<circle cx="10.5" cy="10.5" r="6.5"/><path d="m16 16 5 5"/>',list:'<path d="M8 6h13M8 12h13M8 18h13M3 6h.1M3 12h.1M3 18h.1"/>',grid:'<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',info:'<circle cx="12" cy="12" r="9"/><path d="M12 11v6m0-10h.1"/>',close:'<path d="m6 6 12 12M18 6 6 18"/>',folder:'<path d="M3 6h7l2 2h9v11H3z" fill="currentColor" stroke="none"/>',doc:'<path d="M6 3h8l4 4v14H6zm8 0v5h4M9 12h6M9 16h6"/>',video:'<rect x="3" y="4" width="18" height="16" rx="3"/><path d="m10 8 6 4-6 4z" fill="currentColor"/>',image:'<rect x="3" y="4" width="18" height="16" rx="3"/><circle cx="8" cy="9" r="1.5"/><path d="m5 17 5-5 4 4 2-2 4 3"/>',audio:'<path d="M9 18V6l10-2v12M9 18a3 3 0 1 1-3-3h3m10 1a3 3 0 1 1-3-3h3"/>',device:'<rect x="7" y="2" width="10" height="20" rx="3"/><path d="M10 18h4"/>',shield:'<path d="M12 3 4 6v7c0 4 8 8 8 8s8-4 8-8V6l-8-3zm-4 9 3 3 5-6"/>',chev:'<path d="m9 6 6 6-6 6"/>',down:'<path d="m6 9 6 6 6-6"/>',dots:'<circle cx="12" cy="5" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="12" cy="19" r="1"/>'};
function icon(n){return '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'+(ICONS[n]||ICONS.doc)+'</svg>'}
function e(s){return String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
document.querySelectorAll('[data-icon]').forEach(el=>el.innerHTML=icon(el.dataset.icon));
const mock=document.documentElement.dataset.mode==='mock';
let hist=['root'],cursor=0,folder=null,selected=null,page=0,mode='list',filter='',sort='name',order='asc',generation=0,treeGeneration=0,treeHidden=false,currentSection='files',detailsOpen=false,treeData=new Map(),expanded=new Set(['root']),currentDevice='demo-fold';
const memo=new Map(),treePending=new Set(),narrow=()=>innerWidth<=700;
const demo={
 'root':{name:'공용 저장소',parent:null,items:[['internal','내부 저장소','dir'],['sd','SD 카드','dir']]},
 'internal':{name:'내부 저장소',parent:'root',items:[['dcim','DCIM','dir'],['docs','Documents','dir'],['down','Download','dir'],['movies','Movies','dir'],['music','Music','dir'],['pics','Pictures','dir']]},
 'sd':{name:'SD 카드',parent:'root',items:[['sdmovies','Movies','dir']]},
 'dcim':{name:'DCIM',parent:'internal',items:[['camera','Camera','dir'],['screens','Screenshots','dir']]},
 'docs':{name:'Documents',parent:'internal',items:[['filepdf','Project notes.pdf','application/pdf',2471104],['filesheet','Budget.xlsx','application/octet-stream',22415]]},
 'down':{name:'Download',parent:'internal',items:[['filezip','Archive.zip','application/zip',460512]]},
 'movies':{name:'Movies',parent:'internal',items:[['capture','Captures','dir'],['travel','Travel','dir'],['movie1','Weekend film.mp4','video/mp4',1857421120],['movie2','Scenery.mkv','video/x-matroska',427182416],['poster','Poster.jpg','image/jpeg',2312468]]},
 'music':{name:'Music',parent:'internal',items:[['audio','Recording.m4a','audio/mp4',4124616]]},
 'pics':{name:'Pictures',parent:'internal',items:[['p1','Photo 01.jpg','image/jpeg',2010487],['p2','Photo 02.png','image/png',1209872]]},
 'camera':{name:'Camera',parent:'dcim',items:[['cam1','IMG_001.jpg','image/jpeg',4096123]]},
 'screens':{name:'Screenshots',parent:'dcim',items:[['screen1','Screenshot.png','image/png',812090]]},
 'capture':{name:'Captures',parent:'movies',items:[['clip','Screen recording.mp4','video/mp4',92100234]]},
 'travel':{name:'Travel',parent:'movies',items:[['trip','Trip clip.mp4','video/mp4',341231110]]},
 'sdmovies':{name:'Movies',parent:'sd',items:[]}};
function synthetic(id,p,kind,q,s,o){const x=demo[id];if(!x)throw Error('폴더를 찾을 수 없음');const ancestors=[];let at=id;while(at){ancestors.unshift({id:at,name:demo[at].name});at=demo[at].parent}let items=x.items.map((v,i)=>({id:v[0],name:v[1],dir:v[2]==='dir',mime:v[2],size:v[3]??-1,modified:Date.UTC(2026,11,20-i)}));items=items.filter(v=>(kind!=='dirs'||v.dir)&&(!q||v.name.toLowerCase().includes(q.toLowerCase())));items.sort((a,b)=>a.dir!==b.dir?(a.dir?-1:1):(o==='desc'?-1:1)*((s==='size'?a.size-b.size:s==='modified'?a.modified-b.modified:s==='type'?a.mime.localeCompare(b.mime):a.name.localeCompare(b.name))||a.name.localeCompare(b.name)));return{id,name:x.name,parent:x.parent,ancestors,total:items.length,page:p,pages:1,entries:items}}
async function get(id,p=0,kind='all',q='',s='name',o='asc'){
 if(mock){await new Promise(r=>setTimeout(r,85));return synthetic(id,p,kind,q,s,o)}
 const url='/api/list'+(id==='root'?'':'/'+encodeURIComponent(id))+'?'+new URLSearchParams({page:p,kind,q,sort:s,order:o});const response=await fetch(url,{cache:'no-store',credentials:'same-origin'});
 if(response.status===403){location.href='/';throw Error('인증이 만료되었습니다. 공유 기기의 코드로 다시 연결해 주세요.')}
 if(!response.ok)throw Error('폴더를 읽을 수 없습니다 ('+response.status+')');
 return await response.json();
}
function notify(message,visible=true){$('notice').textContent=message;$('notice').hidden=!visible}
function formatSize(n){if(n<0)return '—';if(n<1024)return n+' B';if(n<1024**2)return(n/1024).toFixed(1)+' KB';if(n<1024**3)return(n/1024**2).toFixed(1)+' MB';return(n/1024**3).toFixed(2)+' GB'}
function type(i){if(i.dir)return '폴더';const k=kind(i);if(k==='video')return '동영상';if(k==='image')return '이미지';if(k==='audio')return '오디오';const ext=i.name.split('.').pop();return ext!==i.name?ext.toUpperCase():'파일'}
const FORMAT_GROUPS={pdf:['pdf'],document:['doc','docx','hwp','hwpx','odt','rtf'],sheet:['xls','xlsx','ods','csv','tsv'],slides:['ppt','pptx','odp'],archive:['zip','7z','rar','tar','gz','bz2','xz','tgz'],app:['apk','apks','xapk','apkm','exe','msi','deb','rpm'],code:['java','kt','py','js','ts','tsx','jsx','cpp','c','h','hpp','cs','go','rs','sh','json','yaml','yml','xml','html','css','sql'],text:['txt','md','log','ini','cfg']};
const MEDIA_EXT={image:['jpg','jpeg','png','webp','gif','heic','heif','avif','bmp','tif','tiff'],video:['mp4','m4v','mkv','webm','mov','avi','3gp','ogv','mpeg','mpg','mts','m2ts'],audio:['mp3','m4a','wav','flac','ogg']};
function ext(i){const name=String(i.name??''),p=name.lastIndexOf('.');return p<0?'':name.slice(p+1).toLowerCase()}
function kind(i){
 if(i.dir)return'folder';
 const x=ext(i),mime=i.mime||'';
 for(const k of ['image','video','audio'])if(mime.startsWith(k+'/')||MEDIA_EXT[k].includes(x))return k;
 for(const [k,extensions] of Object.entries(FORMAT_GROUPS))if(extensions.includes(x))return k;
 if(mime==='application/pdf')return'pdf';if(mime.includes('spreadsheet')||mime==='application/vnd.ms-excel')return'sheet';
 if(mime.includes('presentation')||mime==='application/vnd.ms-powerpoint')return'slides';
 if(mime.includes('wordprocessing')||mime==='application/msword'||mime.includes('hancom'))return'document';
 return mime.startsWith('text/')?'text':'file';
}
function formatBadge(k,i){const x=ext(i).toUpperCase();return /^[A-Z0-9]{1,5}$/.test(x)?x:({pdf:'PDF',document:'DOC',sheet:'XLS',slides:'PPT',archive:'ZIP',app:'APP',code:'CODE',text:'TXT'}[k]||'FILE')}
function fileMark(i){
 const k=kind(i),media=['image','video','audio'].includes(k);
 return '<span class="file-icon '+k+(i.thumbnail&&!mock?' has-thumb':'')+'" aria-hidden="true">'+(media||k==='folder'?icon(k):'<svg viewBox="0 0 48 48" class="format-mark" aria-hidden="true"><path d="M12 7h15l10 10v19a4 4 0 0 1-4 4H16a4 4 0 0 1-4-4z" fill="#fff" stroke="currentColor" stroke-width="1.5"/><path d="M27 7v10h10" fill="none" stroke="currentColor" stroke-width="1.5"/><rect x="5" y="24" width="38" height="15" rx="3" fill="currentColor"/><text x="24" y="34.6" text-anchor="middle" font-size="'+(formatBadge(k,i).length>4?'8.3':'10')+'" font-weight="750" fill="#fff">'+e(formatBadge(k,i))+'</text></svg>')+'</span>';
}
let thumbObserver=null,thumbQueue=[],thumbRunning=0,thumbEpoch=0;
function beginThumbnails(){
 if(thumbObserver)thumbObserver.disconnect();thumbQueue=[];thumbEpoch++;
 if(mock)return;
 const observerEpoch=thumbEpoch;
 thumbObserver=new IntersectionObserver(entries=>{
  for(const entry of entries){if(!entry.isIntersecting)continue;thumbObserver.unobserve(entry.target);if(entry.target.isConnected)thumbQueue.push({mark:entry.target,epoch:observerEpoch,tries:0})}
  pumpThumbnails();
 },{root:$('files'),rootMargin:'40px'});
}
function pumpThumbnails(){
 while(thumbRunning<2&&thumbQueue.length){
  const job=thumbQueue.shift(),mark=job.mark;
  if(job.epoch!==thumbEpoch||!mark.isConnected)continue;
  const id=mark.dataset.thumbId;
  if(!/^[a-f0-9]{24}$/.test(id))continue;
  thumbRunning++;
  const img=new Image();img.alt='';img.decoding='async';
  img.onload=()=>{
   if(job.epoch===thumbEpoch&&mark.isConnected){
    mark.replaceChildren(img);
    mark.classList.add('thumbnail-ready');
    if(mark.classList.contains('video')){const play=document.createElement('span');play.className='video-indicator';play.textContent='▶';mark.append(play)}
   }
   thumbRunning--;pumpThumbnails();
  };
  img.onerror=()=>{thumbRunning--;if(job.tries<1&&job.epoch===thumbEpoch&&mark.isConnected){job.tries++;setTimeout(()=>{if(job.epoch===thumbEpoch&&mark.isConnected){thumbQueue.push(job);pumpThumbnails()}},700)}pumpThumbnails()};
  img.src='/api/thumbnail/'+id;
 }
}
function observeThumbnail(row,i){if(!i.thumbnail||mock||!['image','video'].includes(kind(i))||!thumbObserver)return;const mark=row.querySelector('.file-icon');mark.dataset.thumbId=i.id;thumbObserver.observe(mark)}
function date(n){return n>0?new Intl.DateTimeFormat('ko-KR',{year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date(n)):'—'}
function hideContext(){document.querySelector('.context')?.remove()}
function store(){memo.set(currentDevice,{hist:[...hist],cursor,expanded:new Set(expanded),page,mode,sort,order,filter});}
function syncToolbar(){
 $('back').disabled=cursor===0;$('forward').disabled=cursor===hist.length-1;$('up').disabled=!folder?.parent;$('home').disabled=folder?.id==='root';
 $('list-mode').classList.toggle('active',mode==='list');$('grid-mode').classList.toggle('active',mode==='grid');$('details-toggle').classList.toggle('active',detailsOpen);
}
function renderFolder(data){
 folder=data;page=data.page;selected=null;const parts=data.ancestors||[{id:'root',name:'저장소'}];parts.forEach(p=>expanded.add(p.id));
 $('folder-title').textContent=data.name;$('folder-count').textContent=data.total+'개 항목';$('foot-left').textContent=data.total+'개 항목 · '+data.name;$('device-name').textContent=mock?(currentDevice==='demo-fold'?'Galaxy Z Fold5':'Galaxy Tab S8 Ultra'):'공유 기기';
 $('breadcrumb').innerHTML=parts.map((p,i)=>(i?icon('chev'):'')+'<button data-node="'+e(p.id)+'">'+e(p.name)+'</button>').join('');
 $('breadcrumb').querySelectorAll('[data-node]').forEach(b=>b.onclick=()=>navigate(b.dataset.node,'push'));
 $('breadcrumb').scrollLeft=$('breadcrumb').scrollWidth;
 renderFiles(data.entries);renderPagination();syncToolbar();renderTree();renderDetails();store();
}
async function navigate(id,action='push',targetPage=0){
 hideContext();clearTimeout(debounce);const req=++generation;notify('폴더 불러오는 중…');$('foot-left').textContent='연결 중…';
 try{
  const nextFilter=(id===hist[cursor]||action==='refresh')?filter:'';const res=await get(id,targetPage,'all',nextFilter,sort,order);if(req!==generation)return;filter=nextFilter;$('filter').value=filter;
  if(action==='push'&&id!==hist[cursor]){hist=hist.slice(0,cursor+1);hist.push(id);cursor=hist.length-1}
  else if(action==='back')cursor--;else if(action==='forward')cursor++;
  else if(action==='reset'){hist=[id];cursor=0}
  notify('',false);renderFolder(res);
 }catch(err){if(req!==generation)return;notify(err.message);$('foot-left').textContent='다시 시도하려면 새로고침';}
}
async function populateTree(id){if(treeData.has(id)||treePending.has(id))return;treePending.add(id);const current=treeGeneration;try{let p=0,all=[],data;do{data=await get(id,p,'dirs');all.push(...data.entries);p++;}while(p<data.pages&&p<50);if(current!==treeGeneration)return;treeData.set(id,{name:data.name,entries:all});renderTree()}catch(err){if(current===treeGeneration)treeData.set(id,{entries:[],error:true});}finally{if(current===treeGeneration)treePending.delete(id);}}
function makeTree(id,name,level=0){const ancestors=new Set((folder?.ancestors||[]).map(a=>a.id));const open=expanded.has(id);const info=treeData.get(id);const row=document.createElement('div');row.className='tree-row'+(folder?.id===id?' selected':ancestors.has(id)?' ancestor':'');row.style.paddingLeft=(level*15)+'px';row.innerHTML='<button class="tree-toggle" aria-label="'+(open?'접기 ':'펼치기 ')+e(name)+'" aria-expanded="'+open+'">'+icon(open?'down':'chev')+'</button><button class="tree-name" data-tree-id="'+e(id)+'">'+icon('folder')+'<span>'+e(name)+'</span></button>';row.querySelector('.tree-toggle').onclick=()=>{open?expanded.delete(id):expanded.add(id);if(!open){if(treeData.get(id)?.error)treeData.delete(id);populateTree(id);}renderTree();store()};row.querySelector('.tree-name').onclick=()=>{navigate(id);if(narrow())closeTree()};const outer=document.createElement('div');outer.append(row);
 if(open){if(info){info.entries.forEach(item=>outer.append(makeTree(item.id,item.name,level+1)));if(info.error){const msg=document.createElement('div');msg.className='subtle';msg.textContent='다시 펼쳐 재시도';outer.append(msg)}}else{populateTree(id)}}return outer}
function renderTree(){const holder=$('tree');holder.replaceChildren(makeTree('root',folder?.ancestors?.[0]?.name||'공용 저장소'));}
function renderFiles(items){const el=$('files');el.className='files '+mode;$('table-head').hidden=mode==='grid';el.innerHTML='';beginThumbnails();
 if(!items.length){el.innerHTML='<div class="empty">'+(filter?'검색 결과가 없습니다.':'이 폴더가 비어 있습니다.')+'</div>';return}
 for(const item of items){const row=document.createElement('div');row.className='file-row';row.setAttribute('tabindex','0');row.dataset.id=item.id;const metadata=item.dir?'폴더':type(item)+' · '+formatSize(item.size);row.innerHTML='<div class="file-name">'+fileMark(item)+'<div class="mobile-name"><span class="name-text">'+e(item.name)+'</span><small class="mobile-meta">'+e(metadata)+'</small></div></div><span class="metadata">'+e(date(item.modified))+'</span><span class="metadata kind">'+e(type(item))+'</span><span class="metadata">'+e(formatSize(item.size))+'</span><button class="icon-btn dots" aria-label="'+e(item.name)+' 옵션" title="파일 옵션">'+icon('dots')+'</button>';row.onclick=()=>{if(item.dir){navigate(item.id)}else{selected=item;el.querySelectorAll('.file-row').forEach(r=>r.classList.toggle('selected',r===row));renderDetails();if(narrow())showFile(item);}};row.ondblclick=()=>{if(!item.dir)showFile(item)};row.onkeydown=event=>{if(event.key==='Enter'){event.preventDefault();item.dir?navigate(item.id):showFile(item)}};row.querySelector('.dots').onclick=event=>{event.stopPropagation();showContext(item,event.currentTarget)};el.append(row);observeThumbnail(row,item)}
}
function renderPagination(){const p=$('pagination');p.hidden=(folder?.pages||1)<=1;p.innerHTML='<button id="prev-page">이전</button><span>'+((folder?.page||0)+1)+' / '+(folder?.pages||1)+'</span><button id="next-page">다음</button>';$('prev-page').disabled=page<=0;$('next-page').disabled=page+1>=folder.pages;$('prev-page').onclick=()=>navigate(hist[cursor],'refresh',page-1);$('next-page').onclick=()=>navigate(hist[cursor],'refresh',page+1)}
function fileUrl(i,download=false){return(download?'/download/':'/file/')+encodeURIComponent(i.id)}
function downloadItem(i){if(mock){notify('시안: '+i.name+' 다운로드 대기열에 추가됨');return}location.href=fileUrl(i,true)}
function renderDetails(){const d=$('details');d.hidden=!detailsOpen; if(!detailsOpen)return;if(!selected){d.innerHTML='<h3>파일 정보</h3><p class="subtle">목록에서 파일을 선택하면 세부 정보가 표시됩니다.</p>';return}d.innerHTML=fileMark(selected)+'<h3>'+e(selected.name)+'</h3><dl><dt>형식</dt><dd>'+e(type(selected))+'</dd><dt>크기</dt><dd>'+formatSize(selected.size)+'</dd><dt>수정일</dt><dd>'+date(selected.modified)+'</dd></dl><button class="action primary" id="details-open">열기</button><button class="action" id="details-save">다운로드</button>';$('details-open').onclick=()=>showFile(selected);$('details-save').onclick=()=>downloadItem(selected)}
function showContext(item,target){hideContext();const box=document.createElement('div');box.className='context';box.innerHTML=item.dir?'<button data-act="open">폴더 열기</button>':'<button data-act="open">열기 / 미리보기</button><button data-act="download">다운로드</button><button data-act="details">상세 정보</button>';document.body.append(box);const r=target.getBoundingClientRect();box.style.left=Math.max(6,Math.min(r.left,innerWidth-box.offsetWidth-6))+'px';box.style.top=Math.max(6,Math.min(r.bottom,innerHeight-box.offsetHeight-6))+'px';box.querySelectorAll('button').forEach(b=>b.onclick=()=>{hideContext();if(b.dataset.act==='open')item.dir?navigate(item.id):showFile(item);if(b.dataset.act==='download')downloadItem(item);if(b.dataset.act==='details'){selected=item;detailsOpen=true;renderDetails();syncToolbar()}})}
function showFile(i){const m=$('modal-content');m.innerHTML='<h2>'+e(i.name)+'</h2><p class="subtle">'+e(type(i))+' · '+e(formatSize(i.size))+'</p>';if(mock){m.innerHTML+='<p class="notice">시안용 데이터입니다. 실제 앱에서는 Android 호환 앱 또는 브라우저 미리보기로 열립니다.</p>'}else if(i.mime?.startsWith('video'))m.innerHTML+='<video controls playsinline preload="metadata" src="'+fileUrl(i)+'"></video>';else if(i.mime?.startsWith('audio'))m.innerHTML+='<audio controls preload="metadata" src="'+fileUrl(i)+'"></audio>';else if(i.mime?.startsWith('image')&&/^(image\/(png|jpeg|gif|webp))$/.test(i.mime))m.innerHTML+='<img alt="이미지 미리보기" src="'+fileUrl(i)+'">';else m.innerHTML+='<p>이 파일 형식은 브라우저 직접 미리보기를 지원하지 않을 수 있습니다. 다운로드하여 PC 앱에서 열 수 있습니다.</p>';m.innerHTML+='<button class="action primary" id="modal-save">다운로드</button>';$('modal-save').onclick=()=>downloadItem(i);$('modal').hidden=false}
function closeModal(){ $('modal-content').replaceChildren();$('modal').hidden=true }
function closeTree(){if(narrow()){$('tree-panel').classList.remove('mobile-open');$('shade').hidden=true}else{$('tree-panel').classList.add('hidden');treeHidden=true}}
function toggleTree(){if(narrow()){const open=$('tree-panel').classList.toggle('mobile-open');$('shade').hidden=!open;if(open)renderTree()}else{$('tree-panel').classList.toggle('hidden');treeHidden=$('tree-panel').classList.contains('hidden');if(!treeHidden)renderTree()}}
function refresh(){treeGeneration++;treeData.clear();treePending.clear();navigate(hist[cursor],'refresh',page)}
function section(s){currentSection=s;document.querySelectorAll('.section').forEach(b=>b.classList.toggle('active',b.dataset.section===s));$('workspace').hidden=s!=='files';$('section-page').hidden=s==='files';closeModal();hideContext();if(s==='files'){if(folder)renderFolder(folder);return}
 const view=$('section-page');if(!mock){view.innerHTML='<h1>연결 설정</h1><div class="card"><h3>현재 공유 기기</h3><p>'+e(location.host)+' · 읽기 전용 · HTTP</p><p>신뢰하는 개인 Wi-Fi에서만 접속하세요. 다른 기기에 접속하려면 해당 기기의 주소를 새 탭에 입력합니다.</p><button class="action" id="disconnect">연결 해제</button></div><div class="card"><h3>LANE 업데이트</h3><p>Android 앱의 설정에서 업데이트를 확인하거나 공식 GitHub 릴리스를 열 수 있습니다.</p><a class="action" target="_blank" rel="noopener noreferrer" href="https://github.com/JJHbrams/LANBridge/releases">공식 릴리스</a></div>';$('disconnect').onclick=async()=>{try{const r=await fetch('/logout',{method:'POST',credentials:'same-origin'});if(!r.ok)throw Error('연결 해제에 실패했습니다.');location.href='/'}catch(err){$('disconnect').textContent=err.message}};return}if(s==='devices')view.innerHTML='<h1>기기</h1><div class="card"><h3>연결된 기기</h3><p>파일 탐색을 닫아도 연결은 유지됩니다.</p>'+[['demo-fold','Galaxy Z Fold5','192.168.0.12'],['demo-tab','Galaxy Tab S8 Ultra','192.168.0.18']].map(d=>'<div class="device-card"><span class="device-icon">'+icon('device')+'</span><div class="grow"><strong>'+d[1]+'</strong><p>'+d[2]+' · 연결됨</p></div><button class="action primary" data-peer="'+d[0]+'">파일 탐색</button><button class="action" data-unlink="'+d[0]+'">연결 해제</button></div>').join('')+'</div><div class="card"><h3>새 기기 연결</h3><p>자동 검색하거나 IP를 직접 입력합니다. 연결 승인과 파일 탐색은 독립적입니다.</p><button class="action primary" data-demo-action="scan">주변 기기 검색</button></div>';else if(s==='share')view.innerHTML='<h1>내 저장소 공유</h1><div class="card"><h3>공유 중</h3><div class="pin">2481 6037</div><p>192.168.0.12:8765 · 읽기 전용 · 공용 저장소 전체</p><button class="action" data-demo-action="stop">공유 중지</button></div><div class="card"><h3>공유 범위</h3><p>전체 공용 저장소 또는 선택한 폴더</p><label><input type="radio" checked name="scope"> 전체 공용 저장소</label><br><label><input type="radio" name="scope"> 지정 폴더</label></div>';else view.innerHTML='<h1>설정</h1><div class="card"><h3>앱 업데이트</h3><p>공개 GitHub 릴리스에서 토큰 없이 수동 확인합니다. 서명과 SHA-256 확인 후 설치합니다.</p><button class="action" data-demo-action="update">최신 버전 확인</button></div><div class="card"><h3>보안 및 연결</h3><p>원본 읽기 전용 · 신뢰하는 LAN에서 HTTP · 외부 서버 경유 없음</p></div>';
 view.querySelectorAll('[data-peer]').forEach(b=>b.onclick=()=>{store();currentDevice=b.dataset.peer;folder=null;treeGeneration++;treeData.clear();treePending.clear();const v=memo.get(currentDevice);hist=v?[...v.hist]:['root'];cursor=v?v.cursor:0;expanded=v?new Set(v.expanded):new Set(['root']);mode=v?v.mode:'list';filter=v?v.filter:'';sort=v?v.sort:'name';order=v?v.order:'asc';$('filter').value=filter;$('sort').value=sort+':'+order;section('files');navigate(hist[cursor],'refresh',v?v.page:0)});
 view.querySelectorAll('[data-unlink]').forEach(b=>b.onclick=()=>{memo.delete(b.dataset.unlink);b.textContent='연결 해제됨';b.disabled=true});
 view.querySelectorAll('[data-demo-action]').forEach(b=>b.onclick=()=>{if(mock){b.textContent=b.dataset.demoAction==='scan'?'검색 완료 · 2개 기기':b.dataset.demoAction==='stop'?'공유 중지됨':'시안 · 최신 버전 확인 완료';b.disabled=true;}else if(b.dataset.demoAction==='update'){window.open('https://github.com/JJHbrams/LANBridge/releases','_blank','noopener,noreferrer');}});
}
$('home').onclick=()=>navigate('root');$('back').onclick=()=>{if(cursor>0)navigate(hist[cursor-1],'back')};$('forward').onclick=()=>{if(cursor+1<hist.length)navigate(hist[cursor+1],'forward')};$('up').onclick=()=>{if(folder?.parent)navigate(folder.parent)};$('refresh').onclick=refresh;$('show-tree').onclick=toggleTree;$('hide-tree').onclick=closeTree;$('shade').onclick=closeTree;
$('list-mode').onclick=()=>{mode='list';if(folder)renderFiles(folder.entries);syncToolbar();store()};$('grid-mode').onclick=()=>{mode='grid';if(folder)renderFiles(folder.entries);syncToolbar();store()};$('details-toggle').onclick=()=>{detailsOpen=!detailsOpen;renderDetails();syncToolbar()};
let debounce;$('filter').oninput=()=>{clearTimeout(debounce);debounce=setTimeout(()=>{filter=$('filter').value;navigate(hist[cursor],'refresh')},180)};$('sort').onchange=()=>{[sort,order]=$('sort').value.split(':');navigate(hist[cursor],'refresh')};
document.querySelectorAll('.section').forEach(b=>b.onclick=()=>section(b.dataset.section));$('modal').onclick=e=>{if(e.target===$('modal'))closeModal()};document.querySelector('.modal-close').onclick=closeModal;
document.addEventListener('click',e=>{if(!e.target.closest('.context')&&!e.target.closest('.dots'))hideContext()});
document.addEventListener('keydown',e=>{if(e.key==='Escape'){closeModal();hideContext();if(narrow())closeTree()}if(currentSection!=='files'||['INPUT','SELECT'].includes(document.activeElement?.tagName))return;if(e.altKey&&e.key==='ArrowLeft'){e.preventDefault();$('back').click()}if(e.altKey&&e.key==='ArrowRight'){e.preventDefault();$('forward').click()}if(e.altKey&&e.key==='ArrowUp'){e.preventDefault();$('up').click()}if(e.key==='F5'){e.preventDefault();refresh()}});
if(mock){$('version-label').textContent='DESIGN PREVIEW';hist=['root','internal','movies'];cursor=2;expanded=new Set(['root','internal','movies'])}
navigate(hist[cursor],'refresh');window.addEventListener('resize',()=>{if(!narrow()){$('shade').hidden=true;$('tree-panel').classList.remove('mobile-open')}});
})();
