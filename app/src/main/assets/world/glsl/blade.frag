in vec4 vForm; out vec4 oColor; uniform sampler2D tNoise;
void main(){ float x=abs(vForm.x),t=vForm.z; float n=texture(tNoise,vec2(vForm.y*.9,vForm.x*.11+t*.3)).r; float core=smoothstep(.085*(1.-t*.7)+.006,.0,x); float glow=exp(-x*x*16.)*(.16+.30*n); float wisp=smoothstep(.55,.8,n+.25*(1.-x)-t*.4)*(1.-x);
  vec3 c=(vec3(3.2,3.7,4.)*core*(1.-t)+vec3(.20,.62,1.15)*glow*sq(1.-t)+vec3(.10,.30,.60)*wisp*(1.-t)*.28)*vForm.w; oColor=vec4(sqrt(clamp(c,0.,4.)*.25),1.); }
