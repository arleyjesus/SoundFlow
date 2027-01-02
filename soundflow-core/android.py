"""Build and verify the four Android cdylibs. Called by Gradle for every variant."""
from pathlib import Path
import os, subprocess as sp, sys, shutil
root=Path(__file__).resolve().parent
ndk=Path(os.environ["ANDROID_NDK_HOME"])
host={"linux":"linux-x86_64","win32":"windows-x86_64","darwin":"darwin-x86_64"}[sys.platform]
bin_dir=ndk/"toolchains/llvm/prebuilt"/host/"bin"
if not bin_dir.is_dir():raise SystemExit("Set ANDROID_NDK_HOME to the installed NDK")
dest=root.parent/"app/build/nativeCore"
targets={"arm64-v8a":"aarch64-linux-android","armeabi-v7a":"armv7-linux-androideabi","x86":"i686-linux-android","x86_64":"x86_64-linux-android"}
for abi,t in targets.items():
    linker=t.replace("armv7-linux","armv7a-linux")+"24-clang"+(".cmd" if os.name=="nt" else "")
    env=os.environ.copy()
    prefix="CARGO_TARGET_"+t.upper().replace("-","_")
    env[prefix+"_LINKER"]=str(bin_dir/linker)
    env[prefix+"_RUSTFLAGS"]="-C link-arg=-Wl,-z,max-page-size=16384"
    sp.run(["cargo","build","--release","--locked","--target",t,"--target-dir",str(root/"target")],env=env,cwd=root,check=True)
    lib=root/"target"/t/"release/libsoundflow_core.so"
    def run(tool,*params):
        exe=bin_dir/(tool+(".exe" if os.name=="nt" else ""))
        return sp.check_output([str(exe),*params,str(lib)],text=True)
    loads=[x.split()[-1] for x in run("llvm-readelf","-lW").splitlines() if x.strip().startswith("LOAD")]
    if not loads or any(int(x,16)<16384 for x in loads):raise SystemExit("ELF alignment "+abi)
    symbols=run("llvm-nm","-D")
    if any(" T Java_sf_SignalCore_"+s not in symbols for s in ("measure","pcm","design","cascade")):raise SystemExit("JNI symbol "+abi)
    (dest/abi).mkdir(parents=True,exist_ok=True)
    shutil.copyfile(lib,dest/abi/lib.name)
    print(abi,lib.stat().st_size,"bytes",loads,flush=True)
