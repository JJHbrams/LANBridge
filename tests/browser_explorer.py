"""Test production browser explorer/API with synthetic local storage."""
import os,subprocess,pathlib
from playwright.sync_api import sync_playwright,expect
base=pathlib.Path(__file__).resolve().parents[1]
p=subprocess.Popen(['java','-cp','build/test','io.lanbridge.ExplorerFixture'],cwd=base,stdout=subprocess.PIPE,text=True)
out=base/'docs/screenshots';out.mkdir(exist_ok=True)
try:
 url=p.stdout.readline().strip();pin=p.stdout.readline().strip()
 assert url.startswith('http://127.0.0.1:')
 with sync_playwright() as pw:
  b=pw.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH'),headless=True,args=['--no-sandbox','--disable-dev-shm-usage','--no-proxy-server'])
  pg=b.new_page(viewport={'width':1440,'height':900})
  errors=[];pg.on('pageerror',lambda e:errors.append(str(e)))
  pg.goto(url);pg.locator('input[name=code]').fill(pin)
  with pg.expect_navigation() as nav:pg.get_by_role('button',name='연결하기').click()
  assert nav.value.status==200
  def folder(name):pg.wait_for_selector('#folder-title:text-is("'+name+'")')
  def item(name):return pg.locator('.file-row').filter(has_text=name)
  folder('공용 저장소');item('Fixture').click();folder('Fixture');item('Movies').click();folder('Movies')
  pg.screenshot(path=str(out/'web-desktop.png'))
  item('Travel').click();folder('Travel');pg.locator('#back').click();folder('Movies');pg.locator('#forward').click();folder('Travel')
  pg.locator('#up').click();folder('Movies');pg.locator('#refresh').click();pg.wait_for_selector('#notice',state='hidden')
  pg.locator('#hide-tree').click();assert not pg.locator('#tree-panel').is_visible()
  pg.locator('#show-tree').click();assert pg.locator('#tree-panel').is_visible()
  pg.locator('#breadcrumb button').filter(has_text='Fixture').click();folder('Fixture');item('Documents').click();folder('Documents')
  assert pg.locator('#folder-count').inner_text()=='215개 항목'
  pg.locator('#next-page').click();pg.wait_for_selector('.file-row:has-text("report-214.txt")');assert pg.locator('.file-row').count()==15
  pg.locator('#filter').fill('report-214');expect(pg.locator(".file-row")).to_have_count(1)
  pg.locator('#grid-mode').click();expect(pg.locator('#files')).to_have_class('files grid')
  item('report-214').dblclick();pg.locator('#modal-save').wait_for()
  with pg.expect_download() as d:pg.locator('#modal-save').click()
  assert open(d.value.path(),'rb').read()==b'fixture 214'
  pg.locator('.modal-close').click();pg.locator('#breadcrumb button').filter(has_text='Fixture').click();folder('Fixture')
  assert pg.locator('#filter').input_value()==''
  assert not errors,errors
  print('PASS production Chromium: login, navigation, sidebar, search across pages, grid, exact download')
  # Same authenticated browser context, phone-sized viewport.
  pg.set_viewport_size({'width':360,'height':800});pg.locator('#show-tree').click();assert pg.locator('#tree-panel').is_visible()
  pg.wait_for_selector('.tree-name:has-text("Movies")');pg.locator('.tree-name').filter(has_text='Movies').click();folder('Movies');assert not pg.locator('#tree-panel').is_visible()
  assert pg.evaluate('document.documentElement.scrollWidth<=innerWidth')
  pg.screenshot(path=str(out/'web-mobile.png'))
  print('PASS production mobile drawer and layout')
  b.close()
finally:p.terminate();p.wait()
