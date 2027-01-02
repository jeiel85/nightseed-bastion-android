precision highp float; in vec2 vUv; out vec4 oColor;
uniform sampler2D tColor,tSoft,tWide; uniform vec4 uCut; uniform vec4 uFeel; uniform vec3 uFrame; // the cut across the screen; its strength, the eclipse, the hurt, darkness behind a menu; aspect, time, exposure
vec3 get(sampler2D t,vec2 u){ vec3 c=texture(t,u).rgb; return c*c*4.; }
float sq2(float x){ return x*x; }
vec3 film(vec3 x){ x*=uFrame.z; return clamp((x*(2.51*x+.03))/(x*(2.43*x+.59)+.14),0.,1.); }
void main(){
  vec2 u=vUv; float k=uFeel.x;
  if(k>.001){ vec2 s=vec2(uFrame.x,1.); vec2 a=uCut.xy*s,b=uCut.zw*s,p=u*s; vec2 d=normalize(b-a+1e-5),n=vec2(-d.y,d.x); float across=dot(p-a,n),along=dot(p-a,d)/max(length(b-a),.01); float in_=smoothstep(-.25,.05,along)*smoothstep(1.25,.95,along);
    // The picture itself is cut: its two halves slip past each other for a moment.
    u-=d/s*sign(across)*k*.011*in_*exp(-abs(across)*5.); u+=n/s*sin(across*60.)*exp(-abs(across)*16.)*k*.0035*in_; }
  float e=uFeel.y; vec2 o=(u-.5); u=.5+o*(1.-e*.018*dot(o,o)*4.);
  vec3 c=get(tColor,u); if(k+e>.01){ float f=(k*.0022+e*.0030); c.r=get(tColor,u+o*f).r; c.b=get(tColor,u-o*f).b; }
  vec3 soft=get(tSoft,u),wide=get(tWide,u); c+=soft*.34+wide*(.26+e*.25);
  float l=dot(c,vec3(.25,.6,.15)); c=mix(c,vec3(l)*vec3(.72,.95,1.25)*1.25,e*.62); c*=1.+e*.35;
  c+=vec3(.30,.008,.022)*uFeel.z*sq2(smoothstep(.30,.78,length(o*vec2(1.25,1.))));
  c=film(c); c=pow(c,vec3(1./2.2)); float vig=1.-.40*smoothstep(.35,.86,length(o*vec2(.9,1.))); c*=vig; c=mix(c,c*c*(3.-2.*c),.28);
  c=mix(c,vec3(dot(c,vec3(.3,.6,.1)))*.35,uFeel.w*.55)*(1.-uFeel.w*.50);
  float g=fract(sin(dot(gl_FragCoord.xy+fract(uFrame.y)*61.,vec2(12.9898,78.233)))*43758.5453)-.5; oColor=vec4(c+g*(1.3/255.)*2.,1.); }
