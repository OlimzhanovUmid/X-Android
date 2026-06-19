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
 * File created on 23/03/2023
 */

package me.vkryl.android.animator

import android.view.animation.Interpolator

import me.vkryl.core.fromTo
import me.vkryl.core.lambda.FutureFloat

open class AtomicAnimator<AtomicValue : FutureFloat> (
  private val target: Target<AtomicValue>,
  interpolator: Interpolator?,
  duration: Long,
  currentValue: AtomicValue
) : FutureFloat {
  private class TemporaryValue<AtomicValue : FutureFloat> (
    private val animator: AtomicAnimator<AtomicValue>,
    private val fromValue: FutureFloat,
    private val toValue: AtomicValue,
    private val factor: Float
  ) : FutureFloat {
    override fun getFloatValue (): Float {
      return animator.interpolate(
        fromValue,
        toValue,
        factor
      )
    }
  }

  interface Target<AtomicValue : FutureFloat> {
    fun onAtomicValueUpdate (animator: AtomicAnimator<AtomicValue>, newValue: Float)
  }

  private var currentValue: FutureFloat = currentValue
  private var futureValue: AtomicValue? = null
  private var lastNotifiedValue: Float = currentValue.getFloatValue()
  private val animator: FactorAnimator

  init {
    this.animator = FactorAnimator(0, object : FactorAnimator.Target {
      override fun onFactorChanged (id: Int, factor: Float, fraction: Float, callee: FactorAnimator?) {
        notifyValueChanged(false)
      }

      override fun onFactorChangeFinished (id: Int, finalFactor: Float, callee: FactorAnimator?) {
        applyCurrentValue(true)
      }
    }, interpolator, duration)
  }

  protected open fun applyCurrentValue (forceApplyFuture: Boolean) {
    val futureValue = this.futureValue
    if (futureValue != null) {
      val factor = animator.getFactor()
      if (factor == 1f || forceApplyFuture) {
        currentValue = futureValue
        this.futureValue = null
      } else if (factor == 0f) {
        this.futureValue = null
      } else {
        currentValue = TemporaryValue(this, currentValue, futureValue, factor)
        this.futureValue = null
      }
      animator.forceFactor(0f)
    }
  }

  fun setValue (atomicValue: AtomicValue, animated: Boolean) {
    val lastValue = getFloatValue()
    if (animated) {
      applyCurrentValue(false)
      this.futureValue = atomicValue
      animator.animateTo(1f)
    } else {
      this.animator.cancel()
      this.futureValue = null
      this.currentValue = atomicValue
      this.animator.forceFactor(0f)
      notifyValueChanged(lastValue != getFloatValue())
    }
  }

  protected open fun interpolate (fromValue: FutureFloat, toValue: AtomicValue, factor: Float): Float {
    return fromTo(
      fromValue.getFloatValue(),
      toValue.getFloatValue(),
      factor
    )
  }

  override fun getFloatValue (): Float {
    val futureValue = this.futureValue
    if (futureValue != null) {
      val factor = animator.getFactor()
      if (factor == 1f) {
        return futureValue.getFloatValue()
      } else if (factor > 0f) {
        return interpolate(currentValue, futureValue, factor)
      }
    }
    return currentValue.getFloatValue()
  }

  private fun notifyValueChanged (force: Boolean) {
    val newValue = getFloatValue()
    if (newValue != lastNotifiedValue || force) {
      this.lastNotifiedValue = newValue
      target.onAtomicValueUpdate(this, newValue)
    }
  }
}
