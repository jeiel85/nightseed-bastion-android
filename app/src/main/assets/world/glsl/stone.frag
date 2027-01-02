in vec3 vWorld,vN,vT; in vec2 vUv; in float vDark; out vec4 oColor;
uniform sampler2D tStone,tStoneRelief;
void main(){
  vec3 v=normalize(uEye-vWorld),n0=normalize(vN),t=normalize(vT),b=cross(n0,t); vec3 col=texture(tStone,vUv).rgb; col*=col; vec4 rel=texture(tStoneRelief,vUv); vec3 fine=texture(tNoise,vUv*9.).rgb-.5;
  vec2 g=(rel.xy*2.-1.)*.72+fine.xy*.2; vec3 n=normalize(t*g.x+b*g.y+n0*sqrt(max(1.-dot(g,g),.05))); col*=1.+fine.z*.3;
  float ao=rel.z*rel.z*vDark; float moon=shadowed(vWorld,n0)*mix(.34,.58,step(-2.,vWorld.z))*smoothstep(-.05,.15,dot(n0,uMoon)+.1); vec3 c=lit(vWorld,n,v,col,.55,.22,ao,moon,1.,0.); c*=1.-smoothstep(5.6,11.,abs(vWorld.x))*.45;
  oColor=put(air(c,vWorld)); }
