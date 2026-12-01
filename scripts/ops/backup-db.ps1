# =============================================================================
# MAFIOSO MySQL 8 Automated Backup Script (Windows PowerShell)
# =============================================================================
param(
    [string]$ComposeFile = "",
    [string]$EnvFile = "",
    [string]$BackupDir = "",
    [int]$RetentionDays = 14
)

$ErrorActionPreference = "Stop"
$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path

if (-not $EnvFile) {
    $prodEnv = Join-Path $ProjectRoot ".env.production"
    $devEnv = Join-Path $ProjectRoot ".env"
    if (Test-Path $prodEnv) {
        $EnvFile = $prodEnv
        if (-not $ComposeFile) { $ComposeFile = Join-Path $ProjectRoot "compose.prod.yaml" }
    } else {
        $EnvFile = $devEnv
        if (-not $ComposeFile) { $ComposeFile = Join-Path $ProjectRoot "compose.yaml" }
    }
}
if (-not $ComposeFile) {
    $ComposeFile = Join-Path $ProjectRoot "compose.yaml"
}
if (-not $BackupDir) {
    $BackupDir = Join-Path $ProjectRoot "backups\db"
}

$envMap = @{}
if (Test-Path $EnvFile) {
    Get-Content $EnvFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#")) {
            $eq = $line.IndexOf("=")
            if ($eq -gt 0) {
                $k = $line.Substring(0, $eq).Trim()
                $v = $line.Substring($eq + 1).Trim()
                $envMap[$k] = $v
            }
        }
    }
}

$DbName = if ($envMap["DB_NAME"]) { $envMap["DB_NAME"] } else { "mafioso_db" }
$DbUser = if ($envMap["DB_ROOT_PASSWORD"]) { "root" } elseif ($envMap["DB_USER"]) { $envMap["DB_USER"] } else { "mafioso_user" }
$DbPass = if ($envMap["DB_ROOT_PASSWORD"]) { $envMap["DB_ROOT_PASSWORD"] } else { $envMap["DB_PASSWORD"] }

if (-not $DbPass) {
    throw "DB_ROOT_PASSWORD or DB_PASSWORD must be set in $EnvFile."
}

New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$Timestamp = (Get-Date).ToUniversalTime().ToString("yyyyMMdd_HHmmssZ")
$TargetSql = Join-Path $BackupDir "mafioso_${DbName}_${Timestamp}.sql"
$TargetGz = "${TargetSql}.gz"

Write-Host "Starting MySQL backup for '$DbName'..."
$dumpCmd = "mysqldump --single-transaction --routines --triggers --events --hex-blob --no-tablespaces -u `"$DbUser`" `"$DbName`""
docker compose -f $ComposeFile --env-file $EnvFile exec -T -e "MYSQL_PWD=$DbPass" db sh -c $dumpCmd | Set-Content -Path $TargetSql -Encoding UTF8

if ((Get-Item $TargetSql).Length -eq 0) {
    Remove-Item $TargetSql -Force
    throw "Backup failed: empty SQL dump."
}

# Compress using .NET GZipStream
$inStream = [System.IO.File]::OpenRead($TargetSql)
$outStream = [System.IO.File]::Create($TargetGz)
$gzip = New-Object System.IO.Compression.GzipStream($outStream, [System.IO.Compression.CompressionMode]::Compress)
$inStream.CopyTo($gzip)
$gzip.Dispose()
$outStream.Dispose()
$inStream.Dispose()
Remove-Item $TargetSql -Force

$hash = (Get-FileHash -Path $TargetGz -Algorithm SHA256).Hash.ToLowerInvariant()
"$hash  $(Split-Path -Leaf $TargetGz)" | Set-Content -Path "${TargetGz}.sha256" -Encoding ASCII

Write-Host "Backup completed: $TargetGz"

if ($RetentionDays -gt 0) {
    $cutoff = (Get-Date).AddDays(-$RetentionDays)
    Get-ChildItem -Path $BackupDir -File | Where-Object {
        ($_.Name -like "mafioso_*.sql.gz" -or $_.Name -like "mafioso_*.sql.gz.sha256") -and $_.LastWriteTime -lt $cutoff
    } | Remove-Item -Force
}
