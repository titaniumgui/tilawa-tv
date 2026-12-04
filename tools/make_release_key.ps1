# SPDX-License-Identifier: GPL-3.0-or-later
# Creates a release signing key and keystore.properties. Run once, and back up both.
# The key is stored outside the project; keystore.properties is ignored by Git.
$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot -Parent
$store = Join-Path $env:USERPROFILE 'tilawa-tv-release.jks'
$props = Join-Path $project 'keystore.properties'
if (Test-Path $store) { throw "A key already exists at $store. It was not changed." }

$keytool = 'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe'
if (-not (Test-Path $keytool)) { $keytool = (Get-Command keytool).Source }

function Read-Secret($label) {
    $secure = Read-Host $label -AsSecureString
    [Runtime.InteropServices.Marshal]::PtrToStringBSTR([Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))
}
$password = Read-Secret 'New password (at least 6 characters, English letters, digits, symbols)'
if ($password -cne (Read-Secret 'Type it again')) { throw 'The passwords do not match.' }
if ($password -notmatch '^[\x21-\x7e]{6,}$') { throw 'Use at least 6 characters, with no spaces or non-English letters.' }

$env:TILAWA_STOREPASS = $password
try {
    & $keytool -genkeypair -keystore $store -storetype PKCS12 -alias tilawa -keyalg RSA -keysize 4096 -validity 10000 `
        -dname 'CN=Hassan Khallaf' -storepass:env TILAWA_STOREPASS -keypass:env TILAWA_STOREPASS
    if ($LASTEXITCODE -ne 0) { throw 'keytool failed.' }
} finally { Remove-Item Env:TILAWA_STOREPASS }

$escaped = $password.Replace('\', '\\')
$lines = "storeFile=$($store.Replace('\', '/'))", "storePassword=$escaped", 'keyAlias=tilawa', "keyPassword=$escaped"
[IO.File]::WriteAllLines($props, $lines)
Write-Host "`nKey created: $store"
Write-Host "Settings written: $props"
Write-Host 'Back up the key file and remember the password. Without them you cannot publish updates.'
