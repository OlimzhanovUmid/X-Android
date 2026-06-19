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
 * File created on 28/11/2016
 */

package me.vkryl.android.util

import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration

import me.vkryl.android.hapticVibrate
import me.vkryl.android.onClick
import me.vkryl.core.setFlag

class ClickHelper (private val delegate: Delegate) {
  interface Delegate {
    fun needClickAt (view: View, x: Float, y: Float): Boolean
    fun onClickAt (view: View, x: Float, y: Float)

    fun needLongPress (x: Float, y: Float): Boolean {
      return false
    }
    // if onLongPressRequestedAt returned false,
    // parent is free to call ClickHelper.onLongPress any time later,
    // but before onLongPressCancelled is called
    fun onLongPressRequestedAt (view: View, x: Float, y: Float): Boolean { return false }
    fun getLongPressDuration (): Long { return ViewConfiguration.getLongPressTimeout().toLong() }
    fun onLongPressMove (view: View, e: MotionEvent, x: Float, y: Float, startX: Float, startY: Float) { }
    fun onLongPressCancelled (view: View, x: Float, y: Float) { }
    fun onLongPressFinish (view: View, x: Float, y: Float) { }

    fun ignoreHapticFeedbackSettings (x: Float, y: Float): Boolean {
      return false
    }
    fun forceEnableVibration (): Boolean {
      return false
    }

    fun onClickTouchDown (view: View, x: Float, y: Float) { }
    fun onClickTouchMove (view: View, x: Float, y: Float) { }
    fun onClickTouchUp (view: View, x: Float, y: Float) { }
  }

  private var longPressCallback: Runnable? = null

  private var regionSet = false
  private var left = 0
  private var top = 0
  private var right = 0
  private var bottom = 0
  private var flags = 0

  private var startX = 0f
  private var startY = 0f
  private var longPressX = 0f
  private var longPressY = 0f

  fun setNoSound (noSound: Boolean): ClickHelper {
    this.flags = setFlag(this.flags, FLAG_NO_SOUND, noSound)
    return this
  }

  fun setBounds (left: Int, top: Int, right: Int, bottom: Int) {
    this.regionSet = true
    this.left = left
    this.top = top
    this.right = right
    this.bottom = bottom
  }

  fun inLongPress (): Boolean {
    return (flags and FLAG_IN_LONG_PRESS) != 0
  }

  fun cancel (view: View?, x: Float, y: Float) {
    resetTouch(view, x, y)
  }

  private fun resetTouch (view: View?, x: Float, y: Float) {
    if ((flags and FLAG_LONG_PRESS_SCHEDULED) != 0) {
      flags = flags and FLAG_LONG_PRESS_SCHEDULED.inv()
      if (longPressCallback == null)
        throw AssertionError()
      view?.removeCallbacks(longPressCallback)
      longPressCallback = null
    }
    if ((flags and FLAG_AWAITING_CUSTOM_LONG_PRESS) != 0) {
      flags = flags and FLAG_AWAITING_CUSTOM_LONG_PRESS.inv()
      delegate.onLongPressCancelled(view!!, x, y)
    }
    if ((flags and FLAG_IN_LONG_PRESS) != 0) {
      delegate.onLongPressFinish(view!!, x, y)
      flags = flags and FLAG_IN_LONG_PRESS.inv()
    }
    if ((flags and FLAG_CAUGHT) != 0) {
      delegate.onClickTouchUp(view!!, x, y)
      flags = flags and FLAG_CAUGHT.inv()
    }
  }

  private fun scheduleLongPress (view: View?) {
    if (view != null) {
      if (longPressCallback != null)
        throw AssertionError()
      flags = flags or FLAG_LONG_PRESS_SCHEDULED
      val callback = Runnable {
        if ((flags and FLAG_LONG_PRESS_SCHEDULED) != 0) {
          if (delegate.onLongPressRequestedAt(view, startX, startY)) {
            flags = flags and FLAG_LONG_PRESS_SCHEDULED.inv()
            longPressCallback = null
            onLongPress(view, startX, startY)
          } else {
            flags = flags or FLAG_AWAITING_CUSTOM_LONG_PRESS
          }
        }
      }
      longPressCallback = callback
      view.postDelayed(callback, delegate.getLongPressDuration())
    }
  }

  fun onLongPress (view: View, x: Float, y: Float) {
    longPressX = x; longPressY = y
    if (delegate.ignoreHapticFeedbackSettings(x, y)) {
      hapticVibrate(view, true, delegate.forceEnableVibration())
    } else {
      view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
    flags = flags or FLAG_IN_LONG_PRESS
    flags = flags and FLAG_AWAITING_CUSTOM_LONG_PRESS.inv()
    flags = flags and FLAG_LONG_PRESS_SCHEDULED.inv()
    longPressCallback = null
  }

  fun onTouchEvent (view: View, e: MotionEvent): Boolean {
    val x = e.x
    val y = e.y

    when (e.action) {
      MotionEvent.ACTION_DOWN -> {
        resetTouch(view, x, y)

        if (regionSet && (x < left || x > right || y < top || y > bottom)) {
          return false
        }

        if (!delegate.needClickAt(view, x, y)) {
          return false
        }

        flags = flags or FLAG_CAUGHT
        startX = x
        startY = y
        delegate.onClickTouchDown(view, x, y)

        if (delegate.needLongPress(x, y)) {
          scheduleLongPress(view)
        }

        return true
      }
      MotionEvent.ACTION_CANCEL -> {
        if ((flags and FLAG_CAUGHT) != 0) {
          resetTouch(view, x, y)
          return true
        }
      }
      MotionEvent.ACTION_MOVE -> {
        if ((flags and FLAG_CAUGHT) != 0) {
          delegate.onClickTouchMove(view, x, y)
          if ((flags and FLAG_IN_LONG_PRESS) != 0) {
            delegate.onLongPressMove(view, e, x, y, longPressX, longPressY)
          } else if (Math.max(Math.abs(startX - x), Math.abs(startY - y)) > ViewConfiguration.get(view.context).scaledTouchSlop * TOUCH_SLOP_SCALE) {
            resetTouch(view, x, y)
          }
          return true
        }
      }
      MotionEvent.ACTION_UP -> {
        if ((flags and FLAG_CAUGHT) != 0) {
          if ((flags and FLAG_IN_LONG_PRESS) != 0) {
            delegate.onLongPressFinish(view, x, y)
            flags = flags and FLAG_IN_LONG_PRESS.inv()
          } else {
            delegate.onClickAt(view, x, y)
            if ((flags and FLAG_NO_SOUND) == 0) {
              onClick(view)
            }
          }
          resetTouch(view, x, y)
          return true
        }
      }
    }
    return (flags and FLAG_CAUGHT) != 0
  }

  private companion object {
    private const val FLAG_CAUGHT = 0x01
    private const val FLAG_LONG_PRESS_SCHEDULED = 0x02
    private const val FLAG_IN_LONG_PRESS = 0x04
    private const val FLAG_AWAITING_CUSTOM_LONG_PRESS = 0x08

    private const val FLAG_NO_SOUND = 0x100

    // FIXME replace this constant with something more appropriate?
    private const val TOUCH_SLOP_SCALE = 1.89f
  }
}
