#!/usr/bin/env bash
set -euo pipefail
umask 077

vps_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/../vps" && pwd)"
backup_dir="$vps_dir/backups"
mkdir -p "$backup_dir"

case "${1:-app}" in
    app) servico=postgres; usuario=arsenal_app; banco=arsenaldb ;;
    keycloak) servico=keycloak-db; usuario=keycloak; banco=keycloak ;;
    *) printf 'Uso: %s [app|keycloak]\n' "$0" >&2; exit 2 ;;
esac

tmp="$(mktemp "$backup_dir/.$banco.XXXXXX")"
trap 'rm -f -- "$tmp"' EXIT
docker compose --env-file "$vps_dir/.env" -f "$vps_dir/docker-compose.yml" \
    exec -T "$servico" pg_dump --no-owner --no-privileges -U "$usuario" -d "$banco" | gzip -c > "$tmp"
gzip -t "$tmp"

nome="$(date -u +%Y%m%dT%H%M%SZ)-${tmp##*.}"
destino="$backup_dir/$banco-$nome.sql.gz"
mv -- "$tmp" "$destino"
printf '%s\n' "$destino"
