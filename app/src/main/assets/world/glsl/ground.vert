layout(location=0) in vec3 aAt;
out vec3 vWorld;
void main(){ vWorld=aAt; gl_Position=uView*vec4(vWorld,1.); }
