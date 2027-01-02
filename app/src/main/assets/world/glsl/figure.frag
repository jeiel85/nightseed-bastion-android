in vec3 vWorld,vN,vRest; in vec4 vColor; in float vAo; out vec4 oColor;
uniform vec4 uState;      // how far it has crumbled, the flash of a hit, how near its end it is, its own beat
uniform vec3 uTint; uniform vec4 uSeed; uniform float uGrain;
uniform sampler2D tStone,tStoneRelief; uniform vec4 uFace;
// The mask is painted, not modelled: sockets, the slits of the nose, teeth and a crack stay sharp at any size.
vec2 face(vec3 p){ if(uFace.z<=0.) return vec2(0.); vec3 f=vec3(p.x,p.y-uFace.x,p.z-uFace.y); f.yz=vec2(f.y*.984+f.z*.179,f.z*.984-f.y*.179); if(f.z<uFace.z*.02) return vec2(0.);
  vec2 q=f.xy/uFace.zw; vec2 e=vec2(abs(q.x)-.45,q.y-.07); e=vec2(e.x*.91+e.y*.34,e.y*.94-e.x*.36); float d=length(e/vec2(.36,.255)); float dark=smoothstep(1.12,.80,d);
  vec2 k=vec2(abs(q.x)-.085-.10*max(-q.y-.20,0.),q.y+.30); dark=max(dark,smoothstep(1.25,.75,length(k/vec2(.055,.13))));
  float t=abs(fract(q.x*4.4+.5)-.5); dark=max(dark,smoothstep(.13,.05,t)*smoothstep(-.52,-.60,q.y)*smoothstep(.50,.36,abs(q.x))*.85);
  float c=abs(q.x-.14+.16*sin(q.y*7.)*(q.y-.2)+.05*sin(q.y*23.)); dark=max(dark,smoothstep(.040,.012,c)*smoothstep(.22,.40,q.y)*.8);
  dark=max(dark,.42*smoothstep(1.1,.3,length((vec2(abs(q.x)-.62,q.y+.34))/vec2(.24,.34)))); return vec2(dark,exp(-dot(e/vec2(.066,.060),e/vec2(.066,.060)))); }
vec3 wrapped(sampler2D t,vec3 p,vec3 w){ return texture(t,p.zy).rgb*w.x+texture(t,p.xz).rgb*w.y+texture(t,p.xy).rgb*w.z; }
vec3 three(vec3 p,vec3 w){ return texture(tNoise,p.zy).rgb*w.x+texture(tNoise,p.xz).rgb*w.y+texture(tNoise,p.xy).rgb*w.z; }
void main(){
  vec3 v=normalize(uEye-vWorld),n=normalize(vN); vec3 w=abs(n); w/=w.x+w.y+w.z; float mat=vColor.a; vec3 col=vColor.rgb*vColor.rgb*uTint;
  vec3 r=vRest*uGrain; vec3 grain=three(r*vec3(4.6,1.0,4.6),w)-.5, fine=three(r*vec3(10.5,4.2,10.5)+.37,w)-.5;
  if(uState.x>0.){ float k=three(r*1.1,w).r*.6+three(r*3.1,w).g*.4; k=(k-.22)/.56; if(k<uState.x*1.15) discard; float edge=smoothstep(.16,.0,k-uState.x*1.15); col=mix(col,vec3(.02),edge*.8); if(edge>.5) { oColor=put(mix(uSeed.rgb,vec3(1.,.55,.2),.35)*edge*1.5); return; } }
  if(mat>.9){ float beat=uSeed.a; float vein=three(r*1.6+uTime*.02,w).g; float face=max(dot(n,v),0.); vec3 c=(uSeed.rgb*(.16+.34*smoothstep(.38,.66,vein)+.95*pow(face,2.5))+(uSeed.rgb*.5+.10)*pow(face,9.)*.9)*beat; oColor=put(air(c*(1.-uState.x),vWorld)); return; }
  float bark=step(mat,.12), bone=step(.12,mat)*step(mat,.37), cloth=step(.37,mat)*step(mat,.6), rock=step(.6,mat)*step(mat,.71), hard=step(.71,mat);
  if(rock>.5){ vec3 k=wrapped(tStone,vRest*.3125,w); col=k*k*(.75+.5*vAo); vec3 e=wrapped(tStoneRelief,vRest*.3125,w); n=normalize(n+vec3(e.xy-.5,0.)*.9); }
  n=normalize(n+(grain*(bark*1.15+bone*.18+cloth*.14+hard*.25)+fine*(bark*.8+bone*.22+cloth*.55+hard*.35))); col*=1.+grain.x*(bark*.62+bone*.25+cloth*.10+hard*.5)+fine.y*(bark*.5+bone*.3+cloth*.16+hard*.4+rock*.4);
  vec2 mask=vec2(0.); if(bone>.5){ mask=face(vRest); col*=.70*(1.-mask.x*.965); }
  float ao=mix(.18,1.,vAo); col=mix(col*.55,col,vAo); float sh=shadowed(vWorld,normalize(vN))*(1.-rock*.48); float gloss=bark*.14+bone*.24+cloth*.05+hard*.60+rock*.14; float rough=bark*.55+bone*.45+cloth*.85+hard*.38+rock*.6;
  vec3 c=lit(vWorld,n,v,col,rough,gloss,ao,sh,sh,bark*.12+bone*.30+cloth*.18);
  float rim=pow(1.-max(dot(n,v),0.),3.); c+=rim*mix(.35,1.,ao)*(uMoonColor*(.07+.20*sh)*max(dot(n,uMoon)+.55,0.)+uAbove*1.5)*(.6+col*2.);
  // Near its end the seed's light runs out through the cracks.
  float crack=smoothstep(.075,.0,abs(grain.y*.7+fine.x*.5))*bark; float pulse=.75+.25*sin(uTime*5.+uState.w*6.3); c+=uSeed.rgb*crack*uState.z*pulse*.55;
  c+=uSeed.rgb*mask.y*(1.5+uState.z*1.2);
  c+=vec3(.62,.86,1.)*uState.y*(rim*.55+.05)*mix(.3,1.,ao); oColor=put(air(c,vWorld)); }
