"""형태를 거리 함수로 빚어 그물(mesh)로 뽑는 도구. 앱이 읽는 이진 파일까지 여기서 쓴다.
좌표: 앞 +z, 위 +y, 왼쪽 +x, 단위는 미터."""
import numpy as np
v=lambda *a:np.array(a,dtype=np.float64)

def rot(ax,ay,az):
    cx,sx,cy,sy,cz,sz=np.cos(ax),np.sin(ax),np.cos(ay),np.sin(ay),np.cos(az),np.sin(az)
    X=np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]]);Y=np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]]);Z=np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])
    return Y@X@Z

class Shape:
    """tone은 빛깔 이름, mat은 재질(0 나무껍질, .25 뼈, .5 천, .75 쇠·돌, 1 빛)."""
    tone=0; mat=0.; cut=False
    def paint(s,tone,mat=0.): s.tone,s.mat=tone,mat; return s

class Cone(Shape):
    """양 끝 반지름이 다른 캡슐. flat은 축마다의 눌림."""
    def __init__(s,a,b,r1,r2,bone,k=.03,flat=None,cut=False): s.a,s.b=np.array(a,float),np.array(b,float);s.r1,s.r2,s.bone,s.k,s.cut=r1,r2,bone,k,cut;s.flat=flat
    def d(s,p):
        a,b=s.a,s.b
        if s.flat is not None: f=np.array(s.flat,float); p=p/f; a=a/f; b=b/f
        ba=b-a; l2=ba@ba; rr=s.r1-s.r2; a2=l2-rr*rr; il2=1/max(l2,1e-9); pa=p-a; y=pa@ba; z=y-l2; x2=((pa*l2-y[...,None]*ba)**2).sum(-1); y2=y*y*l2; z2=z*z*l2; k=np.sign(rr)*rr*rr*x2
        out=(np.sqrt(np.maximum(x2*a2*il2,0))+y*rr)*il2-s.r1; m1=np.sign(z)*a2*z2>k; m2=np.sign(y)*a2*y2<k
        out=np.where(m2,np.sqrt(x2+y2)*il2-s.r1,out); out=np.where(m1,np.sqrt(x2+z2)*il2-s.r2,out); return out*(min(s.flat) if s.flat is not None else 1)
    def box(s): r=max(s.r1,s.r2)*(max(s.flat) if s.flat is not None else 1); return np.minimum(s.a,s.b)-r,np.maximum(s.a,s.b)+r

class Ball(Shape):
    """돌린 타원체."""
    def __init__(s,c,r,bone,k=.03,turn=(0,0,0),cut=False): s.c=np.array(c,float); s.r=np.array(r if np.ndim(r) else (r,)*3,float); s.bone,s.k,s.cut=bone,k,cut; s.R=rot(*turn)
    def d(s,p):
        q=(p-s.c)@s.R; k0=np.sqrt(((q/s.r)**2).sum(-1)); k1=np.sqrt(((q/s.r**2)**2).sum(-1)); return np.where(k1>1e-9,k0*(k0-1)/np.maximum(k1,1e-9),-s.r.min())
    def box(s): r=s.r.max(); return s.c-r,s.c+r

class Box(Shape):
    """모서리를 둥글린 상자."""
    def __init__(s,c,h,bone,r=.01,k=.01,turn=(0,0,0),cut=False): s.c=np.array(c,float); s.h=np.array(h,float); s.bone,s.r,s.k,s.cut=bone,r,k,cut; s.R=rot(*turn)
    def d(s,p): q=np.abs((p-s.c)@s.R)-s.h+s.r; return np.linalg.norm(np.maximum(q,0),axis=-1)+np.minimum(q.max(-1),0)-s.r
    def box(s): r=np.abs(s.R)@s.h; return s.c-r,s.c+r

class Made(Shape):
    """함수로 적은 형태. lo와 hi는 차지하는 자리."""
    def __init__(s,f,lo,hi,bone,k=.02): s.f,s.lo,s.hi,s.bone,s.k=f,np.array(lo,float),np.array(hi,float),bone,k
    def d(s,p): return s.f(p)
    def box(s): return s.lo,s.hi

def smin(a,b,k): h=np.maximum(k-np.abs(a-b),0)/k; return np.minimum(a,b)-h*h*h*k/6

def field(prims,p):
    """멀리 있는 형태는 건너뛴다. 가까이에서는 정확하고, 멀리에서는 크기만 대충 맞다."""
    shape=p.shape[:-1]; p=p.reshape(-1,3); d=np.full(len(p),9.)
    for s in prims:
        lo,hi=s.box(); m=max(s.k,.06)+.02; i=np.where(((p>lo-m)&(p<hi+m)).all(1))[0]
        if not len(i): continue
        e=s.d(p[i]); d[i]=-smin(-d[i],e,s.k) if s.cut else smin(d[i],e,s.k)
    return d.reshape(shape)

def normal(prims,p,h=.002):
    n=np.stack([field(prims,p+np.eye(3)[i]*h)-field(prims,p-np.eye(3)[i]*h) for i in range(3)],-1); return n/np.maximum(np.linalg.norm(n,axis=-1,keepdims=True),1e-9)

def nets(prims,h,pad=.03):
    """표면 그물(surface nets). 꼭짓점은 칸마다 하나라 삼각형이 고르다."""
    lo=np.min([s.box()[0] for s in prims if not s.cut],0)-pad; hi=np.max([s.box()[1] for s in prims if not s.cut],0)+pad; n=np.ceil((hi-lo)/h).astype(int)+1; ax=[lo[i]+np.arange(n[i])*h for i in range(3)]; g=np.full(n,9.,np.float32)
    for s in prims:
        a,b=s.box(); m=s.k+2.5*h; i0=np.clip(np.floor((a-m-lo)/h).astype(int),0,n); i1=np.clip(np.ceil((b+m-lo)/h).astype(int)+1,0,n); sl=tuple(slice(i0[i],i1[i]) for i in range(3))
        P=np.stack(np.meshgrid(*[ax[i][sl[i]] for i in range(3)],indexing='ij'),-1)
        if not P.size: continue
        e=s.d(P); g[sl]=-smin(-g[sl],e,s.k) if s.cut else smin(g[sl],e,s.k)
    return surface(g,lo,h)

def surface(g,lo,h):
    n=g.shape; s=g<0; idx=-np.ones([m-1 for m in n],np.int64)
    c=[s[a:n[0]-1+a,b:n[1]-1+b,d:n[2]-1+d] for a in(0,1) for b in(0,1) for d in(0,1)]
    cnt=sum(x.astype(np.int8) for x in c); act=(cnt>0)&(cnt<8); cell=np.argwhere(act); idx[act]=np.arange(len(cell))
    acc=np.zeros((len(cell),3)); num=np.zeros(len(cell)); cor=[(a,b,d) for a in(0,1) for b in(0,1) for d in(0,1)]
    for i,A in enumerate(cor):
        for B in cor[i+1:]:
            if sum(abs(x-y) for x,y in zip(A,B))!=1: continue
            ga=g[tuple((cell+A).T)]; gb=g[tuple((cell+B).T)]; m=(ga<0)!=(gb<0); t=np.where(m,ga/np.where(m,ga-gb,1),0)
            acc+=np.where(m[:,None],np.array(A)+t[:,None]*(np.array(B)-np.array(A)),0); num+=m
    V=lo+(cell+acc/num[:,None])*h; tri=[]
    for ax in range(3):
        u,w=(ax+1)%3,(ax+2)%3; a=[slice(1,n[i]-1) for i in range(3)]; a[ax]=slice(0,n[ax]-1); b=list(a); b[ax]=slice(1,n[ax])
        A=s[tuple(a)]; B=s[tuple(b)]; e=np.argwhere(A!=B); off=np.array([1,1,1]); off[ax]=0; e0=e+off; du=np.zeros(3,int); du[u]=1; dw=np.zeros(3,int); dw[w]=1
        q=[idx[tuple((e0-x).T)] for x in(du+dw,dw,0*du,du)]; fl=A[tuple(e.T)]; q=np.stack(q,1); q=np.where(fl[:,None],q,q[:,::-1]); tri+=[q[:,[0,1,2]],q[:,[0,2,3]]]
    T=np.concatenate(tri); return V,T[(T>=0).all(1)]

def near(prims,bones,p,soft=.03):
    """가장 가까운 뼈 넷과 그 무게, 그리고 가장 가까운 형태의 빛깔과 재질."""
    W=np.zeros((len(p),len(bones))); best=np.full(len(p),9.); tone=np.zeros(len(p),int); mat=np.zeros(len(p))
    for s in prims:
        if s.cut: continue
        lo,hi=s.box(); i=np.where(((p>lo-.12)&(p<hi+.12)).all(1))[0]
        if not len(i): continue
        e=s.d(p[i]); j=i[e<best[i]]; best[j]=e[e<best[i]]; tone[j]=s.tone; mat[j]=s.mat
        b=bones.index(s.bone); W[i,b]=np.maximum(W[i,b],np.exp(-np.maximum(e,0)/soft))
    W[W.sum(1)==0,0]=1; top=np.argsort(-W,1)[:,:4]; w=np.take_along_axis(W,top,1); w=np.where(w<w[:,:1]*.08,0,w); w/=w.sum(1,keepdims=True)
    b=np.round(w*255).astype(int); b[:,0]+=255-b.sum(1); return top.astype(np.uint8),b.astype(np.uint8),tone,mat
