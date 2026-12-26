unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; cd /home/claude/tv; mkdir -p build/jvm out
rm -rf build/jvm; mkdir -p build/jvm; javac -nowarn -d build/jvm -sourcepath shim:app/src shim/Preview.java shim/com/selcukyus/perde/ui/GameTest.java app/src/com/selcukyus/perde/{Blocker,Urls,Defaults}.java 2>&1 | grep -v "^Note"; [ -f build/jvm/Preview.class ] || { echo "HATA: testler derlenmedi"; exit 1; }; java -Djava.awt.headless=true -cp build/jvm Preview 
cd out && python3 -c "
from PIL import Image
n=['games','race_lobby','race1','race2','race_over','brick','memory','number','live','race_curve','en_home','home_f']
for k in range(0,12,4):
    W=Image.new('RGB',(1920,1080))
    for i,x in enumerate(n[k:k+4]): W.paste(Image.open(x+'.png').resize((960,540)),((i%2)*960,(i//2)*540))
    W.save(f'sheet{k//4}.png')"
