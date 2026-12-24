#!/bin/bash
# Copie les données des bases distantes (lecture seule) vers les bases Docker locales.
# Les données locales de ces services sont remplacées. A lancer depuis Git Bash, pile démarrée.
set -euo pipefail
cd "$(dirname "$0")"
dc() { docker compose -f docker-compose.yml -f docker-compose.db.yml "$@"; }
prop() { sed -n "s/^$2=//p" "$1" | tr -d '\r' | head -1; }

# base conteneur url utilisateur mot_de_passe (vide si déjà dans l'url)
copy_postgres() {
    echo "== $2 -> $1"
    # pg_dump a besoin de l'adresse directe de Neon, sans le pooler
    dc exec -T -e SRC="${3/-pooler./.}" -e PGUSER="$4" -e PGPASSWORD="$5" -e DB="$2" "$1" sh -c '
        set -e
        pg_dump --clean --if-exists --no-owner --no-acl "$SRC" > /tmp/dump.sql
        PGUSER=autismcare PGPASSWORD=local-postgres psql -q -v ON_ERROR_STOP=1 -1 -d "$DB" -f /tmp/dump.sql > /dev/null
        rm /tmp/dump.sql'
}

for item in consultation:consultation-service event:event-server game:game-service; do
    name=${item%%:*}
    file=${item#*:}/src/main/resources/application.properties
    url=$(prop "$file" 'spring\.datasource\.url')
    copy_postgres "$name-db" "$name" "${url#jdbc:}" \
        "$(prop "$file" 'spring\.datasource\.username')" "$(prop "$file" 'spring\.datasource\.password')"
done

url=$(tr -d '\r' < schedule-service/db.js | sed -n "s/^const databaseUrl = .*'\(postgres[^']*\)'.*/\1/p")
copy_postgres schedule-db schedule "$url" "" ""

echo "== coursdb -> mongo"
uri=$(prop cours-service/src/main/resources/application.properties 'spring\.data\.mongodb\.uri')
dc exec -T -e SRC="$uri" mongo sh -c '
    mongodump --quiet --uri="$SRC" --archive | mongorestore --quiet --drop --archive --nsInclude="coursdb.*"'

dc restart consultation-service event-server game-service schedule-service cours-service
echo "Import terminé."
