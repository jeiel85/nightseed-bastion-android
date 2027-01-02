layout(location=0) in vec4 aAt; layout(location=1) in vec4 aColor; layout(location=2) in vec4 aForm; // place and size; colour; direction xy, stretch, kind
out vec2 vUv; out vec4 vColor; flat out float vKind; out float vSeed;
void main(){ vec2 q=vec2(float(gl_VertexID&1),float(gl_VertexID>>1))*2.-1.; vUv=q; vColor=aColor; vKind=aForm.w; vSeed=fract(float(gl_InstanceID)*.618);
  vec2 d=aForm.xy/127.; vec2 o=q*aAt.w; o.x*=aForm.z*.1; vec3 right=vec3(1.,0.,0.),up=vec3(0.,1.,0.); vec2 r=vec2(o.x*d.x-o.y*d.y,o.x*d.y+o.y*d.x); gl_Position=uView*vec4(aAt.xyz+right*r.x+up*r.y,1.); }
