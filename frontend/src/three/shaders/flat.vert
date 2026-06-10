// 纯色顶点着色器（交互/拾取网格用）。
uniform vec3 uColor;
uniform float uAlpha;

varying vec3 vColor;

void main()
{
    gl_Position = projectionMatrix * viewMatrix * modelMatrix * vec4(position, 1.0);

    // Color
    vColor = uColor;
    vColor.r = uAlpha;
}
