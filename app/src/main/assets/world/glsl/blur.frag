precision highp float; in vec2 vUv; out vec4 oColor; uniform sampler2D tColor; uniform vec2 uStep;
vec3 g(vec2 o){ vec3 c=texture(tColor,vUv+o).rgb; return c*c; }
void main(){ vec3 c=g(vec2(0.))*.227+(g(uStep*1.385)+g(-uStep*1.385))*.316+(g(uStep*3.231)+g(-uStep*3.231))*.0703; oColor=vec4(sqrt(c),1.); }
