from playwright.sync_api import sync_playwright
from pathlib import Path
import math, os, shutil
root=Path(__file__).resolve().parents[1]
source=(root/'www/index.html').read_text(encoding='utf-8')
output=root/'artifacts'/'browser-tests'
output.mkdir(parents=True,exist_ok=True)
results=[]
with sync_playwright() as p:
    browser=p.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH') or shutil.which('chromium') or None,headless=True,args=['--no-sandbox','--disable-dev-shm-usage'])
    for w,h in [(320,568),(360,780),(390,844),(430,932),(844,390)]:
        ctx=browser.new_context(viewport={'width':w,'height':h},device_scale_factor=2,has_touch=True,is_mobile=True,offline=True)
        page=ctx.new_page();errors=[];requests=[]
        page.on('pageerror',lambda e:errors.append(str(e)))
        page.on('request',lambda r: requests.append(r.url))
        page.set_content(source);page.wait_for_timeout(250)
        assert not errors,errors
        assert page.locator('#placeName').inner_text()=='风南冲浪店'
        assert page.locator('g.poi[data-id="south"]').count()==1
        assert page.locator('g.poi[data-id="north"]').count()==1
        assert page.locator('[aria-label="风南沙滩"]').count()==0
        assert page.locator('g.poi[data-id="south"] .poi-text').text_content()=='风南冲浪店'
        assert page.locator('g.poi[data-id="north"] .poi-text').text_content()=='风北冲浪店'
        def coords(s):
            val=page.locator(f'[data-marker="{s}"]').get_attribute('transform')
            return [float(t) for t in val.replace('translate(','').replace(')','').split()]
        n,s=coords('north'),coords('south')
        assert n[1]<s[1] and math.dist(n,s)>=23.99,(w,h,n,s)
        nr=page.locator('g.poi[data-id="north"] .poi-text').bounding_box();sr=page.locator('g.poi[data-id="south"] .poi-text').bounding_box()
        assert nr['y']+nr['height']<=sr['y'] or nr['x']+nr['width']<=sr['x'] or sr['x']+sr['width']<=nr['x'],(w,h,nr,sr)
        if w==390:page.screenshot(path=str(output/'preview.png'))
        page.locator('#nearby button').click();assert page.locator('#placeName').inner_text()=='风北冲浪店'
        page.locator('#routeBtn').click();assert page.locator('#routeWorld').evaluate('(el)=>getComputedStyle(el).display')!='none'
        page.locator('#routeBtn').click();assert page.locator('#routeWorld').evaluate('(el)=>getComputedStyle(el).display')=='none'
        page.locator('#query').fill('风南沙滩'); assert page.locator('#suggestions').inner_text()=='没有找到相关地点'
        page.locator('#query').fill('风南冲浪店');page.locator('#searchForm').evaluate('(el)=>el.requestSubmit()');assert page.locator('#placeName').inner_text()=='风南冲浪店'
        for _ in range(5):page.locator('#scaleBtn').click()
        assert page.locator('#settings').is_visible()
        page.locator('#scene').select_option('close');page.locator('#apply').click()
        assert page.locator('g.poi[data-id="north"]').count()==1
        assert page.locator('g.poi[data-id="south"]').count()==1
        if w==390:
            page.wait_for_timeout(1850)
            page.screenshot(path=str(output/'closeup.png'))
        assert not errors,errors
        assert not requests,requests
        results.append(f'{w}x{h}: PASS (offline, labels, selection, search, route, settings)')
        ctx.close()
    # Simulate the exact native bridge contract; verifies JS routing, not physical hardware.
    ctx=browser.new_context(viewport={'width':390,'height':844},offline=True,has_touch=True,is_mobile=True)
    page=ctx.new_page();errs=[];page.on('pageerror',lambda e:errs.append(str(e)))
    mock='''window.Capacitor={isNativePlatform:()=>true,Plugins:{FengxiHeading:{addListener:async(name,cb)=>{window._headingCB=cb;return {remove:async()=>{}}},start:async()=>({supported:true,relative:true,absolute:true}),stop:async()=>{window._stopped=true}}}};'''
    page.set_content(source.replace('<script>', '<script>'+mock,1));page.wait_for_timeout(100)
    assert page.evaluate('nativeActive')
    page.evaluate("_headingCB({kind:'relative',heading:350,source:'game_rotation_vector'})")
    for _ in range(5):page.locator('#scaleBtn').click()
    page.locator('#responseMode').select_option('direct');page.locator('#calAngle').fill('0');page.locator('#calibrate').click()
    page.locator('#closeSettings').click();world=page.locator('#world').get_attribute('transform');gps=page.locator('#gps').get_attribute('transform')
    for raw,expected in [(80,90),(170,180),(260,270),(350,0),(5,15)]:
        page.evaluate(f"_headingCB({{kind:'relative',heading:{raw},source:'game_rotation_vector'}})")
        actual=page.evaluate('heading');assert abs(((actual-expected+540)%360)-180)<.001,(actual,expected)
        assert page.locator('#world').get_attribute('transform')==world and page.locator('#gps').get_attribute('transform')==gps
    page.evaluate("_headingCB({reset:true});_headingCB({kind:'relative',heading:120,source:'game_rotation_vector'})")
    assert abs(page.evaluate('heading')-15)<.001
    for _ in range(5):page.locator('#scaleBtn').click()
    page.locator('#sensor').uncheck();page.wait_for_timeout(50);assert page.evaluate('window._stopped===true') and not page.evaluate('orientationOn')
    assert not errs,errs
    results.append('Mock native bridge: PASS (90/180/270/360 turns, wrap, calibration, pause/re-anchor, manual stop; fixed map/GPS)')
    browser.close()
(output/'results.txt').write_text('\n'.join(results)+'\n',encoding='utf-8')
print('\n'.join(results))
