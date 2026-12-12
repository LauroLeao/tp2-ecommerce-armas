#!/usr/bin/env bash
set -euo pipefail

command -v docker >/dev/null
docker compose version >/dev/null
docker info >/dev/null
command -v openssl >/dev/null

vps_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/../vps" && pwd)"
env_file="$vps_dir/.env"
if [[ ! -f "$env_file" ]]; then
    umask 077
    tmp="$(mktemp "$vps_dir/.env.XXXXXX")"
    trap 'rm -f -- "$tmp"' EXIT
    {
        printf 'HTTP_PORT=%s\n' "${HTTP_PORT:-80}"
        printf 'ARSENAL_AUTH_COOKIE_SECURE=false\n'
        printf 'ARSENAL_ADMIN_EMAIL=admin@arsenal.test\n'
        for key in ARSENAL_ADMIN_PASSWORD ARSENAL_DB_PASSWORD ARSENAL_KC_DB_PASSWORD \
                   ARSENAL_KC_ADMIN_PASSWORD ARSENAL_KC_CLIENT_SECRET ARSENAL_KC_PROVISION_SECRET \
                   ARSENAL_S3_SECRET_KEY; do
            printf '%s=%s\n' "$key" "$(openssl rand -hex 24)"
        done
        printf 'ARSENAL_S3_ACCESS_KEY=%s\n' "$(openssl rand -hex 10)"
    } > "$tmp"
    # Um segundo setup simultâneo deve conservar a configuração criada primeiro.
    if (set -o noclobber; cat "$tmp" > "$env_file") 2>/dev/null; then
        printf 'Credenciais locais geradas em deploy/vps/.env.\n'
    else
        printf 'Configuração local existente preservada.\n'
    fi
else
    printf 'Configuração local existente preservada.\n'
fi

docker compose --env-file "$env_file" -f "$vps_dir/docker-compose.yml" config --quiet
printf 'Configuração da VPS validada.\n'
