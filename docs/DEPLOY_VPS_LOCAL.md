# VPS local da Arsenal Store

A stack de produção local usa banco, Keycloak e armazenamento próprios. A configuração fica em `deploy/vps/docker-compose.yml`. O Compose na raiz continua atendendo ao desenvolvimento.

## Preparar e subir

Na raiz do projeto, com Docker Desktop ativo, rode em Git Bash ou Linux:

```bash
bash deploy/scripts/setup-vps.sh
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml config --quiet
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml up -d --build --wait
```

No PowerShell, execute o setup com `& 'C:/Program Files/Git/bin/bash.exe' deploy/scripts/setup-vps.sh`. Os comandos Docker são os mesmos.

- [Abrir a loja local](http://localhost/) e [entrar na conta](http://localhost/login).
- [Verificar a API e o banco](http://localhost/api/q/health/ready). O Nginx entrega o Angular em `/` e encaminha `/api/` para o Quarkus.
- A porta 80 fica vinculada a `127.0.0.1`. Se estiver ocupada, ajuste `HTTP_PORT` no arquivo `deploy/vps/.env` antes de subir.
- No primeiro início, o Flyway aplica as migrations ao banco vazio. O Keycloak importa o realm e o Quarkus cria a conta administrativa inicial de forma idempotente.

### Administrador inicial

O e-mail inicial é `admin@arsenal.test`. Consulte `ARSENAL_ADMIN_PASSWORD` em `deploy/vps/.env` no seu editor. O setup gera uma senha exclusiva e preserva o arquivo em execuções futuras.

Troque a senha inicial no Keycloak após a primeira validação da instalação. Alterar a variável no arquivo depois que a conta existe não redefine a senha. Como o painel do Keycloak é interno, a troca pode ser feita localmente pela CLI dentro do contêiner:

```bash
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml exec keycloak bash
```

Dentro do contêiner, substitua o e-mail abaixo se você tiver escolhido outro administrador:

```bash
set +o history
config_local="$(mktemp)"
/opt/keycloak/bin/kcadm.sh config credentials --config "$config_local" \
  --server http://keycloak:8080 --realm master \
  --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD"
read -rsp 'Nova senha do administrador: ' nova_senha
printf '\n'
/opt/keycloak/bin/kcadm.sh set-password --config "$config_local" \
  -r arsenal --username admin@arsenal.test --new-password "$nova_senha"
unset nova_senha
rm -f -- "$config_local"
exit
```

O Keycloak gera e guarda suas chaves de assinatura no banco dessa instalação. O Quarkus usa OIDC e não precisa de uma chave privada de assinatura própria. O arquivo de credenciais, os backups e arquivos de chaves são ignorados pelo Git e excluídos do contexto de build.

## Recuperação de senha

Em um realm existente, aplique a configuração após iniciar a stack atualizada.

```powershell
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml exec -T keycloak /bin/bash /opt/keycloak/conf/configurar-recuperacao.sh
```

Para abrir a caixa de entrada de teste por esta máquina, habilite a porta de loopback temporariamente.

```powershell
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml -f deploy/vps/docker-compose.mail-local.yml up -d --no-deps mailpit
```

Solicite um link por **Esqueceu a senha?** com uma conta de teste e consulte o [Mailpit da VPS](http://localhost:8026/). Para voltar à configuração de porta única, execute o mesmo comando com apenas `-f deploy/vps/docker-compose.yml`.

Para usar o Gmail como remetente, preencha `ARSENAL_GMAIL_USER` e `ARSENAL_GMAIL_APP_PASSWORD` em `deploy/vps/.env`. Use a senha de app da conta remetente. O arquivo adicional permite saída SMTP do Keycloak e mantém a publicação de portas da stack.

```powershell
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml -f deploy/docker-compose.gmail.yml up -d --wait
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml -f deploy/docker-compose.gmail.yml exec -T keycloak /bin/bash /opt/keycloak/conf/configurar-recuperacao.sh
```

Para usar outro serviço de e-mail, configure `ARSENAL_SMTP_*` no arquivo de ambiente e disponibilize conectividade ao SMTP a partir do Keycloak. Informe em `ARSENAL_PUBLIC_URL` o endereço público HTTPS da loja, sem barra final. Na simulação local com `HTTP_PORT` diferente de 80, inclua a porta nessa URL. Recrie os serviços e reaplique a configuração do realm ao trocar esses valores.

## Operação

Na raiz, use o mesmo arquivo de configuração em todas as operações:

```bash
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml ps
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml logs --tail 100 backend
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml stop
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml up -d --build --wait
```

O banco da loja, o banco do Keycloak e os uploads ficam em volumes nomeados. Use `up -d --build` para atualizar. Preserve esses volumes ao trocar os contêineres.

## Backup e restauração

Com a stack em execução:

```bash
bash deploy/scripts/backup-db.sh
bash deploy/scripts/backup-db.sh keycloak
```

Os arquivos compactados ficam em `deploy/vps/backups/`. Para verificar um backup da loja, restaure em um banco separado:

```bash
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml \
  exec -T postgres createdb -U arsenal_app arsenal_restore

gzip -dc deploy/vps/backups/arsenaldb-ARQUIVO.sql.gz | \
  docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml \
  exec -T postgres psql -v ON_ERROR_STOP=1 -U arsenal_app -d arsenal_restore
```

Para restaurar uma instalação inteira, pare o backend e o Keycloak, reponha os dois bancos em destinos vazios e restaure também o volume de uploads correspondente. O backup SQL preserva os registros e as chaves de objetos. Os arquivos das imagens precisam de uma cópia do volume do SeaweedFS.

## Antes de levar para uma VPS Linux

- Configure DNS e HTTPS na porta de entrada. Depois altere `ARSENAL_AUTH_COOKIE_SECURE` para `true`.
- Gere credenciais para a nova instalação. Restrinja o acesso administrativo e mantenha banco, Keycloak e S3 na rede interna.
- Configure backup recorrente para os dois bancos e o volume de uploads. Guarde cópias fora da máquina e teste a restauração.
- Verifique migrations no banco de produção, readiness, login, acesso por papel e upload. Mantenha o checkout acadêmico em modo simulado conforme a configuração atual.
