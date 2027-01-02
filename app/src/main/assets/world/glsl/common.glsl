precision highp float;
precision highp int;
precision highp sampler2D;
precision highp sampler2DShadow;
const int LIGHTS=8;
uniform mat4 uView; uniform vec3 uEye; uniform float uTime;
uniform vec3 uMoon, uMoonColor, uSun, uSunColor;      // where the two great lights stand and how bright they are
uniform vec3 uAbove, uBelow;                          // what the sky and the ground give back
uniform vec4 uMist;                                   // colour of the air, and how thick it lies
uniform vec4 uLight[LIGHTS]; uniform vec3 uGlow[LIGHTS]; // xyz and reach; colour
uniform vec4 uCutA[2], uCutB[2];                      // the blade's path as a line of light; a.w is how bright
float sq(float x){ return x*x; }
float hash(vec2 p){ p=fract(p*vec2(123.34,456.21)); p+=dot(p,p+45.32); return fract(p.x*p.y); }
