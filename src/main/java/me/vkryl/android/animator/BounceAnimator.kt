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
 * File created on 10/04/2019
 */

package me.vkryl.android.animator

import me.vkryl.android.DECELERATE_INTERPOLATOR
import me.vkryl.android.OVERSHOOT_INTERPOLATOR
import me.vkryl.android.util.ViewProvider

class BounceAnimator (target: FactorAnimator.Target) {
  private val animator: BoolAnimator = BoolAnimator(0, target, OVERSHOOT_INTERPOLATOR, 210L)

  constructor (provider: ViewProvider) : this(object : FactorAnimator.Target {
    override fun onFactorChanged (id: Int, factor: Float, fraction: Float, callee: FactorAnimator?) {
      provider.invalidate()
    }

    override fun onFactorChangeFinished (id: Int, finalFactor: Float, callee: FactorAnimator?) {
      provider.invalidate()
    }
  })

  fun setValue (value: Boolean, animated: Boolean) {
    if (animated) {
      if (value && animator.getFloatValue() == 0f) {
        animator.setInterpolator(OVERSHOOT_INTERPOLATOR)
        animator.setDuration(210L)
      } else {
        animator.setInterpolator(DECELERATE_INTERPOLATOR)
        animator.setDuration(100L)
      }
    }
    animator.setValue(value, animated)
  }

  fun getFloatValue (): Float {
    return animator.getFloatValue()
  }

  fun getValue (): Boolean {
    return animator.getValue()
  }
}
