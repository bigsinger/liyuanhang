param(
    [string]$Adb = "D:\Android\Sdk\platform-tools\adb.exe",
    [string]$Apk = "$PSScriptRoot\..\app\build\outputs\apk\debug\app-debug.apk",
    [string]$EvidenceDir = "$PSScriptRoot\..\docs\test-evidence"
)

$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Path $EvidenceDir -Force | Out-Null

& $Adb install -r $Apk
& $Adb shell am force-stop com.bigsinger.liyuanhang
& $Adb shell monkey -p com.bigsinger.liyuanhang -c android.intent.category.LAUNCHER 1 | Out-Null
Start-Sleep -Seconds 6

function Key([int]$Code, [int]$DelayMs = 250) {
    & $Adb shell input keyevent $Code
    Start-Sleep -Milliseconds $DelayMs
}

function Shot([string]$Name) {
    & $Adb exec-out screencap -p > (Join-Path $EvidenceDir "$Name.png")
}

# Main: header -> tabs -> feature matrix -> genre row -> album row -> detail.
Shot "01-home"
20,22,22,20,22,20,20,20,22,23 | ForEach-Object { Key $_ }
Start-Sleep -Seconds 3
Shot "02-detail"

# Detail: action row -> episode row -> player.
Key 20
Key 20
Key 23 12000
Shot "03-player"

# Player: OK opens level 1; select 京剧 to open level 2.
Key 23
Key 20
Key 20
Key 23 3000
Shot "04-player-level2"

# Select second item, then reopen the menu and verify BACK only closes the panel.
Key 20
Key 23 6000
Shot "05-player-after-switch"
Key 23
Key 4
Key 4
Key 4

$activity = & $Adb shell dumpsys activity activities | Select-String "mResumedActivity"
$fatal = & $Adb logcat -d -t 3000 | Select-String "FATAL EXCEPTION|Process: com.bigsinger.liyuanhang"
Write-Output $activity
if ($fatal) { throw "Detected an Android crash: $fatal" }
Write-Output "Remote smoke test completed without a crash."
