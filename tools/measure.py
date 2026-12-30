"""List the pure tones in each ear of recordings you have.

    pip install numpy      (ffmpeg must be on PATH)
    python measure.py 1020,1500 "Free Flow 10.flac" "Free Flow 12.flac"

Prints frequency in Hz and level in dB per ear for a 60 s window at each time.
Pair up L and R tones that sit a few Hz apart: the gap is the beat.
"""
import subprocess, numpy as np, sys
from concurrent.futures import ThreadPoolExecutor
F={p:p for p in sys.argv[2:]}
TIMES=[int(x) for x in sys.argv[1].split(',')]
R=4000; N=60
def job(a):
    name,u,t=a
    try:
        p=subprocess.run(['ffmpeg','-v','error','-ss',str(t),'-t',str(N),'-i',u,'-ac','2','-ar',str(R),'-f','f32le','-'],capture_output=True,timeout=50)
    except subprocess.TimeoutExpired: return name,t,'timeout'
    x=np.frombuffer(p.stdout,'<f4').reshape(-1,2)
    if len(x)<R*20: return name,t,'short '+p.stderr.decode()[-100:]
    w=np.hanning(len(x)); f=np.fft.rfftfreq(len(x),1/R); out=[]
    for c in (0,1):
        s=np.abs(np.fft.rfft(x[:,c]*w))*2/w.sum()
        pk=[]
        lo=np.searchsorted(f,30); hi=np.searchsorted(f,1200)
        # median noise floor in ~8 Hz bands
        k=int(8/f[1])
        for i in range(lo,hi):
            if s[i]==s[i-3:i+4].max():
                fl=np.median(s[max(0,i-k):i+k])
                if s[i]>5*fl:
                    a,b,d=np.log(s[i-1:i+2]); pk.append((f[i]+.5*(a-d)/(a-2*b+d)*f[1],20*np.log10(s[i])))
        out.append(sorted(sorted(pk,key=lambda z:-z[1])[:16]))
    return name,t,out
J=[(n,u,t) for n,u in F.items() for t in TIMES]
with ThreadPoolExecutor(5) as ex:
    for n,t,o in ex.map(job,J):
        print(f'{n} @{t}s')
        if isinstance(o,str): print('  ',o); continue
        for c,l in zip('LR',o): print('  ',c,'  '.join(f'{a:.2f}({d:.0f})' for a,d in l))
