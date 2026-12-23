
from playwright.sync_api import sync_playwright
B='http://127.0.0.1:8787/?k=x7kq29fm'
with sync_playwright() as p:
    b=p.chromium.launch(args=['--no-proxy-server'])
    for nm,dev in(('p','iPhone 13'),('l','iPhone 13 landscape')):
        c=b.new_context(**{k:v for k,v in p.devices[dev].items() if k!='default_browser_type'}); g=c.new_page(); er=[]; g.on('pageerror',lambda e:er.append(str(e))); g.goto(B); g.wait_for_timeout(300)
        if nm=='p': g.tap('[data-k=home]')
        g.wait_for_timeout(2200); assert g.locator('#gp').is_visible(),'kol acilmadi'
        s=g.locator('#st2').bounding_box(); n=g.locator('#go2').bounding_box(); cd=c.new_cdp_session(g)
        T=lambda t,pts: cd.send('Input.dispatchTouchEvent',{'type':t,'touchPoints':[{'x':x,'y':y,'id':i} for i,x,y in pts]})
        x,y=s['x']+s['width']/2,s['y']+s['height']/2; nx,ny=n['x']+30,n['y']+30
        T('touchStart',[(0,x,y)]); T('touchMove',[(0,x+40,y)]); g.wait_for_timeout(80); T('touchStart',[(0,x+40,y),(1,nx,ny)]); g.wait_for_timeout(150); T('touchMove',[(0,x-70,y),(1,nx,ny)]); g.wait_for_timeout(150); g.screenshot(path=f'out/gp_{nm}.png'); T('touchEnd',[]); g.wait_for_timeout(700); print(nm,g.locator('#who').inner_text(),'hata',er)
        if nm=='l': g.locator('#gp [data-k=back]').tap(); g.wait_for_timeout(400); print('cikis',not g.locator('#gp').is_visible())
    b.close()
