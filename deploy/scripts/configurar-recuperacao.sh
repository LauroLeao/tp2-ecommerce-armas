#!/usr/bin/env bash
set -euo pipefail

# Atualiza um realm que já existia antes da adição da recuperação de senha.
kcadm=/opt/keycloak/bin/kcadm.sh
config=$(mktemp)
trap 'rm -f -- "$config"' EXIT

"$kcadm" config credentials --config "$config" --server http://127.0.0.1:8080 \
  --realm master --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD"

cliente=$("$kcadm" get clients --config "$config" -r arsenal -q clientId=arsenal-backend \
  --fields id --format csv --noquotes)
test -n "$cliente"

"$kcadm" update "clients/$cliente" --config "$config" -r arsenal \
  -s "redirectUris=[\"${ARSENAL_RECOVERY_LOGIN_URL}\"]" >/dev/null

"$kcadm" update realms/arsenal --config "$config" \
  -s "smtpServer.host=$ARSENAL_SMTP_HOST" -s "smtpServer.port=$ARSENAL_SMTP_PORT" \
  -s "smtpServer.from=$ARSENAL_SMTP_FROM" -s "smtpServer.auth=$ARSENAL_SMTP_AUTH" \
  -s "smtpServer.user=$ARSENAL_SMTP_USER" -s "smtpServer.password=$ARSENAL_SMTP_PASSWORD" \
  -s "smtpServer.starttls=$ARSENAL_SMTP_STARTTLS" -s "smtpServer.ssl=$ARSENAL_SMTP_SSL" \
  -s internationalizationEnabled=true -s 'supportedLocales=["pt-BR","en"]' -s defaultLocale=pt-BR >/dev/null

politica=$("$kcadm" get realms/arsenal --config "$config" --fields passwordPolicy --format csv --noquotes)
if [[ -z "$politica" ]]; then
  "$kcadm" update realms/arsenal --config "$config" -s 'passwordPolicy=length(8)' >/dev/null
fi

printf '%s\n' 'Recuperação de senha configurada no Keycloak.'
