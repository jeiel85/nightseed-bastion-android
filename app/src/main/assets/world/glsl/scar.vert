layout(location=0) in vec4 aAt; // where on the wall, across the cut, strength
out vec2 vK;
void main(){ vK=aAt.zw; gl_Position=vec4(aAt.x/5.2,aAt.y/8.32-1.,0.,1.); }
