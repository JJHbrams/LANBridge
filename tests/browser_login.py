"""Run with Python Playwright and Chromium. Only connects to synthetic loopback fixtures."""
import os,subprocess,sys
from playwright.sync_api import sync_playwright
chromium=os.environ.get('CHROMIUM_PATH')
expected=int(os.environ.get('EXPECTED_STATUS','200'))
p=subprocess.Popen(['java','-cp',sys.argv[1],'io.lanbridge.BrowserFixture'],stdout=subprocess.PIPE,text=True)
try:
 url=p.stdout.readline().strip(); token=p.stdout.readline().strip()
 with sync_playwright() as pw:
  browser=pw.chromium.launch(executable_path=chromium,headless=True,args=['--no-sandbox','--disable-dev-shm-usage','--no-proxy-server'])
  page=browser.new_page()
  page.on('request',lambda req: print('POST header:',req.headers.get('origin'),req.headers.get('content-type')) if req.method=='POST' else None)
  initial=page.goto(url); print('initial status',initial.status)
  page.locator('input[name=code]').fill(token)
  with page.expect_navigation() as navigation: page.get_by_role('button',name='연결하기').click()
  print('login final status',navigation.value.status)
  assert navigation.value.status==expected, f"Unexpected status {navigation.value.status}"
  if expected==200:
   assert page.get_by_text('fixture.txt').is_visible()
   with page.expect_download() as downloading: page.get_by_role('link',name='다운로드').click()
   assert open(downloading.value.path(),'rb').read()==b'sample'
   print('PASS real browser login, folder list, and file download')
  else: print('Body:',page.locator('body').inner_text()[:100])
  browser.close()
finally:p.terminate();p.wait()
