"""Isolated A/B control for an observed shutdown delay. No game or mod code is instrumented."""
from __future__ import annotations
from pathlib import Path
import argparse,subprocess,time,shutil,tempfile
from bundle import OUT,jar_name
from server_check import server_args
from toolchain import jdk,CACHE,configs

def check(v,mod,rounds,wait,trace):
    base=(CACHE/'control').resolve()
    base.mkdir(exist_ok=True)
    profile=v+('-mod' if mod else '-loader')
    wd=Path(tempfile.mkdtemp(prefix=profile+'-',dir=base)).resolve()
    if wd.parent!=base or any(wd.iterdir()):raise ValueError(wd)
    (base/(profile+'.txt')).write_text(str(wd),'utf8')
    print('control',profile,wd,flush=True)
    if mod:
        (wd/'mods').mkdir()
        jar=OUT/jar_name(v,'forge')
        shutil.copyfile(jar,wd/'mods'/jar.name)
    args=server_args(v,wd)
    bins=jdk(configs()[v]['java'])/'bin'
    (wd/'server.properties').write_text('server-ip=127.0.0.1\nserver-port=0\nonline-mode=true\nenable-status=false\nenable-rcon=false\nenable-query=false\nmax-players=2\nlevel-name=control\nlevel-seed=750714\nview-distance=4\nsimulation-distance=3\nspawn-monsters=false\nspawn-animals=false\nspawn-protection=0\n','ascii')
    (wd/'eula.txt').write_text('eula=true\n','ascii')
    timeouts=0
    def record(cmd,dest):
        with dest.open('wb') as f:
            subprocess.run([str(bins/cmd[0]),*cmd[1:]],stdout=f,stderr=subprocess.STDOUT,cwd=wd,timeout=22)
    for n in range(1,rounds+1):
        log=wd/f'output{n}.txt'
        cmd=['-Xmx2350m','-XX:ActiveProcessorCount=4','-Dfile.encoding=UTF-8','-Dterminal.jline=false','-Dterminal.ansi=false']
        if trace:
            (wd/'trace.jfc').write_text('''<?xml version="1.0" encoding="UTF-8"?>
<configuration label="Thread origins" version="2.0" description="Local control">
  <event name="jdk.ThreadStart"><setting name="enabled">true</setting><setting name="stackTrace">true</setting></event>
</configuration>
''','utf8')
            cmd+=['-XX:StartFlightRecording=name=watch,settings=trace.jfc,maxsize=8m']
        cmd.extend([*args,'nogui'])
        (wd/'args.txt').write_text('\n'.join('"'+s.replace('\\','\\\\').replace('"','\\"')+'"' for s in cmd)+'\n','utf8')
        with log.open('wb') as output,subprocess.Popen([str(bins/'java'),'@args.txt'],cwd=wd,stdin=subprocess.PIPE,
                stdout=output,stderr=subprocess.STDOUT) as proc:
            start=time.monotonic()
            try:
                while not 'Done (' in log.read_text('utf8',errors='replace'):
                    if time.monotonic()-start>240 or proc.poll()!=None: raise RuntimeError('Startup '+str(log))
                    time.sleep(.5)
                print('ready',n,round(time.monotonic()-start,1),flush=True)
                proc.stdin.write(b'list\nsave-all flush\n')
                proc.stdin.flush()
                time.sleep(wait)
                start=time.monotonic()
                proc.stdin.write(b'stop\n')
                proc.stdin.close()
                try:
                    proc.wait(timeout=13)
                except subprocess.TimeoutExpired:
                    record(['jcmd',str(proc.pid),'Thread.print'],wd/f'threads{n}.txt')
                    if trace:
                        record(['jcmd',str(proc.pid),'JFR.dump','name=watch',f'filename=threads{n}.jfr'],wd/f'dump{n}.txt')
                        record(['jfr','print','--events','jdk.ThreadStart','--stack-depth','24',f'threads{n}.jfr'],wd/f'origins{n}.txt')
                    proc.wait(timeout=30)
                print(n,'exit',proc.returncode,'stop seconds',round(time.monotonic()-start,2),flush=True)
                assert proc.returncode==0
            except subprocess.TimeoutExpired:
                timeouts+=1
                print('shutdown time exceeded',n,flush=True)
            finally:
                if proc.poll()==None:
                    proc.terminate()
                    proc.wait(timeout=15)
            if 'All dimensions are saved' not in log.read_text('utf8',errors='replace'):
                raise RuntimeError('Save incomplete '+str(log))
    print('Completed',profile,'timeouts',timeouts,'/',rounds,flush=True)
    return timeouts

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('version',choices=list(configs()))
    p.add_argument('--rounds',type=int,default=2)
    p.add_argument('--wait',type=int,default=4)
    p.add_argument('--with-mod',action='store_true')
    p.add_argument('--trace',action='store_true')
    p.add_argument('--eula-agreed',action='store_true')
    a=p.parse_args()
    if not a.eula_agreed:p.error('Read and accept the Minecraft EULA first')
    raise SystemExit(check(a.version,a.with_mod,a.rounds,a.wait,a.trace))
