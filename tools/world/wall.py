"""성벽을 굽는다: python wall.py   결과는 assets/world/wall_*.jpg 와 wall.bin
벽은 높이 그림(미터)으로 빚는다. 가로 12.6m(길 넷)마다 이어지고, 세로는 -1.6m에서 17.6m까지.
달빛과 햇빛이 돌의 요철에 드리우는 그늘은 빛의 방향이 정해져 있어 여기서 미리 셈한다."""
import numpy as np, os, sys
from scipy.ndimage import gaussian_filter, map_coordinates, distance_transform_edt, zoom
from PIL import Image
OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../app/src/main/assets/world')
PX=80; WIDE=12.6; LOW=-1.6; HIGH=17.6; W=int(round(WIDE*PX)); H=int(round((HIGH-LOW)*PX)); BAY=3.15
MOON=np.array([-.56,.64,.50]); MOON/=np.linalg.norm(MOON)
SUN=np.array([.80,.30,.34]); SUN/=np.linalg.norm(SUN)
R=np.random.default_rng(7)
X,Y=np.meshgrid((np.arange(W)+.5)/PX-WIDE/2,LOW+(np.arange(H)+.5)/PX)   # 행 0이 맨 아래
def gauss(a,s): return gaussian_filter(a,s,mode=('nearest','wrap'))
def noise(scale,seed,octaves=4,stretch=(1,1)):
    """가로로 이어지는 잡음, 대략 -1..1. scale은 덩어리 크기(m)."""
    r=np.random.default_rng(seed); out=np.zeros((H,W)); amp=1; tot=0
    for o in range(octaves):
        nx=max(2,int(round(WIDE/(scale*stretch[0])*2**o))); ny=max(2,int(round((HIGH-LOW)/(scale*stretch[1])*2**o)))+3
        g=r.standard_normal((ny,nx)); c=np.meshgrid(np.arange(H)/H*(ny-3)+1,np.arange(W)/W*nx,indexing='ij')
        g=np.pad(g,((0,0),(2,3)),mode='wrap'); out+=amp*map_coordinates(g,[c[0],c[1]+2],order=3,mode='nearest'); tot+=amp*amp; amp*=.5
    return out/np.sqrt(tot)
def smooth(a,b,v): t=np.clip((v-a)/(b-a),0,1); return t*t*(3-2*t)
def period(d): return (d+WIDE/2)%WIDE-WIDE/2

def stones():
    """줄마다 높이도 너비도 다른 돌. 돌마다 튀어나온 정도, 기울기, 빛깔이 다르다."""
    ident=np.zeros((H,W),int); edge=np.full((H,W),9.); u=np.zeros((H,W)); v=np.zeros((H,W)); y=LOW; n=1; info=[(0,0,0,0,0,0)]
    warp=noise(1.6,3,3)*.022; warpx=noise(1.3,4,3)*.025
    YY=Y+warp; XX=(X+warpx+WIDE/2)%WIDE
    while y<HIGH+.3:
        h=R.choice([.36,.44,.52,.62],p=[.25,.35,.28,.12])*(1.15 if y<2 else 1); cuts=[]; x=R.uniform(0,.5); start=x
        while x<start+WIDE-.35: cuts.append(x); x+=R.uniform(.55,1.35)*(1.2 if y<2 else 1)
        cuts=np.array(cuts); row=(YY>=y)&(YY<y+h); xs=(XX[row]-start)%WIDE; c=np.append(cuts-start,WIDE); k=np.clip(np.searchsorted(c,xs,'right')-1,0,len(cuts)-1)
        l=c[k]; r=c[k+1]; ident[row]=n+k; edge[row]=np.minimum(np.minimum(xs-l,r-xs),np.minimum(YY[row]-y,y+h-YY[row])); u[row]=(xs-(l+r)/2); v[row]=YY[row]-y-h/2
        for _ in cuts: info.append((R.normal(0,1),R.normal(0,1),R.normal(0,1),R.uniform(0,1),R.uniform(0,1),R.normal(0,1)))
        n+=len(cuts); y+=h
    return ident,edge,u,v,np.array(info)

def build():
    ident,edge,u,v,info=stones(); I=info[ident]
    chip=noise(.22,11,4); rough=noise(.07,12,3); big=noise(2.6,13,3); mid=noise(.55,14,4)
    wear=.045+.02*I[...,3]; e=np.maximum(edge+chip*.011-.012,0); body=1-np.exp(-(e/wear)**1.3*1.6)   # 모서리가 닳은 돌
    h=.085*body+body*(.030*I[...,0]+.05*np.clip(u,-.7,.7)*I[...,1]*.5+.09*v*I[...,2]*.5)+body*(mid*.010+chip*.0075+rough*.0035)
    lost=(I[...,4]>.965)&(Y>1)&(Y<15.6); h-=body*lost*.13          # 빠진 돌
    cracked=np.abs(noise(.9,15,4))<.035; h-=.022*gauss((cracked&(big>.25)).astype(float),1.1)
    h+=.05*big*.5
    # 부벽: 길과 길 사이에서 튀어나와 위로 갈수록 물러난다.
    bx=np.abs(period(((X/BAY+.5)%1-.0)*BAY)-0); bx=np.abs(((X+BAY/2)%BAY+BAY/2)%BAY-BAY/2)
    half=.29; face=smooth(half+.03,half-.03,bx+chip*.006); depth=.42*smooth(13.4,13.1,Y)+.16*smooth(9.4,9.1,Y)+.14*smooth(5.2,4.9,Y)
    slope=smooth(half+.25,half,bx); h=h+face*depth; AObut=slope
    # 밑단은 비스듬히 넓어진다.
    h+=.55*np.clip((1.1-Y)/2.6,0,1)**1.2
    # 돌림띠와 까치발 선반
    for y0,d,t in((4.2,.15,.20),(7.5,.15,.20),(10.8,.15,.20),(15.35,.26,.34)):
        b=smooth(y0-.03,y0+.01,Y+chip*.006)*smooth(y0+t+.01,y0+t-.03,Y+chip*.006); joint=np.abs(((X+y0*3.3)%.9)-.45)>.44
        h=np.where(b>.5,np.maximum(h,.10+d+mid*.006+rough*.003-joint*.03),h)
    cx=((X+BAY/2)%BAY)-BAY/2
    for y0 in(14.95,):   # 윗띠를 받치는 까치발
        q=np.abs((X%.525)-.2625)<.10; b=q&(Y>y0-.12)&(Y<y0+.42); h=np.where(b,np.maximum(h,.12+.20*smooth(y0-.12,y0+.40,Y)),h)
    # 총안: 길마다 하나
    slit=(np.abs(cx+.0)<.055)&(np.abs(Y-13.25)<.62)|(np.abs(cx)<.17)&(np.abs(Y-13.25)<.05); frame=(np.abs(cx)<.27)&(np.abs(Y-13.25)<.84)
    h=np.where(frame,np.maximum(h*.3+.075,.10+rough*.003),h); hole=gauss(slit.astype(float),1.2); h-=hole*.5
    # 밤의 씨앗이 뿌리를 벽에 박고 있다.
    root=np.zeros((H,W)); rr=np.random.default_rng(21)
    for k in range(16):
        x=rr.uniform(-WIDE/2,WIDE/2); y=-1.6; a=np.pi/2+rr.normal(0,.3); r=rr.uniform(.08,.17); tall=rr.uniform(2.2,6.4)
        todo=[(x,y,a,r,tall)]
        while todo:
            x,y,a,r,left=todo.pop()
            while left>0 and r>.012:
                a+=rr.normal(0,.075); a+=.02*(np.pi/2-a); x+=np.cos(a)*.018; y+=np.sin(a)*.018; left-=.018; r*=.9958
                px=int((x+WIDE/2)*PX); py=int((y-LOW)*PX); s=int(r*PX)+2
                if py-s<0 or py+s+1>=H: continue
                ix=np.arange(px-s,px+s+1); d=np.hypot((ix[None]+.5)/PX-WIDE/2-x,(np.arange(py-s,py+s+1)[:,None]+.5)/PX+LOW-y); z=np.sqrt(np.maximum(r*r-d*d,0))*1.3
                sl=np.ix_(np.arange(py-s,py+s+1),ix%W); root[sl]=np.maximum(root[sl],z)
                if rr.random()<.0105 and r>.026: todo.append((x,y,a+rr.choice([-1,1])*rr.uniform(.5,1),r*.68,left*.75))
    bark=noise(.05,31,3,(.35,2.2)); isroot=root>.012; h=np.where(isroot,np.maximum(h,.085+root+bark*.004*np.clip(root*20,0,1)),h)
    # 빛깔
    warm=np.stack([.50*np.ones((H,W)),.505*np.ones((H,W)),.52*np.ones((H,W))],-1)
    tone=.80+.17*I[...,5:6]*.8+.10*mid[...,None]*.5+.07*rough[...,None]*.4; hue=I[...,1:2]*.5; col=warm*tone*(1+hue*np.array([.05,.012,-.045]))
    mortar=np.exp(-(e/.018)**2)[...,None]; col=col*(1-mortar*.45)+np.array([.30,.29,.275])*mortar*.45
    streak=noise(.30,41,4,(.45,7)); low=smooth(6.5,-1,Y); under=np.zeros((H,W))
    for y0 in(4.2,7.5,10.8,15.35): under=np.maximum(under,smooth(y0-2.6,y0,Y)*(Y<y0))
    grime=np.clip(.55*under*(streak*.6+.7)+.30*low*(.7+.4*big)+.2*np.clip(streak-.7,0,1),0,.72)[...,None]; col=col*(1-grime)+col*np.array([.40,.41,.42])*grime
    moss=np.clip((noise(.8,51,4)+.55*low+.35*under-1.0)*1.4,0,1)*np.clip(1.1-body*.5+rough*.3,0,1); moss=(moss*.8)[...,None]; col=col*(1-moss)+np.array([.135,.17,.085])*(.9+.35*rough[...,None]*.5)*moss; h+=moss[...,0]*.012*(1+chip)
    lichen=np.clip((noise(.16,61,3)*noise(1.9,62,2)-1.25)*2,0,1)[...,None]; col=col*(1-lichen*.5)+np.array([.52,.52,.43])*lichen*.5
    col=np.where(isroot[...,None],np.array([.120,.092,.080])*(1+.25*bark[...,None]),col); col=np.where((hole>.4)[...,None],.02,col)
    wet=np.clip(.25+.55*smooth(.2,1.1,streak)*(.4+under)+.35*low+.15*(body<.5),0,1)*(1-moss[...,0]*.6); wet=np.where(isroot,.35,wet)
    return h,np.clip(col,.01,1),wet

def reach(h,L,steps=150):
    """빛이 닿는 정도(0~1). 높이 그림 위를 빛 쪽으로 걸어가며 가로막는 것이 있는지 본다."""
    vis=np.ones_like(h); k=np.hypot(L[0],L[1]); t=np.geomspace(.010,2.6,steps); yy,xx=np.mgrid[0:H,0:W].astype(np.float32); pad=np.pad(h,((0,0),(W,W)),mode='wrap').astype(np.float32); h=h.astype(np.float32)
    for s in t:
        o=map_coordinates(pad,[np.clip(yy+s*L[1]*PX,0,H-1),xx+W+s*L[0]*PX],order=1); gap=h+s*L[2]+.004-o; vis=np.minimum(vis,np.clip(.5+gap/(s*.10+.006),0,1))
    return vis

def main():
    h,col,wet=build()
    gy,gx=np.gradient(np.pad(h,((1,1),(1,1)),mode='wrap'),1/PX); gx,gy=gx[1:-1,1:-1],gy[1:-1,1:-1]; n=np.stack([-gx,-gy,np.ones_like(h)],-1); n/=np.linalg.norm(n,axis=-1,keepdims=True)
    ao=np.ones_like(h)
    for s,k in((2,9),(6,5),(16,2.6),(40,1.1)): ao*=np.clip(1-np.maximum(gauss(h,s)-h,0)*k,.25,1)
    moon=reach(h,MOON); sun=reach(h,SUN); im=lambda a:Image.fromarray((np.clip(a[::-1],0,1)*255+.5).astype(np.uint8))
    im(np.sqrt(col)).save(OUT+'/wall_color.jpg',quality=90,subsampling=0); im(np.stack([n[...,0]*.5+.5,n[...,1]*.5+.5,ao],-1)).save(OUT+'/wall_relief.jpg',quality=93,subsampling=0); im(np.stack([moon,sun,wet],-1)).save(OUT+'/wall_light.jpg',quality=88,subsampling=0)
    g=gauss(h,3)[4::8,4::8]; np.clip(g*20000+8000,0,65535).astype('<u2').tofile(OUT+'/wall.bin'); print(g.shape,h.min(),h.max(),{f:os.path.getsize(OUT+'/'+f)//1024 for f in os.listdir(OUT) if f.startswith('wall')})
    if len(sys.argv)>1:
        nl=np.clip(n@MOON,0,1)*moon; spec=np.clip(n@((MOON+[0,0,1])/np.linalg.norm(MOON+[0,0,1])),0,1)**(12+70*wet)*moon*wet
        torch=np.stack([X-0,Y-9,h-.9],-1); d=np.linalg.norm(torch,axis=-1); tl=np.clip((n*-torch).sum(-1)/d,0,1)/(1+d*d*.9)
        c=col*(nl[...,None]*np.array([.62,.78,1.])*2.6+ao[...,None]*np.array([.05,.07,.11])+tl[...,None]*np.array([1,.48,.15])*6)+spec[...,None]*np.array([.6,.75,1])*.5
        im((c/(1+c))**(1/2.2)).save(sys.argv[1])

def stone():
    """두 방향으로 이어지는 돌. 흉벽과 안채에 쓴다. 한 변이 3.2m."""
    N=512; M=3.2; r=np.random.default_rng(3); g2=lambda a,s:gaussian_filter(a,s,mode='wrap')
    def nz(scale,seed):
        k=np.random.default_rng(seed).standard_normal((N,N)); a=g2(k,scale/M*N/2); return a/a.std()
    y=np.arange(N)/N*M; x=np.arange(N)/N*M; XX,YY=np.meshgrid(x,y); XX=(XX+nz(.8,1)*.014)%M; YY=(YY+nz(.9,2)*.014)%M; rows=[0,.40,.88,1.30,1.80,2.22,2.74,3.2]; e=np.full((N,N),9.); I=np.zeros((N,N,5))
    for a,b in zip(rows,rows[1:]):
        m=(YY>=a)&(YY<b); st=r.uniform(0,.6); c=[0.]; 
        while c[-1]<M-.95: c.append(c[-1]+r.uniform(.55,1.05))
        c=np.array(c+[M]); xs=(XX[m]-st)%M; k=np.clip(np.searchsorted(c,xs,'right')-1,0,len(c)-2); e[m]=np.minimum(np.minimum(xs-c[k],c[k+1]-xs),np.minimum(YY[m]-a,b-YY[m])); q=r.normal(0,1,(len(c),5)); I[m]=q[k]
    chip=nz(.09,5); e=np.maximum(e+chip*.007-.010,0); body=1-np.exp(-(e/.05)**1.3*1.6); h=.075*body+body*(.022*I[...,0]+nz(.25,6)*.009+chip*.005+nz(.03,7)*.0025)
    gx=(np.roll(h,-1,1)-np.roll(h,1,1))*N/M/2; gy=(np.roll(h,-1,0)-np.roll(h,1,0))*N/M/2; n=np.stack([-gx,-gy,np.ones_like(h)],-1); n/=np.linalg.norm(n,axis=-1,keepdims=True); ao=np.ones_like(h)
    for s,k in((2,8),(6,5),(16,2.4)): ao*=np.clip(1-np.maximum(g2(h,s)-h,0)*k,.3,1)
    col=np.array([.50,.505,.52])*(.78+.13*I[...,1:2]*.7+.05*nz(.3,8)[...,None])*(1+I[...,2:3]*np.array([.03,.008,-.03])); col=col*(1-np.exp(-(e/.016)**2)[...,None]*.5); im=lambda a:Image.fromarray((np.clip(a[::-1],0,1)*255+.5).astype(np.uint8))
    im(np.sqrt(np.clip(col,.01,1))).save(OUT+'/stone_color.jpg',quality=90,subsampling=0); im(np.stack([n[...,0]*.5+.5,n[...,1]*.5+.5,ao],-1)).save(OUT+'/stone_relief.jpg',quality=92,subsampling=0)
if 'stone' in sys.argv: stone()
else: main(); stone()
