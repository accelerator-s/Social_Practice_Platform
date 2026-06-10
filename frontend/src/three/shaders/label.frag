// 标签片元着色器（perlin 揭示 + 视差）。
uniform float uTime;
uniform sampler2D uMask;
uniform sampler2D uLabel;
uniform float uMaskStep;
uniform vec3 uPencilColor;
uniform vec3 uPaperColor;
uniform vec3 uPlaceholderColor;
uniform vec2 uParallax;
uniform sampler2D uRevealTexture;
uniform vec2 uRevealTextureFrequency;
uniform vec2 uRevealRandomFrequency;
uniform float uRevealProgress;
uniform float uLabelProgress;
uniform float uPlaceholderProgress;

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
    // Label perlin progress
    float labelPerlinProgress = getPerlinProgress(vUv, uRevealTexture, uRevealTextureFrequency, uRevealRandomFrequency, uLabelProgress, uTime);

    // Reveal perlin progress
    float revealPerlinProgress = getPerlinProgress(vUv, uRevealTexture, uRevealTextureFrequency, uRevealRandomFrequency, uRevealProgress, uTime);

    // Reveal placeholder progress
    float placeholderPerlinProgress = getPerlinProgress(vUv, uRevealTexture, uRevealTextureFrequency, uRevealRandomFrequency, uPlaceholderProgress, uTime);

    // Parallax
    vec2 parallaxUv = vUv;
    parallaxUv -= vec2(0.5);
    parallaxUv *= vec2(0.92);
    parallaxUv += vec2(0.5);
    parallaxUv += uParallax * 0.08;

    vec3 labelColor = mix(uPencilColor * 0.7, uPaperColor, texture2D(uLabel, parallaxUv).r);

    // Placeholder color
    labelColor = mix(uPlaceholderColor, labelColor, placeholderPerlinProgress);

    // Reveal
    vec3 color = mix(uPencilColor * 0.8, labelColor, labelPerlinProgress);

    // Mask
    float maskStrength = step(uMaskStep, texture2D(uMask, vUv).r);

    // Final color
    gl_FragColor = vec4(color, maskStrength * revealPerlinProgress);
}
