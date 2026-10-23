"""Preserve colliding dependency filenames in Kotlin Toolchain 0.13 executable JARs."""
import argparse
from pathlib import Path
from zipfile import ZIP_STORED, ZipFile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('source', type=Path)
parser.add_argument('destination', type=Path)
parser.add_argument('maven_cache', type=Path)
args = parser.parse_args()
if args.source.resolve() == args.destination.resolve():
    parser.error('source and destination must differ')
if not args.maven_cache.is_dir():
    parser.error('maven_cache must be the toolchain .m2.cache directory')
with ZipFile(args.source) as source:
    names = {Path(n).name for n in source.namelist() if n.startswith('BOOT-INF/lib/') and n.endswith('.jar')}
    candidates = {}
    for path in args.maven_cache.rglob('*.jar'):
        if path.name in names:
            candidates.setdefault(path.name, []).append(path)
    collisions = {name: sorted(paths) for name, paths in candidates.items() if len(paths) > 1}
    libraries = []
    with ZipFile(args.destination, 'w', compression=ZIP_STORED) as target:
        for entry in source.infolist():
            if entry.filename == 'BOOT-INF/classpath.idx':
                continue
            if entry.filename.startswith('BOOT-INF/lib/') and entry.filename.endswith('.jar'):
                if Path(entry.filename).name in collisions:
                    continue
                libraries.append(entry.filename)
            target.writestr(entry, source.read(entry))
        for paths in collisions.values():
            for path in paths:
                relative = path.relative_to(args.maven_cache)
                name = 'BOOT-INF/lib/' + '__'.join(relative.parts)
                target.write(path, name, compress_type=ZIP_STORED)
                libraries.append(name)
        target.writestr('BOOT-INF/classpath.idx', ''.join(f'- "{name}"\n' for name in libraries))
    print(f'Preserved {len(libraries)} libraries; repaired {len(collisions)} filename collisions.')
