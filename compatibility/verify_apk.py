"""Regression gate for the universal Android 7+ APK."""
import re
import struct
import sys
import zipfile

def dex_strings(data):
    count,offset=struct.unpack_from('<II',data,56)
    strings=[]
    for i in range(count):
        j=struct.unpack_from('<I',data,offset+4*i)[0]
        while data[j]&128:j+=1
        j+=1
        strings.append(data[j:data.index(0,j)].decode('utf-8','replace'))
    return strings

path=sys.argv[1]
with zipfile.ZipFile(path) as apk:
    assert apk.testzip() is None,'damaged ZIP'
    assert not any(n.startswith('lib/') and n.endswith('.so') for n in apk.namelist()),'unexpected ABI-specific native libraries'
    files=[n for n in apk.namelist() if re.fullmatch(r'classes(?:\d+)?\.dex',n)]
    assert files==['classes.dex'],f'expected a single DEX, got {files}'
    data=apk.read(files[0])
    assert data[:8] in (b'dex\n035\0',b'dex\n037\0'),'DEX version unsupported on Android 7'
    s=dex_strings(data)
    type_count,type_off=struct.unpack_from('<II',data,64)
    types=[s[struct.unpack_from('<I',data,type_off+i*4)[0]] for i in range(type_count)]
    count,offset=struct.unpack_from('<II',data,88)
    assert count < 65536,'DEX method overflow'
    for i in range(count):
        owner,proto,name=struct.unpack_from('<HHI',data,offset+i*8)
        assert not (types[owner]=='Ljava/lang/invoke/MethodHandle;' and s[name] in ('invoke','invokeExact')),'API 26-only MethodHandle invocation'
    assert 'Lorg/apache/logging/log4j/util/ServiceLoaderUtil;' not in types,'original incompatible log4j loader included'
    print(f'PASS Android 7 DEX header: {data[:7]!r}; {count} method references, no unsupported MethodHandle.invoke/invokeExact')
    print('PASS single DEX; no ABI-specific libraries; valid ZIP')
