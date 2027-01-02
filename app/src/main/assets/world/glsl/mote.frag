in vec2 vUv; in vec4 vColor; flat in float vKind; in float vSeed; out vec4 oColor;
uniform sampler2D tNoise; uniform float uOver; // 1 while drawing what adds light, 0 for what covers
void main(){
  float d=length(vUv); float a; vec3 c=vColor.rgb*vColor.rgb*4.;
  if(vKind<.5){ a=exp(-d*d*4.5)-.011; }                                                       // glow
  else if(vKind<1.5){ a=smoothstep(1.,.0,abs(vUv.y))*smoothstep(1.,.2,abs(vUv.x)); a*=a; }    // spark
  else if(vKind<2.5){ float n=texture(tNoise,vUv*.16+vec2(vSeed*3.1,vSeed*1.7)).r*.65+texture(tNoise,vUv*.43+vSeed*5.).g*.35; a=smoothstep(1.,.15,d)*smoothstep(.30,.66,n+.16*(1.-d)); } // smoke and dust
  else if(vKind<3.5){ float n=texture(tNoise,vUv*.3+vSeed*7.).b; float w=(1.-vUv.x)*.5; a=step(-.95,vUv.x)*step(abs(vUv.y+(vSeed-.5)*vUv.x)+n*.35,w*.62); } // flakes and chips
  else { vec2 u=vUv; float h=u.y*.5+.5; float n=texture(tNoise,vec2(u.x*.20+vSeed*3.,h*.30-vSeed-uTime*.62)).r*.6+texture(tNoise,vec2(u.x*.5+vSeed,h*.55-uTime*1.05)).g*.4; float body=1.-abs(u.x)*(1.15+h*1.9)-h*.72+ (n-.5)*1.9*(.25+h); a=smoothstep(.02,.42,body)*smoothstep(0.,.10,h); float hot=smoothstep(.25,.95,body+(.5-h)*.35); c=mix(vec3(1.5,.24,.03),mix(vec3(2.6,.95,.16),vec3(3.6,2.5,1.05),hot),smoothstep(.05,.5,body))*vColor.rgb; } // flame
  a*=vColor.a; if(a<.004) discard;
  oColor=uOver>.5?vec4(sqrt(clamp(c,0.,4.)*.25)*a,1.):vec4(sqrt(clamp(c,0.,4.)*.25),a); }
