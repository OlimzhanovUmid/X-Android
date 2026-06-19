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
 *
 * File created on 10/11/17
 */

package me.vkryl.android.animator

import android.view.View
import android.view.animation.Interpolator

open class BoolAnimator (
  private val id: Int,
  private val target: FactorAnimator.Target,
  private var interpolator: Interpolator?,
  private var duration: Long,
  startValue: Boolean
) : FactorAnimator.Target {
  private var startDelay: Long = 0
  private var floatValue: Float = if (startValue) 1f else 0f
  private var value: Boolean = startValue
  private var animator: FactorAnimator? = null

  constructor (view: View, interpolator: Interpolator?, duration: Long) :
    this(0, object : FactorAnimator.Target {
      override fun onFactorChanged (id: Int, factor: Float, fraction: Float, callee: FactorAnimator?) {
        view.invalidate()
      }
    }, interpolator, duration, false)

  constructor (view: View, interpolator: Interpolator?, duration: Long, startValue: Boolean) :
    this(0, object : FactorAnimator.Target {
      override fun onFactorChanged (id: Int, factor: Float, fraction: Float, callee: FactorAnimator?) {
        view.invalidate()
      }
    }, interpolator, duration, startValue)

  constructor (id: Int, target: FactorAnimator.Target, interpolator: Interpolator?, duration: Long) :
    this(id, target, interpolator, duration, false)

  fun setStartDelay (delay: Long) {
    this.startDelay = delay
    animator?.setStartDelay(delay)
  }

  fun setDuration (duration: Long) {
    this.duration = duration
    animator?.setDuration(duration)
  }

  fun setInterpolator (interpolator: Interpolator?) {
    this.interpolator = interpolator
    animator?.setInterpolator(interpolator)
  }

  fun isAnimating (): Boolean {
    return animator != null && animator!!.isAnimating()
  }

  fun toggleValue (animated: Boolean): Boolean {
    setValue(!value, animated)
    return value
  }

  fun setValue (value: Boolean, animated: Boolean) {
    setValue(value, animated, null)
  }

  fun forceValue (value: Boolean, floatValue: Float) {
    this.value = value
    animator?.forceFactor(floatValue)
    setFloatValue(floatValue)
  }

  fun setValue (value: Boolean, animated: Boolean, view: View?) {
    if (this.value != value || !animated) {
      this.value = value
      val toValue = if (value) 1f else 0f
      if (animated) {
        if (animator == null) {
          animator = FactorAnimator(0, this, interpolator, duration, floatValue)
          if (startDelay != 0L) {
            animator!!.setStartDelay(startDelay)
          }
        }
        animator!!.animateTo(toValue, view)
      } else {
        animator?.forceFactor(toValue)
        if (this.floatValue != toValue) {
          setFloatValue(toValue)
          target.onFactorChangeFinished(id, toValue, null)
        }
      }
    }
  }

  fun cancel () {
    animator?.cancel()
  }

  fun changeValueSilently (newValue: Boolean) {
    this.value = newValue
  }

  fun changeValueSilently (newValue: Float) {
    this.floatValue = newValue
  }

  fun getValue (): Boolean {
    return value
  }

  fun getFloatValue (): Float {
    return floatValue
  }

  private fun setFloatValue (value: Float) {
    if (this.floatValue != value) {
      this.floatValue = value
      target.onFactorChanged(id, value, -1f, null)
    }
  }

  override fun onFactorChanged (id: Int, factor: Float, fraction: Float, callee: FactorAnimator?) {
    setFloatValue(factor)
  }

  override fun onFactorChangeFinished (id: Int, finalFactor: Float, callee: FactorAnimator?) {
    target.onFactorChangeFinished(this.id, finalFactor, null)
  }
}
