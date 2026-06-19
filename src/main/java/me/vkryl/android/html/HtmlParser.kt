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

import android.text.Editable
import android.text.Html
import android.text.Spannable
import android.text.Spanned
import org.xml.sax.Attributes
import org.xml.sax.SAXException
import org.xml.sax.XMLReader
import java.util.ArrayDeque

class HtmlParser {
  fun interface TagHandler {
    fun handleTag (opening: Boolean, tag: String, output: Editable, xmlReader: XMLReader, attributes: Attributes?): Boolean
  }

  fun interface Replacer<T> {
    fun onReplaceSpanMark (text: Spannable, start: Int, end: Int, mark: T)
  }

  private class HtmlTagHandler (private val rootTagName: String, private val tagHandler: TagHandler) : Html.TagHandler {
    private var wrapped: ContentHandlerWrapper? = null

    override fun handleTag (opening: Boolean, tag: String, output: Editable, xmlReader: XMLReader) {
      if (wrapped == null) {
        if (!tag.equals(rootTagName, ignoreCase = true))
          throw IllegalArgumentException(tag)
        val tagStatus = ArrayDeque<Boolean>()
        val handlerWrapper = object : ContentHandlerWrapper(xmlReader.contentHandler) {
          @Throws(SAXException::class)
          override fun startElement (uri: String, localName: String, qName: String, atts: Attributes) {
            val isHandled = tagHandler.handleTag(true, localName, output, xmlReader, atts)
            tagStatus.addLast(isHandled)
            if (!isHandled) {
              super.startElement(uri, localName, qName, atts)
            }
          }

          @Throws(SAXException::class)
          override fun endElement (uri: String, localName: String, qName: String) {
            if (!tagStatus.removeLast()) {
              super.endElement(uri, localName, qName)
            }
            if (!tagStatus.isEmpty()) { // empty when processing rootTagName
              tagHandler.handleTag(false, localName, output, xmlReader, null)
            } else if (localName != rootTagName) {
              throw IllegalArgumentException(localName)
            }
          }
        }
        wrapped = handlerWrapper
        xmlReader.contentHandler = handlerWrapper
        tagStatus.addLast(false)
      }
    }
  }

  companion object {
    private const val ROOT_TAG_NAME = "tg-unsupported"

    @JvmStatic
    fun fromHtml (htmlText: String?, imageGetter: Html.ImageGetter?, handler: TagHandler?): CharSequence {
      var html = htmlText
      val tagHandler: Html.TagHandler?
      if (handler != null) {
        tagHandler = HtmlTagHandler(ROOT_TAG_NAME, handler)
        // Wrap with unknown tag to force handleTag to be called
        html = "<$ROOT_TAG_NAME>$html</$ROOT_TAG_NAME>"
      } else {
        tagHandler = null
      }
      return Html.fromHtml(
        html,
        Html.FROM_HTML_MODE_COMPACT,
        imageGetter,
        tagHandler
      )
    }

    @JvmStatic
    fun <T> end (text: Editable, markKind: Class<T>, replacer: Replacer<T>) {
      val mark = getLast(text, markKind)
      if (mark != null) {
        val where = text.getSpanStart(mark)
        text.removeSpan(mark)
        val len = text.length
        if (where != len) {
          replacer.onReplaceSpanMark(text, where, len, mark)
        }
      }
    }

    // Copy of:
    // https://android.googlesource.com/platform/frameworks/base/+/f63f20af/core/java/android/text/Html.java#1074

    @JvmStatic
    fun <T> start (text: Editable, mark: T) {
      val len = text.length
      text.setSpan(mark, len, len, Spannable.SPAN_INCLUSIVE_EXCLUSIVE)
    }

    private fun <T> getLast (text: Spanned, kind: Class<T>): T? {
      val objs = text.getSpans(0, text.length, kind)
      return if (objs == null || objs.isEmpty()) {
        null
      } else {
        objs[objs.size - 1]
      }
    }
  }
}
