package com.chromora.app

import android.graphics.RuntimeShader
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DockDropletShaderTest {
    @Test fun shaderCompilesAndAcceptsItsUniforms() {
        assumeTrue(Build.VERSION.SDK_INT >= 33)
        val shader = RuntimeShader(DROPLET_SHADER)
        shader.setFloatUniform("resolution", 144f, 144f)
        shader.setFloatUniform("motion", 0.5f, 0.5f)
        listOf("baseColor", "lightColor", "darkColor").forEach {
            shader.setFloatUniform(it, 0.2f, 0.3f, 0.4f)
        }
    }
}
