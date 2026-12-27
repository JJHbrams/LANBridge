"""Real Chromium preview regression against production BridgeServer with synthetic JPEG renderer."""
import os, subprocess, pathlib
from playwright.sync_api import sync_playwright, expect
base=pathlib.Path(__file__).resolve().parents[1]
out=pathlib.Path(os.environ.get('LANE_SCREENSHOTS',str(base/'build/preview-captures')))
out.mkdir(parents=True,exist_ok=True)
p=subprocess.Popen(['java','-cp','build/test','io.lanbridge.ExplorerFixture'],cwd=base,stdout=subprocess.PIPE,text=True)
try:
 url=p.stdout.readline().strip(); pin=p.stdout.readline().strip()
 with sync_playwright() as pw:
  b=pw.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH'),headless=True,args=['--no-sandbox','--disable-dev-shm-usage','--no-proxy-server'])
  pg=b.new_page(viewport={'width':1440,'height':900})
  errors=[]; requests=[]; pg.on('pageerror',lambda e:errors.append(str(e))); pg.on('request',lambda req:requests.append(req.url))
  pg.goto(url);pg.locator('input[name=code]').fill(pin)
  with pg.expect_navigation():pg.get_by_role('button',name='연결하기').click()
  def row(n):return pg.locator('.file-row').filter(has_text=n)
  def folder(n):expect(pg.locator('#folder-title')).to_have_text(n)
  folder('공용 저장소');row('Fixture').click();folder('Fixture');row('Previews').click();folder('Previews')
  def loaded(n):
   img=row(n).locator('.thumbnail-ready img');expect(img).to_have_count(1)
   assert img.evaluate('(im)=>im.complete && im.naturalWidth>0')
  loaded('01-photo.jpg');loaded('02-clip.mp4');expect(row('02-clip.mp4').locator('.video-indicator')).to_have_count(1)
  expect(row('03-broken.png').locator('.file-icon.image svg')).to_have_count(1)
  for n,k,label in [('04-report.pdf','pdf','PDF'),('05-sheet.xlsx','sheet','XLSX'),('06-slides.pptx','slides','PPTX'),('07-archive.zip','archive','ZIP'),('09-app.apk','app','APK'),('10-code.py','code','PY'),('11-notes.txt','text','TXT')]:
   expect(row(n).locator('.file-icon.'+k+' svg text')).to_have_text(label)
  expect(row('08-audio.mp3').locator('.file-icon.audio svg')).to_have_count(1)
  assert not any('/file/' in u or '/download/' in u for u in requests),requests
  assert sum('/api/thumbnail/' in u for u in requests)<=4
  pg.screenshot(path=str(out/'web-preview-list.png'))
  pg.locator('#grid-mode').click();expect(pg.locator('#files')).to_have_class('files grid');loaded('01-photo.jpg');loaded('02-clip.mp4')
  pg.screenshot(path=str(out/'web-preview-grid.png'))
  pg.set_viewport_size({'width':360,'height':800});assert pg.evaluate('document.documentElement.scrollWidth<=innerWidth')
  loaded('01-photo.jpg');pg.screenshot(path=str(out/'web-preview-phone.png'))
  assert pg.evaluate('''() => [...document.querySelectorAll(".files.grid .file-row")].every(row=>{
      const bounds=row.getBoundingClientRect();
      const meta=row.querySelector(".mobile-name").getBoundingClientRect();
      const image=row.querySelector(".file-icon").getBoundingClientRect();
      return meta.top>=image.bottom-1 && meta.bottom<=bounds.bottom+1;
  })'''), 'mobile grid labels overlap cards'

  assert not errors,errors
  print('PASS browser live image/video previews, broken fallback, 8 format icons, no original media transfers, list/grid/mobile')
  b.close()
finally:p.terminate();p.wait()
