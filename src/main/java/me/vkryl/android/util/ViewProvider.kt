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
 * File created on 13/02/2017
 */

package me.vkryl.android.util

import android.graphics.Rect
import android.view.View

import me.vkryl.android.onClick
import me.vkryl.core.lambda.RunnableData

interface ViewProvider : InvalidateDelegate, LayoutDelegate, InvalidateContentProvider, Iterable<View?> {
  fun hasAnyTargetToInvalidate (): Boolean

  fun findAnyTarget (): View? {
    for (view in this) {
      if (view != null) {
        return view
      }
    }
    return null
  }

  fun performWithViews (callback: RunnableData<View>) {
    for (view in this) {
      if (view != null) {
        callback.runWithData(view)
      }
    }
  }

  fun belongsToProvider (childView: View): Boolean {
    for (view in this) {
      if (view === childView) {
        return true
      }
    }
    return false
  }

  fun getMeasuredWidth (): Int {
    val view = findAnyTarget()
    return view?.measuredWidth ?: 0
  }

  fun getMeasuredHeight (): Int {
    val view = findAnyTarget()
    return view?.measuredHeight ?: 0
  }

  override fun requestLayout () {
    performWithViews(View::requestLayout)
  }

  fun postInvalidate () {
    performWithViews(View::postInvalidate)
  }

  override fun invalidate () {
    performWithViews(View::invalidate)
  }

  fun invalidate (left: Int, top: Int, right: Int, bottom: Int) {
    invalidate()
  }

  fun invalidate (dirty: Rect) {
    performWithViews { view -> view.invalidate(dirty) }
  }

  fun invalidateOutline (invalidate: Boolean) {
    performWithViews { view ->
      view.invalidateOutline()
      if (invalidate) {
        view.invalidate()
      }
    }
  }

  fun invalidateParent () {
    performWithViews { view ->
      val parent = view.parent
      if (parent is View) {
        parent.invalidate()
      }
    }
  }

  fun invalidateParent (left: Int, top: Int, right: Int, bottom: Int) {
    invalidateParent()
  }

  fun performClickSoundFeedback () {
    onClick(findAnyTarget())
  }

  override fun invalidateContent (cause: Any?): Boolean {
    var successCount = 0
    for (view in this) {
      if (view is InvalidateContentProvider && view.invalidateContent(cause)) {
        successCount++
      }
    }
    return successCount > 0
  }
}
