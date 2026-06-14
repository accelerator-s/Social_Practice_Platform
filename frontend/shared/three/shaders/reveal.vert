// 揭示动画顶点着色器。
varying vec2 vUv;

void main()
{
    gl_Position = projectionMatrix * viewMatrix * modelMatrix * vec4(position, 1.0);
    vUv = vec2(uv.x, 1.0 - uv.y);
}
