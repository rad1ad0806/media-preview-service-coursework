param([switch]$NoBrowser)

$ErrorActionPreference = 'Stop'
$project = $PSScriptRoot
$baseUrl = 'http://127.0.0.1:8080'
$uploadUrl = "$baseUrl/upload.html"

function Test-Service {
    try {
        $result = Invoke-RestMethod "$baseUrl/health" -TimeoutSec 2
        return $result.status -eq 'ok'
    } catch {
        return $false
    }
}

if (-not (Test-Service)) {
    $candidates = @()
    if ($env:JAVA_HOME) { $candidates += (Join-Path $env:JAVA_HOME 'bin/java.exe') }
    $candidates += 'C:\Program Files\Java\jdk-21\bin\java.exe'
    $candidates += 'C:\Program Files\JetBrains\PyCharm Community Edition 2024.2.4\jbr\bin\java.exe'
    $pathJava = Get-Command java -ErrorAction SilentlyContinue
    if ($pathJava) { $candidates += $pathJava.Source }

    $javaExe = $null
    foreach ($candidate in $candidates) {
        if (-not (Test-Path -LiteralPath $candidate)) { continue }
        $previousPreference = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        try { $version = (& $candidate -version 2>&1 | Out-String) }
        finally { $ErrorActionPreference = $previousPreference }
        if ($version -match 'version "21(?:\.|\")') {
            $javaExe = $candidate
            break
        }
    }
    if (-not $javaExe) { throw 'Не найдена Java 21. Установите JDK 21 и повторите запуск.' }

    $jar = Join-Path $project 'build/libs/media-preview-service-1.0.0.jar'
    if (-not (Test-Path -LiteralPath $jar)) {
        $env:JAVA_HOME = Split-Path (Split-Path $javaExe -Parent) -Parent
        Push-Location $project
        try {
            & (Join-Path $project 'gradlew.bat') bootJar --no-daemon
            if ($LASTEXITCODE -ne 0) { throw 'Не удалось собрать приложение.' }
        } finally {
            Pop-Location
        }
    }

    if (-not ($env:FFMPEG_PATH -and (Test-Path -LiteralPath $env:FFMPEG_PATH))) {
        $ffmpeg = Get-Command ffmpeg -ErrorAction SilentlyContinue
        $localFfmpeg = Join-Path (Split-Path $project -Parent) '.tools/imageio_ffmpeg/binaries/ffmpeg-win-x86_64-v7.1.exe'
        if ($ffmpeg) { $env:FFMPEG_PATH = $ffmpeg.Source }
        elseif (Test-Path -LiteralPath $localFfmpeg) { $env:FFMPEG_PATH = $localFfmpeg }
    }

    $process = Start-Process -FilePath $javaExe -ArgumentList '-jar', 'build/libs/media-preview-service-1.0.0.jar' `
        -WorkingDirectory $project -RedirectStandardOutput (Join-Path $project 'app.stdout.log') `
        -RedirectStandardError (Join-Path $project 'app.stderr.log') -WindowStyle Hidden -PassThru
    Set-Content -LiteralPath (Join-Path $project 'app.pid') -Value $process.Id

    $ready = $false
    for ($attempt = 0; $attempt -lt 25; $attempt++) {
        if (Test-Service) { $ready = $true; break }
        Start-Sleep -Seconds 1
    }
    if (-not $ready) { throw 'Сервер не запустился. Проверьте app.stderr.log и app.stdout.log в папке проекта.' }
}

if (-not $NoBrowser) { Start-Process -FilePath $uploadUrl }
Write-Host "Приложение работает: $uploadUrl"
