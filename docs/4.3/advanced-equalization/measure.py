"""Run with Python 3, NumPy and Rust on the host. Only synthetic PCM is passed via stdin."""
from pathlib import Path
import json
import os
import subprocess
import numpy as np

out = Path(__file__).resolve().parent
project = out.parents[2] / "soundflow-core"
subprocess.run(["cargo", "build", "--locked", "--example", "measure_eq"], cwd=project, check=True)
exe = project / "target/debug/examples" / ("measure_eq.exe" if os.name == "nt" else "measure_eq")
rate, n = 48000, 65536
titles = ["Campana", "Estante grave", "Estante agudo", "Pasaaltos", "Pasabajos", "Muesca", "Cascada", "Compensada"]

def render(x):
    data = x.astype("<f4").tobytes()
    wet = subprocess.check_output([exe], input=data)
    assert wet[-len(data):] == data
    return np.frombuffer(wet, "<f4").reshape(10, -1).astype(float)

# Independent analog prototypes, without reading Rust coefficients.
def prototype(f, kind, center=1000., db=6., q=0.8):
    x = 1j * np.tan(np.pi * f / rate) / np.tan(np.pi * center / rate)
    a = 10**(db/40)
    mid = x/q
    poly = x*x+1
    if kind == 0:
        return (poly+a*mid)/(poly+mid/a)
    m = np.sqrt(a)*mid
    if kind == 1:
        return a*(x*x+m+a)/(a*x*x+m+1)
    if kind == 2:
        return a*(a*x*x+m+1)/(x*x+m+a)
    return (x*x if kind == 3 else 1 if kind == 4 else poly)/(poly+mid)

def combined(f):
    return prototype(f,0,850,6,1.6)*prototype(f,0,1150,5,1.4)*prototype(f,1,180,-3,0.71)

def db(h):
    return 20*np.log10(np.maximum(abs(h), 1e-14))

peak = abs(combined(np.linspace(0,rate/2,400001))).max()
def reference(f):
    return np.array([prototype(f,i) for i in range(6)]+[combined(f),combined(f)/peak])

f = np.fft.rfftfreq(n,1/rate)
impulse = np.zeros(n)
impulse[0] = 0.0625
h = np.fft.rfft(render(impulse)[:8],axis=1)/impulse[0]
ref = reference(f)
error = abs(h-ref)
valid = abs(ref) >= 0.001
phase = abs(np.angle(h[valid]/ref[valid],deg=True))
gainError = np.max(abs(db(ref[valid])-db(h[valid])))
print(error.max(),gainError,phase.max())
assert error.max() < 5e-5 and gainError < 0.002 and phase.max() < 0.01
dc = render(np.full(12288,0.125))[8]
jump = np.max(abs(np.diff(dc)))
assert jump < 0.001
t = np.arange(n)/rate
rng = np.random.default_rng(43)
pink = np.fft.irfft(np.fft.rfft(rng.normal(size=n))/np.sqrt(np.maximum(1.,f)),n)
fixtures = {
    "silencio": 0*t, "barrido": np.sin(2*np.pi*(20*t+9900*t*t/t[-1])),
    "blanco": rng.normal(size=n), "rosa": pink,
    "mezcla": sum(np.sin(2*np.pi*v*t) for v in (43,251,997,16991))
}
residual = {}
for name, signal in fixtures.items():
    x = (0.025*signal/max(1.,np.max(abs(signal)))).astype("<f4")
    wet = render(x)[:8]
    # Zero padding avoids circular wrap for these stable, decaying impulse responses.
    y = np.fft.irfft(reference(np.fft.rfftfreq(2*n,1/rate))*np.fft.rfft(x.astype(float),2*n),axis=1)[:,:n]
    residual[name] = float(np.max(abs(y-wet)))
    assert residual[name] < 2e-6
tone = 0.09*np.sin(2*np.pi*1000*np.arange(96000)/rate)
y = render(tone)[:8,-rate:]
spec = np.fft.rfft(y,axis=1)
harmonic = np.linalg.norm(spec[:7,2000:21000:1000],axis=1)/abs(spec[:7,1000])
# The notch removes the fundamental. Its THD quotient would be meaningless.
assert max(harmonic[[0,1,2,3,4,6]]) < 1e-5
stats = dict(errorComplejo=error.max(axis=1).tolist(), faseMaxGrados=float(phase.max()),
             errorDb=float(gainError), maxPasoDC=float(jump), picosError=residual,
             thd={titles[i]:float(harmonic[i]) for i in [0,1,2,3,4,6]}, picoCombinadoDb=float(db(peak)),
             bypass="igual en bytes")
(out/"medicion.json").write_text(json.dumps(stats, indent=2)+"\n",encoding="utf8")
print(json.dumps(stats))

svg=['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1080 1390">',
     '<rect width="1080" height="1390" rx="24" fill="#110f1e"/>',
     '<g font-family="system-ui,sans-serif" fill="#f6f3ff">']
def label(x,y,text,size=16,color="#f6f3ff"):
    svg.append(f'<text x="{x}" y="{y}" font-size="{size}" fill="{color}">{text}</text>')
label(40,50,"SOUNDFLOW    /    LABORATORIO DIGITAL     •     48 kHz     /     PCM F32",17,"#d5afff")
label(40,92,"Respuesta medida de los filtros",32)
label(40,124,"Magnitud en dB   ·   eje logarítmico en Hz   ·   impulso de 65 536 muestras   ·   referencia analógica bilineal",16)
def plot(i,title,x,series,low,high,ticks):
    X,Y = 84+(i%2)*524,200+(i//2)*242
    label(X,Y-21,title,21)
    for yy in [high,(low+high)/2,low]:
        z=Y+148*(high-yy)/(high-low)
        label(X-56,z+5,f"{yy:g}",13,"#c0b9d2")
        svg.append(f'<path d="M{X} {z}h426" stroke="#413956"/>')
    for xx,name in ticks:
        label(X+xx*426-7,Y+170,name,13,"#c0b9d2")
    for y,color in series:
        pts=" ".join(f"{X+426*u:.2f},{Y+148*v:.2f}" for u,v in zip(x,np.clip((high-y)/(high-low),0,1)))
        svg.append(f'<polyline fill="none" points="{pts}" stroke="{color}" stroke-width="2.4"/>')
idx = np.unique(np.round(np.geomspace(20,20000,440)*n/rate).astype(int))
x = np.log10(f[idx]/20)/3
ticks = [(np.log10(k/20)/3,str(k)) for k in (20,100,1000,10000,20000)]
for i,title in enumerate(titles):
    plot(i,title,x,[(db(h[i,idx]),"#e9a3ff" if i!=7 else "#68e6d4")],-30 if i in (3,4,5) else -12,10 if i in (3,4,5) else 12,ticks)
plot(8,"Error complejo máximo · dB",x,[(db(error[:,idx].max(axis=0)),"#68e6d4")],-180,-60,ticks)
plot(9,"Entrada y salida de EQ · nivel DC",np.linspace(0,1,512),[(dc[::24],"#f4afe6")],0.08,0.13,[(0,"0"),(.5,"128 ms"),(1,"256")])
label(40,1370,"La escala limita la vista. El archivo de medición conserva los errores sin recortar.",15,"#c0b9d2")
(out/"respuesta.svg").write_text("\n".join(svg+["</g></svg>"])+"\n",encoding="utf8")
