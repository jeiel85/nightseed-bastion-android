precision highp float; in vec2 vUv; out vec4 oColor; uniform sampler2D tColor; uniform vec2 uStep; uniform float uFirst;
vec3 take(vec2 o){ vec3 c=texture(tColor,vUv+o*uStep).rgb; c=c*c*4.; if(uFirst>.5){ float l=max(c.r,max(c.g,c.b)); c*=smoothstep(.55,1.5,l)*min(1.,2.6/max(l,.001)); } return c; }
void main(){ vec3 c=(take(vec2(-1.,-1.))+take(vec2(1.,-1.))+take(vec2(-1.,1.))+take(vec2(1.,1.)))*.25; oColor=vec4(sqrt(clamp(c,0.,4.)*.25),1.); }
