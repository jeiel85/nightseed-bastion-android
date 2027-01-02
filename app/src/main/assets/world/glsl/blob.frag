in vec2 vUv; in float vK; out vec4 oColor;
void main(){ float d=dot(vUv,vUv); float k=exp(-d*2.6)-.074; oColor=vec4(vec3(1.-clamp(k,0.,1.)*vK),1.); }
