layout(location=0) in vec4 aSpot; layout(location=1) in vec4 aKind;
out vec2 vUv; out float vK;
void main(){ vec2 q=vec2(float(gl_VertexID&1),float(gl_VertexID>>1))*2.-1.; vUv=q; vK=aKind.x; gl_Position=uView*vec4(aSpot.xy+q*aSpot.w*vec2(1.,aKind.y),aSpot.z,1.); }
