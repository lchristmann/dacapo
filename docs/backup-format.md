# Backup format

A backup is one JSON file in UTF-8, by convention named `*.dacapo.json`. [demo.dacapo.json](demo.dacapo.json) is a complete
example. Restoring replaces everything in the app.

The order of every list is the order in the app. Unknown fields are ignored.

| Path | Type | Required | Meaning |
|------|------|----------|---------|
| `format` | string | yes | Always `dacapo-backup` |
| `version` | number | yes | `1`. Higher versions are refused |
| `exportedAt` | string | yes | For humans only |
| `instruments[].name` | string | yes | |
| `instruments[].style` | string | no | `keys`, `strings`, `voice`, `stave`; guessed from the name if missing |
| `instruments[].collections[].name` | string | yes | |
| `...pieces[].id` | number | yes | Unique within the file; only setlists refer to it |
| `...pieces[].title` | string | yes | |
| `...pieces[].artist`, `arranger`, `notes` | string | no | Empty if missing |
| `...pieces[].status` | string | no | `wished` (default), `learning`, `playable` |
| `...pieces[].difficulty` | string | no | `easy`, `medium` (default), `hard` |
| `...pieces[].addedAt` | string | yes | ISO 8601 in UTC, such as `2026-01-10T21:57:33Z` |
| `...pieces[].links[].url` | string | yes | |
| `...pieces[].links[].kind` | string | no | `sheet`, `tabs`, `lyrics`, `video`, `other`; guessed from the address if missing |
| `...pieces[].sessions[].at` | string | yes | ISO 8601 in UTC |
| `...pieces[].sessions[].seconds` | number | yes | 0 if only the fact was recorded |
| `setlists[].name` | string | yes | |
| `setlists[].pieces` | list of numbers | no | Piece ids, each at most once |

The file is checked completely before anything is replaced, and restoring is a single transaction.
