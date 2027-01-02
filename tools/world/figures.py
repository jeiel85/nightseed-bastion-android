"""허스크 여섯과 파수자를 빚는다. 허스크는 꼬인 뿌리로 된 몸에 뼈 가면을 쓰고, 등의 갈비뿌리 속에 밤의 씨앗을 품는다.
기어오를 때 화면에 보이는 것은 등이라, 눈이 가는 곳은 언제나 그 씨앗이다."""
import numpy as np
from kit import *
TONES=[(.20,.155,.125),(.30,.245,.19),(.79,.74,.63),(.95,.10,.16),(1.,.50,.12),(.105,.10,.115),(.33,.34,.36),(.12,.15,.22),(.60,.62,.66),(.24,.15,.10)]
BARK,PALE,BONE,SEED,FLAME,IRON,STONE,CLOTH,STEEL,WOOD=range(10)
NAMES=['hips','spine','chest','neck','head','aL1','aL2','aL3','aR1','aR2','aR3','lL1','lL2','lL3','lR1','lR2','lR3','seed']
PARENT=[-1,0,1,2,3,2,5,6,2,8,9,0,11,12,0,14,15,2]

class Figure:
    def __init__(s,name,seed): s.name=name; s.prims=[]; s.r=np.random.default_rng(seed); s.bones=list(NAMES); s.parent=list(PARENT); s.head={}; s.grid=.0098; s.tris=3600
    def add(s,p,tone=BARK,mat=0.): s.prims.append(p.paint(tone,mat)); return p
    def roots(s,a,b,r1,r2,bone,n=3,twist=1.,k=.012,bow=None,tone=BARK,steps=4,phase=None,gap=.62):
        """a에서 b까지 꼬여 가는 뿌리 다발."""
        a,b=np.array(a,float),np.array(b,float); d=b-a; d/=np.linalg.norm(d); e=np.cross(d,[.3,.1,1.]); e/=np.linalg.norm(e); f=np.cross(d,e); ph=s.r.uniform(0,6.3) if phase is None else phase
        for i in range(n):
            last=None; w=s.r.uniform(.8,1.2); t0=twist*s.r.uniform(.8,1.25)
            for j in range(steps+1):
                t=j/steps; r=r1+(r2-r1)*t; q=ph+i*6.283/n+t0*t*3.1; c=a+(b-a)*t+(e*np.cos(q)+f*np.sin(q))*r*gap+(0 if bow is None else np.array(bow)*np.sin(t*np.pi)); rr=r*(.62 if n>2 else .72)*w
                if last is not None: s.add(Cone(last[0],c,last[1],rr,bone,k),tone if i else BARK)
                last=(c,rr)
    def wisps(s,at,bone,n,long,lean,r=.012,spread=.5,tone=BARK):
        """가늘게 뻗은 잔뿌리."""
        for _ in range(n):
            p=np.array(at,float)+s.r.normal(0,1,3)*r*2; d=np.array(lean,float)+s.r.normal(0,spread,3); d/=np.linalg.norm(d); q=r*s.r.uniform(.7,1.2); l=long*s.r.uniform(.6,1.3)
            for j in range(4):
                e=p+d*l/4; s.add(Cone(p,e,q,q*.66,bone,.008),tone); p=e; q*=.66; d+=s.r.normal(0,.30,3)+np.array([0,-.10,0]); d/=np.linalg.norm(d)
    def claw(s,w,d,bone,long,r,n=3,tone=PALE):
        """벽에 거는 갈고리 손. d는 손가락이 뻗는 쪽."""
        d=np.array(d,float); d/=np.linalg.norm(d); side=np.cross(d,[0,0,1.]); side/=np.linalg.norm(side); palm=np.array(w)+d*long*.22; s.add(Ball(palm,(r*1.9,r*2.1,r*1.3),bone,.02))
        for i in range(n):
            o=(i-(n-1)/2); k1=palm+d*long*.40+side*o*long*.20; k2=k1+d*long*.30+side*o*long*.05+np.array([0,0,long*.10]); tip=k2+d*long*.12+np.array([0,0,long*.34]); s.add(Cone(palm+side*o*r*.9,k1,r*.72,r*.58,bone,.012)); s.add(Cone(k1,k2,r*.58,r*.44,bone,.010)); s.add(Cone(k2,tip,r*.42,r*.10,bone,.008),tone,.25)
        t=palm-side*0+np.array([0,-long*.05,long*.12]); s.add(Cone(palm,t+side*long*.24,r*.6,r*.25,bone,.01))
    def mask(s,c,w,h,tilt=.1,horns=0,jaw=True,bone='head'):
        """뼈 가면: 가운데가 갈라진 씨앗 껍질 모양. 눈은 길게 찢어진 틈이다."""
        c=np.array(c,float); R=rot(tilt,0,0); at=lambda x,y,z:c+R@np.array([x,y,z])
        s.add(Ball(at(0,0,-w*.35),(w*.92,h*.80,w*.95),bone,.03))                       # 머리통
        s.add(Ball(at(0,h*.06,w*.12),(w,h,w*.62),bone,.012,(tilt,0,0)),BONE,.25); s.add(Cone(at(0,-h*.55,w*.42),at(0,-h*1.10,w*.34),w*.42,w*.17,bone,.05),BONE,.25)
        s.add(Cone(at(0,h*.55,w*.50),at(0,-h*.35,w*.84),w*.13,w*.15,bone,.05),BONE,.25)   # 콧대
        for q in(-1,1):
            s.add(Cone(at(q*w*.16,h*.34,w*.72),at(q*w*.74,h*.56,w*.40),w*.10,w*.12,bone,.04),BONE,.25)   # 눈썹뼈
            s.prims.append(Ball(at(q*w*.45,h*.08,w*.74),(w*.33,w*.27,w*.30),bone,.008,(0,0,q*.42),cut=True)); s.add(Ball(at(q*w*.45,h*.08,w*.36),(w*.40,w*.34,w*.17),bone,.002),IRON,.0); s.add(Ball(at(q*w*.45,h*.07,w*.55),(w*.12,w*.085,w*.08),bone,.001),SEED,1.); s.add(Cone(at(q*w*.62,-h*.08,w*.45),at(q*w*.40,-h*.62,w*.50),w*.12,w*.08,bone,.04),BONE,.25)
        s.prims.append(Cone(at(w*.06,h*1.05,w*.50),at(w*.02,h*.30,w*.92),w*.075,w*.03,bone,.008,cut=True)); [s.prims.append(Cone(at(q*w*.17,-h*.52,w*.95),at(q*w*.13,-h*.98,w*.72),w*.065,w*.05,bone,.006,cut=True)) for q in(-1,0,1)]
        for i in range(horns):
            q=-1 if i%2 else 1; p=at(q*w*.55,h*.72,-w*.1); d=np.array([q*.7,1.,-.15])
            for j in range(4): e=p+d/np.linalg.norm(d)*h*.55; s.add(Cone(p,e,w*.17*.78**j,w*.17*.78**(j+1),bone,.012),PALE); d+=np.array([q*.25*(1 if j%2 else -1.2),.1,-.1]); p=e
    def seed(s,c,r,bone='seed',tone=SEED): s.head.setdefault('seed',np.array(c,float)); s.add(Ball(c,(r,r*1.28,r*.92),bone,.004),tone,1.); s.add(Cone(np.array(c)+[0,r*1.1,0],np.array(c)+[r*.3,r*1.9,-r*.1],r*.22,r*.06,bone,.01),tone,1.)
    def ribs(s,c,w,h,d,bone='chest',n=4,r=.02,back=.60):
        """등이 열린 갈비뿌리. back은 등에서 벌어진 너비."""
        for i in range(n):
            y=c[1]+h*(.5-i/(n-1)); k=1-.35*abs(i/(n-1)-.35); 
            for q in(-1,1):
                last=None
                for j in range(6):
                    a=j/5*2.5+ back*.42; x=q*np.sin(a)*w*k; z=c[2]-np.cos(a)*d*k; p=np.array([c[0]+x,y+(-.10+.05*j)*h*.8+s.r.normal(0,.004),z]); rr=r*(1.15-.5*j/5)
                    if j==0: rr*=.5; p[2]-=r*.8
                    if last is not None: s.add(Cone(last[0],p,last[1],rr,bone,.014),PALE if i%2 else BARK)
                    last=(p,rr)

def husk(name,seed,H=1.75,arm=1.,leg=1.,bulk=1.34,hunch=.18,claws=3,mask=(.108,.165),horns=0,seedr=.072,n=3,wisps=9,torso=True):
    """사람 꼴 허스크의 뼈대와 살. 크기와 비율만 바꿔 여러 종을 만든다."""
    f=Figure(name,seed); k=H/1.75; B=bulk; J=f.head; z=hunch
    J['hips']=v(0,.80*k*leg,0); J['spine']=J['hips']+v(0,.13*k,.0); J['chest']=J['spine']+v(0,.20*k,z*.35*k); J['neck']=J['chest']+v(0,.25*k,z*.8*k); J['head']=J['neck']+v(0,.09*k,z*.45*k)
    sh=.185*k*B; S=J['chest']+v(0,.17*k,z*.30*k)
    for q,c in((1,'L'),(-1,'R')):
        J[f'a{c}1']=S+v(q*sh,0,0); J[f'a{c}2']=J[f'a{c}1']+v(q*.20*k*arm,-.27*k*arm,-.03*k); J[f'a{c}3']=J[f'a{c}2']+v(q*.11*k*arm,-.30*k*arm,.09*k)
        J[f'l{c}1']=J['hips']+v(q*.088*k*B,-.02*k,0); J[f'l{c}2']=J[f'l{c}1']+v(q*.045*k,-.37*k*leg,.06*k); J[f'l{c}3']=v(J[f'l{c}2'][0]+q*.0,.055*k,-.02*k)
        r=.050*k*B; f.roots(J[f'a{c}1'],J[f'a{c}2'],r*1.05,r*.80,f'a{c}1',n,1.); f.roots(J[f'a{c}2'],J[f'a{c}3'],r*.86,r*.60,f'a{c}2',n,1.3); f.add(Ball(J[f'a{c}1'],r*1.35,f'a{c}1',.03)); f.add(Ball(J[f'a{c}2'],r*.98,f'a{c}2',.025),PALE)
        f.claw(J[f'a{c}3'],J[f'a{c}3']-J[f'a{c}2']+v(0,-.1*k,0),f'a{c}3',.21*k*arm**.5*B**.5,.020*k*B,claws)
        r=.062*k*B; f.roots(J[f'l{c}1'],J[f'l{c}2'],r*1.1,r*.78,f'l{c}1',n,.8); f.roots(J[f'l{c}2'],J[f'l{c}3'],r*.80,r*.52,f'l{c}2',n,1.1); f.add(Ball(J[f'l{c}2'],r*.92,f'l{c}2',.025),PALE)
        ft=J[f'l{c}3']; f.add(Ball(ft+v(0,-.01*k,.03*k),(.036*k*B,.032*k,.06*k),f'l{c}3',.02))
        for o in(-1,0,1): f.add(Cone(ft+v(o*.018*k,-.02*k,.05*k),ft+v(o*.055*k*B,-.035*k,.15*k),.019*k*B,.008*k,f'l{c}3',.012),PALE)
        f.wisps(J[f'a{c}2'],f'a{c}2',2,.16*k,(q*.6,-.7,-.5),.009*k)
    f.add(Ball(J['hips'],(.095*k*B,.085*k,.075*k*B),'hips',.05)); f.roots(J['hips']+v(0,-.03*k,0),J['chest']+v(0,-.02*k,-.01*k),.060*k*B,.066*k*B,'spine',4,.9,.014)
    if torso:
        c=J['chest']+v(0,.085*k,-.005*k); f.ribs(c,.155*k*B,.25*k,.135*k*B,n=5,r=.021*k*B)
        f.roots(J['chest']+v(0,-.06*k,.07*k*B),S+v(0,.04*k,.06*k*B),.040*k*B,.048*k*B,'chest',3,.5); 
        for q in(-1,1): f.roots(S+v(0,.05*k,.01*k),J['aL1' if q>0 else 'aR1']+v(0,.01*k,0),.046*k*B,.050*k*B,'chest',3,.6,bow=(0,.02*k,-.015*k))
        f.seed(c+v(0,.0*k,-.055*k*B),seedr*k*B**.7)
    f.roots(S+v(0,.05*k,.02*k),J['head']+v(0,-.02*k,-.02*k),.044*k*B,.036*k*B,'neck',3,.8); w,h=mask; f.mask(J['head']+v(0,.055*k,.05*k),w*k,h*k,.18,horns)
    f.wisps(J['head']+v(0,.13*k,-.03*k),'head',wisps,.24*k,(0,.35,-.8),.010*k,.45); f.wisps(S+v(0,.05*k,-.06*k),'chest',4,.20*k,(0,.3,-.9),.010*k,.6); f.wisps(J['hips']+v(0,-.03*k,-.03*k),'hips',5,.24*k,(0,-.9,-.25),.011*k,.35)
    f.S=S; f.k=k; return f

def make_husk(): return husk('husk',5)
def make_runner(): f=husk('runner',9,1.45,arm=1.32,leg=1.06,bulk=1.02,hunch=.28,claws=2,mask=(.092,.185),seedr=.078,n=2,wisps=14); f.tris=3000; f.grid=.0088; return f
def make_archer():
    """왼팔이 활대로 자란 허스크."""
    f=husk('archer',13,2.0,arm=1.12,leg=1.08,bulk=1.08,hunch=.10,mask=(.092,.19),horns=2,seedr=.066,wisps=6); k=f.k; w=f.head['aL3']; 
    for q in(-1,1):
        p=np.array(w); r=.022
        for j in range(7): a=j/6; e=np.array(w)+v(-.05+.16*np.sin(a*2.2),q*a*.62,.06+.20*np.sin(a*2.6)-.04*a); f.add(Cone(p,e,r,r*.84,'aL3',.01),PALE if j>3 else BARK); p=e; r*=.84
    f.tris=3300; return f
def make_eater():
    """몸통이 통째로 등롱이다. 훔친 불이 쇠살 안에서 탄다."""
    f=husk('eater',17,1.9,arm=1.08,leg=.84,bulk=1.34,hunch=.22,mask=(.112,.155),torso=False,wisps=7); k=f.k; c=f.head['chest']+v(0,.03,-.045); R,Hh=.215,.235
    for i in range(9):
        a=i/9*6.283+.35; last=None
        for j in range(7): t=j/6*2-1; rr=R*np.sqrt(max(.10,1-(t*.90)**2)); p=c+v(np.sin(a)*rr,t*Hh,np.cos(a)*rr); last is not None and f.add(Cone(last,p,.0125,.0125,'chest',.006),IRON,.75); last=p
    for y,rr in((-.9,.45),(0,1.),(.9,.45)):
        last=None
        for i in range(19): a=i/18*6.283; p=c+v(np.sin(a)*R*rr*1.02,y*Hh,np.cos(a)*R*rr*1.02); last is not None and f.add(Cone(last,p,.0155,.0155,'chest',.006),IRON,.75); last=p
    for q in(-1,1): f.roots(c+v(0,Hh*.9,.02),f.head['aL1' if q>0 else 'aR1'],.05,.056,'chest',3,.6)
    f.roots(c+v(0,Hh*.9,.03),f.S+v(0,.08,.03),.06,.05,'chest',3,.5); f.roots(f.head['hips'],c+v(0,-Hh*.85,0),.09,.07,'spine',4,.6); f.seed(c+v(0,-.02,0),.125,tone=FLAME); f.tris=4200; return f
def make_brute():
    """무덤을 지고 오르는 덩치."""
    f=husk('brute',23,2.7,arm=1.22,leg=.74,bulk=2.0,hunch=.22,claws=3,mask=(.082,.118),seedr=.068,n=4,wisps=4); k=f.k; S=f.S
    for x,y,t,w,h in((-.30,.34,.16,.17,.30),(.33,.28,-.22,.15,.25),(.02,.52,-.04,.13,.20)):
        c=S+v(x,y-.16,-.20); turn=(-.35,x*.9,t); f.add(Box(c,(w,h,.050),'chest',.035,.012,turn),STONE,.66); top=c+rot(*turn)@v(0,h,0); f.add(Ball(top,(w*.98,w*.72,.050),'chest',.015,turn),STONE,.66)
        f.prims.append(Box(c+rot(*turn)@v(0,h*.45,-.055),(.018,.10,.02),'chest',.004,.006,turn,cut=True)); f.prims.append(Box(c+rot(*turn)@v(0,h*.60,-.055),(.060,.018,.02),'chest',.004,.006,turn,cut=True))
    for q in(-1,1): f.roots(S+v(q*.30,.10,-.12),S+v(q*.12,-.34,-.24),.040,.022,'chest',2,.6); f.wisps(f.head['aL1' if q>0 else 'aR1'],'aL1' if q>0 else 'aR1',5,.30,(q*.5,.7,-.5),.02)
    f.grid=.0155; f.tris=5200; return f
def make_herald():
    """일곱째 밤의 전령. 등뼈를 따라 씨앗이 다섯이고, 머리에서는 말라 죽은 숲이 자란다."""
    f=husk('herald',31,6.2,arm=1.42,leg=.86,bulk=1.30,hunch=.17,claws=4,mask=(.095,.205),seedr=.082,n=4,wisps=10); k=f.k; h=f.head['head']+v(0,.10*k,0)
    for q in(-1,1):
        todo=[(h+v(q*.05*k,.05*k,-.01*k),np.array([q*.8,1.,-.12]),.030*k,6)]
        while todo:
            p,d,r,left=todo.pop()
            while left>0:
                d=d/np.linalg.norm(d); e=p+d*.078*k; f.add(Cone(p,e,r,r*.86,'head',.02),PALE if r<.016*k else BARK); p=e; r*=.86; left-=1; d=d+np.array([q*.16*f.r.uniform(-1,1.1),f.r.uniform(-.05,.35),f.r.uniform(-.2,.15)])
                if r>.010*k and f.r.random()<.62: todo.append((p,d+np.array([q*f.r.uniform(-.9,.9),f.r.uniform(-.1,.6),f.r.uniform(-.5,.3)]),r*.68,left*.8))
    for i,(y,r) in enumerate(((-.16,.046),(-.27,.038),(-.36,.030),(.20,.036))): c=f.head['chest']+v(0,y*k+.03*k,-.085*k); f.add(Ball(c,(r*k,r*1.25*k,r*.9*k),'spine' if y<0 else 'chest',.01),SEED,1.)
    for q in(-1,1): f.wisps(f.head['aL2' if q>0 else 'aR2'],'aL2' if q>0 else 'aR2',7,.30*k,(q*.3,-1.,-.2),.011*k,.25); f.wisps(f.head['aL1' if q>0 else 'aR1'],'aL1' if q>0 else 'aR1',6,.26*k,(q*.5,.8,-.3),.012*k,.35)
    f.wisps(f.head['hips'],'hips',16,.52*k,(0,-1.,-.10),.013*k,.30); f.grid=.030; f.tris=9800; return f

def make_warden():
    """난간 위의 파수자. 두건 아래는 그늘이고, 긴 달날을 짚고 선다."""
    f=Figure('warden',41); J=f.head; J.update(hips=v(0,.95,0),spine=v(0,1.08,0),chest=v(0,1.26,.01),neck=v(0,1.50,.02),head=v(0,1.58,.03),seed=v(0,1.3,.12))
    for q,c in((1,'L'),(-1,'R')): J[f'a{c}1']=v(q*.20,1.44,0); J[f'a{c}2']=v(q*.34,1.18,.02); J[f'a{c}3']=v(q*.40,.94,.10); J[f'l{c}1']=v(q*.10,.92,0); J[f'l{c}2']=v(q*.13,.50,.03); J[f'l{c}3']=v(q*.14,.08,-.02)
    def drape(y0,y1,r0,r1,folds,deep,squash,cx=0.,cz=0.,open_=0.,thick=.020):
        def g(p):
            t=np.clip((p[...,1]-y0)/(y1-y0),0,1); x=p[...,0]-cx; z=(p[...,2]-cz)/squash; a=np.arctan2(x,z); r=np.hypot(x,z); R=r0+(r1-r0)*t**.8+deep*(1-t)**1.2*(np.sin(a*folds+2*np.sin(a*2+1.3))*.7+np.sin(a*(folds*2-1)+1.)*.3); d=np.abs(r-R)-thick*(1-.3*t)
            if open_>0: d=np.maximum(d,(open_*(1-t*.55)-np.abs(a))*r)
            return np.maximum(d,np.maximum(y0+.03*np.sin(a*5+1)-p[...,1],p[...,1]-y1))*.72
        m=max(r0,r1)+deep+thick+.02; return Made(g,(cx-m,y0-.05,cz-m*squash),(cx+m,y1+.02,cz+m*squash),'spine',.02)
    f.add(drape(.10,1.50,.44,.17,9,.045,.80,open_=.20),CLOTH,.5); f.add(drape(1.16,1.56,.300,.105,7,.022,.82,cz=.0),CLOTH,.5).bone='chest'
    f.add(Cone(v(0,.95,0),v(0,1.40,.0),.135,.165,'chest',.04,(1.15,1,.8)),IRON,.75); f.add(Ball(v(0,.95,0),(.15,.12,.12),'hips',.05),CLOTH,.5)
    hood=Ball(v(0,1.665,.0),(.128,.165,.150),'head',.03,(.12,0,0)); f.add(hood,CLOTH,.5); f.add(Cone(v(0,1.77,-.05),v(0,1.80,-.17),.070,.018,'head',.05),CLOTH,.5); f.add(Cone(v(0,1.50,.03),v(0,1.58,.01),.115,.11,'neck',.05),CLOTH,.5); f.prims.append(Ball(v(0,1.640,.115),(.083,.118,.105),'head',.02,(.10,0,0),cut=True)); f.add(Ball(v(0,1.645,.045),(.070,.090,.050),'head',.01),IRON,0)
    for q,c in((1,'L'),(-1,'R')):
        f.add(Ball(J[f'a{c}1']+v(q*.02,.02,0),(.098,.078,.098),f'a{c}1',.02,(0,0,-q*.5)),STEEL,.75); f.add(Ball(J[f'a{c}1']+v(q*.05,-.05,0),(.082,.060,.090),f'a{c}1',.012,(0,0,-q*.7)),STEEL,.75); f.add(Cone(J[f'a{c}1'],J[f'a{c}2'],.060,.050,f'a{c}1',.03),CLOTH,.5); f.add(Cone(J[f'a{c}2'],J[f'a{c}3'],.054,.040,f'a{c}2',.02),STEEL,.75); f.add(Ball(J[f'a{c}2'],.056,f'a{c}2',.015),STEEL,.75); h=J[f'a{c}3']+v(q*.015,-.05,.02); f.add(Ball(h,(.036,.050,.042),f'a{c}3',.015),IRON,.75)
        for o in range(3): f.add(Cone(h+v(q*.01,-.02-o*.0,.03-.022*o),h+v(-q*.03,-.055,.035-.022*o),.014,.011,f'a{c}3',.008),IRON,.75)
        f.add(Cone(J[f'l{c}1'],J[f'l{c}2'],.088,.064,f'l{c}1',.03),CLOTH,.5); f.add(Cone(J[f'l{c}2'],J[f'l{c}3'],.066,.046,f'l{c}2',.02),STEEL,.75); f.add(Ball(J[f'l{c}3']+v(0,-.02,.06),(.048,.045,.11),f'l{c}3',.02),IRON,.75)
    g=J['aR3']+v(-.015,-.05,.045); f.add(Cone(g+v(0,-.80,0),g+v(0,1.05,0),.016,.016,'aR3',.006),WOOD); f.add(Cone(g+v(0,1.03,0),g+v(0,1.12,0),.028,.022,'aR3',.006),STEEL,.75); last=None
    for j in range(13): t=j/12; a=-.35+t*2.5; c=g+v(.0+.52*np.sin(a)-.0,1.02+.50*(1-np.cos(a))*.86,0)+v(.18,.06,0); w=.055*np.sin(np.pi*min(1,t*.9+.12))**.8+.004; last is not None and f.add(Cone(last[0],c,last[1],w,'aR3',.004,(1,1,.16)),STEEL,1.); last=(c,w)
    f.grid=.0095; f.tris=6400; return f
ALL=dict(husk=make_husk,runner=make_runner,eater=make_eater,brute=make_brute,archer=make_archer,herald=make_herald,warden=make_warden)
