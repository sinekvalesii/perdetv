import glob,struct,os
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from fontTools import subset
def fnv(s):
    h=0xcbf29ce484222325
    for b in s.encode(): h=((h^b)*0x100000001b3)&(2**64-1)
    return h-2**64 if h>=2**63 else h
allow={'entitlements.jwplayer.com','csi.gstatic.com'}
extra='admatic.com.tr admatic.de reklamstore.com adhood.com medyanetads.com virgul.com reklam9.com popads.net popcash.net propellerads.com adsterra.com onclickads.net exoclick.com doubleclick.net googlesyndication.com googleadservices.com google-analytics.com googletagservices.com googletagmanager.com adservice.google.com taboola.com outbrain.com criteo.com criteo.net hotjar.com mc.yandex.ru an.yandex.ru imasdk.googleapis.com.invalid'.split()
d=set(extra)
for l in open('data/hosts'):
    if l.startswith('0.0.0.0 '):
        h=l.split()[1]
        if '.' in h and h not in allow and h!='0.0.0.0': d.add(h[4:] if h.startswith('www.') and h.count('.')>1 and h[4:] in d else h)
v=sorted({fnv(h) for h in d}); assert len(v)>=len(d)-1
open('app/assets/hosts.bin','wb').write(struct.pack('>%dq'%len(v),*v)); print('hosts',len(v))
out=open('app/res/raw/roots.pem','w'); n=0
for f in sorted(glob.glob('/usr/share/ca-certificates/mozilla/*.crt')): out.write(open(f).read().strip()+'\n'); n+=1
print('roots',n, [os.path.basename(f) for f in glob.glob('/usr/share/ca-certificates/mozilla/ISRG*')])
for name,w in(('m',500),('b',700)):
    f=TTFont('data/bg.ttf'); ax={a.axisTag:(a.minValue,a.maxValue) for a in f['fvar'].axes}
    f=instantiateVariableFont(f,{'wght':w,'wdth':100,'opsz':24})
    o=subset.Options(); o.layout_features=['kern','liga','mark','ccmp','locl','tnum']; s=subset.Subsetter(o)
    s.populate(unicodes=list(range(0x20,0x250))+[0x2013,0x2014,0x2018,0x2019,0x201c,0x201d,0x2026,0x20ba,0x2022,0xb7]); s.subset(f)
    f.save(f'app/assets/{name}.ttf'); print(name,os.path.getsize(f'app/assets/{name}.ttf'),[c for c in 'ğüşıöçĞÜŞİÖÇ' if ord(c) not in f.getBestCmap()])
