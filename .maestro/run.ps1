<#
.SYNOPSIS
  Runs Scanly's Maestro UI tests on one connected device or emulator.

.DESCRIPTION
  Every flow starts Scanly with cleared data, so this script first copies the app's data aside on
  the device and puts it back at the end, also after a failure or Ctrl+C. It creates new test
  documents for each run, puts them on the device, and removes them afterwards.

.EXAMPLE
  .maestro/run.ps1                     # the whole suite on the installed debug app
  .maestro/run.ps1 -Build              # build and install the debug app first
  .maestro/run.ps1 -Flow 04,06         # only the flows whose file name starts with 04 or 06
  .maestro/run.ps1 -Tags smoke         # only flows with a tag
#>
param(
    [string[]] $Flow,
    [string[]] $Tags,
    [string] $Serial,
    [switch] $Build
)
$ErrorActionPreference = 'Stop'
# adb and Maestro report problems on stderr and by exit code; both are checked here.
$PSNativeCommandUseErrorActionPreference = $false

$App = 'in.c1ph3rj.scanly'
$Here = $PSScriptRoot
$Root = Split-Path $Here -Parent
$Apk = Join-Path $Root 'app/build/outputs/apk/debug/app-debug.apk'
$Reports = Join-Path $Root 'build/maestro'
$Fixtures = Join-Path $Reports 'fixtures'
$Backup = '/data/local/tmp/scanly-maestro-backup.tar'
$Photos = '/sdcard/Pictures/ScanlyMaestro'
$Pdfs = '/sdcard/Download/ScanlyMaestro'
$Backups = Join-Path $Reports 'backups'
$EmptyMd5 = '^d41d8cd98f00b204e9800998ecf8427e '
$Marker = '/data/local/tmp/scanly-maestro-start'
$Scales = 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale'

function Find-Tool([string] $Name, [string[]] $Fallbacks) {
    $command = Get-Command $Name -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($command) { return $command.Source }
    foreach ($path in $Fallbacks) { if ($path -and (Test-Path $path)) { return $path } }
    throw "$Name was not found. Install it or add it to PATH."
}

function Invoke-Adb {
    $output = & $Adb -s $Serial @args 2>&1 | Out-String
    if ($LASTEXITCODE -ne 0) { throw "adb $args failed: $output" }
    return $output.Trim()
}

$Adb = Find-Tool 'adb' @("$env:ANDROID_HOME/platform-tools/adb.exe", "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe")
$Maestro = Find-Tool 'maestro' @("$HOME/.maestro/bin/maestro.bat", "$HOME/.maestro/bin/maestro")
$Python = Find-Tool 'python' @()

# `pwsh -File run.ps1 -Flow 04,06` passes one string, so split it here.
$Flow = @($Flow -split ',' | Where-Object { $_ })
$Tags = @($Tags -split ',' | Where-Object { $_ })

# One device, named or the only one connected.
if (-not $Serial) {
    $connected = @(& $Adb devices | Select-String '^(\S+)\s+device$' | ForEach-Object { $_.Matches[0].Groups[1].Value })
    if ($connected.Count -eq 0) { throw 'No device is connected. Start one first, for example: allpurpose-device start' }
    if ($connected.Count -gt 1) { throw "Several devices are connected ($($connected -join ', ')). Choose one with -Serial." }
    $Serial = $connected[0]
}

$flowFiles = @(Get-ChildItem (Join-Path $Here 'flows') -Filter '*.yaml' | Sort-Object Name)
if ($Flow) {
    $flowFiles = @($flowFiles | Where-Object { $name = $_.Name; $Flow | Where-Object { $name -like "$_*" } })
    if ($flowFiles.Count -eq 0) { throw "No flow file name starts with: $($Flow -join ', ')" }
}

if ($Build) {
    & (Join-Path $Root 'gradlew.bat') -p $Root assembleDebug --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'The debug build failed.' }
}
$installed = (& $Adb -s $Serial shell pm path $App 2>$null) -match '^package:'
if ($Build -or -not $installed) {
    if (-not (Test-Path $Apk)) { throw 'Scanly is not installed and there is no debug APK. Run again with -Build.' }
    Invoke-Adb install -r $Apk | Out-Null
}

# Only a debuggable app lets adb copy its data, and without a copy the flows would erase a library.
& $Adb -s $Serial shell run-as $App true 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) { throw "The installed Scanly is not a debug build, so its data can't be backed up. Nothing was changed." }
& $Adb -s $Serial shell "test -e $Backup" 2>&1 | Out-Null
if ($LASTEXITCODE -eq 0) {
    throw "A backup from an interrupted run is still on the device at $Backup. Restore or delete it first (see .maestro/README.md)."
}

$savedScales = @{}
# One "checksum path" line for every file in Scanly's data.
function Get-AppFiles {
    @((Invoke-Adb shell "run-as $App find . -type f -exec md5sum {} +") -split '\r?\n' | Where-Object { $_ } | Sort-Object)
}

$dataSaved = $false
$before = @()
$localBackup = $null
$bridge = $null
$airplane = $null
$exitCode = 1
$runId = Get-Date -Format 'MMddHHmmss'
try {
    # Files saved by the app during the run are the ones newer than this.
    Invoke-Adb shell touch $Marker | Out-Null
    Invoke-Adb shell am force-stop $App | Out-Null
    # Written under another name first, so a copy that stopped half way is never taken for a backup.
    $before = Get-AppFiles
    if ($before.Count -gt 0 -and -not ($before | Where-Object { $_ -notmatch $EmptyMd5 })) {
        throw "Every file in Scanly's data on the device is empty, so there is nothing sound to back up. Look into that first."
    }
    Invoke-Adb shell "run-as $App tar -cf - . > $Backup.part && mv $Backup.part $Backup && sync" | Out-Null
    # A second copy on this computer survives a device that crashes or is stopped.
    New-Item -ItemType Directory -Force $Backups | Out-Null
    $localBackup = Join-Path $Backups "scanly-$runId.tar"
    Invoke-Adb pull $Backup $localBackup | Out-Null
    $deviceSum = ((Invoke-Adb shell md5sum $Backup) -split '\s+')[0]
    if ((Get-FileHash $localBackup -Algorithm MD5).Hash -ne $deviceSum) { throw 'The backup did not copy to this computer correctly.' }
    $dataSaved = $true
    $cameraWasAllowed = (Invoke-Adb shell dumpsys package $App) -match 'android\.permission\.CAMERA: granted=true'

    foreach ($scale in $Scales) {
        $savedScales[$scale] = Invoke-Adb shell settings get global $scale
        Invoke-Adb shell settings put global $scale 0 | Out-Null
    }

    $airplane = Invoke-Adb shell settings get global airplane_mode_on

    if (Test-Path $Fixtures) { Remove-Item -Recurse -Force $Fixtures }
    & $Python (Join-Path $Here 'support/generate_fixtures.py') $Fixtures | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not create the test documents. They need Python with Pillow: python -m pip install pillow' }
    $words = Get-Content (Join-Path $Fixtures 'fixtures.json') -Raw | ConvertFrom-Json

    # The flows pick the newest photos. Dated tomorrow, the test pages stay the newest even after a
    # flow saved images of its own. Page 1 is the newest of the two.
    $tomorrow = (Get-Date).AddDays(1).ToString('yyyy-MM-dd')
    Invoke-Adb shell "rm -rf $Photos $Pdfs; mkdir -p $Photos $Pdfs" | Out-Null
    foreach ($page in 1, 2) {
        $photo = "$Photos/page-$page-$runId.png"
        Invoke-Adb push (Join-Path $Fixtures "page-$page.png") $photo | Out-Null
        Invoke-Adb shell "touch -d ${tomorrow}T12:0$(3 - $page):00 $photo" | Out-Null
    }
    Invoke-Adb push (Join-Path $Fixtures 'report.pdf') "$Pdfs/maestro-report-$runId.pdf" | Out-Null
    Invoke-Adb push (Join-Path $Fixtures 'letter.pdf') "$Pdfs/maestro-letter-$runId.pdf" | Out-Null
    Invoke-Adb shell content call --uri content://media --method scan_volume --arg external_primary | Out-Null

    $portFile = Join-Path $Reports 'bridge-port.txt'
    Remove-Item $portFile -ErrorAction SilentlyContinue
    $bridge = Start-Process $Python -PassThru -NoNewWindow -ArgumentList @(
        "`"$(Join-Path $Here 'support/device_bridge.py')`"", '--adb', "`"$Adb`"", '--serial', $Serial,
        '--run-id', $runId, '--port-file', "`"$portFile`"")
    for ($try = 0; $try -lt 50 -and -not (Test-Path $portFile); $try++) { Start-Sleep -Milliseconds 200 }
    if (-not (Test-Path $portFile)) { throw 'The device helper (support/device_bridge.py) did not start.' }
    Start-Sleep -Milliseconds 200
    $port = (Get-Content $portFile -Raw).Trim()

    $arguments = @(
        '--device', $Serial, 'test',
        '--format', 'junit', '--output', (Join-Path $Reports 'report.xml'),
        '--test-output-dir', (Join-Path $Reports 'runs'),
        '-e', "RUN_ID=$runId", '-e', "SHOP=$($words.shop)", '-e', "CUSTOMER=$($words.customer)",
        '-e', "SECOND_WORD=$($words.secondWord)", '-e', "BRIDGE=http://127.0.0.1:$port"
    )
    if ($Tags) { $arguments += @('--include-tags', ($Tags -join ',')) }
    # With -Flow the files are named; otherwise the folder runs with config.yaml.
    $arguments += if ($Flow) { $flowFiles.FullName } else { $Here }
    # Maestro can leave a full APK per permission check on Windows. Once its JVM exits,
    # the file handles are closed and we can safely remove just this run's scratch files.
    $tempName = 'tmp-' + [guid]::NewGuid().ToString('N')
    $tempDir = New-Item -ItemType Directory -Path (Join-Path $Reports $tempName)
    $previousOpts = $env:MAESTRO_OPTS
    try {
        $env:MAESTRO_OPTS = "$previousOpts `"-Djava.io.tmpdir=$($tempDir.FullName)`""
        & $Maestro @arguments
        $exitCode = $LASTEXITCODE
    }
    finally {
        $env:MAESTRO_OPTS = $previousOpts
        try {
            $path = $tempDir.FullName
            if ($path -ne (Join-Path $Reports $tempName) -or $tempDir.LinkType) {
                throw "Unexpected Maestro temporary directory: $path"
            }
            Remove-Item -LiteralPath $path -Recurse -Force -ErrorAction Stop
        }
        catch { Write-Warning "Could not clean Maestro temporary files in $path. $_" }
    }
}
finally {
    # Each step runs even if the one before it failed; the app's data matters most and goes first.
    $problems = @()
    if ($bridge -and -not $bridge.HasExited) { Stop-Process -Id $bridge.Id -ErrorAction SilentlyContinue }
    try { Invoke-Adb shell 'wm size reset; wm density reset' | Out-Null } catch { $problems += "The screen size was not reset. $_" }
    if ($airplane -eq '0') {
        try { Invoke-Adb shell cmd connectivity airplane-mode disable | Out-Null } catch { $problems += "Airplane mode was not turned off. $_" }
    }
    if ($dataSaved) {
        try {
            Invoke-Adb shell am force-stop $App | Out-Null
            Invoke-Adb shell pm clear $App | Out-Null
            # Without sync, stopping the emulator soon after this leaves the restored files empty.
            Invoke-Adb shell "cat $Backup | run-as $App tar -xf - && sync" | Out-Null
            $after = Get-AppFiles
            if (Compare-Object @($before) @($after)) { throw 'The restored files differ from the ones backed up.' }
            Invoke-Adb shell rm -f $Backup | Out-Null
            Write-Output "Scanly's data is back: $($after.Count) files, contents checked. Copy kept at $localBackup"
            if ($cameraWasAllowed) { Invoke-Adb shell pm grant $App android.permission.CAMERA | Out-Null }
        } catch { $problems += "Scanly's data was not restored; copies are at $Backup on the device and $localBackup here. $_" }
    }
    foreach ($scale in $savedScales.Keys) {
        try {
            $value = $savedScales[$scale]
            if ($value -eq 'null') { Invoke-Adb shell settings delete global $scale | Out-Null }
            else { Invoke-Adb shell settings put global $scale $value | Out-Null }
        } catch { $problems += "$scale was not reset. $_" }
    }
    try {
        Invoke-Adb shell "rm -rf $Photos $Pdfs; for folder in /sdcard/Download/Scanly /sdcard/Pictures/Scanly; do test -d `$folder && find `$folder -type f -newer $Marker -delete; done; rmdir /sdcard/Pictures/Scanly 2>/dev/null; rm -f $Marker" | Out-Null
        Invoke-Adb shell content call --uri content://media --method scan_volume --arg external_primary | Out-Null
    } catch { $problems += "The test documents were not removed. $_" }
    if ($problems) { $exitCode = 1; $problems | ForEach-Object { Write-Warning $_ } }
}
Write-Output "Report: $(Join-Path $Reports 'report.xml')"
exit $exitCode
