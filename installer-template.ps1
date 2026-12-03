# install-give-1.0.0.ps1  -  installs the Give mod (press F7 in a singleplayer world for a menu of every item).
#   Regular game build (v1.11)   -> C:\EdenMods\mods\give              ("Give (1.11)")
#   Steam beta build (1.11d)     -> C:\EdenMods [BETA]\mods\give       ("Give (1.11d beta)")
# Both are also saved in C:\EdenMods\mods\_all-versions (and added to its INDEX.csv / INDEX.md).
# Works while the game runs (warns only; a new mod is read at the next game start). Backs up first.
# Never touches launch.vbs, launch.bat, loader.properties, disabled-mods.txt, mod-switches.txt (in either folder) or the game folder.
# Needs the zip in %USERPROFILE%\edenmods-transfer\.
$ErrorActionPreference = 'Stop'
$d  = 'C:\EdenMods'
$bd = 'C:\EdenMods [BETA]'
$t  = Join-Path $env:USERPROFILE 'edenmods-transfer'
$zip = Join-Path $t 'give-1.0.0-install.zip'
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$bk = Join-Path $d "backups\before-give-$stamp"
$expectZip     = '@ZIP@'
$expectPubJar  = '@PUBJAR@'
$expectBetaJar = '@BETAJAR@'
$protected = 'launch.vbs','launch.bat','loader.properties','disabled-mods.txt','mod-switches.txt'
$utf8 = New-Object Text.UTF8Encoding($false)
$todo = @()

function Get-Prot($root) {   # hashes of the files that must never change
  $h = @{}
  foreach ($f in $protected) { $p = Join-Path $root $f; if (Test-Path -LiteralPath $p) { $h[$f] = (Get-FileHash -LiteralPath $p).Hash } }
  return $h
}
function Compare-Prot($label, $root, $before) {
  foreach ($f in $protected) {
    $p = Join-Path $root $f
    if ($before.ContainsKey($f)) {
      if (-not (Test-Path -LiteralPath $p) -or (Get-FileHash -LiteralPath $p).Hash -ne $before[$f]) { Write-Warning "$label $f CHANGED" } else { "$label $f unchanged" }
    } elseif (Test-Path -LiteralPath $p) { Write-Warning "$label $f appeared" }
  }
}
function Replace-Folder($src, $dst) {   # new folder in place; the old one is renamed aside first. Returns $false (and stages) when files are locked
  $name = Split-Path $dst -Leaf
  $parent = Split-Path $dst -Parent
  $stage = Join-Path $parent "_staged-$name"
  $aside = Join-Path $parent "_old-$name-$stamp"
  if (Test-Path -LiteralPath $stage) { Remove-Item -LiteralPath $stage -Recurse -Force }
  Copy-Item -LiteralPath $src -Destination $stage -Recurse -Force
  try {
    if (Test-Path -LiteralPath $dst) { Rename-Item -LiteralPath $dst -NewName (Split-Path $aside -Leaf) }
    Rename-Item -LiteralPath $stage -NewName $name
    Remove-Item -LiteralPath $aside -Recurse -Force -ErrorAction SilentlyContinue
    return $true
  } catch {
    if (-not (Test-Path -LiteralPath $dst) -and (Test-Path -LiteralPath $aside)) { Rename-Item -LiteralPath $aside -NewName $name }
    return $false
  }
}
function Sha($p) { return (Get-FileHash -LiteralPath $p).Hash.ToLower() }

# --- 1. game running? warn only
$gameUp = @(Get-Process -ErrorAction SilentlyContinue | Where-Object { ($_.ProcessName -like 'EdenCrafters*') -or ($_.ProcessName -like '*Alchemist*') }).Count -gt 0
if ($gameUp) { Write-Warning 'The game is running. Installing anyway: the new mod is read the next time the game starts.' }

# --- 2. checks
if (-not (Test-Path -LiteralPath $zip)) { throw "Missing $zip" }
if ((Get-FileHash -LiteralPath $zip).Hash.ToUpper() -ne $expectZip) { throw 'Zip hash mismatch' }
if (-not (Test-Path -LiteralPath "$d\mods")) { throw "$d\mods not found" }
$haveBeta = Test-Path -LiteralPath "$bd\mods"
if (-not $haveBeta) { Write-Warning "$bd\mods not found: only the regular build is installed." }

# --- 3. backup first (aborts on failure)
New-Item -ItemType Directory -Force $bk | Out-Null
New-Item -ItemType Directory -Force "$bk\mods" | Out-Null
foreach ($e in Get-ChildItem -LiteralPath "$d\mods" -Force) { if ($e.Name -ne '_all-versions') { Copy-Item -LiteralPath $e.FullName -Destination "$bk\mods\$($e.Name)" -Recurse -Force } }
New-Item -ItemType Directory -Force "$bk\_all-versions-index" | Out-Null
foreach ($f in 'INDEX.csv','INDEX.md') { $p = "$d\mods\_all-versions\$f"; if (Test-Path -LiteralPath $p) { Copy-Item -LiteralPath $p -Destination "$bk\_all-versions-index\$f" -Force } }
foreach ($f in ($protected + 'EdenModLoader.jar')) { if (Test-Path -LiteralPath "$d\$f") { Copy-Item -LiteralPath "$d\$f" -Destination "$bk\$f" -Force } }
if ($haveBeta) {
  New-Item -ItemType Directory -Force "$bk\EdenMods-BETA\mods" | Out-Null
  foreach ($e in Get-ChildItem -LiteralPath "$bd\mods" -Force) { Copy-Item -LiteralPath $e.FullName -Destination "$bk\EdenMods-BETA\mods\$($e.Name)" -Recurse -Force }
  foreach ($f in ($protected + 'EdenModLoader.jar')) { if (Test-Path -LiteralPath "$bd\$f") { Copy-Item -LiteralPath "$bd\$f" -Destination "$bk\EdenMods-BETA\$f" -Force } }
}
'backup: ' + $bk
$beforePub  = Get-Prot $d
$beforeBeta = if ($haveBeta) { Get-Prot $bd } else { @{} }

# --- 4. unpack and verify
$s = Join-Path $t "give-extract-$stamp"
if (Test-Path -LiteralPath $s) { Remove-Item -LiteralPath $s -Recurse -Force }
Expand-Archive -LiteralPath $zip -DestinationPath $s
$pubSrc  = Join-Path $s 'public\mods\give'
$betaSrc = Join-Path $s 'beta\mods\give'
foreach ($p in $pubSrc, $betaSrc) { if (-not (Test-Path -LiteralPath "$p\mod.json")) { throw "Zip is missing $p (nothing was changed)" } }
if ((Sha "$pubSrc\give-1.0.0-game1.11.jar")  -ne $expectPubJar.ToLower())  { throw 'Regular jar hash mismatch (nothing was changed)' }
if ((Sha "$betaSrc\give-1.0.0-game1.11d.jar") -ne $expectBetaJar.ToLower()) { throw 'Beta jar hash mismatch (nothing was changed)' }
$extra = @(Get-ChildItem -LiteralPath $s -Recurse -File | Where-Object { $_.FullName -notlike "$pubSrc*" -and $_.FullName -notlike "$betaSrc*" })
if ($extra.Count -gt 0) { throw 'Zip contains unexpected files (nothing was changed)' }

# --- 5. install (settings in an existing give.properties are kept)
foreach ($pair in @(@($pubSrc, "$d\mods\give", 'regular (1.11)'), @($betaSrc, "$bd\mods\give", 'beta (1.11d)'))) {
  if ($pair[2] -like 'beta*' -and -not $haveBeta) { continue }
  $old = Join-Path $pair[1] 'give.properties'
  if (Test-Path -LiteralPath $old) { Copy-Item -LiteralPath $old -Destination (Join-Path $pair[0] 'give.properties') -Force }
  if (Replace-Folder $pair[0] $pair[1]) { 'Give ' + $pair[2] + ' installed in ' + $pair[1] } else { $todo += $pair[2]; 'Give ' + $pair[2] + ': folder in use, staged as _staged-give next to it' }
}

# --- 6. save both in _all-versions and add them to its index
try {
  $arc = "$d\mods\_all-versions"
  New-Item -ItemType Directory -Force $arc | Out-Null
  $pubJarSha  = Sha "$pubSrc\give-1.0.0-game1.11.jar"
  $betaJarSha = Sha "$betaSrc\give-1.0.0-game1.11d.jar"
  $pubMjSha   = Sha "$pubSrc\mod.json"
  $betaMjSha  = Sha "$betaSrc\mod.json"
  foreach ($x in @(@($pubSrc, 'give-1.0.0-game1.11'), @($betaSrc, 'give-1.0.0-game1.11d'))) {
    $dst = Join-Path $arc $x[1]
    if (Test-Path -LiteralPath $dst) { Remove-Item -LiteralPath $dst -Recurse -Force }
    Copy-Item -LiteralPath $x[0] -Destination $dst -Recurse -Force
  }
  $csv = "$arc\INDEX.csv"
  if (-not (Test-Path -LiteralPath $csv)) { [IO.File]::WriteAllText($csv, "mod,mod_name,mod_version,game_version,folder,jar,jar_sha256,modjson_sha256,source`r`n", $utf8) }
  $ct = [IO.File]::ReadAllText($csv)
  if ($ct -notmatch 'give-1\.0\.0-game1\.11,') {
    if (-not $ct.EndsWith("`n")) { $ct += "`r`n" }
    $ct += "give,Give (1.11),1.0.0,1.11,give-1.0.0-game1.11,give-1.0.0-game1.11.jar,$pubJarSha,$pubMjSha,install-suite/give-1.0.0-install.zip:public/mods/give/`r`n"
    $ct += "give,Give (1.11d beta),1.0.0-1.11d,1.11d (Steam beta 27088052),give-1.0.0-game1.11d,give-1.0.0-game1.11d.jar,$betaJarSha,$betaMjSha,install-suite/give-1.0.0-install.zip:beta/mods/give/`r`n"
    [IO.File]::WriteAllText($csv, $ct, $utf8)
  }
  $md = "$arc\INDEX.md"
  if (Test-Path -LiteralPath $md) {
    $lines = New-Object System.Collections.Generic.List[string]
    foreach ($l in ([IO.File]::ReadAllText($md) -split "`r?`n")) { $lines.Add($l) }
    if (-not ($lines -match 'give-1\.0\.0-game1\.11 ')) {
      $last = -1
      for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i].StartsWith('| ')) { $last = $i } }
      $r1 = "| give | Give (1.11) | 1.0.0 | 1.11 | give-1.0.0-game1.11 | give-1.0.0-game1.11.jar | $pubJarSha |"
      $r2 = "| give | Give (1.11d beta) | 1.0.0-1.11d | 1.11d (Steam beta 27088052) | give-1.0.0-game1.11d | give-1.0.0-game1.11d.jar | $betaJarSha |"
      if ($last -ge 0) { $lines.Insert($last + 1, $r2); $lines.Insert($last + 1, $r1) } else { $lines.Add($r1); $lines.Add($r2) }
      [IO.File]::WriteAllText($md, (($lines.ToArray()) -join "`n"), $utf8)
    }
  }
  '_all-versions: give-1.0.0-game1.11 and give-1.0.0-game1.11d saved and listed in INDEX.csv / INDEX.md'
} catch { Write-Warning "Could not update _all-versions: $_" }

# --- 7. report
Compare-Prot 'C:\EdenMods' $d $beforePub
if ($haveBeta) { Compare-Prot 'C:\EdenMods [BETA]' $bd $beforeBeta }
'installed jars:'
if (Test-Path -LiteralPath "$d\mods\give\give-1.0.0-game1.11.jar")  { '  public ' + (Sha "$d\mods\give\give-1.0.0-game1.11.jar") }
if ($haveBeta -and (Test-Path -LiteralPath "$bd\mods\give\give-1.0.0-game1.11d.jar")) { '  beta   ' + (Sha "$bd\mods\give\give-1.0.0-game1.11d.jar") }
'mods now in C:\EdenMods\mods:'; Get-ChildItem -LiteralPath "$d\mods" -Directory | Where-Object { $_.Name -notlike '_*' } | ForEach-Object { '  ' + $_.Name }
if ($haveBeta) { 'mods now in C:\EdenMods [BETA]\mods:'; Get-ChildItem -LiteralPath "$bd\mods" -Directory | Where-Object { $_.Name -notlike '_*' } | ForEach-Object { '  ' + $_.Name } }
if ($todo.Count -gt 0) { 'NOT FINISHED (files in use): ' + ($todo -join ', ') + '. Close the game and run this script again.' }
if ($gameUp) { 'The running game does not have Give yet: restart it, load a world and press F7.' } else { 'Start the game, load a world and press F7.' }
'game folder untouched'
