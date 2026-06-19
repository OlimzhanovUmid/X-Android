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

@file:JvmName("ViewUtils")

package me.vkryl.android

import android.graphics.drawable.Drawable
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import android.view.ViewTreeObserver

fun onClick (v: View?) {
  v?.playSoundEffect(SoundEffectConstants.CLICK)
}

fun setBackground (view: View?, drawable: Drawable?) {
  view?.background = drawable
}

fun getActionName (e: MotionEvent): String = MotionEvent.actionToString(e.action)

fun runJustBeforeBeingDrawn (view: View, runnable: Runnable) {
  val preDrawListener = object : ViewTreeObserver.OnPreDrawListener {
    override fun onPreDraw (): Boolean {
      view.viewTreeObserver.removeOnPreDrawListener(this)
      runnable.run()
      return true
    }
  }
  view.viewTreeObserver.addOnPreDrawListener(preDrawListener)
}

fun hapticVibrate (view: View?, isForce: Boolean, ignoreSetting: Boolean) {
  if (view != null) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ignoreSetting) {
      // TODO[sdk]: replacement for HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
    }
    val feedbackConstant = if (isForce) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP
    val flags = if (ignoreSetting) HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING else 0
    view.performHapticFeedback(feedbackConstant, flags)
  }
}

fun fixViewPager (pager: View) {
  // Whenever ViewPager gets re-attached to window (e.g. inside RecyclerView while scrolling),
  // first touch event gets processed improperly
  try {
    val method = pager.javaClass.getDeclaredMethod("resetTouch")
    method.isAccessible = true
    method.invoke(pager)
  } catch (ignored: Throwable) { }
  // pager.requestLayout();
}
