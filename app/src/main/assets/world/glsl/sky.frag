in vec2 vUv; out vec4 oColor;
uniform mat4 uUnview; uniform vec3 uHigh,uLow; uniform vec4 uDisc; uniform vec2 uNight; // the moon's direction and size; stars, and how much of the moon is dark
// Cubic: drawn this large, the grid of the noise would show through a straight blend.
vec3 soft(vec2 p){
  vec2 s=vec2(textureSize(tNoise,0)); p=p*s-.5; vec2 i=floor(p),f=p-i,g=f*f,h=g*f;
  vec2 a=(1.-3.*f+3.*g-h)/6.,b=(4.-6.*g+3.*h)/6.,c=(1.+3.*f+3.*g-3.*h)/6.,d=h/6.;
  vec2 l=a+b,r=c+d,u=(i-.5+b/l)/s,v=(i+1.5+d/r)/s;
  return (textureLod(tNoise,u,0.).rgb*l.x+textureLod(tNoise,vec2(v.x,u.y),0.).rgb*r.x)*l.y+(textureLod(tNoise,vec2(u.x,v.y),0.).rgb*l.x+textureLod(tNoise,v,0.).rgb*r.x)*r.y;
}
float cloud(vec2 p){ return soft(p).r*.50+soft(p*2.3+.3).g*.26+soft(p*5.1+.7).b*.15+soft(p*11.3+.1).r*.09; }
void main(){
  vec4 q=uUnview*vec4(vUv*2.-1.,1.,1.); vec3 d=normalize(q.xyz/q.w-uEye); float h=clamp(d.y*1.6+.12,0.,1.); vec3 c=mix(uLow,uHigh,pow(h,.7));
  vec3 m=normalize(uDisc.xyz); float a=acos(clamp(dot(d,m),-1.,1.))/uDisc.w; vec3 side=normalize(cross(vec3(0.,1.,0.),m)),up=cross(m,side); vec2 f=vec2(dot(d,side),dot(d,up))/sin(uDisc.w);
  vec2 cp=d.xy/max(.25,-d.z+.35); float cl=cloud(cp*.33+vec2(uTime*.0016,0.)); float veil=smoothstep(.42,.72,cl); float night=uNight.x;
  vec2 st=cp*104.; vec2 id=floor(st); float s=hash(id); vec2 o=fract(st)-.5-(vec2(hash(id+7.),hash(id+13.))-.5)*.7; c+=vec3(.75,.85,1.)*step(.955,s)*exp(-dot(o,o)*70.)*(.35+.65*hash(id+3.))*night*(1.-veil)*(.5+.5*sin(uTime*(1.+s*3.)+s*40.))*.9*h;
  vec3 halo=uMoonColor*(.10*exp(-a*.55)+.30*exp(-a*a*.35)); c+=halo*(1.-uNight.y*.75);
  c+=veil*(uMoonColor*(.020+.20*exp(-a*.40)*(1.-uNight.y*.7))+uSunColor*.05+uLow*.25)*(.55+.9*smoothstep(.72,.5,cl))*(1.-.35*veil);
  if(a<1.06){ float r=length(f); float z=sqrt(max(1.-r*r,0.)); vec3 n=vec3(f,z); vec2 mp=f*(1.+.25*r*r); float sea=smoothstep(.48,.62,texture(tNoise,mp*.11+.2).r*.7+texture(tNoise,mp*.31).g*.3); float pit=texture(tNoise,mp*.62).b-.5; float pit2=texture(tNoise,mp*1.7).r-.5;
    vec3 face=vec3(1.9,2.05,2.25)*(.80-.36*sea+pit*.26+pit2*.16)*(.55+.45*z);
    // The dark comes over it from the right, as the streak grows.
    float sh=uNight.y; vec2 e=vec2(mix(2.15,0.,sh),mix(.5,0.,sh)); float bite=smoothstep(1.08,.90,length(f-e)); face=mix(face,face*vec3(.105,.014,.010)*(.45+1.5*smoothstep(.1,1.,length(f-e)))+vec3(.010,.001,.002),bite);
    float edge=smoothstep(1.03,.985,r); c=mix(c,face*night+c*(1.-night)*.9,edge*(1.-veil*.45)); }
  float ring=exp(-sq((a-1.)*14.))*smoothstep(.9,1.,uNight.y); c+=vec3(1.9,2.1,2.4)*ring;
  oColor=put(c); }
