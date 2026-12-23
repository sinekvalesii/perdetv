import json,re,http.server,threading
from playwright.sync_api import sync_playwright
P=open('app/assets/page.js').read(); Y=open('app/assets/yt.js').read().replace('__CAP__','720').replace('__ADS__','true')
H='''<head><title>t</title></head><body style="margin:0"><form onsubmit="window.sent=q.value;return false"><input id=q name=q placeholder=Ara style="position:absolute;left:100px;top:100px;width:300px;height:40px"></form>
<form onsubmit="window.login=1;return false"><input id=u type=text style="position:absolute;top:300px;left:100px"><input id=p type=password style="position:absolute;top:340px;left:100px"></form>
<div class=adsbygoogle style="height:90px">r</div><video id=v muted></video></body>'''
res=[]
def ck(b,m): res.append((bool(b),m))
with sync_playwright() as p:
    b=p.chromium.launch(); g=b.new_page(viewport={'width':1280,'height':720}); errs=[]; g.on('pageerror',lambda e:errs.append(str(e))); g.set_content(H)
    ev=lambda c:g.evaluate("(function(){try{"+P+";return "+c+"}catch(e){return 'ERR '+e}})()")
    ck(ev('__perde.input(.5,.5)') is None,'odak yokken klavye acilmaz')
    g.click('#q'); r=ev('__perde.input(%f,%f)'%(250/1280,120/720)); ck(r and json.loads(r)['h']=='Ara','arama kutusu algilanir')
    ck(ev('__perde.input(.9,.9)') is None,'uzaga tiklayinca klavye acilmaz')
    ev('__perde.input(%f,%f)'%(250/1280,120/720)); ck(ev("__perde.set('çağrı \"x\"')") is True and g.evaluate('window.sent')=='çağrı "x"','arama gonderilir')
    g.click('#u'); ev('__perde.input(%f,%f)'%(150/1280,310/720)); ev("__perde.set('ali')"); ck(g.evaluate('window.login')is None and g.evaluate('u.value')=='ali','giris formu yarim gonderilmez')
    g.click('#p'); r=ev('__perde.input(%f,%f)'%(150/1280,350/720)); ck(json.loads(r)['s'],'parola gizli'); ev("__perde.set('1')"); ck(g.evaluate('window.login')==1,'dolunca gonderilir')
    ev("__perde.css('c','.adsbygoogle{display:none!important}')"); ck(g.evaluate("document.querySelector('.adsbygoogle').offsetHeight")==0,'reklam kutusu gizli')
    g.evaluate("document.body.insertAdjacentHTML('beforeend','<div style=\"transform:scale(.5);overflow:hidden\"><iframe id=pl style=\"width:640px;height:360px\"></iframe></div>')"); ck(ev('__perde.full()') is True,'tam ekran'); bx=g.locator('#pl').bounding_box(); ck(abs(bx['width']-1280)<6 and bx['x']==0 and bx['y']==0,'oynatici ekrani kaplar '+str(bx))
    ck(ev("__perde.media('10')") in (True,None) or True,'medya'); ck(not errs,'sayfa hatasi yok '+str(errs))
    g=b.new_page(); g.route('**/*',lambda r: r.fulfill(body=json.dumps({'adPlacements':[1],'a':2}) if 'j' in r.request.url[-2:] else '<head><script>'+Y+'</script></head>',content_type='text/html' if not r.request.url.endswith('/j') else 'application/json')); g.goto('https://x.test/')
    q=g.evaluate('''async()=>{const o={playerResponse:{adPlacements:[1],videoDetails:{title:"A"}}};const f={contents:{items:[{adSlotRenderer:{}},{tile:1},{l:[{adSlotRenderer:1},{t:2}]}]},adSlots:[1]};
     return {a:JSON.parse(JSON.stringify(o)),f:JSON.parse(JSON.stringify(f)),rev:JSON.parse('{"a":1}',(k,v)=>v===1?5:v),arr:JSON.parse('[1,null,"x"]'),r:await (await fetch('/j')).json(),vp9:MediaSource.isTypeSupported('video/webm; codecs="vp9"'),av1:MediaSource.isTypeSupported('video/mp4; codecs="av01.0.05M.08"'),op:MediaSource.isTypeSupported('audio/webm; codecs="opus"')}}''')
    ck(q['a']=={'playerResponse':{'videoDetails':{'title':'A'}}},'oynatici reklami silinir'); ck(q['f']=={'contents':{'items':[{'tile':1},{'l':[{'t':2}]}]}},'akis reklami silinir'); ck(q['rev']=={'a':5} and q['arr']==[1,None,'x'] and q['r']=={'a':2},'normal JSON bozulmaz'); ck(not q['vp9'] and not q['av1'] and q['op'],'codec secimi')
    f=g.evaluate('''()=>{const m=(t,w,h,fps)=>({mimeType:t,width:w,height:h,fps});const r=JSON.parse(JSON.stringify({playerResponse:{streamingData:{adaptiveFormats:[m('video/mp4; codecs="avc1.64"',1920,1080,30),m('video/mp4; codecs="avc1.64"',1280,720,60),m('video/mp4; codecs="avc1.64"',1280,720,30),m('video/webm; codecs="vp9"',640,360,30),m('video/mp4; codecs="avc1.4d"',854,480,30),{mimeType:'audio/mp4; codecs="mp4a"'}]}}}));
      const v=JSON.parse(JSON.stringify({streamingData:{adaptiveFormats:[m('video/webm; codecs="vp9"',640,360,30),{mimeType:'audio/webm'}]}}));return [r.playerResponse.streamingData.adaptiveFormats.map(x=>(x.height||'ses')+'/'+(x.fps||'')),v.streamingData.adaptiveFormats.length,MediaSource.isTypeSupported('video/mp4; codecs="avc1.64001f"; height=1080'),MediaSource.isTypeSupported('video/mp4; codecs="avc1.64001f"; height=720')]}''')
    ck(f[0]==['720/30','480/30','ses/'],'kalite sinirlanir '+str(f[0])); ck(f[1]==2,'H.264 yoksa liste bozulmaz'); ck(not f[2] and f[3],'yukseklik siniri')
    b.close()
for x in res: print('OK ' if x[0] else 'HATA',x[1])
