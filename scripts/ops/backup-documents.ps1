# =============================================================================
# MAFIOSO Private Document Vault Backup Script (Windows PowerShell)
# =============================================================================
param(
    [string]$VolumeName = "",
    [string]$BackupDir = "",
    [int]$RetentionDays = 14
)

$ErrorActionPreference = "Stop"
$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
if (-not $BackupDir) {
    $BackupDir = Join-Path $ProjectRoot "backups\documents"
}

if (-not $VolumeName) {
    $candidates = @("mafioso_mafioso_student_documents", "mafioso_student_documents")
    foreach ($c in $candidates) {
        docker volume inspect $c *> $null
        if ($LASTEXITCODE -eq 0) {
            $VolumeName = $c
            break
        }
    }
}
if (-not $VolumeName) {
    throw "Unable to locate MAFIOSO document storage Docker volume. Pass -VolumeName explicitly."
}

New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$Timestamp = (Get-Date).ToUniversalTime().ToString("yyyyMMdd_HHmmssZ")
$ArchiveName = "mafioso_documents_${Timestamp}.tar.gz"
$TargetFile = Join-Path $BackupDir $ArchiveName

Write-Host "Archiving volume '$VolumeName' to $TargetFile..."
docker run --rm -v "${VolumeName}:/source:ro" -v "${BackupDir}:/backup" alpine:3.20 tar -czf "/backup/${ArchiveName}" -C /source .
if ($LASTEXITCODE -ne 0) {
    throw "Document volume backup container exited with code $LASTEXITCODE."
}

$hash = (Get-FileHash -Path $TargetFile -Algorithm SHA256).Hash.ToLowerInvariant()
"$hash  $ArchiveName" | Set-Content -Path "${TargetFile}.sha256" -Encoding ASCII
Write-Host "Document backup completed: $TargetFile"

if ($RetentionDays -gt 0) {
    $cutoff = (Get-Date).AddDays(-$RetentionDays)
    Get-ChildItem -Path $BackupDir -File | Where-Object {
        ($_.Name -like "mafioso_documents_*.tar.gz" -or $_.Name -like "mafioso_documents_*.tar.gz.sha256") -and $_.LastWriteTime -lt $cutoff
    } | Remove-Item -Force
}
