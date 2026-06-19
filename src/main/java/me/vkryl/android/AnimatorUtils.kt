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

@file:JvmName("AnimatorUtils")

package me.vkryl.android

import android.animation.Animator
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AccelerateInterpolator
import android.view.animation.AnticipateOvershootInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.Interpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import me.vkryl.android.animator.Animated

@JvmField val ANTICIPATE_OVERSHOOT_INTERPOLATOR = AnticipateOvershootInterpolator()
@JvmField val DECELERATE_INTERPOLATOR = DecelerateInterpolator()
@JvmField val ACCELERATE_INTERPOLATOR = AccelerateInterpolator()
@JvmField val NAVIGATION_INTERPOLATOR = DecelerateInterpolator(1.78f)
// @JvmField val SLOW_DECELERATE_INTERPOLATOR = DecelerateInterpolator(.72f)
@JvmField val LINEAR_INTERPOLATOR = LinearInterpolator()
@JvmField val OVERSHOOT_INTERPOLATOR = OvershootInterpolator(3.2f)
@JvmField val ACCELERATE_DECELERATE_INTERPOLATOR = AccelerateDecelerateInterpolator()

@JvmField val QUADRATIC_EASE_IN_OUT_INTERPOLATOR = Interpolator { time ->
  if (time < 0.5f) 2.0f * time * time else -1.0f + (4.0f - 2.0f * time) * time
}
@JvmField val QUADRATIC_OUT_INTERPOLATOR = Interpolator { input -> 1f - (1f - input) * (1f - input) }

fun simpleValueAnimator (): ValueAnimator = ValueAnimator.ofFloat(0f, 1f)

fun getFraction (animator: ValueAnimator): Float = animator.animatedFraction

@JvmOverloads
fun startAnimator (view: View?, animator: Animator?, forceOnLayout: Boolean = false) {
  requireNotNull(view) { "view must be not null" }
  requireNotNull(animator) { "animator must be not null" }
  if (view.measuredWidth != 0 && view.measuredHeight != 0 && !forceOnLayout) {
    animator.start()
  } else if (view is Animated) {
    view.runOnceViewBecomesReady(view) { animator.start() }
  } else {
    view.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
      override fun onLayoutChange (v: View, left: Int, top: Int, right: Int, bottom: Int, oldLeft: Int, oldTop: Int, oldRight: Int, oldBottom: Int) {
        view.removeOnLayoutChangeListener(this)
        animator.start()
      }
    })
  }
}
