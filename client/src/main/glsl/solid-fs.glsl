#version 300 es

precision highp float;
in vec4 tex;
out vec4 fragmentColor;

uniform struct {
    vec4 color;
} material;

void main(void) {

  fragmentColor  = material.color;
}
