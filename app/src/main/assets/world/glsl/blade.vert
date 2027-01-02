layout(location=0) in vec3 aAt; layout(location=1) in vec4 aForm; // across, along, age, strength
out vec4 vForm;
void main(){ vForm=aForm; gl_Position=uView*vec4(aAt,1.); }
