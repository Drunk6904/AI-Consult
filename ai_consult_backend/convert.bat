@echo off
cd /d d:\work_projects\training\ai_customer_service_WD-C-011\02_code\Ai-Consult\ai_consult_backend

echo ========================================
echo 开始编译项目
echo ========================================
call mvn clean compile -DskipTests -q

echo.
echo ========================================
echo 编译完成，开始转换 JSON 文件
echo ========================================

powershell -Command "& {
    Add-Type -Path 'C:\Users\%USERNAME%\.m2\repository\com\fasterxml\jackson\core\jackson-databind\2.17.0\jackson-databind-2.17.0.jar'
    Add-Type -Path 'C:\Users\%USERNAME%\.m2\repository\com\fasterxml\jackson\core\jackson-core\2.17.0\jackson-core-2.17.0.jar'
    Add-Type -Path 'C:\Users\%USERNAME%\.m2\repository\com\fasterxml\jackson\core\jackson-annotations\2.17.0\jackson-annotations-2.17.0.jar'
    Add-Type -Path 'target\classes'
    
    $jsonContent = Get-Content 'cleaned_documents\0b425b96-7a35-4df2-9883-761b76a953d8_cleaned.json' -Raw
    $chunker = New-Object com.zhuofeng.ai_consult_backend.service.chunker.JsonToTextChunkerService
    
    try {
        $txtPath = $chunker.convertJsonToTxt($jsonContent)
        Write-Host \"TXT 文件已生成：$txtPath\"
        
        $content = Get-Content $txtPath -Raw
        Write-Host \"`n========================================\"
        Write-Host \"TXT 文件内容:\"
        Write-Host \"========================================\"
        Write-Host $content
        
        Copy-Item $txtPath 'cleaned_documents\0b425b96-7a35-4df2-9883-761b76a953d8_cleaned.txt' -Force
        Write-Host \"`n========================================\"
        Write-Host \"文件已复制到：cleaned_documents\0b425b96-7a35-4df2-9883-761b76a953d8_cleaned.txt\"
        Write-Host \"========================================\"
    } catch {
        Write-Host \"转换失败：$_\"
        Write-Host $_.ScriptStackTrace
    }
}"

pause
