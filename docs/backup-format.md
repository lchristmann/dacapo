# Backup format

A backup is one JSON file in UTF-8, by convention named `*.dacapo.json`. [demo.dacapo.json](demo.dacapo.json) is a complete
example. Restoring replaces everything in the app.

The order of every list is the order in the app. Unknown fields are ignored.

| Path | Type | Required | Meaning |
|------|------|----------|---------|
| `format` | string | yes | Always `dacapo-backup` |
| `version` | number | yes | `2`. Files of version 1 are read too, higher versions are refused |
| `exportedAt` | string | yes | When the file was written, for humans only |
| `instruments[].name` | string | yes | |
| `instruments[].style` | string | no | `keys`, `strings`, `voice`, `stave`; guessed from the name if missing |
| `instruments[].collections[].name` | string | yes | |
| `...pieces[].id` | number | yes | Unique within the file; only setlists refer to it |
| `...pieces[].title` | string | yes | |
| `...pieces[].artist`, `arranger`, `notes` | string | no | Empty if missing |
| `...pieces[].status` | string | no | `wished` (default), `learning`, `playable` |
| `...pieces[].difficulty` | string | no | `easy`, `medium` (default), `hard` |
| `...pieces[].links[].url` | string | yes | |
| `...pieces[].links[].kind` | string | no | `sheet`, `tabs`, `lyrics`, `video`, `other`; guessed from the address if missing |
| `setlists[].name` | string | yes | |
| `setlists[].pieces` | list of numbers | no | Piece ids, each at most once |

The file is checked completely before anything is replaced, and restoring is a single transaction.

**Version 1** (Dacapo 1.0) also had `addedAt` and a practice log in `sessions` for each piece. Both are ignored when read
and no longer written.
