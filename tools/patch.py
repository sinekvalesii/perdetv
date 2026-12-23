# fullBackupContent (0x010104eb) -> networkSecurityConfig (0x01010527) ikili manifestte
import sys,struct
d=bytearray(open(sys.argv[1],'rb').read()); o=8
while o<len(d):
    t,hs,sz=struct.unpack_from('<HHI',d,o)
    if t==0x0180:
        ids=list(struct.unpack_from('<%dI'%((sz-hs)//4),d,o+hs)); i=ids.index(0x010104eb); struct.pack_into('<I',d,o+hs+4*i,0x01010527); print('yama tamam'); break
    o+=sz
open(sys.argv[1],'wb').write(d)
