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
 * File created on 26/10/2016
 */

package me.vkryl.android.animator

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.animation.Interpolator

import androidx.annotation.FloatRange

import me.vkryl.android.getFraction
import me.vkryl.android.simpleValueAnimator
import me.vkryl.android.startAnimator
import me.vkryl.core.setFlag

class FactorAnimator {
  fun interface Target {
    fun onFactorChanged (id: Int, factor: Float, fraction: Float, callee: FactorAnimator?)
    fun onFactorChangeFinished (id: Int, finalFactor: Float, callee: FactorAnimator?) { }
  }

  interface StartHelper {
    fun startAnimatorOnLayout (animator: FactorAnimator, toFactor: Float)
  }

  private val id: Int
  private val target: Target
  private var interpolator: Interpolator?
  private var duration: Long
  private var startDelay: Long = 0

  private var intValue: Int = 0
  private var longValue: Long = 0
  private var objValue: Any? = null

  private var factor: Float = 0f
  private var toFactor: Float = 0f
  private var animating: Boolean = false
  private var isBlocked: Boolean = false
  private var animator: ValueAnimator? = null

  private var startRunnable: Runnable? = null

  constructor (id: Int, target: Target?, interpolator: Interpolator?, duration: Long) {
    if (target == null) {
      throw IllegalArgumentException()
    }
    this.id = id
    this.target = target
    this.interpolator = interpolator
    this.duration = duration
  }

  constructor (id: Int, target: Target?, interpolator: Interpolator?, duration: Long, currentFactor: Float) {
    if (target == null) {
      throw IllegalArgumentException()
    }
    this.id = id
    this.target = target
    this.interpolator = interpolator
    this.duration = duration
    this.factor = currentFactor
  }

  fun setLongValue (longValue: Long) {
    this.longValue = longValue
  }

  fun getLongValue (): Long {
    return longValue
  }

  fun setIntValue (intValue: Int) {
    this.intValue = intValue
  }

  fun setIntFlag (flag: Int, enabled: Boolean) {
    this.intValue = setFlag(intValue, flag, enabled)
  }

  fun getIntFlag (flag: Int): Boolean {
    return (intValue and flag) != 0
  }

  fun getIntValue (): Int {
    return intValue
  }

  fun setObjValue (obj: Any?) {
    this.objValue = obj
  }

  fun getObjValue (): Any? {
    return objValue
  }

  fun cancel (): Boolean {
    if (animating) {
      if (Looper.myLooper() != Looper.getMainLooper())
        throw AssertionError()
      setAnimating(false)
      val animator = this.animator
      if (animator != null) {
        animator.cancel()
        this.animator = null
      }
      return true
    }
    return false
  }

  fun setStartRunnable (runnable: Runnable?) {
    this.startRunnable = runnable
  }

  fun setDuration (duration: Long) {
    this.duration = duration
  }

  fun getDuration (): Long {
    return duration
  }

  fun setStartDelay (delay: Long) {
    this.startDelay = delay
  }

  fun setInterpolator (interpolator: Interpolator?) {
    this.interpolator = interpolator
  }

  fun setIsBlocked (isBlocked: Boolean) {
    this.isBlocked = isBlocked
  }

  fun animateTo (toFactor: Float) {
    animateTo(toFactor, null)
  }

  private fun invokeStartRunnable () {
    startRunnable?.run()
  }

  private fun setAnimating (isAnimating: Boolean) {
    if (this.animating != isAnimating) {
      this.animating = isAnimating
    }
  }

  fun animateTo (toFactor: Float, view: View?) {
    if (Looper.myLooper() != Looper.getMainLooper()) {
      throw AssertionError()
    }

    if (animating) {
      cancel()
    }

    if (factor == toFactor) {
      invokeStartRunnable()
      target.onFactorChangeFinished(id, factor, this)
      return
    }

    if (isBlocked) {
      this.factor = toFactor
      invokeStartRunnable()
      target.onFactorChanged(id, factor, 1f, this)
      target.onFactorChangeFinished(id, factor, this)
      return
    }

    setAnimating(true)

    val fromFactor = factor
    val factorDiff = toFactor - fromFactor

    var duration = this.duration

    if (!ValueAnimator.areAnimatorsEnabled()) {
      duration = 0
    }

    if (duration <= 0) {
      setFactor(toFactor, 1f)
      setAnimating(false)
      target.onFactorChangeFinished(id, toFactor, this)
      return
    }

    this.toFactor = toFactor

    val animator = simpleValueAnimator()
    this.animator = animator
    animator.duration = duration
    animator.interpolator = interpolator
    animator.addUpdateListener { animation ->
      if (animating) {
        val fraction = getFraction(animation)
        setFactor(fromFactor + factorDiff * fraction, fraction)
      }
    }
    animator.addListener(object : AnimatorListenerAdapter() {
      override fun onAnimationStart (animation: Animator) {
        invokeStartRunnable()
      }

      private fun finishAnimation () {
        if (animating) {
          setFactor(fromFactor + factorDiff, 1f)
          setAnimating(false)
          target.onFactorChangeFinished(id, factor, this@FactorAnimator)
        }
      }

      override fun onAnimationCancel (animation: Animator) {
        finishAnimation()
      }

      override fun onAnimationEnd (animation: Animator) {
        finishAnimation()
      }
    })
    if (startDelay != 0L) {
      animator.startDelay = startDelay
    }

    try {
      if (view != null) {
        startAnimator(view, animator)
      } else {
        animator.start()
      }
    } catch (t: Throwable) {
      Log.e("tgx", "Cannot start animation", t)
      forceFactor(toFactor)
    }
  }

  fun getToFactor (): Float {
    return if (animating) toFactor else factor
  }

  @FloatRange(from = 0.0, to = 1.0)
  fun getFactor (): Float {
    return factor
  }

  fun isAnimating (): Boolean {
    return animating
  }

  private fun setFactor (factor: Float, fraction: Float): Boolean {
    if (this.factor != factor) {
      this.factor = factor
      target.onFactorChanged(id, factor, fraction, this)
      return true
    }
    return false
  }

  fun forceFactor (factor: Float) {
    val isCancelled = cancel()
    if (setFactor(factor, 1f) || isCancelled) {
      target.onFactorChangeFinished(id, factor, this)
    }
  }
}
