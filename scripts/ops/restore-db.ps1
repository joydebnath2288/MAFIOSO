# =============================================================================
# MAFIOSO Safe MySQL Database Restore Script (Windows PowerShell)
# =============================================================================
param(
    [Parameter(Mandatory = $true)]
    [string]$BackupFile,
    [string]$ComposeFile = "",
    [string]$EnvFile = "",
    [switch]$Yes
)

$ErrorActionPreference = "Stop"
if (-not (Test-Path $BackupFile)) {
    throw "Backup file not found: $BackupFile"
}

$shaFile = "${BackupFile}.sha256"
if (Test-Path $shaFile) {
    Write-Host "Verifying SHA-256 checksum from $shaFile..."
    $expected = ((Get-Content $shaFile -Raw).Trim().Split(" ", [System.StringSplitOptions]::RemoveEmptyEntries)[0]).ToLowerInvariant()
    $actual = (Get-FileHash -Path $BackupFile -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($expected -ne $actual) {
        throw "SHA-256 checksum mismatch! Expected $expected, got $actual."
    }
    Write-Host "Checksum verified."
}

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
if (-not $ComposeFile) { $ComposeFile = Join-Path $ProjectRoot "compose.yaml" }

$envMap = @{}
if (Test-Path $EnvFile) {
    Get-Content $EnvFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#")) {
            $eq = $line.IndexOf("=")
            if ($eq -gt 0) {
                $envMap[$line.Substring(0, $eq).Trim()] = $line.Substring($eq + 1).Trim()
            }
        }
    }
}

$DbName = if ($envMap["DB_NAME"]) { $envMap["DB_NAME"] } else { "mafioso_db" }
$DbUser = if ($envMap["DB_ROOT_PASSWORD"]) { "root" } elseif ($envMap["DB_USER"]) { $envMap["DB_USER"] } else { "mafioso_user" }
$DbPass = if ($envMap["DB_ROOT_PASSWORD"]) { $envMap["DB_ROOT_PASSWORD"] } else { $envMap["DB_PASSWORD"] }

if (-not $DbPass) { throw "DB_ROOT_PASSWORD or DB_PASSWORD must be set." }

if (-not $Yes) {
    Write-Warning "This will overwrite tables in database '$DbName' using '$BackupFile'."
    $confirm = Read-Host "Type RESTORE to proceed"
    if ($confirm -ne "RESTORE") {
        Write-Host "Restore cancelled."
        exit 1
    }
}

Write-Host "Restoring '$BackupFile' into '$DbName'..."
if ($BackupFile.EndsWith(".gz")) {
    $inStream = [System.IO.File]::OpenRead($BackupFile)
    $gzip = New-Object System.IO.Compression.GzipStream($inStream, [System.IO.Compression.CompressionMode]::Decompress)
    $reader = New-Object System.IO.StreamReader($gzip, [System.Text.Encoding]::UTF8)
    $sqlText = $reader.ReadToEnd()
    $reader.Dispose()
    $gzip.Dispose()
    $inStream.Dispose()
    $sqlText | docker compose -f $ComposeFile --env-file $EnvFile exec -T -e "MYSQL_PWD=$DbPass" db mysql -u $DbUser $DbName
} else {
    Get-Content -Raw $BackupFile | docker compose -f $ComposeFile --env-file $EnvFile exec -T -e "MYSQL_PWD=$DbPass" db mysql -u $DbUser $DbName
}

if ($LASTEXITCODE -ne 0) {
    throw "Database restore failed with exit code $LASTEXITCODE."
}
Write-Host "Restore completed successfully."
