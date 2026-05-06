# 执行数据库初始化脚本
$dockerCmd = "docker exec -i ai_consult_db psql -U ai_consult -d ai_consult"

Get-Content scripts/init-db.sql -Encoding UTF8 | ForEach-Object {
    if ($_ -match '^\s*$' -or $_ -match '^\s*--') {
        return
    }
    $_
} | Out-File scripts/init-db-clean.sql -Encoding UTF8

Get-Content scripts/init-db-clean.sql | Invoke-Expression

Write-Host "数据库初始化完成！" -ForegroundColor Green
