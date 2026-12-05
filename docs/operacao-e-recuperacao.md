# Operação e recuperação local

Este roteiro cobre os bancos Docker usados no desenvolvimento local. Ele não substitui uma política de backup externa em produção.

## Conferir se os serviços estão disponíveis

Na pasta do projeto, execute:

```powershell
docker compose up -d
docker compose ps
```

O primeiro comando aplica a configuração de healthcheck ao Compose e pode recriar os contêineres. Os volumes nomeados `mysql_data` e `pg_data` permanecem anexados, então os dados não são apagados; os scripts de inicialização dos bancos só rodam quando o volume está vazio.

MySQL e PostgreSQL devem aparecer como `healthy`. Com a aplicação Spring Boot iniciada, abra `http://localhost:8080/api/health`. Uma resposta `200` com `status` e `database` iguais a `UP` confirma que a aplicação alcança o MySQL. Se o banco estiver indisponível, o endpoint responde `503` sem revelar credenciais ou detalhes internos.

O healthcheck sinaliza o estado do serviço; não substitui o backup e não recria contêineres automaticamente. `docker compose restart` preserva os volumes. **Não use `docker compose down -v` para uma reinicialização comum**, pois o parâmetro `-v` remove os volumes persistentes dos bancos.

## Fazer backup dos dois bancos

Os comandos abaixo funcionam no PowerShell. Eles guardam os arquivos fora da pasta do projeto, preservam os dados e usam as credenciais disponíveis dentro dos contêineres.

```powershell
$backupDir = Join-Path (Split-Path -Parent (Get-Location).Path) 'backups\autostock'
New-Item -ItemType Directory -Force -Path $backupDir | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd_HHmmss'
$mysqlFile = Join-Path $backupDir "mysql-$stamp.sql"
$postgresFile = Join-Path $backupDir "postgres-$stamp.sql"

docker exec mysql_oltp sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -uroot --single-transaction --routines --triggers gestao_estoque_veiculos > /tmp/autostock-mysql.sql'
if ($LASTEXITCODE -ne 0) { throw 'Falha ao gerar o backup MySQL.' }
docker cp mysql_oltp:/tmp/autostock-mysql.sql $mysqlFile
if ($LASTEXITCODE -ne 0) { throw 'Falha ao copiar o backup MySQL.' }

docker exec postgres_dw sh -c 'pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB" > /tmp/autostock-postgres.sql'
if ($LASTEXITCODE -ne 0) { throw 'Falha ao gerar o backup PostgreSQL.' }
docker cp postgres_dw:/tmp/autostock-postgres.sql $postgresFile
if ($LASTEXITCODE -ne 0) { throw 'Falha ao copiar o backup PostgreSQL.' }

Get-Item $mysqlFile, $postgresFile | Select-Object Name, Length, LastWriteTime
```

Confirme que os dois arquivos têm tamanho maior que zero e copie-os também para outro disco ou armazenamento protegido. Um backup guardado apenas no mesmo computador não cobre falha física do computador.

## Conferir um backup sem sobrescrever os bancos de trabalho

Restaure primeiro em bancos de verificação separados; não importe o arquivo diretamente nos bancos usados pela aplicação.

```powershell
$mysqlCheckDb = "autostock_restore_check_$stamp"
$postgresCheckDb = "autostock_restore_check_$stamp"
$mysqlCreateCommand = 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -e "CREATE DATABASE {0}"' -f $mysqlCheckDb
$mysqlRestoreCommand = 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot {0} < /tmp/autostock-mysql-restore.sql' -f $mysqlCheckDb
$postgresCreateCommand = 'createdb -U "$POSTGRES_USER" {0}' -f $postgresCheckDb
$postgresRestoreCommand = 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d {0} < /tmp/autostock-postgres-restore.sql' -f $postgresCheckDb

docker exec mysql_oltp sh -c $mysqlCreateCommand
if ($LASTEXITCODE -ne 0) { throw 'Falha ao preparar o banco MySQL de verificação.' }
docker cp $mysqlFile mysql_oltp:/tmp/autostock-mysql-restore.sql
docker exec mysql_oltp sh -c $mysqlRestoreCommand
if ($LASTEXITCODE -ne 0) { throw 'Falha ao validar o backup MySQL.' }

docker exec postgres_dw sh -c $postgresCreateCommand
if ($LASTEXITCODE -ne 0) { throw 'Falha ao preparar o banco PostgreSQL de verificação.' }
docker cp $postgresFile postgres_dw:/tmp/autostock-postgres-restore.sql
docker exec postgres_dw sh -c $postgresRestoreCommand
if ($LASTEXITCODE -ne 0) { throw 'Falha ao validar o backup PostgreSQL.' }
```

Uma restauração nos bancos de trabalho precisa de um procedimento próprio: pare a aplicação, preserve o estado atual e confirme o banco de destino antes de importar. Este roteiro evita comandos de remoção ou sobrescrita dos dados ativos.
