"""Disposable synthetic fixture, not a production relay; bind only host loopback."""
import pathlib,socket,socketserver,subprocess,signal
root=pathlib.Path(__file__).resolve().parents[2]
class Relay(socketserver.StreamRequestHandler):
 def handle(self):
  self.connection.settimeout(45)
  line=self.rfile.readline()
  if not line:return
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
p=subprocess.Popen(['java','-Dlane.fixture.ms=1200000','-cp','build/test','io.lanbridge.ExplorerFixture'],cwd=root,stdout=subprocess.PIPE,text=True)
def stop(_sig,_frame):raise KeyboardInterrupt
signal.signal(signal.SIGTERM,stop)
try:
 url=p.stdout.readline().strip();pin=p.stdout.readline().strip();port=int(url.split(':')[-1].strip('/'))
 with Server(('127.0.0.1',8765),Relay) as relay:
  print('Synthetic fixture PIN: '+pin,flush=True)
  relay.serve_forever()
except KeyboardInterrupt:pass
finally:
 p.terminate();p.wait()
