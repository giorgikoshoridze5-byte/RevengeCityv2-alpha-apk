package com.example.engine

import android.opengl.GLES30
import android.util.Log

object Shaders {

    const val VERTEX_SHADER = """#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec4 aColor;
layout(location = 3) in float aEmissive;

uniform mat4 uMVPMatrix;
uniform mat4 uModelMatrix;
uniform mat3 uNormalMatrix;

out vec3 vWorldPos;
out vec3 vNormal;
out vec4 vColor;
out float vEmissive;

void main() {
    vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
    vWorldPos = worldPos.xyz;
    vNormal = normalize(uNormalMatrix * aNormal);
    vColor = aColor;
    vEmissive = aEmissive;
    gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
}
"""

    const val FRAGMENT_SHADER = """#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec3 vNormal;
in vec4 vColor;
in float vEmissive;

uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uSkyColor;
uniform vec3 uGroundColor;
uniform vec3 uFogColor;
uniform float uFogStart;
uniform float uFogEnd;
uniform vec3 uColorTint;
uniform float uNightFactor;
uniform float uTime;
// 0 = standard/npc/trees, 1 = skyscraper glass, 2 = road & sidewalk texture,
// 3 = ocean water, 4 = grass & park turf texture, 5 = desert sand & gravel texture,
// 6 = automotive metallic clearcoat paint
uniform int uMaterialMode;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float valueNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.5;
    for (int k = 0; k < 3; k++) {
        v += amp * valueNoise(p);
        p *= 2.13;
        amp *= 0.5;
    }
    return v;
}

void main() {
    vec3 N = normalize(vNormal);
    vec3 L = normalize(uSunDir);
    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 H = normalize(L + V);

    vec3 baseColor = vColor.rgb * uColorTint;
    float emissiveVal = vEmissive;
    float specStrength = 0.42;
    float specPower = 36.0;

    if (uMaterialMode == 2) {
        // Multi-scale Textured Asphalt Roads, Crosswalks, Sidewalks, Park Grass & Desert Sand
        vec2 wp = vWorldPos.xz;
        float modX = abs(mod(wp.x + 600.0, 60.0) - 30.0);
        float modZ = abs(mod(wp.y + 600.0, 60.0) - 30.0);

        float ringDist = max(abs(wp.x), abs(wp.y));
        float onRingRoad = step(292.0, ringDist) * (1.0 - step(308.0, ringDist));

        float onRoadX = step(23.2, modX);
        float onRoadZ = step(23.2, modZ);
        float isRoad = max(max(onRoadX, onRoadZ), onRingRoad);

        // Sidewalk apron next to roads (within 3.8m of road edge)
        float swX = step(19.4, modX) * (1.0 - onRoadX);
        float swZ = step(19.4, modZ) * (1.0 - onRoadZ);
        float swRing = step(288.5, ringDist) * (1.0 - step(311.5, ringDist)) * (1.0 - onRingRoad);
        float isSidewalkBand = max(max(swX, swZ), swRing) * (1.0 - isRoad);

        // Multi-octave asphalt pebble grain + coarse tarmac variation
        float coarseAsphalt = fbm(wp * 0.16);
        float fineGrit = hash21(floor(wp * 6.5)) * 0.065;
        float microNoise = valueNoise(wp * 2.8) * 0.05;
        vec3 asphalt = vec3(0.075, 0.082, 0.098) + (coarseAsphalt - 0.5) * 0.045 + fineGrit + microNoise;

        // Subtle dark rubber tire wear tracks along lane centers
        float laneWearX = smoothstep(2.4, 0.3, abs(modX - 26.6)) * (1.0 - onRoadZ);
        float laneWearZ = smoothstep(2.4, 0.3, abs(modZ - 26.6)) * (1.0 - onRoadX);
        float tireWear = max(laneWearX, laneWearZ) * isRoad;
        asphalt = mix(asphalt, asphalt * 0.78, tireWear * 0.55);

        // Textured Sidewalk Concrete Paver Slabs
        float paverSeam = max(step(0.93, fract(wp.x * 0.65)), step(0.93, fract(wp.y * 0.65)));
        float paverTone = (valueNoise(floor(wp * 0.65) * 0.7) - 0.5) * 0.055;
        vec3 sidewalk = vec3(0.20, 0.21, 0.24) + paverTone + (fineGrit * 0.45);
        sidewalk = mix(sidewalk, sidewalk * 0.72, paverSeam * 0.65);

        // Lush Grass Texture (Redwood Heights + Downtown Plaza Park Lawns + Roadside Medians)
        float grassPatch = fbm(wp * 0.09);
        float grassClump = fbm(wp * 0.50);
        float grassBlade = valueNoise(wp * 4.2);
        float grassFine = hash21(floor(wp * 9.5));
        vec3 grassTex = mix(vec3(0.10, 0.33, 0.12), vec3(0.20, 0.46, 0.16), grassClump * 0.75 + grassBlade * 0.28);
        grassTex = mix(grassTex, vec3(0.24, 0.26, 0.14), smoothstep(0.66, 0.92, grassPatch) * 0.36);
        grassTex += sin(wp.x * 0.38 + wp.y * 0.12) * 0.025 + (grassFine - 0.5) * 0.05;

        // Rippled Desert Sand Texture (Desert Speedway off-road blocks)
        float duneWave = sin(wp.x * 0.55 + grassPatch * 5.0) * 0.5 + 0.5;
        vec3 sandTex = mix(vec3(0.54, 0.41, 0.25), vec3(0.66, 0.53, 0.34), duneWave * 0.65 + grassBlade * 0.35);
        sandTex += (grassFine - 0.5) * 0.05;

        // Determine non-road surface biome
        float inRedwood = step(wp.x, -100.0) * step(wp.y, -100.0);
        float inSpeedway = step(100.0, wp.x) * step(wp.y, -100.0);
        float inDowntownPark = step(11.0, abs(wp.x)) * (1.0 - step(20.0, abs(wp.x))) *
                               step(11.0, abs(wp.y)) * (1.0 - step(20.0, abs(wp.y)));
        float useGrass = clamp(inRedwood + inDowntownPark + (1.0 - isSidewalkBand) * (1.0 - inSpeedway) * 0.35, 0.0, 1.0);
        // Inside Downtown blocks (not park), keep concrete plaza unless park; outside Downtown, grass/sand!
        float inCoreDowntown = step(abs(wp.x), 108.0) * step(abs(wp.y), 108.0);
        vec3 blockSurface = sidewalk;
        blockSurface = mix(blockSurface, grassTex, max(inRedwood, inDowntownPark) * (1.0 - isSidewalkBand));
        blockSurface = mix(blockSurface, grassTex, (1.0 - inCoreDowntown) * (1.0 - inSpeedway) * (1.0 - isSidewalkBand) * 0.85);
        blockSurface = mix(blockSurface, sandTex, inSpeedway * (1.0 - isSidewalkBand));

        // Curb edge bevel
        float curbX = smoothstep(22.9, 23.2, modX) * (1.0 - smoothstep(23.35, 23.6, modX));
        float curbZ = smoothstep(22.9, 23.2, modZ) * (1.0 - smoothstep(23.35, 23.6, modZ));
        float curb = max(curbX, curbZ) * (1.0 - onRingRoad);

        // White dashed lane dividers + Double Amber centerlines
        float dashX = step(29.75, modX) * step(0.45, fract(wp.y * 0.14));
        float dashZ = step(29.75, modZ) * step(0.45, fract(wp.x * 0.14));
        float centerYellow = max(dashX, dashZ) * (1.0 - onRoadX * onRoadZ);

        float edgeLineX = smoothstep(23.45, 23.62, modX) * (1.0 - smoothstep(23.75, 23.90, modX)) * (1.0 - onRoadZ);
        float edgeLineZ = smoothstep(23.45, 23.62, modZ) * (1.0 - smoothstep(23.75, 23.90, modZ)) * (1.0 - onRoadX);
        float whiteEdgeLine = max(edgeLineX, edgeLineZ);

        // Zebra Crosswalks at intersection entries
        float inCrossZ = step(19.6, modZ) * (1.0 - step(22.8, modZ)) * onRoadX * (1.0 - onRoadZ);
        float inCrossX = step(19.6, modX) * (1.0 - step(22.8, modX)) * onRoadZ * (1.0 - onRoadX);
        float zebraStripeX = step(0.5, fract(wp.x * 0.62)) * inCrossZ;
        float zebraStripeZ = step(0.5, fract(wp.y * 0.62)) * inCrossX;
        float crosswalk = max(zebraStripeX, zebraStripeZ);

        baseColor = mix(blockSurface, asphalt, isRoad);
        baseColor = mix(baseColor, vec3(0.96, 0.76, 0.16), centerYellow * 0.88);
        baseColor = mix(baseColor, vec3(0.86, 0.88, 0.92), max(whiteEdgeLine * 0.72, crosswalk * 0.84));
        baseColor = mix(baseColor, vec3(0.06, 0.82, 0.96), curb * 0.42 * uNightFactor);

        vec3 roadPerturb = normalize(vec3((fineGrit - 0.03) * 1.4, 1.0, (microNoise - 0.025) * 1.4));
        vec3 grassPerturb = normalize(vec3((grassBlade - 0.5) * 0.45, 1.0, (grassFine - 0.5) * 0.45));
        N = normalize(mix(N, mix(grassPerturb, roadPerturb, isRoad), 0.40));
        H = normalize(L + V);

        emissiveVal = max(emissiveVal, curb * 0.35 + centerYellow * 0.14);
        specStrength = mix(0.20, 0.68 + tireWear * 0.25, isRoad);
        specPower = mix(20.0, 68.0, isRoad);
    } else if (uMaterialMode == 4) {
        // Lush Textured Grass, Blade Micro-Detail, Clover & Soil Patches
        vec2 wp = vWorldPos.xz;
        float macroPatch = fbm(wp * 0.075);
        float midClump = fbm(wp * 0.45);
        float bladeGrain = valueNoise(wp * 3.8);
        float bladeFine = hash21(floor(wp * 9.0));

        vec3 richGrass = vec3(0.11, 0.34, 0.13);
        vec3 sunlitGrass = vec3(0.21, 0.46, 0.17);
        vec3 dryEarthPatch = vec3(0.24, 0.25, 0.14);

        vec3 grassCol = mix(richGrass, sunlitGrass, midClump * 0.78 + bladeGrain * 0.28);
        grassCol = mix(grassCol, dryEarthPatch, smoothstep(0.68, 0.92, macroPatch) * 0.42);
        // Subtle park lawn mowing stripes
        float mowStripe = sin(wp.x * 0.38 + wp.y * 0.12) * 0.032;
        grassCol += mowStripe + (bladeFine - 0.5) * 0.055;

        // Grass blade normal perturbation for sunlit turf shimmer
        N = normalize(vec3((bladeGrain - 0.5) * 0.45, 1.0, (bladeFine - 0.5) * 0.45));
        H = normalize(L + V);
        baseColor = grassCol * uColorTint;
        specStrength = 0.20;
        specPower = 18.0;
    } else if (uMaterialMode == 5) {
        // Textured Desert Sand, Wind Ripples & Speedway Gravel
        vec2 wp = vWorldPos.xz;
        float duneWave = sin(wp.x * 0.55 + fbm(wp * 0.09) * 5.2) * 0.5 + 0.5;
        float grit = hash21(floor(wp * 7.5));
        float pebble = valueNoise(wp * 1.4);

        vec3 sandLight = vec3(0.66, 0.53, 0.34);
        vec3 sandWarm = vec3(0.54, 0.41, 0.25);
        vec3 sandCol = mix(sandWarm, sandLight, duneWave * 0.65 + pebble * 0.35);
        sandCol += (grit - 0.5) * 0.06;

        N = normalize(vec3((duneWave - 0.5) * 0.32, 1.0, (pebble - 0.5) * 0.28));
        H = normalize(L + V);
        baseColor = sandCol * uColorTint;
        specStrength = 0.28;
        specPower = 24.0;
    } else if (uMaterialMode == 6) {
        // Automotive Metallic Clearcoat Paint
        specStrength = 1.25;
        specPower = 128.0;
    } else if (uMaterialMode == 1 && abs(N.y) < 0.5) {
        // Procedural Glass Skyscraper Window Grid
        float wx = fract(vWorldPos.x * 0.45 + vWorldPos.z * 0.45);
        float wy = fract(vWorldPos.y * 0.32);
        float inPane = step(0.16, wx) * step(wx, 0.84) * step(0.20, wy) * step(wy, 0.82);
        float cellRand = hash21(floor(vec2(vWorldPos.x + vWorldPos.z, vWorldPos.y * 0.32)));
        float lit = step(0.42, cellRand) * inPane;
        vec3 glassTint = mix(vec3(0.10, 0.14, 0.22), baseColor * 1.1, 0.45);
        baseColor = mix(baseColor * 0.72, glassTint, inPane);
        emissiveVal = max(emissiveVal, lit * (0.45 + 0.65 * uNightFactor));
        specStrength = 0.90;
        specPower = 96.0;
    } else if (uMaterialMode == 3) {
        // Animated Harbor Ocean Water
        vec2 wp = vWorldPos.xz;
        float wave1 = sin(wp.x * 0.35 + uTime * 2.1) * cos(wp.y * 0.30 - uTime * 1.6);
        float wave2 = sin((wp.x + wp.y) * 0.65 - uTime * 3.0) * 0.5;
        float w = (wave1 + wave2) * 0.5 + 0.5;
        N = normalize(vec3((wave1 - wave2) * 0.16, 1.0, (wave2 - wave1) * 0.16));
        H = normalize(L + V);
        baseColor = mix(vec3(0.02, 0.14, 0.28), vec3(0.05, 0.36, 0.58), w);
        specStrength = 1.15;
        specPower = 110.0;
    }

    // Hemisphere ambient lighting
    float hemi = N.y * 0.5 + 0.5;
    vec3 ambient = mix(uGroundColor, uSkyColor, hemi) * 0.74;

    // Directional sun/moon diffuse
    float diff = max(dot(N, L), 0.0);
    vec3 diffuse = uSunColor * diff * 0.92;

    // Blinn-Phong specular highlight
    float spec = pow(max(dot(N, H), 0.0), specPower) * specStrength;
    vec3 specular = uSunColor * spec;

    // Fresnel Rim & Clearcoat Reflection
    float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0);
    float rimMult = (uMaterialMode == 6) ? 0.62 : ((uMaterialMode == 0) ? 0.36 : 0.10);
    vec3 rimLight = mix(uSkyColor, vec3(0.0, 0.9, 1.0), uNightFactor * 0.55) * fresnel * rimMult;

    vec3 litColor = baseColor * (ambient + diffuse) + specular + rimLight;

    // Emissive boost
    float emissiveBoost = emissiveVal * mix(0.65, 1.90, uNightFactor);
    litColor += baseColor * emissiveBoost;

    // Atmospheric distance fog with subtle horizon glow
    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = clamp((dist - uFogStart) / max(1.0, (uFogEnd - uFogStart)), 0.0, 1.0);
    vec3 finalRgb = mix(litColor, uFogColor, fogFactor);

    fragColor = vec4(finalRgb, vColor.a);
}
"""

    fun compileProgram(): Int {
        val vertexShader = loadShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = loadShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vertexShader)
        GLES30.glAttachShader(program, fragmentShader)
        GLES30.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e("RevengeShaders", "Link error: ${GLES30.glGetProgramInfoLog(program)}")
            GLES30.glDeleteProgram(program)
        }
        GLES30.glDeleteShader(vertexShader)
        GLES30.glDeleteShader(fragmentShader)
        return program
    }

    private fun loadShader(type: Int, code: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, code)
        GLES30.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e("RevengeShaders", "Compile error: ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }
}
