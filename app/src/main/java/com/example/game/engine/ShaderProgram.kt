package com.example.game.engine

import android.opengl.GLES30

class ShaderProgram {
    val programId: Int

    val uMvpHandle: Int
    val uModelHandle: Int
    val uSunDirHandle: Int
    val uSunColorHandle: Int
    val uAmbientColorHandle: Int
    val uFogColorHandle: Int
    val uFogStartHandle: Int
    val uFogEndHandle: Int
    val uCamPosHandle: Int
    val uTintColorHandle: Int
    val uFlashIntensityHandle: Int
    val uTexHandle: Int

    init {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES30.glCreateProgram()
        GLES30.glAttachShader(programId, vs)
        GLES30.glAttachShader(programId, fs)
        GLES30.glLinkProgram(programId)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)

        uMvpHandle = GLES30.glGetUniformLocation(programId, "uMvpMatrix")
        uModelHandle = GLES30.glGetUniformLocation(programId, "uModelMatrix")
        uSunDirHandle = GLES30.glGetUniformLocation(programId, "uSunDir")
        uSunColorHandle = GLES30.glGetUniformLocation(programId, "uSunColor")
        uAmbientColorHandle = GLES30.glGetUniformLocation(programId, "uAmbientColor")
        uFogColorHandle = GLES30.glGetUniformLocation(programId, "uFogColor")
        uFogStartHandle = GLES30.glGetUniformLocation(programId, "uFogStart")
        uFogEndHandle = GLES30.glGetUniformLocation(programId, "uFogEnd")
        uCamPosHandle = GLES30.glGetUniformLocation(programId, "uCamPos")
        uTintColorHandle = GLES30.glGetUniformLocation(programId, "uTintColor")
        uFlashIntensityHandle = GLES30.glGetUniformLocation(programId, "uFlashIntensity")
        uTexHandle = GLES30.glGetUniformLocation(programId, "uTexture")
    }

    fun use() {
        GLES30.glUseProgram(programId)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec2 aTexCoord;
            layout(location = 3) in float aEmissive;

            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;

            out vec3 vWorldPos;
            out vec3 vNormal;
            out vec2 vTexCoord;
            out float vEmissive;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                vTexCoord = aTexCoord;
                vEmissive = aEmissive;
                gl_Position = uMvpMatrix * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision mediump float;

            in vec3 vWorldPos;
            in vec3 vNormal;
            in vec2 vTexCoord;
            in float vEmissive;

            uniform sampler2D uTexture;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform vec3 uCamPos;
            uniform vec4 uTintColor;
            uniform float uFlashIntensity;

            out vec4 fragColor;

            void main() {
                vec4 tex = texture(uTexture, vTexCoord) * uTintColor;
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uSunDir);
                float diff = max(dot(N, L), 0.0);

                // Hemisphere sky/ground bounce
                float hemi = N.y * 0.25 + 0.75;
                vec3 lighting = uAmbientColor * hemi + uSunColor * diff;

                // Subtle specular highlight
                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), 24.0) * 0.22;
                lighting += uSunColor * spec;

                // Muzzle flash local point illumination near camera
                if (uFlashIntensity > 0.01) {
                    float dCam = length(uCamPos - vWorldPos);
                    float att = max(0.0, 1.0 - dCam / 14.0);
                    lighting += vec3(1.0, 0.72, 0.3) * (att * att * uFlashIntensity);
                }

                vec3 litColor = mix(tex.rgb * lighting, tex.rgb * 1.35, clamp(vEmissive, 0.0, 1.0));

                float dist = length(uCamPos - vWorldPos);
                float fogFactor = clamp((dist - uFogStart) / max(1.0, (uFogEnd - uFogStart)), 0.0, 1.0);
                vec3 finalRgb = mix(litColor, uFogColor, fogFactor);

                fragColor = vec4(finalRgb, tex.a);
            }
        """
    }
}
