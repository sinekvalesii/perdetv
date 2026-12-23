import cv2,urllib.request,urllib.error
from playwright.sync_api import sync_playwright
t,_,_=cv2.QRCodeDetector().detectAndDecode(cv2.imread('out/phone.png')); print('QR:',t)
def st(u,m='GET',d=None):
    try: return urllib.request.urlopen(urllib.request.Request(u,method=m,data=d)).status
    except urllib.error.HTTPError as e: return e.code
B='http://127.0.0.1:8787'; print('anahtarsiz',st(B+'/'),st(B+'/c','POST',b'a=key&v=home'),'yanlis',st(B+'/?k=aaaa'),'GET komut',st(B+'/c?k=x7kq29fm&a=key&v=home'))
with sync_playwright() as p:
    b=p.chromium.launch(args=['--no-proxy-server']); c=b.new_context(**{k:v for k,v in p.devices['iPhone 13'].items() if k!='default_browser_type'}); g=c.new_page(); er=[]; g.on('pageerror',lambda e:er.append(str(e)))
    g.goto(B+'/?k=x7kq29fm'); g.wait_for_timeout(400); g.screenshot(path='out/ph1.png')
    g.tap('[data-m=ring]'); g.screenshot(path='out/ph3.png'); g.tap('[data-k=down]'); g.tap('[data-k=ok]'); g.tap('[data-k=volup]'); g.tap('[data-m=pad]'); g.tap('#pad'); g.tap('[data-k=menu]'); g.wait_for_timeout(200)
    cd=c.new_cdp_session(g); bb=g.locator('#pad').bounding_box(); x=bb['x']+80; y=bb['y']+80
    T=lambda t,pts: cd.send('Input.dispatchTouchEvent',{'type':t,'touchPoints':[{'x':a,'y':b,'id':i} for i,(a,b) in enumerate(pts)]})
    T('touchStart',[(x,y)]); [ (T('touchMove',[(x+i*12,y+i*4)]),g.wait_for_timeout(16)) for i in range(1,12)]; T('touchEnd',[]); g.wait_for_timeout(200)
    T('touchStart',[(x,y),(x+60,y)]); [ (T('touchMove',[(x,y-i*8),(x+60,y-i*8)]),g.wait_for_timeout(16)) for i in range(1,8)]; T('touchEnd',[]); g.wait_for_timeout(200)
    g.fill('#t','hava durumu & çağrı'); g.tap('#go'); g.wait_for_timeout(200); g.tap('[data-k=play]'); g.wait_for_timeout(300); g.type('#t','ali'); g.wait_for_timeout(300); g.screenshot(path='out/ph2.png'); print('js hata',er); b.close()
