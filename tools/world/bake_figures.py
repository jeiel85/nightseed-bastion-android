"""형상을 구워 앱이 읽는 파일로 적는다: python bake_figures.py [이름,이름]   결과는 assets/world/<이름>.fig"""
import sys,os,struct,subprocess,tempfile,time; import numpy as np
from kit import *; import figures
try: import works; EXTRA=works.ALL
except ImportError: EXTRA={}
ALL={**figures.ALL,**EXTRA}; HERE=os.path.dirname(os.path.abspath(__file__)); OUT=HERE+'/../../app/src/main/assets/world'; BL=r'C:\Program Files\Blender Foundation\Blender 5.2\blender.exe'
def main(names):
    tmp=tempfile.mkdtemp(); raw={}; F={}; t=time.time()
    for n in names: f=F[n]=ALL[n](); V,T=nets(f.prims,f.grid); raw[n+'_v'],raw[n+'_t'],raw[n+'_n']=V,T,f.tris; print(n,len(f.prims),len(T),round(time.time()-t,1),flush=True)
    np.savez(tmp+'/a.npz',**raw); subprocess.run([BL,'-b','--factory-startup','-P',HERE+'/thin.py','--',tmp+'/a.npz',tmp+'/b.npz'],check=True,stdout=subprocess.DEVNULL); d=np.load(tmp+'/b.npz')
    for n in names:
        f=F[n]; V,T=d[n+'_v'],d[n+'_t']; g=f.grid
        for _ in range(2): nn=normal(f.prims,V,g*.4); V=V-nn*np.clip(field(f.prims,V),-g,g)[:,None]*.7
        nn=normal(f.prims,V,g*.4); tn=np.cross(V[T[:,1]]-V[T[:,0]],V[T[:,2]]-V[T[:,0]])
        if ((tn*nn[T].mean(1)).sum(1)<0).mean()>.5: T=T[:,::-1]
        J,W,tone,mat=near(f.prims,f.bones,V,g*2.6); S=g/.011
        ao=np.mean([np.clip(field(f.prims,V+nn*h*S)/(h*S),0,1) for h in(.02,.05,.10)],0); glow=mat>.9
        r=np.random.default_rng(1); col=np.array(figures.TONES)[tone]*(1+.10*r.standard_normal(len(V)))[:,None]; rec=np.zeros(len(V),np.dtype([('p','<f4',3),('n','i1',4),('c','u1',4),('j','u1',4),('w','u1',4)]))
        rec['p']=V; rec['n'][:,:3]=np.round(nn*127); rec['n'][:,3]=np.round(np.where(glow,1,ao)*127); rec['c'][:,:3]=np.round(np.sqrt(np.clip(col,0,1))*255); rec['c'][:,3]=np.round(mat*255); rec['j']=J; rec['w']=W; assert len(V)<65536
        with open(f'{OUT}/{n}.fig','wb') as o:
            o.write(struct.pack('<4sIII',b'NBF1',len(V),len(T)*3,len(f.bones)))
            for b,p in zip(f.bones,f.parent): o.write(struct.pack('<8si3f',b.encode(),p,*f.head.get(b,(0,0,0))))
            o.write(rec.tobytes()); o.write(T.astype('<u2').tobytes())
        print('구움',n,len(V),len(T),os.path.getsize(f'{OUT}/{n}.fig')//1024,'KB',round(time.time()-t,1),flush=True)
if __name__=='__main__': main(sys.argv[1].split(',') if len(sys.argv)>1 else list(ALL))
