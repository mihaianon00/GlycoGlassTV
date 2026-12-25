# SPDX-License-Identifier: GPL-3.0-only
# Pune GlycoGlass TV pe televizor prin Wi-Fi și dă, o singură dată, cele două permisiuni pe care Google TV nu le arată în meniu:
# bara peste alte aplicații și GlycoGlass ca screensaver. Folosește adb: din dosarul platform-tools de lângă script,
# din PATH sau din SDK-ul Android de pe laptop. Dacă aplicația e deja pusă pe televizor (de exemplu cu Downloader),
# scriptul dă numai permisiunile; dacă lângă script e GlycoGlass-TV.apk, o instalează întâi.
#   .\unelte\permisiuni.ps1 -Tv 192.168.1.50              Chromecast cu Google TV (depanare prin rețea, portul 5555)
#   .\unelte\permisiuni.ps1 -Tv 192.168.1.50 -Cod 123456 -Port 37000 -PortConectare 41000
#                                                         Google TV Streamer: „Depanare wireless” cere întâi împerechere
#   .\unelte\permisiuni.ps1 -Tv 192.168.1.50 -Arata       numai scrie comenzile, nu rulează nimic
#   .\unelte\permisiuni.ps1 -Tv 192.168.1.50 -Inapoi      pune înapoi screensaverul de dinainte
param(
  [Parameter(Mandatory = $true)][string]$Tv,
  [switch]$Arata,
  [switch]$Inapoi,
  [string]$Cod,
  [int]$Port,
  [int]$PortConectare = 5555,
  [string]$Apk = ''
)
$ErrorActionPreference = 'Stop'
$adb = @((Join-Path $PSScriptRoot 'platform-tools\adb.exe'), (Get-Command adb -ErrorAction SilentlyContinue).Source, 'C:\Android\sdk\platform-tools\adb.exe') | Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1
$pkg = 'io.github.mihaianon00.glycoglass.tv'
$root = Split-Path $PSScriptRoot -Parent
if (-not $Apk) { $Apk = @((Join-Path $PSScriptRoot 'GlycoGlass-TV.apk'), (Join-Path $root 'app\build\outputs\apk\release\app-release.apk')) | Where-Object { Test-Path $_ } | Select-Object -First 1 }
$apk = $Apk
$saved = Join-Path $PSScriptRoot 'screensaver-vechi.txt'
$target = "${Tv}:$PortConectare"

$steps = @()
if ($Cod) { $steps += , @('pair', "${Tv}:$Port", $Cod) }
$steps += , @('connect', $target)
if ($Inapoi) {
  $old = if (Test-Path $saved) { (Get-Content $saved -Raw).Trim() } else { '' }
  if (-not $old) { Write-Output 'Nu am salvat screensaverul de dinainte; îl alegi din Setări pe televizor.'; exit 1 }
  $steps += , @('-s', $target, 'shell', 'settings', 'put', 'secure', 'screensaver_components', $old)
} else {
  if ($apk) { $steps += , @('-s', $target, 'install', '-r', $apk) }
  $steps += , @('-s', $target, 'shell', 'appops', 'set', $pkg, 'SYSTEM_ALERT_WINDOW', 'allow')
  $steps += , @('-s', $target, 'shell', 'settings', 'put', 'secure', 'screensaver_components', "$pkg/.GlassDream")
  $steps += , @('-s', $target, 'shell', 'settings', 'put', 'secure', 'screensaver_enabled', '1')
  $steps += , @('-s', $target, 'shell', 'am', 'start', '-n', "$pkg/.MainActivity")
}

if ($Arata) { foreach ($s in $steps) { Write-Output ($s -join ' ') }; exit 0 }

if (-not $adb) { Write-Output 'Lipsește adb. Descarcă „SDK Platform-Tools for Windows” de la Google (developer.android.com/tools/releases/platform-tools), dezarhivează-l lângă acest script, ca dosarul platform-tools, și rulează din nou.'; exit 1 }
Push-Location $root
try {
  foreach ($s in $steps) {
    if ($s[3] -eq 'settings' -and $s[4] -eq 'put' -and -not $Inapoi) {
      # screensaverul de dinainte, ca să se poată pune înapoi cu -Inapoi
      $old = (& $adb -s $target shell settings get secure screensaver_components 2>&1 | Out-String).Trim()
      if ($old -and $old -ne 'null' -and $old -notlike "$pkg/*") { Set-Content -Path $saved -Value $old -Encoding UTF8 }
    }
    Write-Output ("> adb " + ($s -join ' '))
    $out = (& $adb @s 2>&1 | Out-String).Trim()
    if ($out) { Write-Output $out }
    $bad = $LASTEXITCODE -ne 0 -or ($s[0] -eq 'connect' -and $out -notmatch 'connected') -or ($s[0] -eq 'pair' -and $out -notmatch 'Successfully') -or ($s -contains 'install' -and $out -notmatch 'Success')
    if ($bad) {
      Write-Output 'Pasul acesta n-a mers. Pe televizor: modul pentru dezvoltatori și depanarea prin rețea trebuie să fie pornite, iar la întrebarea „Permiți depanarea?” apeși tu „Permite”.'
      exit 1
    }
  }
  Write-Output 'Gata: bara și screensaverul sunt permise, iar aplicația e deschisă pe televizor.'
} finally { Pop-Location }
