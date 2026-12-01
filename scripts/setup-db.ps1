<#
.SYNOPSIS
  Cria os bancos sge e sge_test, o usuario sge_app e aplica schema/seed.

.DESCRIPTION
  - sge:      schema.sql + seed.sql (dados ficticios de desenvolvimento)
  - sge_test: schema.sql (os testes de integracao limpam e populam sozinhos)
  - sge_app@localhost recebe apenas SELECT, INSERT, UPDATE, DELETE em sge.* e sge_test.*
  - Gera config/db.properties (ignorado pelo git). Se ele ja existir, a senha do
    sge_app e reaproveitada.

  A senha do root e lida de forma oculta (ou da variavel MYSQL_ROOT_PWD) e passada
  ao mysql.exe por um arquivo de opcoes temporario, nunca pela linha de comando.

.PARAMETER Recriar
  Apaga e recria os bancos sge e sge_test (PERDE TODOS OS DADOS).

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File scripts\setup-db.ps1
#>
param(
    [switch]$Recriar,
    [string]$MysqlExe = 'C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe',
    [string]$Servidor = 'localhost',
    [int]$Porta = 3306
)

$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot
$schema = Join-Path $raiz 'sql\schema.sql'
$seed = Join-Path $raiz 'sql\seed.sql'
$propsArquivo = Join-Path $raiz 'config\db.properties'

if (-not (Test-Path $MysqlExe)) {
    $cmd = Get-Command mysql -ErrorAction SilentlyContinue
    if ($cmd) { $MysqlExe = $cmd.Source } else { throw "mysql.exe nao encontrado em '$MysqlExe'." }
}

# --- senha do root -----------------------------------------------------------
if ($env:MYSQL_ROOT_PWD) {
    $senhaRoot = $env:MYSQL_ROOT_PWD
} else {
    $seguro = Read-Host -AsSecureString 'Senha do root do MySQL'
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($seguro)
    try { $senhaRoot = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
}

# --- senha do sge_app (reaproveita a existente) ------------------------------
$senhaApp = $null
if (Test-Path $propsArquivo) {
    foreach ($linha in Get-Content $propsArquivo) {
        if ($linha -match '^\s*db\.senha\s*=\s*(.+?)\s*$') { $senhaApp = $Matches[1] }
    }
}
if (-not $senhaApp) {
    $alfabeto = [char[]]'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789'
    $bytes = New-Object byte[] 32
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $senhaApp = -join ($bytes | ForEach-Object { $alfabeto[$_ % $alfabeto.Length] })
}
if ($senhaApp -notmatch '^[A-Za-z0-9]+$') {
    throw 'A senha do sge_app em config/db.properties deve ser alfanumerica.'
}

# --- arquivo de opcoes temporario (credenciais fora da linha de comando) ----
$opcoes = Join-Path $env:TEMP ("sge-setup-" + [guid]::NewGuid().ToString('N') + '.cnf')
$senhaEscapada = $senhaRoot.Replace('\', '\\').Replace('"', '\"')
$conteudo = "[client]`nuser=root`npassword=`"$senhaEscapada`"`nhost=$Servidor`nport=$Porta`ndefault-character-set=utf8mb4`n"
[IO.File]::WriteAllText($opcoes, $conteudo, (New-Object Text.UTF8Encoding($false)))
$senhaRoot = $null

function Invoke-Mysql([string]$Sql, [string]$Banco) {
    $argumentos = @("--defaults-extra-file=$opcoes", '--batch', '--skip-column-names')
    if ($Banco) { $argumentos += "--database=$Banco" }
    $argumentos += @('-e', $Sql)
    $saida = & $MysqlExe @argumentos
    if ($LASTEXITCODE -ne 0) { throw "Falha ao executar SQL no MySQL (codigo $LASTEXITCODE)." }
    return $saida
}

function Get-CaminhoSql([string]$Caminho) { return $Caminho.Replace('\', '/') }

try {
    Invoke-Mysql 'SELECT VERSION();' | ForEach-Object { Write-Host "Conectado ao MySQL $_" }

    if ($Recriar) {
        Write-Host 'Apagando bancos sge e sge_test...'
        Invoke-Mysql 'DROP DATABASE IF EXISTS sge; DROP DATABASE IF EXISTS sge_test;' | Out-Null
    } else {
        $tabelas = Invoke-Mysql "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema IN ('sge','sge_test');"
        if ([int]$tabelas -gt 0) {
            throw 'Os bancos sge/sge_test ja possuem tabelas. Use -Recriar para apagar e recriar (perde os dados).'
        }
    }

    Write-Host 'Criando bancos e usuario sge_app...'
    Invoke-Mysql @"
CREATE DATABASE IF NOT EXISTS sge CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS sge_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'sge_app'@'localhost' IDENTIFIED BY '$senhaApp';
ALTER USER 'sge_app'@'localhost' IDENTIFIED BY '$senhaApp';
GRANT SELECT, INSERT, UPDATE, DELETE ON sge.* TO 'sge_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON sge_test.* TO 'sge_app'@'localhost';
"@ | Out-Null

    Write-Host 'Aplicando schema.sql em sge e sge_test...'
    Invoke-Mysql "source $(Get-CaminhoSql $schema)" 'sge' | Out-Null
    Invoke-Mysql "source $(Get-CaminhoSql $schema)" 'sge_test' | Out-Null

    Write-Host 'Aplicando seed.sql em sge...'
    Invoke-Mysql "source $(Get-CaminhoSql $seed)" 'sge' | Out-Null

    $props = @(
        '# Gerado por scripts/setup-db.ps1 - NAO versionar.',
        "db.url=jdbc:mysql://${Servidor}:${Porta}/sge",
        "db.test.url=jdbc:mysql://${Servidor}:${Porta}/sge_test",
        'db.usuario=sge_app',
        "db.senha=$senhaApp"
    ) -join "`n"
    New-Item -ItemType Directory -Force (Split-Path $propsArquivo) | Out-Null
    [IO.File]::WriteAllText($propsArquivo, $props + "`n", (New-Object Text.UTF8Encoding($false)))

    Write-Host "Pronto. Credenciais do sge_app gravadas em $propsArquivo"
} finally {
    Remove-Item -Force $opcoes -ErrorAction SilentlyContinue
}
