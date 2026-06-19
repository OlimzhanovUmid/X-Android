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
 * File created on 14/02/2017
 */

package me.vkryl.android.util

import android.view.View

import java.util.Collections

open class SingleViewProvider (private var view: View?) : ViewProvider {
  open fun setView (view: View?) {
    this.view = view
  }

  override fun hasAnyTargetToInvalidate (): Boolean {
    return findAnyTarget() != null
  }

  override fun belongsToProvider (childView: View): Boolean {
    return findAnyTarget() === childView
  }

  override fun findAnyTarget (): View? {
    return view
  }

  override fun iterator (): Iterator<View> {
    val view = findAnyTarget()
    return if (view != null) {
      Collections.singleton(view).iterator()
    } else {
      Collections.emptyIterator()
    }
  }
}
