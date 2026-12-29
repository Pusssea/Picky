# Run with adb on PATH from the Picky AVD sorting screen, 0/16, 720x1520.
# Each accepted swipe is followed by undo. Use a disposable test session.
param([Parameter(Mandatory)][string]$OutputDirectory,
      [string]$Serial='emulator-5562',[string]$Adb='adb',[switch]$Record,
      [switch]$Stages)
if ($Stages -and $Record) { throw 'Record and Stages are separate passes' }
$ErrorActionPreference='Stop'
function Invoke-DeviceCommand {
    $result = & $Adb -s $Serial @args
    if ($LASTEXITCODE -ne 0) { throw "adb failed: $args" }
    $result
}
if ($Serial -notmatch '^emulator-[0-9]+$' -or
    (Invoke-DeviceCommand shell getprop ro.boot.qemu.avd_name | Select-Object -First 1).Trim() -ne 'Picky' -or
    (Invoke-DeviceCommand shell wm size | Select-Object -Last 1) -notmatch '720x1520' -or
    !(Invoke-DeviceCommand shell dumpsys window | Select-String 'mCurrentFocus=.*com.picky/')) {
    throw 'Expected Picky AVD, 720x1520, app in foreground'
}
$dir = New-Item -ItemType Directory -Path $OutputDirectory
$actions = @(
    'input swipe 360 700 360 624 480'
    'input swipe 360 700 36 680 760'
    'input tap 655 90'
    'input swipe 360 700 690 720 140'
    'input tap 655 90'
    'input swipe 360 700 360 175 650'
    'input tap 655 90'
)
$sequence = $actions -join '; sleep 0.85; '
if ($Stages) { $sequence = ($actions[0..2] -join '; sleep 1; ') + '; sleep 1' }
$sequence | Set-Content "$dir/sequence.txt"
if ($Stages) {
    # Isolate the first three actions. Keep frame timestamps in ns until subtraction.
    $labels = 'cancel','left','undo'
    $summary = foreach ($round in 1..3) {
        foreach ($index in 0..2) {
            $name = $labels[$index] + $round
            Invoke-DeviceCommand shell dumpsys gfxinfo com.picky reset | Out-Null
            Invoke-DeviceCommand shell "$($actions[$index]); sleep 1"
            $dump = Invoke-DeviceCommand shell dumpsys gfxinfo com.picky framestats
            $dump | Set-Content "$dir/$name.txt"
            Invoke-DeviceCommand shell screencap -p /data/local/tmp/picky-stage.png
            Invoke-DeviceCommand pull /data/local/tmp/picky-stage.png "$dir/$name.png" | Out-Null
            $header = ($dump -match '^Flags,')[0].TrimEnd(',')
            $frames = @($dump -match '^0,' | ConvertFrom-Csv -Header ($header.Split(',')))
            if (!$frames.Count -or !$frames[0].SyncQueued) { throw 'Unexpected gfxinfo format' }
            $peak = $frames | Sort-Object { [long]$_.SyncQueued - [long]$_.HandleInputStart } -Descending |
                Select-Object -First 1
            [pscustomobject]@{
                Action = $name
                Rows = $frames.Count
                PeakAtMs = [math]::Round(([long]$peak.IntendedVsync - [long]$frames[0].IntendedVsync)/1e6,1)
                PeakUiMs = [math]::Round(([long]$peak.SyncQueued - [long]$peak.HandleInputStart)/1e6,1)
            }
        }
    }
    $summary | Export-Csv "$dir/peaks.csv" -NoTypeInformation
    $summary
    return
}
if ($Record) {
    Invoke-DeviceCommand shell "screenrecord --time-limit 14 /data/local/tmp/picky-b01.mp4 & sleep 1; $sequence; wait"
    Invoke-DeviceCommand pull /data/local/tmp/picky-b01.mp4 "$dir/swipes.mp4"
} else {
    Invoke-DeviceCommand shell dumpsys gfxinfo com.picky reset | Out-Null
    Invoke-DeviceCommand shell "$sequence; sleep 1"
    Invoke-DeviceCommand shell dumpsys gfxinfo com.picky framestats | Set-Content "$dir/frames.txt"
    Start-Sleep 2
    Invoke-DeviceCommand shell dumpsys gfxinfo com.picky | Set-Content "$dir/idle.txt"
    Get-Content "$dir/frames.txt" -TotalCount 13 | Select-String 'Total frames rendered|Janky frames:|percentile:'
    Get-Content "$dir/idle.txt" -TotalCount 8 | Select-String 'Total frames rendered'
}
Invoke-DeviceCommand shell screencap -p /data/local/tmp/picky-b01.png
Invoke-DeviceCommand pull /data/local/tmp/picky-b01.png "$dir/end.png"
