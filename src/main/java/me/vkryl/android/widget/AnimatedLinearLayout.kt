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
 * File created on 03/06/2018
 */

package me.vkryl.android.widget

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import me.vkryl.android.animator.Animated

open class AnimatedLinearLayout(context: Context) : LinearLayout(context), Animated {
  private var pendingAction: Runnable? = null

  override fun runOnceViewBecomesReady (view: View, action: Runnable) {
    this.pendingAction = action
  }

  protected open override fun onLayout (changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
    super.onLayout(changed, left, top, right, bottom)
    val action = pendingAction
    if (action != null) {
      action.run()
      pendingAction = null
    }
  }
}
