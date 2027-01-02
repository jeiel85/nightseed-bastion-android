"""이어 붙는 결 무늬 한 장: R 큰 얼룩, G 잔 얼룩, B 털 가닥의 높이, A 세포 무늬."""
import numpy as np,os
N=256; r=np.random.default_rng(7)
def blur(a,s):
    f=np.fft.fftfreq(N)*N; k=np.exp(-(f[:,None]**2+f[None]**2)*(2*np.pi**2*s*s/N/N)); return np.real(np.fft.ifft2(np.fft.fft2(a)*k))
n01=lambda a:(a-a.min())/(a.max()-a.min())
eq=lambda a:np.argsort(np.argsort(a.ravel())).reshape(a.shape)/(a.size-1)
R=n01(sum(n01(blur(r.random((N,N)),s))*w for s,w in((18,1),(8,.5),(4,.22)))); G=eq(blur(r.random((N,N)),1.6)+.9*n01(blur(r.random((N,N)),5)))
B=eq(blur(r.random((N,N)),.75))
p=r.random((420,2))*N; y,x=np.mgrid[:N,:N]; d=np.full((N,N),1e9)
for q in p:
    a=np.abs(x-q[0]);b=np.abs(y-q[1]); d=np.minimum(d,np.hypot(np.minimum(a,N-a),np.minimum(b,N-b)))
A=np.clip(d/d.max()*1.1,0,1)
o=(np.stack([R,G,B,A],-1)*255).round().astype(np.uint8); o.tofile(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../app/src/main/assets/world/noise.bin')); print('noise',o.shape)
