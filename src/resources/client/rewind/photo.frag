#version 110
uniform sampler2D scene;
uniform sampler2D depth;
uniform vec2 pixel;
uniform int effect;
uniform float strength;

float luminance(vec3 rgb) {
    return dot(rgb, vec3(0.299, 0.587, 0.114));
}

vec3 blur(vec2 uv, float radius) {
    vec2 stepSize = pixel * radius;
    vec3 sum = texture2D(scene, uv).rgb * 4.0;
    sum += texture2D(scene, uv + vec2(stepSize.x, 0.0)).rgb * 2.0;
    sum += texture2D(scene, uv - vec2(stepSize.x, 0.0)).rgb * 2.0;
    sum += texture2D(scene, uv + vec2(0.0, stepSize.y)).rgb * 2.0;
    sum += texture2D(scene, uv - vec2(0.0, stepSize.y)).rgb * 2.0;
    sum += texture2D(scene, uv + stepSize).rgb;
    sum += texture2D(scene, uv - stepSize).rgb;
    sum += texture2D(scene, uv + vec2(stepSize.x, -stepSize.y)).rgb;
    sum += texture2D(scene, uv + vec2(-stepSize.x, stepSize.y)).rgb;
    return sum / 16.0;
}

float edges(vec2 uv, vec3 rgb, float z) {
    vec2 dx = vec2(pixel.x * 2.0, 0.0);
    vec2 dy = vec2(0.0, pixel.y * 2.0);
    float colorEdge = abs(luminance(texture2D(scene, uv + dx).rgb - rgb))
                    + abs(luminance(texture2D(scene, uv + dy).rgb - rgb));
    float depthEdge = abs(texture2D(depth, uv + dx).r - z)
                    + abs(texture2D(depth, uv + dy).r - z);
    return clamp(colorEdge * 1.8 + depthEdge * 55.0, 0.0, 1.0);
}

void main() {
    vec2 uv = gl_TexCoord[0].xy;
    vec3 rgb = texture2D(scene, uv).rgb;
    float z = texture2D(depth, uv).r;
    vec3 result = rgb;
    if (effect == 1) {
        result = blur(uv, 4.0 * strength);
    } else if (effect == 2) {
        result = blur(uv, 7.0 * smoothstep(0.40, 0.61, z));
    } else if (effect == 3) {
        result = vec3(0.62, 1.22, 0.80) * luminance(rgb) * rgb + vec3(0.028, 0.07, 0.06);
    } else if (effect == 4) {
        result = vec3(1.0) - rgb;
    } else if (effect == 5) {
        result = rgb * (1.0 - edges(uv, rgb, z));
    } else if (effect == 6) {
        result = vec3(0.99, 0.95, 0.88) * (1.0 - edges(uv, rgb, z));
    } else if (effect == 7) {
        result = vec3(dot(rgb, vec3(0.393, 0.769, 0.189)),
                      dot(rgb, vec3(0.349, 0.686, 0.168)),
                      dot(rgb, vec3(0.272, 0.534, 0.131)));
    } else if (effect == 8) {
        result = mix(vec3(0.06, 0.075, 0.10), vec3(0.96, 0.92, 0.81), step(0.995, z));
    } else if (effect == 9) {
        result = blur(uv, 8.0 * smoothstep(0.10, 0.49, abs(uv.y - 0.5)));
    } else if (effect == 10) {
        result *= 1.0 - 0.82 * smoothstep(0.26, 0.69, length(uv - 0.5));
    }
    gl_FragColor = vec4(mix(rgb, clamp(result, 0.0, 1.0), strength), 1.0);
}
