#!/usr/bin/env bash
# Exports one user's data from a running Simple Music Manager into a Dacapo backup file. Never writes to the server.
#
#   ./export.sh <ssh-host> <output.dacapo.json> [user-id] [postgres-container]
set -euo pipefail

host=${1:?usage: export.sh <ssh-host> <output.dacapo.json> [user-id] [postgres-container]}
output=${2:?usage: export.sh <ssh-host> <output.dacapo.json> [user-id] [postgres-container]}
user_id=${3:-1}
container=${4:-simple-music-manager-postgres-1}

[[ $user_id =~ ^[0-9]+$ ]] || { echo "user id must be a number" >&2; exit 1; }
[[ $container =~ ^[A-Za-z0-9_.-]+$ ]] || { echo "invalid container name" >&2; exit 1; }

# The session is read-only on top of the query being one: a mistake in the SQL cannot change anything.
remote="docker exec -i -e PGOPTIONS='-c default_transaction_read_only=on' $container \
sh -c 'psql -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\" -v ON_ERROR_STOP=1 -v user_id=$user_id -XAtq'"

umask 077
ssh -o BatchMode=yes "$host" "$remote" < "$(dirname "$0")/export.sql" > "$output.part"
python3 -m json.tool --no-ensure-ascii --indent 4 "$output.part" "$output"
rm "$output.part"
echo "Wrote $output"
