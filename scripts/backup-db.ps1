# Nightly backup of school_prod. Keeps the newest 14 files.
$backupDir = "E:\SchoolBackups"
$pgDump    = "C:\Program Files\PostgreSQL\17\bin\pg_dump.exe"
$keep      = 14

New-Item -ItemType Directory -Force -Path $backupDir | Out-Null
$file = Join-Path $backupDir ("school_prod_" + (Get-Date -Format "yyyy-MM-dd_HHmm") + ".dump")

# -F c = compressed "custom" format, restorable with pg_restore
& $pgDump -h localhost -U school_user -F c -f $file school_prod
if ($LASTEXITCODE -ne 0) { throw "Backup FAILED" }
Write-Output "Backup saved: $file"

# delete old backups, keep the newest $keep
Get-ChildItem $backupDir -Filter "school_prod_*.dump" |
    Sort-Object LastWriteTime -Descending |
    Select-Object -Skip $keep |
    Remove-Item
