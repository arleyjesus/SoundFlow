param([string]$Device)
$ErrorActionPreference="Stop"
Set-Location $PSScriptRoot
$cache="$HOME/.gradle/caches/modules-2/files-2.1"
function Find-LabJar([string]$module,[string]$version,[string]$group="org.jetbrains.kotlin"){
    $file=Get-ChildItem "$cache/$group/$module/$version" -Recurse -Filter "$module-$version.jar" | Select-Object -First 1
    if (!$file) {throw "Missing $module $version. Run Gradle first."}
    return $file.FullName
}
$std=Find-LabJar kotlin-stdlib 2.2.10
$compiler=@($std)
foreach ($m in "kotlin-compiler-embeddable","kotlin-script-runtime","kotlin-reflect","kotlin-daemon-embeddable"){
    $compiler+=Find-LabJar $m 2.2.10
}
$compiler+=Find-LabJar kotlinx-coroutines-core-jvm 1.9.0 org.jetbrains.kotlinx
$compiler+=Find-LabJar annotations 13.0 org.jetbrains
New-Item -Force -ItemType Directory out | Out-Null
java -Xmx512m -cp ($compiler -join ';') org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath $std -jvm-target 17 Lab.kt -d out/lab.jar
if ($LASTEXITCODE){throw "Kotlin"}
if (!$Device) {
    cargo build --locked --release
    if ($LASTEXITCODE){throw "Cargo"}
    java -Xms64m -Xmx256m -cp "out/lab.jar;$std" sf.Lab "$pwd\target\release\sflab.dll"
    if ($LASTEXITCODE){throw "JVM"}
} else {
    & "$env:ANDROID_HOME/build-tools/36.0.0/d8.bat" --min-api 24 --lib "$env:ANDROID_HOME/platforms/android-37.0/android.jar" --output out/sflab.zip out/lab.jar $std
    if ($LASTEXITCODE){throw "D8"}
    $tmp="/data/local/tmp/sf01"
    adb -s $Device shell mkdir -p $tmp
    adb -s $Device push out/sflab.zip target/x86_64-linux-android/release/libsflab.so "$tmp/"
    if ($LASTEXITCODE){throw "ADB"}
    adb -s $Device shell "chmod 444 $tmp/sflab.zip && dalvikvm -Xmx256m -cp $tmp/sflab.zip sf.Lab $tmp/libsflab.so"
    if ($LASTEXITCODE){throw "ART"}
}
