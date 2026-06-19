/*
 * This file is a part of X-Android
 * Copyright © Vyacheslav Krylov 2014
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package me.vkryl.android

import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface

internal object GLUtils {
  fun interface DisplayCallback {
    fun runWithData (egl: EGL10, display: EGLDisplay, version: IntArray)
  }

  fun interface ErrorCallback {
    fun onError (message: String, eglError: Int)
  }

  fun withEGLDisplay (callback: DisplayCallback, errorCallback: ErrorCallback?) {
    val egl = EGLContext.getEGL() as EGL10
    val display = egl.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
    val version = IntArray(2)
    if (display == EGL10.EGL_NO_DISPLAY) {
      onError(errorCallback, "eglGetDisplay failed", egl.eglGetError())
    } else {
      val initialized = egl.eglInitialize(display, version)
      if (!initialized) {
        onError(errorCallback, "eglInitialize", egl.eglGetError())
      } else {
        try {
          callback.runWithData(egl, display, version)
        } catch (t: Throwable) {
          t.printStackTrace()
        }
      }
    }
    egl.eglTerminate(display)
  }

  private fun onError (onError: ErrorCallback?, message: String, eglError: Int) {
    if (onError != null) {
      try {
        onError.onError(message, eglError)
      } catch (t: Throwable) {
        t.printStackTrace()
      }
    }
  }

  fun interface EGLContextCallback {
    fun runWithData (egl: EGL10, display: EGLDisplay, version: IntArray, context: EGLContext, surface: EGLSurface)
  }

  fun withEGLContext (callback: EGLContextCallback, errorCallback: ErrorCallback?) {
    withEGLDisplay(DisplayCallback { egl, display, version ->
      val numConfigs = IntArray(1)
      val configs = arrayOfNulls<EGLConfig>(1)
      val configAttributes = intArrayOf(
        EGL10.EGL_RENDERABLE_TYPE, 4 /*EGL_OPENGL_ES2_BIT*/,
        EGL10.EGL_NONE
      )
      if (!egl.eglChooseConfig(display, configAttributes, configs, 1, numConfigs)) {
        onError(errorCallback, "eglChooseConfig failed", egl.eglGetError())
        return@DisplayCallback
      }
      if (numConfigs[0] <= 0) {
        onError(errorCallback, "eglConfig not initialized", egl.eglGetError())
        return@DisplayCallback
      }
      val config = configs[0]

      val contextAttributes = intArrayOf(
        android.opengl.EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
        EGL10.EGL_NONE
      )
      val context = egl.eglCreateContext(display, config, EGL10.EGL_NO_CONTEXT, contextAttributes)
      if (context == null || context == EGL10.EGL_NO_CONTEXT) {
        onError(errorCallback, "eglCreateContext failed", egl.eglGetError())
      } else {
        val surfaceAttributes = intArrayOf(
          EGL10.EGL_WIDTH, 1,
          EGL10.EGL_HEIGHT, 1,
          EGL10.EGL_NONE
        )
        val surface = egl.eglCreatePbufferSurface(display, config, surfaceAttributes)
        if (surface == null || surface == EGL10.EGL_NO_SURFACE) {
          onError(errorCallback, "eglCreatePbufferSurface failed", egl.eglGetError())
        } else {
          val applied = egl.eglMakeCurrent(display, surface, surface, context)
          if (!applied) {
            onError(errorCallback, "eglMakeCurrent failed", egl.eglGetError())
          } else {
            try {
              callback.runWithData(egl, display, version, context, surface)
            } catch (t: Throwable) {
              t.printStackTrace()
            }
          }
          egl.eglMakeCurrent(display, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_CONTEXT)
          egl.eglDestroySurface(display, surface)
        }
        egl.eglDestroyContext(display, context)
        egl.eglTerminate(display)
      }
    }, errorCallback)
  }

  fun fetchGlRenderer (): String? {
    val renderer = AtomicReference<String>()
    withEGLContext({ _, _, _, _, _ ->
      val result = android.opengl.GLES10.glGetString(android.opengl.GLES10.GL_RENDERER)
      renderer.set(result)
    }, null)
    return renderer.get()
  }
}
