#!/usr/bin/env python3
# Verifies exact Maven artifact bytes used by the 2.2.1 build.
import hashlib
import json
from pathlib import Path
from urllib.request import urlopen
root = Path(__file__).resolve().parent
for dep in json.loads((root / 'dependencies.lock.json').read_text()):
    target = root / dep['path']
    target.parent.mkdir(parents=True, exist_ok=True)
    if target.exists():
        if hashlib.sha256(target.read_bytes()).hexdigest() != dep['sha256']:
            raise SystemExit(f'Checksum mismatch: {target}; remove or replace this file before retrying')
    else:
        print(f"Downloading {dep['maven']}", flush=True)
        with urlopen(dep['url'], timeout=120) as response:
            data = response.read()
        if hashlib.sha256(data).hexdigest() != dep['sha256']:
            raise SystemExit(f'Checksum mismatch: {dep["path"]}')
        target.write_bytes(data)
print('All pinned dependencies verified.')

