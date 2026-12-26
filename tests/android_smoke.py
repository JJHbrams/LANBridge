"""AOSP emulator end-to-end checks; use only a disposable test emulator.
Start AVD first. Host fixture is relayed from emulator host alias 10.0.2.2.
Relay rewrites Host/Origin for test transport only; production server is unchanged.
"""
import os,re,subprocess,sys,time,xml.etree.ElementTree as ET,pathlib,socket,socketserver,threading
root=pathlib.Path(__file__).resolve().parents[1]
adb=os.environ.get('ADB','adb')
def a(*args,timeout=180):return subprocess.run([adb,*args],check=True,capture_output=True,timeout=timeout).stdout.decode(errors='replace')
def shell(*args):return a('shell',*args)
def dump():
 for _ in range(5):
  try:
   shell('uiautomator','dump','/sdcard/lane-test.xml')
   return ET.fromstring(shell('cat','/sdcard/lane-test.xml'))
  except Exception as e:
   print('UI dump retry:',type(e).__name__,flush=True);time.sleep(4)
 raise RuntimeError('UI hierarchy unavailable')
def find(name,attribute='text',timeout=240):
 end=time.time()+timeout
 while time.time()<end:
  tree=dump()
  for node in tree.iter('node'):
   if node.get(attribute)==name:return node
  time.sleep(3)
 raise AssertionError('UI element not found: '+name)
def tap(name,attribute='text'):
 node=find(name,attribute);x1,y1,x2,y2=map(int,re.findall(r'\d+',node.get('bounds')))
 shell('input','tap',str((x1+x2)//2),str((y1+y2)//2))
 time.sleep(2)
def screenshot(name):
 (root/'docs/screenshots'/name).write_bytes(subprocess.check_output([adb,'exec-out','screencap','-p'],timeout=120))
def type_text(text):shell('input','text',text)
def wait_text(s):find(s);print('PASS UI: '+s,flush=True)
def press_back():shell('input','keyevent','4')
class Relay(socketserver.StreamRequestHandler):
 def handle(self):
  self.connection.settimeout(45)
  line=self.rfile.readline()
  headers=[];length=0
  while True:
   h=self.rfile.readline()
   if h in (b'\r\n',b'\n',b''):break
   if h.lower().startswith(b'host:'):h=f'Host: 127.0.0.1:{port}\r\n'.encode()
   if h.lower().startswith(b'origin:'):h=f'Origin: http://127.0.0.1:{port}\r\n'.encode()
   if h.lower().startswith(b'content-length:'):length=int(h.split(b':',1)[1])
   headers.append(h)
  body=self.rfile.read(length) if length else b''
  with socket.create_connection(('127.0.0.1',port),timeout=45) as dest:
   dest.sendall(line+b''.join(headers)+b'\r\n'+body)
   while True:
    data=dest.recv(65536)
    if not data:break
    self.wfile.write(data)
class Server(socketserver.ThreadingTCPServer):
 allow_reuse_address=True;daemon_threads=True
p=subprocess.Popen(['java','-cp','build/test','io.lanbridge.ExplorerFixture'],cwd=root,stdout=subprocess.PIPE,text=True)
try:
 url=p.stdout.readline().strip();pin=p.stdout.readline().strip();port=int(url.split(':')[-1].strip('/'))
 with Server(('127.0.0.1',8765),Relay) as relay:
  threading.Thread(target=relay.serve_forever,daemon=True).start()
  assert shell('getprop','sys.boot_completed').strip()=='1'
  shell('input','keyevent','82')
  shell('wm','dismiss-keyguard')
  if not os.environ.get('SKIP_INSTALL'):
   print(a('install','-r',str(root/'dist/LANBridge-0.1.4.apk')),flush=True)
   print(a('install','-r',str(root/'dist/LANBridge-0.2.0.apk')),flush=True)
  print(shell('dumpsys','package','io.lanbridge').split('versionName=')[1].splitlines()[0],flush=True)
  shell('am','start','-n','io.lanbridge/.MainActivity');wait_text('LANE');wait_text('연결된 기기')
  screenshot('android-files.png')
  tap('새 기기 연결');wait_text('IP 주소 직접 입력')
  # The IP field may require scrolling on a narrow screen; emulator default 1080x2400.
  node=find('android.widget.EditText','class');x1,y1,x2,y2=map(int,re.findall(r'\d+',node.get('bounds')));shell('input','tap',str((x1+x2)//2),str((y1+y2)//2));type_text('10.0.2.2');press_back();tap('접속')
  wait_text('공유 기기의 연결 코드')
  node=find('android.widget.EditText','class');x1,y1,x2,y2=map(int,re.findall(r'\d+',node.get('bounds')));shell('input','tap',str((x1+x2)//2),str((y1+y2)//2));type_text(pin);press_back();tap('연결')
  wait_text('Fixture');tap('Fixture');wait_text('Movies');tap('Movies');wait_text('Travel');screenshot('android-explorer.png')
  tap('Travel');wait_text('notes.txt');tap('이전 폴더','content-desc');wait_text('fixture.txt');tap('다음 폴더','content-desc');wait_text('notes.txt');tap('상위 폴더','content-desc');wait_text('fixture.txt')
  tap('폴더 트리','content-desc');screenshot('android-tree.png');tap('폴더 트리','content-desc')
  tap('닫기');wait_text('파일 탐색');tap('파일 탐색');wait_text('fixture.txt')
  screenshot('android-restored.png')
  if os.environ.get('TEST_VIEWER_APK'):
   print(a('install','-r',os.environ['TEST_VIEWER_APK']))
   tap('fixture.txt 작업','content-desc');tap('호환 앱 선택');tap('LANE Test Reader')
   wait_text('PASS: read-only seekable URI');screenshot('android-uri.png')
  print('PASS Android native connection, navigation, workspace restore',flush=True)
finally:p.terminate();p.wait()
