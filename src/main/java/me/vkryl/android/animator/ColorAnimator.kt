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

import me.vkryl.core.fromToArgb
import me.vkryl.core.lambda.FutureFloat
import me.vkryl.core.lambda.FutureInt

open class ColorAnimator (
  target: AtomicAnimator.Target<FutureColor>,
  interpolator: Interpolator?,
  duration: Long,
  currentValue: FutureColor
) : AtomicAnimator<ColorAnimator.FutureColor>(target, interpolator, duration, currentValue), FutureInt {
  interface FutureColor : FutureFloat, FutureInt {
    override fun getFloatValue (): Float {
      return Float.fromBits(getIntValue())
    }
  }

  override fun interpolate (fromValue: FutureFloat, toValue: FutureColor, factor: Float): Float {
    return Float.fromBits(
      fromToArgb(
        fromValue.getFloatValue().toRawBits(),
        toValue.getIntValue(),
        factor
      )
    )
  }

  override fun getIntValue (): Int {
    return getFloatValue().toRawBits()
  }
}
