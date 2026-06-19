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

import android.text.Spannable
import android.text.Spanned

object TextUtils {
  @JvmStatic
  fun copySpans (source: Spanned, start: Int, end: Int,
                 kind: Class<*>?,
                 dest: Spannable, destoff: Int) {
    val spanKind: Class<*> = kind ?: Any::class.java

    val spans = source.getSpans(start, end, spanKind)

    if (spans == null || spans.isEmpty())
      return

    for (span in spans) {
      var st = source.getSpanStart(span)
      var en = source.getSpanEnd(span)
      val fl = source.getSpanFlags(span)

      if (st < start)
        st = start
      if (en > end)
        en = end
      try {
        dest.setSpan(span, st - start + destoff, en - start + destoff,
          fl)
      } catch (t: Throwable) {
        t.printStackTrace()
      }
    }
  }
}
