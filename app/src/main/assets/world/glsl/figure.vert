layout(location=0) in vec3 aAt; layout(location=1) in vec4 aNormal; layout(location=2) in vec4 aColor; layout(location=3) in uvec4 aBone; layout(location=4) in vec4 aWeight;
uniform vec4 uBone[54]; uniform int uFixed; uniform mat4 uPlace;
out vec3 vWorld,vN,vRest; out vec4 vColor; out float vAo;
void main(){
  vec4 p=vec4(aAt,1.); vec4 x,y,z;
  if(uFixed==1){ vWorld=(uPlace*p).xyz; vN=mat3(uPlace)*aNormal.xyz; }
  else { ivec4 b=ivec4(aBone)*3; x=uBone[b.x]*aWeight.x+uBone[b.y]*aWeight.y+uBone[b.z]*aWeight.z+uBone[b.w]*aWeight.w; y=uBone[b.x+1]*aWeight.x+uBone[b.y+1]*aWeight.y+uBone[b.z+1]*aWeight.z+uBone[b.w+1]*aWeight.w; z=uBone[b.x+2]*aWeight.x+uBone[b.y+2]*aWeight.y+uBone[b.z+2]*aWeight.z+uBone[b.w+2]*aWeight.w;
    vWorld=vec3(dot(x,p),dot(y,p),dot(z,p)); vN=vec3(dot(x.xyz,aNormal.xyz),dot(y.xyz,aNormal.xyz),dot(z.xyz,aNormal.xyz)); }
  vRest=aAt; vColor=aColor; vAo=aNormal.w; gl_Position=uView*vec4(vWorld,1.); }
