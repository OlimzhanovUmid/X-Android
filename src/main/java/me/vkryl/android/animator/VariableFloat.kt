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

class VariableFloat (value: Float) {
  private var now: Float = 0f
  private var from: Float = 0f
  private var to: Float = 0f

  init {
    set(value)
  }

  fun set (value: Float) {
    this.now = value
    this.to = value
    this.from = value
  }

  fun get (): Float = now

  fun setFrom (from: Float) {
    this.from = from
  }

  fun setTo (to: Float) {
    this.to = to
  }

  fun differs (future: Float): Boolean = to != future

  fun finishAnimation (future: Boolean) {
    if (future) {
      this.from = this.to
      this.now = this.to
    } else {
      this.from = this.now
    }
  }

  fun applyAnimation (changeFactor: Float): Boolean {
    val newValue = from + (to - from) * changeFactor
    if (this.now != newValue) {
      this.now = newValue
      return true
    }
    return false
  }
}
