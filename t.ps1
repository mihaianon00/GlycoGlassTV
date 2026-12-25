# SPDX-License-Identifier: GPL-3.0-only
# Probele și compilarea GlycoGlass TV. .\t.ps1 = testele pe laptop; .\t.ps1 apk = fișierul pentru televizor.
# --offline: nu descarcă nimic; dacă lipsește ceva, se oprește și întrebăm întâi.
param([string]$what = 'test')
$env:JAVA_HOME = 'C:\Android\jdk-21'
$env:ANDROID_HOME = 'C:\Android\sdk'
$task = if ($what -eq 'apk') { 'assembleDebug' } else { 'testDebugUnitTest' }
& "$PSScriptRoot\gradlew.bat" --offline --console=plain $task
exit $LASTEXITCODE
