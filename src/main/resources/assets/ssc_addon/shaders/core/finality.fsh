#version 150

in vec2 texCoord0;
uniform vec4 Phase; // orbital time, pulse, inclination, opacity
out vec4 fragColor;

// One bilinear lookup instead of recomputing four corner hashes for each octave.
uniform sampler2D Sampler0;

float noise(vec2 p) {
    vec2 f = fract(p);
    vec2 uv = floor(p) + f * f * (3.0 - 2.0 * f) + .5;
    return textureLod(Sampler0, uv / 256., 0.).r;
}

// Thin, differentially rotating filaments. Circular coordinates keep the seam continuous.
float plasma(vec2 p, float r, float time) {
    // Rotate the unit direction directly, without an inverse trig per fragment.
    vec2 v = p + vec2(.00001, 0.);
    v *= inversesqrt(max(dot(v,v), 1e-15));
    float a = time * 3.6 / (r + .3) + 2.3 * r;
    vec2 orbit = cos(a) * v + sin(a) * vec2(v.y, -v.x);
    vec2 uv = orbit * 2.9 + vec2(r * 24., r * 17.);
    float f = noise(uv) * .5 + noise(uv * 2.23) * .31 + noise(uv * 4.08) * .19;
    return f * f * 2.7;
}

float glow(float d, float width) {
    float x = d / width;
    return 1.0 / (1.0 + x*x);
}

void main() {
    vec2 p = texCoord0;
    float r = length(p);
    if (r > 4.75) discard;
    float time = Phase.x;
    float pulse = Phase.y;
    float tilt = Phase.z;
    float aa = max(.003, fwidth(r));
    float outside = smoothstep(.977-aa, 1.+aa, r);
    float side = smoothstep(-1.8, 1.8, p.x);
    vec3 ice = vec3(.13, .86, 1.);
    vec3 violet = vec3(.50, .16, 1.);
    vec3 rose = vec3(1., .22, .53);
    vec3 gold = vec3(1., .67, .29);
    vec3 light = vec3(1., .94, .88);
    if (time < 0.) {
        float t = -time - 1.;
        float wave = glow(r - 3.6 * t, .05 + .06 * t);
        float core = glow(r, .67 * (1. - t) + .08);
        float rays = glow(p.y, .042) * glow(p.x, 1.75) + glow(p.x, .03) * glow(p.y, .9);
        vec3 color = mix(violet, ice, t) * (wave + .86) + light * (3. * core + rays) + gold * core;
        float opacity = min(1., 2. * core + rays + wave) * (1. - smoothstep(.17, 1., t));
        fragColor = vec4(color, opacity * Phase.w * (1. - smoothstep(3.6, 4.7, r)));
        return;
    }
    vec3 hue = mix(ice, rose, side);
    vec3 rim = mix(vec3(.69,.93,1.), gold, side);

    // A far-side image bent over the shadow, with a fainter counter-image below.
    vec2 lens = p * (1. - .96 / max(1., r*r));
    lens.y /= tilt * (p.y > 0. ? 1.25 : .61);
    float lr = length(lens);
    float arc = 0.;
    if (outside > 0. && lr < 3.9) {
        arc = glow(lr - 1.61, .49) * (.46 + plasma(lens, lr, time));
        arc *= outside * (p.y > 0. ? 1. : .62) * (1.-smoothstep(2., 3.9, lr));
    }
    float d = abs(r - 1.);
    float flare = glow(d, .080) + .40 * glow(d, .32);
    float turbulence = outside > 0. ? plasma(p, r, time) : 0.;
    float corona = outside * flare * (.47 + .55*turbulence);
    vec3 color = vec3(.006,.002,.024) + violet * .085 * pow(min(r,1.), 9.);
    color += mix(violet, hue, .58) * (corona + arc * .83);
    color += rim * (glow(lr - 1.38,.13) * arc + glow(d,.044) * .92);
    color += light * glow(d, .013 + aa * .6) * (1.28 + pulse);
    float opacity = max(1. - outside, glow(d, .39) + corona + arc);
    opacity = max(opacity, .50 * glow(d, 1.24));

    // The near side passes in front of the lower part of the shadow.
    vec2 disk = vec2(p.x, p.y / tilt);
    float dr = length(disk);
    float band = smoothstep(1.12, 1.48, dr) * (1. - smoothstep(1.62, 4.16, dr));
    float front = 1. - smoothstep(-.05, .16, p.y);
    float coverage = band * mix(front, 1., outside);
    float dust = coverage > 0. ? coverage * (.26 + plasma(disk, dr, time)) : 0.;
    vec3 stream = mix(hue, violet, smoothstep(1.4, 3.7, dr));
    stream = mix(stream, rim, .82 * glow(dr - 1.6, .33));
    vec3 diskLight = stream * (dust * 1.38 + band * front * .25)
                   + light * glow(dr - 1.52, .14) * dust;
    float veiling = clamp(dust * 1.35, 0., 1.);
    color = color * (1. - veiling*.77) + diskLight;
    opacity = max(opacity, veiling);
    float streak = glow(p.y + .025, .019) * glow(abs(p.x) - 1.48, .89);
    color += (hue + vec3(.35)) * streak * (.72 + pulse);
    opacity = max(opacity, streak);
    color *= 1. + .31*pulse;
    opacity = clamp(opacity, 0., 1.) * (1. - smoothstep(3.64, 4.74, r));
    fragColor = vec4(color, opacity * Phase.w);
}
