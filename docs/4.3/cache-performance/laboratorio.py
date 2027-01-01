"""Run on the dedicated, disposable SFSign35 AVD only. Host must validate -read-only."""
from pathlib import Path
import json, subprocess as sp, sys, os, time, re, ctypes
from PIL import Image
import io
q=Path.cwd()
serial='emulator-5576'
pkg='com.example.comarleyaetheraudio'
data='/data/user/0/'+pkg
adb=[os.environ['ADB'],'-s',serial]
tag=sys.argv[1]
assert tag in ['base','final','dsp']
def run(*args):
 return sp.check_output(adb+list(args),timeout=100).decode('utf8','replace').strip()
def sh(cmd):
 return run('shell',cmd)
assert run('emu','avd','name').splitlines()[0]=='SFSign35' and sh('getprop ro.kernel.qemu')=='1'
assert sh('id -u')=='0' and os.environ.get('SF_DISPOSABLE')=='SFSign35-read-only'
assert sh('ls /sdcard/Music/SF_tonos/*.mp3|wc -l')=='6'
assert 'versionCode='+('49' if tag=='base' else '50')+' ' in sh('dumpsys package '+pkg+'|grep versionCode')
def power():
 status=(ctypes.c_byte*12)()
 return status[0] if ctypes.windll.kernel32.GetSystemPowerStatus(ctypes.byref(status)) else -1
def shot(label):
 b=sp.check_output(adb+['exec-out','screencap','-p'],timeout=20)
 im=Image.open(io.BytesIO(b));assert im.size==(1220,2712)
 im.thumbnail((330,740));im.save(q/(label+'.webp'))
def observe(label,action):
 pid=sh('pidof '+pkg)
 assert pid.isnumeric() and pkg in sh('dumpsys window|grep mCurrentFocus')
 def meters():
  a=sh(f'cat /proc/uptime;cat /proc/{pid}/stat;cat /proc/{pid}/io').splitlines()
  return [float(a[0].split()[0]),sum(map(int,a[1].split()[13:15])),int(a[2].split()[1]),int(a[4].split()[1])]
 ac=power()
 sh('dumpsys gfxinfo '+pkg+' reset >/dev/null')
 start=meters()
 sh(action+';sleep 0.65')
 end=meters()
 gfx=sh('dumpsys gfxinfo '+pkg)
 assert sh('pidof '+pkg)==pid
 (q/(label+'.gfx')).write_text(gfx,encoding='utf8')
 def num(pattern,txt=gfx):
  z=re.search(pattern,txt);return int(z[1]) if z else None
 mem=sh('dumpsys meminfo '+pid)
 disk=sh(f'cd {data}/cache/album_covers;ls -1|wc -l;du -sk .|cut -f1')
 stat=sh('logcat -b events -d |grep -E "am_anr|am_crash" |grep '+pkg+'|wc -l')
 t=end[0]-start[0]
 stats=dict(power=[ac,power()],elapsed=round(t,2),cpuPct=round((end[1]-start[1])/t,1),rchar=end[2]-start[2],syscr=end[3]-start[3],pssKiB=num(r'TOTAL PSS:\s+(\d+)',mem),janky=num(r'Janky frames: (\d+)'),frames=num(r'Total frames rendered: (\d+)'),files=int(disk.splitlines()[0]),KiB=int(disk.splitlines()[1]),errors=int(stat))
 for k in (50,95,99): stats['p'+str(k)]=num(str(k)+r'th percentile: (\d+)ms')
 print(label,stats,flush=True)
 (q/(label+'.json')).write_text(json.dumps(stats))
def launch():
 sh('monkey -p '+pkg+' -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1;sleep 5;input tap 450 2540;sleep 2')
def grid(n,old):
 assert n in [100,1000,10000,50000] and old<n
 sql=Path(__file__).with_suffix('.sql').read_text(encoding='utf8').replace('10000',str(n)).replace('count(*)=6 ',f'count(*)={old} ').replace('VALUES(7)',f'VALUES({old+1})')
 db=data+'/databases/soundflow_database'
 sh('am force-stop '+pkg)
 assert int(sh(f"sqlite3 -readonly {db} 'select count(*) from songs'"))==old
 (q/'fixture.sql').write_text(sql,encoding='utf8')
 run('push','fixture.sql','/data/local/tmp/sf50.sql')
 assert sh('sqlite3 -bail '+db+' < /data/local/tmp/sf50.sql').endswith('ok')
 launch()
 label=tag+str(n)
 shot(label+'ini')
 scroll='for i in 1 2 3 4 5;do input swipe 790 1930 790 800 300;sleep 0.15;done;for i in 1 2 3 4 5;do input swipe 790 800 790 1930 300;sleep 0.15;done'
 for stage in ('cold','warm','reopen'):
  if stage=='reopen':
   sh('am force-stop '+pkg);launch()
  observe(label+stage,scroll)
  shot(label+stage)
if __name__=='__main__':
 for arg in sys.argv[2:]:
  if arg=='music':
   sh('input tap 950 2345;sleep 2')
   assert 'PLAYING' in sh('dumpsys media_session|grep state=')
   observe(tag+'music','sleep 15')
   sh('input keyevent KEYCODE_MEDIA_PAUSE')
  else:grid(*map(int,arg.split(',')))
