// 纯色片元着色器。
varying vec3 vColor;

void main()
{
    gl_FragColor = vec4(vColor, 1.0);
}
