"""Compare versioned Wine imports to the Android Box64 libc routes and ELF exports."""

import argparse
from pathlib import Path
import re
import subprocess


def exported_names(path):
    return {line.split()[-1].split('@')[0] for line in path.read_text().splitlines() if line.split()}


def guest_imports(elf):
    symbols = subprocess.check_output(['readelf', '--dyn-syms', '--wide', elf], text=True)
    return sorted({fields[7] for line in symbols.splitlines()
                   if len(fields := line.split()) >= 8 and fields[6] == 'UND' and '@GLIBC_' in fields[7]})


def routes(path):
    registrations = {}
    for kind, name, target in re.findall(
        r'^(\w+)\(\s*([\w@.]+)\s*,\s*\w+\s*(?:,\s*(\w+)\s*)?\)', path.read_text(), re.M
    ):
        registrations[name] = (kind, target)
    return registrations


def resolve(symbol, registrations, box64, bionic):
    name = symbol.split('@')[0]
    kind, target = registrations.get(symbol, registrations.get(name, ('', '')))
    if kind in {'GOM', 'GOWM', 'DATAM'}:
        target = 'my_' + name
    elif kind and not target:
        target = name

    if not target:
        return 'other', name
    if target.startswith('my_'):
        return ('box64' if target in box64 else 'review'), target
    return ('bionic' if target in bionic else 'review'), target


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('host', type=Path)
    parser.add_argument('guest', nargs='+', type=Path)
    args = parser.parse_args()
    registrations = routes(args.host / 'box64-android-libc.txt')
    box64 = exported_names(args.host / 'box64-exports.txt')
    api28 = exported_names(args.host / 'bionic-api28-exports.txt')
    api35 = exported_names(args.host / 'bionic-api35-exports.txt')
    expected = {
        ('ntdll.so', '__assert_fail@GLIBC_2.2.5'): ('box64', 'my___assert_fail'),
        ('ntdll.so', '__getdelim@GLIBC_2.2.5'): ('bionic', 'getdelim'),
        ('ntdll.so', 'secure_getenv@GLIBC_2.17'): ('box64', 'my_secure_getenv'),
        ('wineserver64', 'secure_getenv@GLIBC_2.17'): ('box64', 'my_secure_getenv'),
        ('wineserver64', '__ctype_b_loc@GLIBC_2.3'): ('box64', 'my___ctype_b_loc'),
        ('wineserver64', '__ctype_tolower_loc@GLIBC_2.3'): ('box64', 'my___ctype_tolower_loc'),
    }
    checked = set()
    print('ELF\timport\tAPI 28 route\tAPI 35 route\ttarget')
    for guest in args.guest:
        for symbol in guest_imports(guest):
            status28, target = resolve(symbol, registrations, box64, api28)
            status35, _ = resolve(symbol, registrations, box64, api35)
            print(f'{guest.name}\t{symbol}\t{status28}\t{status35}\t{target}')
            key = (guest.name, symbol)
            if key in expected:
                if expected[key] != (status28, target) or status28 != status35:
                    raise SystemExit(f'Android route does not match expected ABI for {key}')
                checked.add(key)
    if checked != set(expected):
        raise SystemExit(f'Missing expected Wine runtime imports: {set(expected) - checked}')


if __name__ == '__main__':
    main()
