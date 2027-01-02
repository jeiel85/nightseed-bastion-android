in vec3 vWorld; out vec4 oColor;
uniform sampler2D tColor,tRelief,tLight,tScar,tStone;
void main(){
  vec2 uv=vec2((vWorld.x+6.3)/12.6,(17.6-vWorld.y)/19.2); vec3 v=normalize(uEye-vWorld);
  vec3 col=texture(tColor,uv).rgb; col*=col; vec4 rel=texture(tRelief,uv); vec3 li=texture(tLight,uv).rgb;
  vec2 g=rel.xy*2.-1.; vec3 fine=texture(tNoise,vWorld.xy*1.9).rgb-.5; vec3 finer=texture(tNoise,vWorld.xy*5.3).rgb-.5;
  g+=fine.xy*.16+finer.xy*.13; col*=1.+fine.z*.28+finer.z*.22;
  vec2 su=vec2(vWorld.x/10.4+.5,vWorld.y/16.64); vec2 e=vec2(1./512.,1./820.); float ao=rel.z;
  if(su.x>0.&&su.x<1.&&su.y<1.&&su.y>0.){ float s=texture(tScar,su).r; if(s>.004){ vec2 d=vec2(texture(tScar,su+vec2(e.x,0.)).r-texture(tScar,su-vec2(e.x,0.)).r,texture(tScar,su+vec2(0.,e.y)).r-texture(tScar,su-vec2(0.,e.y)).r); g+=d*1.5; col=mix(col,col*.35+vec3(.05),smoothstep(.25,.8,s)); ao*=1.-s*.5; col+=vec3(.20,.21,.23)*clamp(length(d)*1.6-s*.6,0.,1.); } }
  // The flanks of the buttresses are seen from the side, where the picture of the front would only be smeared.
  vec3 ng=normalize(cross(dFdx(vWorld),dFdy(vWorld))); float flank=smoothstep(.35,.75,abs(ng.x)); if(flank>0.){ vec3 k=texture(tStone,vWorld.zy*.3125).rgb; col=mix(col,k*k*.8,flank); g=mix(g,g*.55,flank); ao*=1.-flank*.35; }
  g*=.86; float z=sqrt(max(1.-dot(g,g),.04)); vec3 n=normalize(vec3(g,z));
  float wet=li.b*(1.-flank*.85); float rough=mix(.72,.24,wet)+fine.z*.12; float moon=li.r*shadowed(vWorld,vec3(0.,0.,1.))*(.27+.35*smoothstep(1.,16.,vWorld.y))*(.72+.6*texture(tNoise,vWorld.xy*.037).r)*(1.-flank*.5);
  vec3 c=lit(vWorld,n,v,col,clamp(rough,.16,.95),mix(.10,.62,wet*wet),ao*ao,moon,li.g,0.);
  float side=smoothstep(5.6,11.,abs(vWorld.x)); c*=1.-side*.45;
  oColor=put(air(c,vWorld)); }
