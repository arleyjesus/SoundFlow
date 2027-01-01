"""Run from the repository root. Python 3 standard library only."""
import math, pathlib, subprocess
root=pathlib.Path(__file__).resolve().parents[3]
out=pathlib.Path(__file__).parent
measured=subprocess.check_output(['cargo','run','--quiet','--locked','--example','response'],cwd=root/'soundflow-core',text=True)
curves={'LP':[], 'HP':[], 'Peak':[]}
err=0.
for line in measured.splitlines():
    k,f,y,*rest=line.split(',')
    if k=='gain':
        if int(rest[0])==0:
            assert float(rest[1])<=0.5
        continue
    hz,db=float(f),float(y)
    curves[k].append((hz,db))
    # Independent bilinear-transform magnitude via analog prototype.
    r=math.tan(math.pi*hz/48000)/math.tan(math.pi*1000/48000)
    d=(1-r*r)**2
    a=10**(6/40)
    e={'LP':1/(1+r**4),'HP':r**4/(1+r**4),'Peak':(d+2*r*r*a*a)/(d+2*r*r/(a*a))}[k]
    err=max(err,abs(db-10*math.log10(e)))
assert err<0.01 and all(len(v)==182 for v in curves.values())
print('max abs dB error',err)
(out/'response.csv').write_text(measured,encoding='utf8',newline='\n')
def x(f):return 90+850*math.log10(f/20)/3
def y(db):return 110+(10-db)*4.8
svg=['<svg xmlns="http://www.w3.org/2000/svg" width="1000" height="530" font-family="sans-serif" fill="#f0eafe"><rect width="100%" height="100%" rx="18" fill="#151326"/><text x="60" y="48" font-size="27" font-weight="bold">SoundFlow DSP · Respuesta al impulso</text><text x="60" y="80" font-size="16">48 kHz · corte a 1 kHz · Q 0,7071 · 4096 muestras · magnitud en dB</text>']
for db in range(-70,11,10):
    svg.append(f'<path d="M90 {y(db)}H940" stroke="#464258"/><text x="42" y="{y(db)+5}">{db}</text>')
for hz in [20,50,100,200,500,1000,2000,5000,10000,20000]:
    svg.append(f'<path d="M{x(hz)} 110V494" stroke="#464258"/><text text-anchor="middle" x="{x(hz)}" y="517">{hz}</text>')
for i,(k,c,name) in enumerate([('LP','#7de1c6','Pasabajos'),('HP','#c099ff','Pasaaltos'),('Peak','#fc88bf','Pico +6 dB')]):
    points=' '.join(f'{x(f):.1f},{y(db):.1f}' for f,db in sorted(curves[k]))
    svg.append(f'<polyline fill="none" stroke="{c}" stroke-width="3" points="{points}"/><text x="{590+i*122}" y="78" fill="{c}">{name}</text>')
(out/'response.svg').write_text(''.join(svg)+'</svg>\n',encoding='utf8',newline='\n')
