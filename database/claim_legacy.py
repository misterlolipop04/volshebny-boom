"""Локально привязывает партии до v0.6 к выбранному браузеру (без HTTP)."""
import argparse
import getpass
import hashlib
import re
import sqlite3
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('database', type=Path)
    args = parser.parse_args()
    if not args.database.is_file():
        parser.error('Файл базы не найден.')
    token = getpass.getpass('Значение cookie boom_owner (не передавайте никому): ')
    if not re.fullmatch(r'[A-Za-z0-9_-]{43}', token):
        parser.error('Неверное значение cookie.')
    owner = hashlib.sha256(token.encode('ascii')).hexdigest()
    with sqlite3.connect(str(args.database)) as connection:
        count = connection.execute('UPDATE game_session SET owner_hash=? WHERE owner_hash IS NULL', (owner,)).rowcount
    print('Привязано старых партий:', count)


if __name__ == '__main__':
    main()
