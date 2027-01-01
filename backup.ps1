$ErrorActionPreference = "Stop"
$dump = Join-Path $env:ProgramFiles 'MySQL/MySQL Server 8.4/bin/mysqldump.exe'
$folder = Join-Path $env:LOCALAPPDATA 'KnowledgeCommunity/backups'
New-Item -ItemType Directory -Force $folder | Out-Null
$file = Join-Path $folder ("community-" + (Get-Date -Format yyyyMMdd-HHmmssfff) + ".sql")
& $dump --login-path=community --single-transaction --no-tablespaces --set-gtid-purged=OFF --default-character-set=utf8mb4 "--result-file=$file.partial" knowledge_sharing users knowledge_articles
if ($LASTEXITCODE -ne 0) { throw "Backup failed" }
Move-Item -LiteralPath "$file.partial" -Destination $file
Write-Output $file
