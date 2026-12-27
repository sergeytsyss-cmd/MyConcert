"""Generate reproducible runtime inputs without modifying the original JARs."""
from pathlib import Path
import zipfile, shutil
out=Path('build/compat-libs')
out.mkdir(parents=True,exist_ok=True)
for path in sorted(Path('libs').glob('*.jar')):
    if path.name.startswith('log4j-api-'):
        continue  # App supplies the exact POI logging API, backed by java.util.logging.
    if path.name.startswith('poi-5.'):
        with zipfile.ZipFile(path) as src,zipfile.ZipFile(out/path.name,'w',zipfile.ZIP_DEFLATED) as dst:
            for info in src.infolist():
                if info.filename.startswith('org/apache/poi/poifs/nio/CleanerUtil') and info.filename.endswith('.class'):continue
                dst.writestr(info,src.read(info))
    else:
        shutil.copyfile(path,out/path.name)
# JVM regression runs use the same tree-shaken compiled classes and only non-class resources.
with zipfile.ZipFile('build/test-resources.jar','w',zipfile.ZIP_DEFLATED) as dst:
    seen=set()
    for path in sorted(out.glob('*.jar')):
        with zipfile.ZipFile(path) as src:
            for info in src.infolist():
                n=info.filename
                if n.endswith('/') or n.endswith('.class') or n.startswith('META-INF/') or n in seen:continue
                seen.add(n);dst.writestr(n,src.read(info))
