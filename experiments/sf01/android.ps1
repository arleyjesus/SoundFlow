param([Parameter(Mandatory)][string]$Ndk)
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
$bin = (Resolve-Path "$Ndk/toolchains/llvm/prebuilt/windows-x86_64/bin").Path
$targets = @{"arm64-v8a"="aarch64-linux-android"; "armeabi-v7a"="armv7-linux-androideabi"; "x86_64"="x86_64-linux-android"; "x86"="i686-linux-android"}
foreach ($abi in $targets.Keys | Sort-Object) {
    $target = $targets[$abi]
    $cc = $target.Replace('armv7-linux','armv7a-linux')
    $key = $target.ToUpperInvariant().Replace('-','_')
    Set-Item "env:CARGO_TARGET_${key}_LINKER" "$bin/${cc}24-clang.cmd"
    Set-Item "env:CARGO_TARGET_${key}_RUSTFLAGS" "-C link-arg=-Wl,-z,max-page-size=16384"
    cargo build --release --locked --target $target
    if ($LASTEXITCODE) { throw "Build $abi" }
    $lib = "target/$target/release/libsflab.so"
    $dest = "../../app/build/sfPilot/$abi"
    New-Item -Force -ItemType Directory $dest | Out-Null
    Copy-Item -LiteralPath $lib -Destination $dest
    $segments = & "$bin/llvm-readelf.exe" -lW $lib | Select-String '^\s+LOAD'
    if (!$segments -or ($segments | Where-Object {$_ -notmatch '0x4000\s*$|0x10000\s*$'})) {throw "Alignment $abi"}
    if (!(& "$bin/llvm-nm.exe" -D $lib | Select-String " T Java_sf_Lab_run")) {throw "JNI $abi"}
    Write-Output "$abi $((Get-Item $lib).Length) B $((Get-FileHash $lib).Hash) LOAD 16K+"
}
