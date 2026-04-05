#version 300 es

precision highp float;
in vec4 tex;
out vec4 fragmentColor;

uniform struct {
	sampler2D colorTexture;
    vec2 texOffset;
    vec2 texBaseOffset;
    float size;
} material;

uniform vec2 frame; //bal also sarok 0,0

void main(void) {
  fragmentColor = texture(material.colorTexture, (tex.xy+material.texBaseOffset)/material.size + material.texOffset );
}
