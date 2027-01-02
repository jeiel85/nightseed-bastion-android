"""벽에 붙는 것들: 감시탑, 가시 장벽, 화로, 올가미, 종, 우물, 그리고 아치 속의 핵. 원점은 벽면의 선반 높이, 앞 +z."""
import numpy as np
from kit import *
from figures import Figure,BARK,PALE,BONE,SEED,FLAME,IRON,STONE,CLOTH,STEEL,WOOD
class Work(Figure):
    def __init__(s,name,seed,grid=.014,tris=2600): super().__init__(name,seed); s.bones=['base']; s.parent=[-1]; s.grid,s.tris=grid,tris
    def beam(s,a,b,w=.045,h=.055,tone=WOOD,mat=0.):
        """각재. 살짝 휘고 닳았다."""
        a,b=np.array(a,float),np.array(b,float); c=(a+b)/2; d=b-a; l=np.linalg.norm(d); d/=l; yaw=np.arctan2(d[0],d[2]); pitch=-np.arcsin(np.clip(d[1],-1,1)); s.add(Box(c,(w,h,l/2),'base',.010,.008,(pitch,yaw,0)),tone,mat)
    def corbel(s,w=.75,d=.62,y=0.):
        """까치발 선반."""
        s.add(Box((0,y-.07,d/2-.02),(w,.07,d/2+.04),'base',.025,.01),STONE,.66)
        for x in(-w*.62,w*.62):
            for k in range(3): s.add(Box((x,y-.20-.13*k,(d*.74-.17*k)/2),(.10,.085,(d*.74-.17*k)/2+.03),'base',.03,.02),STONE,.66)
    def band(s,c,r,y,w=.012,h=.022,n=20,tone=IRON,squash=1.,mat=.75):
        last=None
        for i in range(n+1): a=i/n*6.2832; p=(c[0]+np.sin(a)*r,y,c[2]+np.cos(a)*r*squash); last and s.add(Cone(last,p,w,w,'base',.006),tone,mat); last=p

def tower():
    """벽에 매단 나무 망루. 앞이 열린 총안 속에서 쇠뇌가 달빛을 먹인 살을 쏜다."""
    f=Work('tower',3,.0155,4200); f.corbel(.80,.72); W,D=.70,.66
    for x in(-W,W): f.beam((x,.02,D+.04),(x,1.28,D+.04),.05,.05); f.beam((x,.02,.05),(x,1.28,.05),.05,.05); f.beam((x,-.55,.03),(x,.02,D+.02),.045,.05)
    for y in(.06,.66,1.27): f.beam((-W-.08,y,D+.05),(W+.08,y,D+.05),.045,.050); 
    for i in range(9): x=-W+.09+i*(2*W-.18)/8; f.add(Box((x,.36,D+.02),(.072,.29,.022),'base',.008,.004,(0,0,f.r.normal(0,.02))),WOOD)
    for x in(-W+.13,W-.13,): f.add(Box((x,.95,D+.02),(.12,.30,.022),'base',.008,.004),WOOD)
    for s_ in(-1,1):
        for i in range(4): f.add(Box((s_*(W+.0),.64,.12+i*.155),(.022,.60,.070),'base',.008,.004),WOOD)
    for row in range(5):
        t=row/5; y=1.36+.15*row; z=D+.20-.155*row
        for i in range(9): x=(-W-.14)+(i+.5*(row%2))*(2*W+.28)/8.5; f.add(Box((x,y,z-.02),(.088,.018,.13),'base',.008,.004,(.78,0,f.r.normal(0,.05))),PALE if f.r.random()<.25 else WOOD)
    f.add(Cone((-W-.12,2.06,.10),(W+.12,2.06,.10),.045,.045,'base',.01),WOOD); f.beam((-.25,.80,D-.25),(-.25,.80,D+.26),.030,.035) if 0 else None
    f.beam((0,.82,D-.3),(0,.82,D+.30),.032,.038); last=None
    for i in range(9): a=-1+i/4; p=(a*.34,.84,D+.27-.11*a*a*1.3); last and f.add(Cone(last,p,.020,.020,'base',.006),STEEL,.75); last=p
    f.add(Ball((0,.84,D+.34),(.030,.030,.055),'base',.004),STEEL,1.); f.beam((W+.02,1.45,D+.10),(W+.02,2.55,D+.10),.018,.018); return f
def thorn():
    """길을 막는 쇠가시 덤불. 벽에 박은 쇠기둥에 검은 가시덩굴을 감았다."""
    f=Work('thorn',5,.0135,4600); 
    for x in(-1.12,-.38,.38,1.12): f.add(Cone((x,-.10,-.05),(x+f.r.normal(0,.03),.16,.72),.030,.024,'base',.01),IRON,.75); f.add(Cone((x,.16,.70),(x*1.02,.30,.98),.022,.004,'base',.01),STEEL,.75); f.add(Box((x,-.10,.03),(.07,.09,.03),'base',.01,.01),IRON,.75)
    for k in range(7):
        ph=f.r.uniform(0,6.3); r=f.r.uniform(.10,.19); y0=f.r.uniform(-.05,.18); z0=f.r.uniform(.30,.55); w=f.r.uniform(.020,.034); last=None; fr=f.r.uniform(2.,3.4)
        for i in range(25):
            x=-1.28+i*2.56/24; a=ph+x*fr; p=np.array([x,y0+np.sin(a)*r+f.r.normal(0,.008),z0+np.cos(a)*r*.95])
            if last is not None:
                f.add(Cone(last,p,w,w,'base',.010),BARK if k%2 else IRON)
                if f.r.random()<.72: d=np.array([f.r.normal(0,.5),f.r.normal(.1,.8),f.r.uniform(-.1,1.)]); d/=np.linalg.norm(d); f.add(Cone(p,p+d*f.r.uniform(.10,.20),w*.62,.0035,'base',.008),STEEL if f.r.random()<.4 else PALE,.25)
            last=p
    return f
def brazier():
    """불 바구니. 사슬로 매단 쇠팔 끝에서 탄다."""
    f=Work('brazier',7,.0125,3000); z=.78; f.add(Box((0,.05,.02),(.13,.34,.035),'base',.012,.01),IRON,.75); f.add(Cone((0,-.16,.02),(0,.10,z),.036,.030,'base',.01),IRON,.75); f.add(Cone((0,.30,.03),(0,.13,z-.12),.016,.016,'base',.01),IRON,.75)
    last=None
    for i in range(9): a=i/8*5.2; r=.11*(1-i/11); p=(0,-.16+.13-np.cos(a)*r,.20+np.sin(a)*r+i*.012); last and f.add(Cone(last,p,.016,.014,'base',.006),IRON,.75); last=p
    c=(0,0,z)
    for i in range(10):
        a=i/10*6.2832; last=None
        for k in range(5): t=k/4; r=.10+.17*t**.75+.02*np.sin(t*3); p=(np.sin(a)*r,.14+.36*t,z+np.cos(a)*r); last and f.add(Cone(last,p,.0135,.012,'base',.006),IRON,.75); last=p
        f.add(Cone(last,(last[0]*1.16,last[1]+.09,z+(last[2]-z)*1.16),.012,.004,'base',.006),IRON,.75)
    for y,r in((.15,.115),(.32,.215),(.48,.272)): f.band(c,r,y,.016)
    f.add(Ball((0,.13,z),(.11,.06,.11),'base',.01),IRON,.75)
    for i in range(15): a=f.r.uniform(0,6.3); r=f.r.uniform(.02,.17); f.add(Ball((np.sin(a)*r,.24+f.r.uniform(0,.17),z+np.cos(a)*r),f.r.uniform(.045,.075),'base',.006),FLAME,1. if i%3 else 0.)
    return f
def snare():
    """무덤의 올가미. 벽에 박힌 손뼈 고리에 밧줄 올가미와 방울뼈를 달았다."""
    f=Work('snare',9,.0125,3000)
    for s_ in(-1,1): f.add(Cone((s_*.62,.42,-.03),(s_*.66,.50,.34),.030,.022,'base',.01),IRON,.75)
    for rr,y,w in((.56,.10,.024),(.36,.02,.019),(.18,-.04,.016)):
        last=None
        for i in range(25): a=i/24*6.2832; p=(np.sin(a)*rr*1.1,y+np.cos(a)*rr*.62+.03*np.sin(a*5),.20+.10*np.sin(a*2)+.06*np.cos(a)); last and f.add(Cone(last,p,w*(1+.18*(i%2)),w,'base',.008),PALE); last=p
    for i in range(8): a=i/8*6.2832+.2; f.add(Cone((np.sin(a)*.62,.10+np.cos(a)*.36,.24),(np.sin(a)*.14,-.03+np.cos(a)*.08,.20),.011,.011,'base',.006),PALE)
    for s_ in(-1,1): f.add(Cone((s_*.64,.47,.26),(s_*.40,.36,.24),.016,.016,'base',.008),PALE)
    for i in range(7): x=-.54+i*.18; y=-.30-.05*(i%2); f.add(Cone((x,y+.22+.1*abs(x),.24),(x,y+.06,.25),.007,.007,'base',.004),PALE); f.add(Ball((x,y,.25),(.036,.060,.032),'base',.01),BONE,.25); f.prims.append(Cone((x-.012,y+.005,.285),(x+.012,y+.005,.285),.008,.008,'base',.003,cut=True))
    f.add(Ball((0,-.03,.21),(.050,.062,.048),'base',.004),SEED,1.); return f
def bell():
    f=Work('bell',11,.0135,3600); f.corbel(.56,.60)
    for x in(-.46,.46): f.beam((x,0,.34),(x,1.16,.34),.046,.05); f.beam((x,.86,.34),(x*.5,1.14,.34),.032,.036)
    f.beam((-.62,1.18,.34),(.62,1.18,.34),.05,.055)
    for s_ in(-1,1):
        for i in range(6): f.add(Box((s_*(.10+i*.115),1.60-i*.070,.34),(.085,.018,.36),'base',.008,.004,(0,0,-s_*.56)),WOOD)
    f.add(Cone((0,1.66,-.02),(0,1.66,.72),.035,.035,'base',.01),WOOD)
    def g(p): y=p[...,1]; r=np.hypot(p[...,0],p[...,2]-.34); t=np.clip((1.06-y)/.58,0,1); R=.13+.13*t**.6+.09*np.clip((t-.72)/.28,0,1)**2; d=np.abs(r-R+.012)-.016; d=np.where(y>.98,np.minimum(d,np.hypot(r,(y-.96)/1.)-.15),d); return np.maximum(d,np.maximum(.48-y,y-1.10))*.75
    f.add(Made(g,(-.40,.44,-.06),(.40,1.14,.74),'base',.01),STEEL,.75)
    for y,r in((.92,.205),(.66,.268)): f.band((0,0,.34),r,y,.010)
    f.add(Cone((0,.95,.34),(0,.52,.34),.016,.016,'base',.01),IRON,.75); f.add(Ball((0,.47,.34),.058,'base',.01),IRON,.75); f.add(Cone((0,.42,.34),(.03,-.10,.36),.010,.010,'base',.006),PALE); return f
def well():
    """월광 우물. 벽의 사자 대신 돌 대야가 달을 받는다."""
    f=Work('well',13,.0135,3400); f.corbel(.62,.66)
    def g(p): r=np.hypot(p[...,0],(p[...,2]-.40)*1.12); y=p[...,1]; o=r-(.46+.16*np.clip(y/.44,0,1)**1.5); i=(r-(.40+.14*np.clip(y/.44,0,1))); return np.maximum(np.maximum(o,-np.maximum(i,.14-y)),np.maximum(-y,y-.46))*.8
    f.add(Made(g,(-.70,-.02,-.30),(.70,.50,1.10),'base',.02),STONE,.66); f.band((0,0,.40),.625,.44,.024,tone=STONE,squash=.90,mat=.66)
    for i in range(12): a=i/12*6.2832; f.add(Ball((np.sin(a)*.56,.24,.40+np.cos(a)*.50),(.045,.085,.045),'base',.02),STONE,.66)
    f.add(Made(lambda p:np.maximum(np.hypot(p[...,0],(p[...,2]-.40)*1.12)-.525,np.abs(p[...,1]-.385)-.012),(-.56,.36,-.12),(.56,.41,.92),'base',.004),CLOTH,1.)
    f.add(Box((0,.92,.03),(.34,.46,.06),'base',.05,.02),STONE,.66); f.prims.append(Ball((0,1.02,.11),(.20,.20,.06),'base',.01,cut=True)); f.add(Ball((0,1.02,.05),(.155,.155,.035),'base',.004),CLOTH,1.); return f
def core():
    """밤의 씨앗 가운데 가장 큰 것. 안채의 아치 속에 매달려 있다."""
    f=Work('core',15,.020,5200); f.add(Ball((0,0,0),(.50,.74,.46),'base',.02),SEED,1.)
    for i in range(7):
        a=i/7*6.2832+.2; last=None
        for k in range(8): t=k/7; b=-1.35+2.7*t; r=.56*np.cos(b)**.85+.035; p=np.array([np.sin(a+t*1.1)*r,np.sin(b)*.84,np.cos(a+t*1.1)*r*.94]); last is not None and f.add(Cone(last,p,.060-.02*abs(t-.5),.056,'base',.05),BARK); last=p
    for i in range(9): a=f.r.uniform(0,6.3); f.add(Cone((np.sin(a)*.10,.78,np.cos(a)*.10),(np.sin(a)*f.r.uniform(.3,1.1),f.r.uniform(1.3,1.75),np.cos(a)*.3-.3),.060,.020,'base',.05),BARK); f.add(Cone((np.sin(a)*.10,-.80,np.cos(a)*.10),(np.sin(a)*f.r.uniform(.4,1.15),-f.r.uniform(1.3,1.7),np.cos(a)*.3-.2),.055,.016,'base',.05),BARK)
    return f
def arch():
    """핵을 품은 안채의 아치. 깊이 두 겹, 이맛돌에는 달을 새겼다."""
    f=Work('arch',17,.030,6400)
    for R,z,w,d in((1.55,.30,.17,.42),(1.28,-.10,.13,.50)):
        for i in range(13): a=(i+.5)/13*np.pi; f.add(Box((-np.cos(a)*R,2.1+np.sin(a)*R,z+f.r.normal(0,.012)),(R*np.pi/26-.008,w,d),'base',.035,.006,(0,0,-(np.pi/2-a)*1. if 0 else np.pi/2-a)),STONE,.66)
        for s_ in(-1,1):
            for k in range(5): f.add(Box((s_*R,-.20+k*.46,z+f.r.normal(0,.012)),(w,.222,d),'base',.035,.006),STONE,.66)
            f.add(Box((s_*R,2.04,z+.03),(w+.07,.08,d+.05),'base',.03,.01),STONE,.66)
    f.add(Box((0,3.78,.40),(.24,.34,.46),'base',.05,.01),STONE,.66); f.prims.append(Ball((0,3.80,.90),(.15,.15,.08),'base',.01,cut=True)); f.add(Ball((.05,3.83,.84),(.12,.12,.05),'base',.01),STONE,.66)
    for s_ in(-1,1):
        f.add(Cone((s_*2.02,-.4,.45),(s_*2.02,3.1,.45),.17,.15,'base',.02),STONE,.66); f.add(Box((s_*2.02,3.2,.45),(.25,.12,.25),'base',.03,.02),STONE,.66); f.add(Cone((s_*2.02,3.3,.45),(s_*2.02,4.75,.45),.20,.015,'base',.01),STONE,.66)
    f.add(Cone((-2.,3.35,.30),(0,5.05,.30),.11,.11,'base',.02),STONE,.66); f.add(Cone((2.,3.35,.30),(0,5.05,.30),.11,.11,'base',.02),STONE,.66); f.add(Cone((0,5.0,.3),(0,5.75,.3),.12,.012,'base',.02),STONE,.66); return f
def briar():
    """화면 아래 두 귀퉁이를 잡아 주는 가시덤불. 거의 그림자로만 보인다."""
    f=Work('briar',23,.020,4200)
    for k in range(9):
        p=np.array([f.r.uniform(-.9,.5),-.3,f.r.uniform(-.5,.5)]); d=np.array([f.r.uniform(-.5,.35),1.,f.r.uniform(-.2,.2)]); w=f.r.uniform(.045,.085); bend=f.r.uniform(-.16,.30); n=f.r.integers(9,15)
        for i in range(n):
            d=d+np.array([bend*(.4+i*.08),-.035*i,0])+f.r.normal(0,.10,3); d/=np.linalg.norm(d); q=p+d*.24; r0=w*(1-i/n*.86); r1=w*(1-(i+1)/n*.86); f.add(Cone(p,q,r0,r1,'base',.015),BARK)
            if f.r.random()<.7: t=np.cross(d,[0,0,1.])*f.r.choice([-1,1])+d*.3+np.array([0,0,f.r.normal(0,.4)]); t/=np.linalg.norm(t); f.add(Cone(q,q+t*f.r.uniform(.10,.20),r1*.75,.004,'base',.008),BARK)
            p=q
    return f
ALL=dict(briar=briar,arch=arch,tower=tower,thorn=thorn,brazier=brazier,snare=snare,bell=bell,well=well,core=core)
