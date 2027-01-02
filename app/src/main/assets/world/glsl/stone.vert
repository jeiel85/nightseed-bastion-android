layout(location=0) in vec3 aAt; layout(location=1) in vec4 aNormal; layout(location=2) in vec2 aUv; layout(location=3) in vec4 aTan;
uniform float uShift;
out vec3 vWorld,vN,vT; out vec2 vUv; out float vDark;
void main(){ vWorld=aAt+vec3(uShift,0.,0.); vN=aNormal.xyz; vDark=aNormal.w; vT=aTan.xyz; vUv=aUv; gl_Position=uView*vec4(vWorld,1.); }
