## v6.0.0 (WIP)

### Improvements
- Made config backups much faster and smaller by optimizing compression and skipping large mod caches and downloaded item data.
- Added an automatic safety backup before restoring a backup so you can always undo a restore.

### Fixes
- Fixed automatic scheduled backups not running.
- Fixed restoring a backup leaving an extra `pack.json` file in the game folder or overwriting PackCore's own settings.
- Fixed interrupted backups potentially leaving behind broken backup files.

## v5.2.3

### Fixes
- Fixed the tab list step in the setup wizard failing to apply with newer SkyHanni versions.

## v5.2.2

### Changes
- Reenabled the malformed Bobby cache fix from 26.1 in 26.2.
