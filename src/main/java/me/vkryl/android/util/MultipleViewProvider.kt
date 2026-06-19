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

import android.os.Handler
import android.os.Looper
import android.view.View

import me.vkryl.core.reference.ReferenceList

class MultipleViewProvider : ViewProvider {
  private val views = ReferenceList<View>(false, false, null)
  private var contentProvider: InvalidateContentProvider? = null
  private val handler: Handler

  init {
    this.handler = Handler(Looper.getMainLooper()) { msg ->
      when (msg.what) {
        ACTION_INVALIDATE_ALL ->
          invalidate()
        ACTION_REQUEST_LAYOUT ->
          (msg.obj as View).requestLayout()
      }
      true
    }
  }

  fun setContentProvider (contentProvider: InvalidateContentProvider?): MultipleViewProvider {
    this.contentProvider = contentProvider
    return this
  }

  fun getViewsList (): ReferenceList<View> {
    return views
  }

  fun attachToView (view: View?): Boolean {
    return view != null && views.add(view)
  }

  fun detachFromView (view: View?): Boolean {
    return view != null && views.remove(view)
  }

  fun detachFromAllViews () {
    views.clear()
  }

  override fun iterator (): Iterator<View> {
    return views.iterator()
  }

  override fun hasAnyTargetToInvalidate (): Boolean {
    return !views.isEmpty()
  }

  override fun postInvalidate () {
    handler.sendMessage(handler.obtainMessage(ACTION_INVALIDATE_ALL))
  }

  override fun requestLayout () {
    // FIXME: better thread safety
    val isBackground = Looper.myLooper() != Looper.getMainLooper()
    for (view in this) {
      if (isBackground) {
        handler.sendMessage(handler.obtainMessage(ACTION_REQUEST_LAYOUT, view))
      } else {
        view.requestLayout()
      }
    }
  }

  override fun invalidateContent (cause: Any?): Boolean {
    val contentProvider = this.contentProvider
    return if (contentProvider != null) {
      contentProvider.invalidateContent(cause)
    } else {
      var success = false
      for (view in this) {
        if (view is InvalidateContentProvider && view.invalidateContent(cause)) {
          success = true
        }
      }
      success
    }
  }

  companion object {
    private const val ACTION_INVALIDATE_ALL = 0
    private const val ACTION_REQUEST_LAYOUT = 1
  }
}
