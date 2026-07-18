param(
    [string]$Adb = "D:\Android\Sdk\platform-tools\adb.exe",
    [string]$Apk = "$PSScriptRoot\..\app\build\outputs\apk\release\app-release.apk",
    [string]$EvidenceDir = "$PSScriptRoot\..\docs\test-evidence"
)

$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Path $EvidenceDir -Force | Out-Null

& $Adb install -r $Apk
& $Adb shell am force-stop com.bigsinger.liyuanhang
& $Adb shell am start -S -W -n com.bigsinger.liyuanhang/.MainActivity `
    -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER | Out-Null
Start-Sleep -Seconds 6

function Key([int]$Code, [int]$DelayMs = 250) {
    & $Adb shell input keyevent $Code
    Start-Sleep -Milliseconds $DelayMs
}

function Shot([string]$Name) {
    & $Adb exec-out screencap -p > (Join-Path $EvidenceDir "$Name.png")
}

# Main: header -> tabs -> featured hero -> detail.
Shot "01-home"
20,20,23 | ForEach-Object { Key $_ }
Start-Sleep -Seconds 3
Shot "02-detail"

# Detail: back button -> play action -> player.
Key 20
Key 23 10000
Shot "03-player"

# Player: OK opens level 1.
Key 23
Shot "04-player-level1"

# Select 黄梅戏 in level 1; its real albums load in level 2.
1..5 | ForEach-Object { Key 20 }
Key 23 4000
Shot "05-player-level2"

# Select a real album, then reopen the menu and verify BACK only closes the panel.
1..5 | ForEach-Object { Key 20 }
Key 23 8000
Shot "06-player-after-switch"
Key 23
Key 4
Key 4
Key 4

$activity = & $Adb shell dumpsys activity activities | Select-String "mResumedActivity"
$fatal = & $Adb logcat -d -t 3000 | Select-String "FATAL EXCEPTION|Process: com.bigsinger.liyuanhang"
Write-Output $activity
if ($fatal) { throw "Detected an Android crash: $fatal" }
Write-Output "Remote smoke test completed without a crash."
