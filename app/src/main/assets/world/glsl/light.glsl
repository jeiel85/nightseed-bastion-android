uniform sampler2DShadow tShadow; uniform mat4 uShadow; uniform sampler2D tNoise;
const vec3 BLADE=vec3(.62,.86,1.);
// The frame keeps the square root of a quarter of the light: ten bits go furthest in the dark that way.
vec4 put(vec3 c){ return vec4(sqrt(clamp(c,0.,4.)*.25),1.); }
float shadowed(vec3 p,vec3 n){
  vec4 q=uShadow*vec4(p+n*.035,1.); vec3 s=q.xyz*.5+.5; if(s.x<.01||s.y<.01||s.x>.99||s.y>.99||s.z>1.) return 1.;
  vec2 t=1./vec2(textureSize(tShadow,0)); float v=0.;
  v+=texture(tShadow,vec3(s.xy+t*vec2(-.9,-.4),s.z)); v+=texture(tShadow,vec3(s.xy+t*vec2(.4,-.9),s.z)); v+=texture(tShadow,vec3(s.xy+t*vec2(.9,.4),s.z)); v+=texture(tShadow,vec3(s.xy+t*vec2(-.4,.9),s.z));
  return v*.25; }
float shine(vec3 n,vec3 v,vec3 l,float rough){ vec3 h=normalize(v+l); float a=rough*rough; float d=max(dot(n,h),0.); float q=d*d*(a*a-1.)+1.; return a*a/(q*q)*.32; }
// Everything that lights a surface, the same for stone, bark and steel.
vec3 lit(vec3 p,vec3 n,vec3 v,vec3 albedo,float rough,float gloss,float ao,float moon,float sun,float wrap){
  float up=n.y*.5+.5; vec3 c=albedo*mix(uBelow,uAbove,up)*ao;
  float d=max((dot(n,uMoon)+wrap)/(1.+wrap),0.); c+=uMoonColor*moon*(albedo*d+gloss*shine(n,v,uMoon,rough)*step(0.,dot(n,uMoon)));
  if(uSunColor.r>.001){ d=max((dot(n,uSun)+wrap)/(1.+wrap),0.); c+=uSunColor*sun*(albedo*d+gloss*shine(n,v,uSun,rough)*step(0.,dot(n,uSun))); }
  for(int i=0;i<LIGHTS;i++){ float r=uLight[i].w; if(r<=0.) continue; vec3 l=uLight[i].xyz-p; float q=dot(l,l); if(q>r*r) continue; float s=sqrt(q); l/=s;
    float fall=sq(1.-q/(r*r))/(.18+q*.55); d=max((dot(n,l)+wrap)/(1.+wrap),0.); c+=uGlow[i]*fall*(albedo*d*mix(.6,1.,ao)+gloss*shine(n,v,l,rough)*.5*step(0.,dot(n,l))); }
  for(int i=0;i<2;i++){ float k=uCutA[i].w; if(k<=.001) continue; vec3 a=uCutA[i].xyz,b=uCutB[i].xyz-a; vec3 l=a+b*clamp(dot(p-a,b)/max(dot(b,b),1e-4),0.,1.)-p; float q=dot(l,l); l/=sqrt(q+1e-5);
    d=max((dot(n,l)+wrap)/(1.+wrap),0.); c+=BLADE*k/(.14+q*.50)*(albedo*d+gloss*shine(n,v,l,rough)*.6*step(0.,dot(n,l))); }
  return c; }
// Mist lies at the foot of the wall and thins with height.
vec3 air(vec3 c,vec3 p){ float d=distance(p,uEye); float low=exp(-max(p.y+1.,0.)*.42); float n=texture(tNoise,p.xy*vec2(.021,.04)+vec2(uTime*.006,0.)).r*.6+texture(tNoise,p.xy*vec2(.055,.10)-vec2(uTime*.011,uTime*.002)).g*.4;
  float k=clamp(uMist.a*(.10+low*(.35+1.1*n))*clamp(d/30.,.4,2.4),0.,.92); return mix(c,uMist.rgb*(.65+.8*n),k); }
