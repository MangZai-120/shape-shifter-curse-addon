#version 150

in vec3 Position;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform sampler2D Sampler2;
uniform float Wave[60];
uniform float SectorLight[120];
uniform float SpriteUV[32];

out float vertexDistance;
out vec2 texCoord0;
out vec4 vertexColor;

const float STEP = 6.28318530718 / 120.0;
const vec2 CORNER[4] = vec2[4](vec2(-1,-1), vec2(-1,1), vec2(1,1), vec2(1,-1));

void main() {
    int mote = gl_VertexID / 4;
    int slot = (mote / 120) * 3;
    int point = mote % 120;
    bool smoke = point % 3 == 1;
    float age = Wave[slot];
    float life = smoke ? 36.0 : 40.0;
    if (age < 0.0 || age >= life) {
        gl_Position = vec4(2,2,2,1);
        return;
    }

    // Sum the 0.96 drag series and the smoke's upward acceleration in local space.
    float t = max(0.0, age - 1.0);
    float drift = (1.0 - pow(0.96, t)) / 0.04;
    float angle = float(point) * STEP + Wave[slot+1];
    vec2 radial = vec2(cos(angle), sin(angle));
    vec2 xz = radial * (Wave[slot+2] + Position.x * drift)
            + vec2(-radial.y, radial.x) * Position.z * drift;
    float height = 0.25 + Position.y * drift;
    if (smoke) height += 0.1 * (t - 0.96 * drift);
    else height = max(0.1, height);

    vec4 eye = ModelViewMat * vec4(xz.x, height, xz.y, 1.0);
    vec2 corner = CORNER[gl_VertexID % 4];
    // BillboardParticle base size (0.1 * 2) times dust/smoke scale (0.75 * 2.5).
    eye.xy += corner * (0.375 * Color.a * min(1.0, age * 32.0 / life));
    gl_Position = ProjMat * eye;
    vertexDistance = length(eye.xyz);

    int uv = 4 * int(floor(age) * 7.0 / life);
    texCoord0 = vec2(SpriteUV[uv + (corner.x < 0.0 ? 2 : 0)],
                     SpriteUV[uv + (corner.y < 0.0 ? 3 : 1)]);
    int sector = int(floor(angle / STEP + 0.5)) % 120;
    int light = int(SectorLight[sector]);
    vertexColor = vec4(Color.rgb, 1.0) * texelFetch(Sampler2, ivec2((light >> 4) & 15, (light >> 20) & 15), 0);
}
