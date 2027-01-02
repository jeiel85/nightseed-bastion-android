layout(location=0) in vec3 aAt;
uniform float uShift;
out vec3 vWorld;
void main(){ vWorld=aAt+vec3(uShift,0.,0.); gl_Position=uView*vec4(vWorld,1.); }
