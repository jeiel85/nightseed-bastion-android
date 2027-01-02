precision highp float; in vec2 vK; out vec4 oColor;
void main(){ float k=1.-abs(vK.x); oColor=vec4(smoothstep(0.,.8,k)*vK.y); }
