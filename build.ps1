$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$sdk = $env:ANDROID_HOME ?? [Environment]::GetEnvironmentVariable('ANDROID_HOME', 'User')
if (!$sdk) { throw 'Set ANDROID_HOME to the Android SDK directory.' }
$bt = Join-Path $sdk 'build-tools/35.0.0'
$jar = Join-Path $sdk 'platforms/android-35/android.jar'
New-Item -ItemType Directory -Force .tools | Out-Null
function Invoke-BuildTool($executable) {
    & $executable @args
    if ($LASTEXITCODE) { throw "$executable failed" }
}
foreach ($folder in 'out/compiled', 'out/tests/menu') {
    $dir = New-Item -ItemType Directory -Force $folder
    if ($dir.LinkType -or $dir.Parent.LinkType -or (Get-Item out).LinkType) { throw "Unexpected build directory link: $folder" }
    foreach ($class in Get-ChildItem -LiteralPath $dir.FullName -Recurse -File -Filter '*.class') {
        Remove-Item -LiteralPath $class.FullName
    }
}
Invoke-BuildTool "$bt/aapt2.exe" compile --dir res -o out/res.zip
Invoke-BuildTool "$bt/aapt2.exe" link -A assets --java out -I $jar --manifest AndroidManifest.xml -o out/base.apk out/res.zip
$sources = (Get-ChildItem src/*.java).FullName
Invoke-BuildTool javac --release 11 -encoding UTF-8 -classpath $jar -d out/compiled @sources out/app/tenpowermenu/R.java
$tests = Get-ChildItem tests/*Test.java
Invoke-BuildTool javac --release 11 -encoding UTF-8 -classpath out/compiled -d out/tests/menu $tests.FullName
foreach ($test in $tests) {
    Invoke-BuildTool java -cp 'out/compiled;out/tests/menu' "app.tenpowermenu.$($test.BaseName)"
}
Invoke-BuildTool jar cf out/code.jar -C out/compiled .
Invoke-BuildTool java -cp "$bt/lib/d8.jar" com.android.tools.r8.D8 --lib $jar --min-api 29 --output out out/code.jar
Invoke-BuildTool jar uf out/base.apk -C out classes.dex
Invoke-BuildTool jar uf out/base.apk LICENSE
Invoke-BuildTool "$bt/zipalign.exe" -f 4 out/base.apk out/aligned.apk
if (!(Test-Path .tools/debug.jks)) {
    Invoke-BuildTool keytool -genkeypair -keystore .tools/debug.jks -storepass android -keypass android -alias debug -dname CN=TenPowerMenu -keyalg RSA -validity 10000
}
Invoke-BuildTool java -jar "$bt/lib/apksigner.jar" sign --ks .tools/debug.jks --ks-pass pass:android --out out/TenPowerMenu.apk out/aligned.apk
Invoke-BuildTool java -jar "$bt/lib/apksigner.jar" verify --verbose out/TenPowerMenu.apk
