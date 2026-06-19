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
 * File created on 11/09/2022, 12:41.
 */

package me.vkryl.android.html

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.view.inputmethod.BaseInputConnection
import me.vkryl.core.isEmpty

class HtmlEncoder {
  fun interface SpanHandler<T> {
    fun toHtmlTag (span: T): Array<HtmlTag>?
  }

  class EncodeResult (@JvmField val htmlText: String, @JvmField val tagCount: Int)

  companion object {
    @JvmStatic
    fun <T> toHtml (charSequence: CharSequence, spanKind: Class<T>, spanHandler: SpanHandler<T>): EncodeResult {
      return toHtml(charSequence, 0, charSequence.length, spanKind, spanHandler)
    }

    @JvmStatic
    fun <T> toHtml (charSequence: CharSequence, start: Int, end: Int, spanKind: Class<T>, spanHandler: SpanHandler<T>): EncodeResult {
      if (charSequence !is Spanned) {
        val text = if (start != 0 || end != charSequence.length)
          charSequence.subSequence(start, end).toString()
        else
          charSequence.toString()
        return EncodeResult(text, 0)
      }
      val text = SpannableStringBuilder(charSequence)
      BaseInputConnection.removeComposingSpans(text)

      var tagCount = 0
      val out = StringBuilder()
      var i = start
      while (i < end) {
        val next = text.nextSpanTransition(i, end, spanKind)
        val spans = text.getSpans(i, next, spanKind)
        if (spans == null || spans.isEmpty()) {
          withinStyle(out, text, i, next)
          i = next
          continue
        }
        val tagsToClose = ArrayList<HtmlTag>()
        for (span in spans) {
          val tags = spanHandler.toHtmlTag(span)
          if (tags != null) {
            for (tag in tags) {
              tagCount++
              out.append(tag.openTag)
              if (!isEmpty(tag.closeTag)) {
                tagsToClose.add(tag)
              }
            }
          }
        }
        withinStyle(out, text, i, next)
        for (tagIndex in tagsToClose.indices.reversed()) {
          out.append(tagsToClose[tagIndex].closeTag)
        }
        i = next
      }
      return EncodeResult(out.toString(), tagCount)
    }

    // Copy of:
    // https://android.googlesource.com/platform/frameworks/base/+/f63f20af/core/java/android/text/Html.java#636
    private fun withinStyle (out: StringBuilder, text: CharSequence, start: Int, end: Int) {
      var i = start
      while (i < end) {
        val c = text[i]
        if (c == '\n') {
          // modified: treat all new lines as <br/> tag
          out.append("<br/>")
        } else if (c == '<') {
          out.append("&lt;")
        } else if (c == '>') {
          out.append("&gt;")
        } else if (c == '&') {
          out.append("&amp;")
        } else if (c.code in 0xD800..0xDFFF) {
          if (c.code < 0xDC00 && i + 1 < end) {
            val d = text[i + 1]
            if (d.code in 0xDC00..0xDFFF) {
              i++
              val codepoint = 0x010000 or ((c.code - 0xD800) shl 10) or (d.code - 0xDC00)
              out.append("&#").append(codepoint).append(";")
            }
          }
        } else if (c.code > 0x7E || c < ' ') {
          out.append("&#").append(c.code).append(";")
        } else if (c == ' ') {
          while (i + 1 < end && text[i + 1] == ' ') {
            out.append("&nbsp;")
            i++
          }

          out.append(' ')
        } else {
          out.append(c)
        }
        i++
      }
    }
  }
}
