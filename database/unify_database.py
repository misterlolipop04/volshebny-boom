"""One-time local migration. Stop Spring Boot and disconnect DBeaver first."""
from contextlib import closing
from pathlib import Path
import shutil
import sqlite3
import tempfile


def verify(connection):
    if connection.execute('PRAGMA integrity_check').fetchall() != [('ok',)]:
        raise RuntimeError('Проверка целостности базы не пройдена.')
    if connection.execute('PRAGMA foreign_key_check').fetchone() is not None:
        raise RuntimeError('Обнаружено нарушение внешних ключей.')


def snapshot(source, destination, current=False):
    with closing(sqlite3.connect(source.as_uri() + '?mode=ro', uri=True)) as src:
        verify(src)
        if current:
            fields = {row[1] for row in src.execute('PRAGMA table_info(game_session)')}
            players = {row[1] for row in src.execute('PRAGMA table_info(game_player)')}
            if 'owner_hash' not in fields or 'notes' not in players or 'skills' in players:
                raise RuntimeError('data/boom.db не соответствует актуальной схеме. Перенос отменён.')
        with closing(sqlite3.connect(str(destination))) as dst:
            src.backup(dst)
            verify(dst)
            dst.execute('PRAGMA journal_mode=DELETE')
    return destination


def migrate(root):
    root = root.resolve()
    source = root / 'data/boom.db'
    target = root / 'app/data/boom.db'
    if not source.is_file():
        print('Перенос не требуется: data/boom.db отсутствует.')
        return None
    # Snapshots include committed WAL contents; keep them outside the checkout.
    backup = Path(tempfile.mkdtemp(prefix=root.name + '-db-backup-', dir=str(root.parent)))
    print('Резервные копии:', backup)
    active = snapshot(source, backup / 'current.db', current=True)
    if target.is_file():
        snapshot(target, backup / 'previous.db')
    target.parent.mkdir(parents=True, exist_ok=True)
    # Stage in the destination directory for atomic replacement.
    with tempfile.TemporaryDirectory(dir=str(target.parent)) as temporary:
        staged = Path(temporary) / 'boom.db'
        shutil.copy2(active, staged)
        # Old WAL/journal files must not be applied to the new database.
        # Original files are archived as well as consistent snapshots.
        for suffix in ('-wal', '-shm', '-journal'):
            side = Path(str(target) + suffix)
            if side.exists():
                side.replace(backup / ('previous-original.db' + suffix))
        if target.exists():
            shutil.copy2(target, backup / 'previous-original.db')
        staged.replace(target)
        with closing(sqlite3.connect(target.as_uri() + '?mode=ro', uri=True)) as check:
            verify(check)
    # Only after successful replacement and validation retire the original path.
    for suffix in ('-wal', '-shm', '-journal', ''):
        part = Path(str(source) + suffix)
        if part.exists():
            part.replace(backup / ('current-original.db' + suffix))
    print('Готово:', target)
    print('Обе исходные базы сохранены в резервных копиях, партии не объединялись.')
    return backup


if __name__ == '__main__':
    migrate(Path(__file__).resolve().parents[1])
