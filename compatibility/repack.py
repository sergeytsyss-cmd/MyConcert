"""Recompress DEFLATED entries before alignment. Keep stored assets unchanged."""
import ctypes as c, ctypes.util, zipfile, copy, os, zlib
src='build/unsigned.apk'
dst='build/small.apk'
lib=ctypes.util.find_library('deflate')
if lib:
    d=c.CDLL(lib)
    alloc=d.libdeflate_alloc_compressor
    alloc.argtypes=[c.c_int];alloc.restype=c.c_void_p
    compress=d.libdeflate_deflate_compress
    compress.argtypes=[c.c_void_p,c.c_char_p,c.c_size_t,c.c_void_p,c.c_size_t];compress.restype=c.c_size_t
    handle=alloc(12)
    if not handle:raise MemoryError()
original=zipfile._get_compressor
class Packed:
    def __init__(self,data):self.data=data
    def compress(self,data):return b''
    def flush(self):return self.data
with zipfile.ZipFile(src) as old,zipfile.ZipFile(dst,'w') as new:
    with open(src,'rb') as raw:
        for i in old.infolist():
            data=old.read(i)
            if i.compress_type==zipfile.ZIP_DEFLATED:
                raw.seek(i.header_offset+26)
                n=int.from_bytes(raw.read(2),'little');e=int.from_bytes(raw.read(2),'little')
                raw.seek(n+e,1)
                best=raw.read(i.compress_size)
                if lib and len(data)>512:
                    buf=c.create_string_buffer(len(best))
                    size=compress(handle,data,len(data),buf,len(best))
                    if size:best=buf.raw[:size]
                else:
                    obj=zlib.compressobj(9,zlib.DEFLATED,-15)
                    best=min(best,obj.compress(data)+obj.flush(),key=len)
                zipfile._get_compressor=lambda *args:Packed(best)
            try:new.writestr(copy.copy(i),data)
            finally:zipfile._get_compressor=original
with zipfile.ZipFile(src) as a,zipfile.ZipFile(dst) as b:
    assert a.namelist()==b.namelist()
    for i in a.infolist():
        assert i.compress_type==b.getinfo(i.filename).compress_type and a.read(i)==b.read(i.filename)
print('Lossless packing:',os.path.getsize(src),os.path.getsize(dst))
if os.path.getsize(dst)<os.path.getsize(src):os.replace(dst,src)
