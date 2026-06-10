// 地图面填充片元着色器（mask × perlin 揭示）。
uniform sampler2D uMask;
uniform vec3 uColor;
uniform sampler2D uRevealTexture;
uniform vec2 uRevealTextureFrequency;
uniform vec2 uRevealRandomFrequency;
uniform float uRevealProgress;
uniform float uAlpha;

varying vec2 vUv;

float random2d(vec2 st)
{
    return fract(sin(dot(st.xy, vec2(12.9898,78.233))) * 43758.5453123);
}

float getPerlinProgress(vec2 uv, sampler2D _texture, vec2 textureFrequency, vec2 randomFrequency, float progress, float time)
{
    vec2 scaledUv = uv * textureFrequency;
    float perlinStrength = texture2D(_texture, scaledUv).r;

    // Grid offset
    vec2 randomUv = floor(uv * randomFrequency);
    float randomOffset = sin(random2d(randomUv) * 3.14 * 2.0 + time) * 0.5 + 0.5;

    // Scafolding
    float scafoldingAmplitude = 1.0;
    float newProgress = 1.0 + randomOffset * scafoldingAmplitude + perlinStrength - (1.0 - progress) * (scafoldingAmplitude + 2.0);

    // Final
    newProgress = step(0.5, newProgress);
    newProgress = clamp(newProgress, 0.0, 1.0);

    return newProgress;
}

void main()
{
    // Perlin progress
    float perlinProgress1 = getPerlinProgress(vUv, uRevealTexture, uRevealTextureFrequency, uRevealRandomFrequency, uRevealProgress, 0.0);

    // Mask
    float maskStrength = texture2D(uMask, vUv).r;

    float alpha = mix(0.0, maskStrength * uAlpha, perlinProgress1);
    gl_FragColor = vec4(uColor, alpha);
}
