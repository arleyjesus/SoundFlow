"""Verify final archives, including native dependencies extracted by AGP."""
import sys
import struct
import zipfile

with zipfile.ZipFile(sys.argv[1]) as z:
    expected = {"arm64-v8a", "x86", "armeabi-v7a", "x86_64"}
    for entry in z.namelist():
        if not entry.endswith(".so"):
            continue
        abi, name = entry.split("/")[-2:]
        if name == "libsflab.so":
            raise SystemExit("Unexpected pilot")
        lib = z.read(entry)
        if name == "libsoundflow_core.so":
            expected.remove(abi)
            if any(s not in lib for s in (b"Java_sf_SignalCore_measure", b"Java_sf_SignalCore_pcm", b"Java_sf_SignalCore_cascade", b"Java_sf_SignalCore_design")):
                raise SystemExit("Missing JNI entry")
        wide = lib[4] == 2
        off = struct.unpack_from("<Q" if wide else "<I", lib, 32 if wide else 28)[0]
        step, count = struct.unpack_from("<HH", lib, 54 if wide else 42)
        align = []
        for i in range(count):
            p = off + i * step
            if struct.unpack_from("<I", lib, p)[0] == 1:
                align.append(struct.unpack_from("<Q" if wide else "<I", lib, p + (48 if wide else 28))[0])
        print(entry, len(lib), align)
        if not align or min(align) < 16384:
            raise SystemExit("Incompatible ELF")
    if expected:
        raise SystemExit("Missing Core for " + str(expected))
