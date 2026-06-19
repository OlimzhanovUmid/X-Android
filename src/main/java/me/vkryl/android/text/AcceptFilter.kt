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

package me.vkryl.android.text

import android.text.InputFilter
import android.text.SpannableStringBuilder
import android.text.Spanned

abstract class AcceptFilter : InputFilter {
  fun interface Listener {
    fun onCharRemoved (filter: AcceptFilter, source: CharSequence, start: Int, end: Int, index: Int, c: Char)
  }

  private var listener: Listener? = null

  fun setListener (listener: Listener?): AcceptFilter {
    this.listener = listener
    return this
  }

  protected abstract fun accept (c: Char): Boolean

  final override fun filter (source: CharSequence, start: Int, end: Int, dest: Spanned, dstart: Int, dend: Int): CharSequence? {
    var keepOriginal = true
    var sb: StringBuilder? = null
    var spb: SpannableStringBuilder? = null
    val spanned = source is Spanned
    var lastGoodIndex = -1
    for (i in start until end) {
      val c = source[i]
      if (!accept(c)) {
        listener?.onCharRemoved(this, source, start, end, i, c)
        if (keepOriginal) {
          if (spanned) {
            spb = SpannableStringBuilder(source, start, i)
            TextUtils.copySpans(source as Spanned, start, i, null, spb, 0)
          } else {
            sb = StringBuilder(end - i).append(source, start, i)
          }
          keepOriginal = false
          lastGoodIndex = -1
        } else if (lastGoodIndex != -1) {
          if (spanned) {
            spb!!.append(source, lastGoodIndex, i)
            TextUtils.copySpans(source as Spanned, lastGoodIndex, i, null, spb!!, 0)
          } else {
            sb!!.append(source, lastGoodIndex, i)
          }
          lastGoodIndex = -1
        }
      } else if (lastGoodIndex == -1) {
        lastGoodIndex = i
      }
    }
    if (keepOriginal) {
      return null
    }
    if (lastGoodIndex != -1) {
      if (spanned) {
        spb!!.append(source, lastGoodIndex, end)
        TextUtils.copySpans(source as Spanned, lastGoodIndex, end, null, spb!!, 0)
      } else {
        sb!!.append(source, lastGoodIndex, end)
      }
    }
    return if (spanned) spb else sb
  }
}
