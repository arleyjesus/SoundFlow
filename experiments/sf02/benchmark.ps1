param([Parameter(Mandatory)][string]$Device)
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

$src="../../app/src/main/java"
java -Xmx512m -cp ($compiler -join ';') org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath $std -jvm-target 17 Bench.kt "$src/sf/Lab.kt" "$src/com/example/comarleyaetheraudio/domain/library/SearchIndex.kt" -d out/bench.jar
if ($LASTEXITCODE) {throw "Compiler"}
& "$env:ANDROID_HOME/build-tools/36.0.0/d8.bat" --min-api 24 --lib "$env:ANDROID_HOME/platforms/android-37.0/android.jar" --output out/bench.zip out/bench.jar $std
if ($LASTEXITCODE) {throw "D8"}
$abi=(adb -s $Device shell getprop ro.product.cpu.abi).Trim()
if ($abi -notin @("arm64-v8a","x86_64","armeabi-v7a","x86")) {throw "Unknown ABI"}
$folder="/data/local/tmp/sf02-"+[Guid]::NewGuid().ToString("N")
adb -s $Device shell mkdir $folder
if ($LASTEXITCODE) {throw "Temporary path"}
try {
    adb -s $Device push out/bench.zip "../../app/build/sfPilot/$abi/libsflab.so" "$folder/" | Out-Null
    if ($LASTEXITCODE) {throw "ADB push"}
    adb -s $Device shell "chmod 444 $folder/bench.zip && dalvikvm -Xmx256m -Djava.library.path=$folder -cp $folder/bench.zip sf.BenchKt"
    if ($LASTEXITCODE) {throw "ART"}
} finally {
    adb -s $Device shell "rm -f $folder/bench.zip $folder/libsflab.so && rmdir $folder"
}
