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

package me.vkryl.android.animator

import android.graphics.RectF

class VariableRect (left: Float, top: Float, right: Float, bottom: Float) : Animatable {
  private val left: VariableFloat = VariableFloat(left)
  private val top: VariableFloat = VariableFloat(top)
  private val right: VariableFloat = VariableFloat(right)
  private val bottom: VariableFloat = VariableFloat(bottom)
  private val rectF = RectF()

  constructor() : this(0f, 0f, 0f, 0f)

  fun getLeft (): Float {
    return left.get()
  }

  fun getTop (): Float {
    return top.get()
  }

  fun getRight (): Float {
    return right.get()
  }

  fun getBottom (): Float {
    return bottom.get()
  }

  fun set (left: Float, top: Float, right: Float, bottom: Float) {
    this.left.set(left)
    this.top.set(top)
    this.right.set(right)
    this.bottom.set(bottom)
  }

  fun differs (left: Float, top: Float, right: Float, bottom: Float): Boolean {
    return this.left.differs(left) || this.top.differs(top) || this.right.differs(right) || this.bottom.differs(bottom)
  }

  fun setTo (left: Float, top: Float, right: Float, bottom: Float) {
    this.left.setTo(left)
    this.top.setTo(top)
    this.right.setTo(right)
    this.bottom.setTo(bottom)
  }

  fun toRectF (): RectF {
    rectF.set(getLeft(), getTop(), getRight(), getBottom())
    return rectF
  }

  override fun finishAnimation (applyFutureState: Boolean) {
    this.left.finishAnimation(applyFutureState)
    this.top.finishAnimation(applyFutureState)
    this.right.finishAnimation(applyFutureState)
    this.bottom.finishAnimation(applyFutureState)
  }

  override fun applyAnimation (factor: Float): Boolean {
    var hasChanges: Boolean
    hasChanges = this.left.applyAnimation(factor)
    hasChanges = this.top.applyAnimation(factor) || hasChanges
    hasChanges = this.right.applyAnimation(factor) || hasChanges
    hasChanges = this.bottom.applyAnimation(factor) || hasChanges
    return hasChanges
  }
}
