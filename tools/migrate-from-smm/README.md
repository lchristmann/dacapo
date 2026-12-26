# Migrating from Simple Music Manager

Turns the data of one user of [Simple Music Manager](https://github.com/lchristmann/simple-music-manager) into a Dacapo
backup. The old database is only read, in a read-only session.

```shell
./export.sh <ssh-host> my-music.dacapo.json [user-id] [postgres-container]
```

`user-id` defaults to 1, `postgres-container` to `simple-music-manager-postgres-1`. You need SSH access to a user that may
run `docker exec` there, and Python 3 on your machine. Then copy the file to the phone and choose *Restore a backup*.

| Simple Music Manager | Dacapo |
|----------------------|--------|
| Instruments, collections, order | The same; the style follows from the instrument's name |
| Compilations | Setlists |
| Status playable, practicing, unplayable | Can play it, learning, on the list |
| Sheet music, lyrics and tutorial link | Links; the kind follows from the address, and from the old field for unknown addresses |
| Notes | The same text, chords in it get drawn |
| Created at | Added at |

Passwords, e-mail addresses and other users' data are not exported.
