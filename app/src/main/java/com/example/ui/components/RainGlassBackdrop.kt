package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Random
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.pow
import kotlin.math.sin

/**
 * Exact Android OpenGL ES 3.0 port of the "Real Optical Rain Glass — WebGL Refraction" shader:
 * - #version 300 es fragment shader with StaticDrops, 2x DropLayer2, finite-difference normals,
 *   5x5 variable condensation focus blur, storm lightning boost, and 1024x1024 night skyline + bokeh texture.
 * - Uses lifecycle ON_RESUME/ON_PAUSE and renders a Compose fallback during Robolectric/IDE preview.
 */
@Composable
fun RainGlassBackdrop(modifier: Modifier = Modifier) {
    val isPreview = LocalInspectionMode.current
    val isRobolectric = remember {
        runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }

    if (isPreview || isRobolectric) {
        RainGlassStaticFallback(modifier = modifier)
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val glViewHolder = remember { arrayOfNulls<GLSurfaceView>(1) }

    AndroidView(
        factory = { ctx: Context ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(3)
                setEGLConfigChooser(8, 8, 8, 8, 0, 0)
                setRenderer(OpticalRainGlassRenderer())
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                preserveEGLContextOnPause = true
                glViewHolder[0] = this
            }
        },
        onRelease = { view ->
            runCatching { view.onPause() }
            if (glViewHolder[0] === view) {
                glViewHolder[0] = null
            }
        },
        modifier = modifier
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { glViewHolder[0]?.onResume() }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                Lifecycle.Event.ON_DESTROY -> runCatching { glViewHolder[0]?.onPause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            runCatching { glViewHolder[0]?.onPause() }
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { glViewHolder[0]?.onPause() }
            glViewHolder[0] = null
        }
    }
}

@Composable
private fun RainGlassStaticFallback(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color(0xFF0B1018),
                0.45f to Color(0xFF182230),
                0.68f to Color(0xFF25303D),
                0.72f to Color(0xFF0C0F14),
                1.0f to Color(0xFF07090C)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x55FFB95F), Color.Transparent),
                center = Offset(size.width * 0.25f, size.height * 0.72f),
                radius = size.minDimension * 0.35f
            ),
            radius = size.minDimension * 0.35f,
            center = Offset(size.width * 0.25f, size.height * 0.72f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x45D2E6FF), Color.Transparent),
                center = Offset(size.width * 0.78f, size.height * 0.66f),
                radius = size.minDimension * 0.32f
            ),
            radius = size.minDimension * 0.32f,
            center = Offset(size.width * 0.78f, size.height * 0.66f)
        )
    }
}

private class OpticalRainGlassRenderer : GLSurfaceView.Renderer {

    private var programId = 0
    private var textureId = 0
    private var vboId = 0
    private var aPosLoc = 0
    private var uTexLoc = 0
    private var uResLoc = 0
    private var uTimeLoc = 0
    private var uFlashLoc = 0

    private var surfaceWidth = 1f
    private var surfaceHeight = 1f

    private var startMs = 0L
    private var lastFrameSec = 0.0
    private var flash = 0f
    private var nextLightningSec = 3.0
    private val rng = Random(73L)

    private val quadBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(12 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, -1f, 1f, 1f, -1f, 1f, 1f))
            position(0)
        }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.02f, 0.027f, 0.039f, 1f)

        val vsId = compileShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fsId = compileShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES30.glCreateProgram().also { prog ->
            GLES30.glAttachShader(prog, vsId)
            GLES30.glAttachShader(prog, fsId)
            GLES30.glLinkProgram(prog)
            GLES30.glDeleteShader(vsId)
            GLES30.glDeleteShader(fsId)
        }

        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(programId, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            programId = 0
            return
        }

        val buffers = IntArray(1)
        GLES30.glGenBuffers(1, buffers, 0)
        vboId = buffers[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, 12 * 4, quadBuffer, GLES30.GL_STATIC_DRAW)

        aPosLoc = GLES30.glGetAttribLocation(programId, "a_pos")
        uTexLoc = GLES30.glGetUniformLocation(programId, "u_tex")
        uResLoc = GLES30.glGetUniformLocation(programId, "u_res")
        uTimeLoc = GLES30.glGetUniformLocation(programId, "u_time")
        uFlashLoc = GLES30.glGetUniformLocation(programId, "u_flash")

        textureId = createBackdropTexture()
        startMs = SystemClock.uptimeMillis()
        lastFrameSec = 0.0
        flash = 0f
        nextLightningSec = 3.0
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        surfaceWidth = w.toFloat()
        surfaceHeight = h.toFloat()
        GLES30.glViewport(0, 0, w, h)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (programId == 0 || textureId == 0) {
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
            return
        }

        val t = (SystemClock.uptimeMillis() - startMs) * 0.001
        val dt = (t - lastFrameSec).coerceIn(0.0, 0.1)
        lastFrameSec = t

        if (t >= nextLightningSec) {
            flash = 0.95f
            nextLightningSec = t + if (rng.nextDouble() < 0.3) 0.16 else (3.5 + rng.nextDouble() * 5.5)
        }
        flash *= 0.88.pow(dt * 60.0).toFloat()

        GLES30.glUseProgram(programId)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glUniform1i(uTexLoc, 0)
        GLES30.glUniform2f(uResLoc, surfaceWidth, surfaceHeight)
        GLES30.glUniform1f(uTimeLoc, t.toFloat())
        GLES30.glUniform1f(uFlashLoc, flash)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glEnableVertexAttribArray(aPosLoc)
        GLES30.glVertexAttribPointer(aPosLoc, 2, GLES30.GL_FLOAT, false, 0, 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
        GLES30.glDisableVertexAttribArray(aPosLoc)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        return shader
    }

    private fun createBackdropTexture(): Int {
        val bitmap = Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Exact HTML Canvas gradient stops
        paint.shader = LinearGradient(
            0f,
            0f,
            0f,
            1024f,
            intArrayOf(
                AndroidColor.parseColor("#0b1018"),
                AndroidColor.parseColor("#182230"),
                AndroidColor.parseColor("#25303d"),
                AndroidColor.parseColor("#0c0f14"),
                AndroidColor.parseColor("#07090c")
            ),
            floatArrayOf(0.0f, 0.45f, 0.68f, 0.72f, 1.0f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, 1024f, 1024f, paint)
        paint.shader = null

        // Exact skyline silhouettes
        paint.color = AndroidColor.parseColor("#080b10")
        var x = 0
        while (x < 1024) {
            val h = 120f + sin(x * 0.015).toFloat() * 65f + ((x * 37) % 90)
            val top = 730f - h
            canvas.drawRect(x.toFloat(), top, x + 30f, top + h + 300f, paint)
            x += 28
        }

        // Bokeh light groups matching the WebGL HTML palette & distribution
        val texRng = Random(42L)
        data class BokehGroup(val color: Int, val count: Int, val yMin: Float, val yMax: Float, val rMax: Float)

        val groups = listOf(
            BokehGroup(AndroidColor.argb((0.9f * 255).toInt(), 255, 185, 95), 55, 660f, 860f, 16f),
            BokehGroup(AndroidColor.argb((0.85f * 255).toInt(), 255, 65, 45), 24, 720f, 840f, 12f),
            BokehGroup(AndroidColor.argb((0.85f * 255).toInt(), 210, 230, 255), 35, 620f, 820f, 14f)
        )

        groups.forEach { group ->
            repeat(group.count) {
                val lx = texRng.nextFloat() * 1024f
                val ly = group.yMin + texRng.nextFloat() * (group.yMax - group.yMin)
                val lr = 4f + texRng.nextFloat() * group.rMax
                paint.shader = RadialGradient(
                    lx,
                    ly,
                    lr,
                    group.color,
                    AndroidColor.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(lx, ly, lr, paint)
            }
        }
        paint.shader = null

        val textures = IntArray(1)
        GLES30.glGenTextures(1, textures, 0)
        val tex = textures[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)

        bitmap.recycle()
        return tex
    }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
in vec2 a_pos;
out vec2 v_uv;
void main() {
  v_uv = a_pos * 0.5 + 0.5;
  gl_Position = vec4(a_pos, 0.0, 1.0);
}"""

        private const val FRAGMENT_SHADER = """#version 300 es
precision highp float;
in vec2 v_uv;
out vec4 fragColor;

uniform sampler2D u_tex;
uniform vec2 u_res;
uniform float u_time;
uniform float u_flash;

vec3 N13(float p) {
  vec3 p3 = fract(vec3(p) * vec3(0.1031, 0.11369, 0.13787));
  p3 += dot(p3, p3.yzx + 19.19);
  return fract(vec3((p3.x + p3.y) * p3.z, (p3.x + p3.z) * p3.y, (p3.y + p3.z) * p3.x));
}

float N(float t) {
  return fract(sin(t * 12345.564) * 7658.76);
}

float Saw(float b, float t) {
  return smoothstep(0.0, b, t) * smoothstep(1.0, b, t);
}

vec2 DropLayer2(vec2 uv, float t) {
  vec2 UV = uv;
  uv.y += t * 0.75;
  vec2 a = vec2(6.0, 1.0);
  vec2 grid = a * 2.0;
  vec2 id = floor(uv * grid);

  float colShift = N(id.x);
  uv.y += colShift;

  id = floor(uv * grid);
  vec3 n = N13(id.x * 35.2 + id.y * 2376.1);
  vec2 st = fract(uv * grid) - vec2(0.5, 0.0);

  float x = n.x - 0.5;
  float y = UV.y * 20.0;
  float wiggle = sin(y + sin(y));
  x += wiggle * (0.5 - abs(x)) * (n.z - 0.5);
  x *= 0.7;
  float ti = fract(t + n.z);
  y = (Saw(0.85, ti) - 0.5) * 0.9 + 0.5;
  vec2 p = vec2(x, y);

  float d = length((st - p) * a.yx);
  float mainDrop = smoothstep(0.4, 0.0, d);

  float r = sqrt(smoothstep(1.0, y, st.y));
  float cd = abs(st.x - x);
  float trail = smoothstep(0.23 * r, 0.15 * r * r, cd);
  float trailFront = smoothstep(-0.02, 0.02, st.y - y);
  trail *= trailFront * r * r;

  y = UV.y;
  float trail2 = smoothstep(0.2 * r, 0.0, cd);
  float droplets = max(0.0, (sin(y * (1.0 - y) * 120.0) - st.y)) * trail2 * trailFront * n.z;
  y = fract(y * 10.0) + (st.y - 0.5);
  float dd = length(st - vec2(x, y));
  droplets = smoothstep(0.3, 0.0, dd);
  float m = mainDrop + droplets * r * trailFront;

  return vec2(m, trail);
}

float StaticDrops(vec2 uv, float t) {
  uv *= 40.0;
  vec2 id = floor(uv);
  uv = fract(uv) - 0.5;
  vec3 n = N13(id.x * 107.45 + id.y * 3543.654);
  vec2 p = (n.xy - 0.5) * 0.7;
  float d = length(uv - p);
  float fade = Saw(0.025, fract(t + n.z));
  float c = smoothstep(0.3, 0.0, d) * fract(n.z * 10.0) * fade;
  return c;
}

vec2 Drops(vec2 uv, float t, float l0, float l1, float l2) {
  float s = StaticDrops(uv, t) * l0;
  vec2 m1 = DropLayer2(uv, t) * l1;
  vec2 m2 = DropLayer2(uv * 1.85, t) * l2;
  float c = s + m1.x + m2.x;
  c = smoothstep(0.3, 1.0, c);
  return vec2(c, max(m1.y * l0, m2.y * l1));
}

void main() {
  vec2 uv = (gl_FragCoord.xy - 0.5 * u_res) / u_res.y;
  vec2 UV = gl_FragCoord.xy / u_res;
  float t = u_time * 0.22;

  float staticDrops = 0.85;
  float layer1 = 0.9;
  float layer2 = 0.75;

  vec2 c = Drops(uv, t, staticDrops, layer1, layer2);
  vec2 e = vec2(0.001, 0.0);
  float cx = Drops(uv + e, t, staticDrops, layer1, layer2).x;
  float cy = Drops(uv + e.yx, t, staticDrops, layer1, layer2).x;
  vec2 n = vec2(cx - c.x, cy - c.x);

  float maxBlur = 4.5;
  float minBlur = 0.6;
  float focus = mix(maxBlur - c.y * maxBlur, minBlur, smoothstep(0.1, 0.2, c.x));

  vec2 refractUv = UV + n * 1.35;
  vec3 col = vec3(0.0);
  float total = 0.0;
  for (float x = -2.0; x <= 2.0; x += 1.0) {
    for (float y = -2.0; y <= 2.0; y += 1.0) {
      vec2 offs = vec2(x, y) * focus * 0.0018;
      vec2 sampleUv = clamp(refractUv + offs, 0.002, 0.998);
      col += texture(u_tex, vec2(sampleUv.x, 1.0 - sampleUv.y)).rgb;
      total += 1.0;
    }
  }
  col /= total;

  float flashBoost = 1.0 + u_flash * 2.8;
  col *= flashBoost;
  col += vec3(0.16, 0.22, 0.32) * u_flash * (0.4 + c.x * 1.4);

  fragColor = vec4(col, 1.0);
}"""
    }
}
