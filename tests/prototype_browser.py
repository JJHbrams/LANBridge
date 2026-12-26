"""Actual Chromium tests of the design prototype; fixture-only data."""
import os,pathlib
from playwright.sync_api import sync_playwright
base=pathlib.Path(__file__).resolve().parents[1]
url=(base/'design/prototype/index.html').as_uri()
out=base/'design/prototype/screens';out.mkdir(exist_ok=True)
with sync_playwright() as p:
 browser=p.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH'),headless=True,args=['--no-sandbox','--disable-dev-shm-usage','--no-proxy-server'])
 desktop=browser.new_page(viewport={'width':1440,'height':900})
 desktop.goto(url);desktop.wait_for_selector('#folder-title:text-is("Movies")');desktop.wait_for_selector('[data-tree-id="capture"]')
 desktop.screenshot(path=str(out/'desktop.png'))
 assert desktop.locator('#tree-panel').is_visible()
 desktop.locator('.file-row[data-id="travel"]').click();desktop.wait_for_selector('#folder-title:text-is("Travel")')
 desktop.locator('#back').click();desktop.wait_for_selector('#folder-title:text-is("Movies")')
 desktop.locator('#forward').click();desktop.wait_for_selector('#folder-title:text-is("Travel")')
 desktop.locator('#up').click();desktop.wait_for_selector('#folder-title:text-is("Movies")')
 desktop.locator('#refresh').click();desktop.wait_for_selector('#notice',state='hidden')
 desktop.locator('#hide-tree').click();assert not desktop.locator('#tree-panel').is_visible()
 desktop.locator('#show-tree').click();assert desktop.locator('#tree-panel').is_visible()
 desktop.locator('#breadcrumb button').filter(has_text='내부 저장소').click();desktop.wait_for_selector('#folder-title:text-is("내부 저장소")')
 desktop.locator('#grid-mode').click();assert desktop.locator('#files').evaluate('(e)=>e.classList.contains("grid")')
 desktop.locator('#filter').fill('Movies');desktop.wait_for_selector('.file-row[data-id="movies"]');desktop.wait_for_function("document.querySelectorAll('.file-row').length===1")
 desktop.locator('.file-row[data-id="movies"]').click();desktop.wait_for_selector('#folder-title:text-is("Movies")');assert desktop.locator('#filter').input_value()==''
 desktop.locator('#sections [data-section=devices]').click();desktop.wait_for_selector('[data-peer=demo-tab]');desktop.locator('[data-peer=demo-tab]').click();desktop.wait_for_selector('#folder-title:text-is("공용 저장소")')
 desktop.locator('#sections [data-section=devices]').click();desktop.locator('[data-peer=demo-fold]').click();desktop.wait_for_selector('#folder-title:text-is("Movies")')
 print('PASS desktop prototype: history, up, refresh, sidebar, breadcrumb, filter, grid, independent devices')
 for width,height,label in [(360,800,'phone'),(800,1280,'tablet'),(1280,800,'deck')]:
  page=browser.new_page(viewport={'width':width,'height':height},is_mobile=width<=700,has_touch=width<=700,device_scale_factor=1)
  page.goto(url);page.wait_for_selector('#folder-title:text-is("Movies")')
  assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
  if width<=700:
   assert not page.locator('#tree-panel').is_visible();page.locator('#show-tree').click();assert page.locator('#tree-panel').is_visible()
   page.wait_for_selector('[data-tree-id="travel"]');page.screenshot(path=str(out/'phone-tree.png'))
   page.locator('[data-tree-id="travel"]').click();page.wait_for_selector('#folder-title:text-is("Travel")');assert not page.locator('#tree-panel').is_visible()
   page.locator('#back').click();page.wait_for_selector('#folder-title:text-is("Movies")')
  else:assert page.locator('#tree-panel').is_visible()
  page.screenshot(path=str(out/(label+'.png')));print('PASS '+label+' responsive navigation')
  page.close()
 browser.close()
