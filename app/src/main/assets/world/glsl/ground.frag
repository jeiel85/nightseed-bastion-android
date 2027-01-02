in vec3 vWorld; out vec4 oColor;
float high(vec2 p){ return texture(tNoise,p*.032).r*.9+texture(tNoise,p*.075).g*.34+texture(tNoise,p*.19).r*.30+texture(tNoise,p*.47).g*.11+texture(tNoise,p*1.3).b*.05; }
void main(){
  vec2 p=vWorld.xz; vec3 v=normalize(uEye-vWorld); float h=high(p),e=.06; vec2 g=vec2(high(p+vec2(e,0.))-h,high(p+vec2(0.,e))-h)/e;
  float pool=smoothstep(.70,.58,h); vec3 n=normalize(vec3(-g.x*.42*(1.-pool),1.,-g.y*.42*(1.-pool))); n=normalize(n+vec3(0.,0.,.25)*(1.-pool)); vec3 col=mix(vec3(.060,.052,.046),vec3(.030,.040,.022),smoothstep(.9,1.25,h))*(1.+.8*(texture(tNoise,p*.9).g-.5)); col=mix(col,vec3(.012,.014,.018),pool);
  float ao=smoothstep(-.1,1.5,vWorld.z)*.8+.2; vec3 c=lit(vWorld,n,v,col,mix(.62,.10,pool),mix(.10,.9,pool),ao,shadowed(vWorld,n)*smoothstep(-.2,1.2,vWorld.z+.2),1.,0.);
  vec3 r=reflect(-v,n); float f=pow(1.-max(dot(n,v),0.),4.); c+=(uAbove*1.6+uMist.rgb*.8)*pool*f; c*=1.-smoothstep(5.,13.,abs(vWorld.x))*.5;
  oColor=put(air(c,vWorld)); }
