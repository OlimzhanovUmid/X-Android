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
 * File created on 11/09/2022, 12:45.
 */

package me.vkryl.android.html

import org.xml.sax.Attributes
import org.xml.sax.ContentHandler
import org.xml.sax.Locator
import org.xml.sax.SAXException

/**
 * Wrapper for [org.xml.sax.ContentHandler] that allows overriding only desired methods
 */
open class ContentHandlerWrapper (private val wrapped: ContentHandler) : ContentHandler {
  override fun setDocumentLocator (locator: Locator) {
    wrapped.setDocumentLocator(locator)
  }

  @Throws(SAXException::class)
  override fun startDocument () {
    wrapped.startDocument()
  }

  @Throws(SAXException::class)
  override fun endDocument () {
    wrapped.endDocument()
  }

  @Throws(SAXException::class)
  override fun startPrefixMapping (prefix: String, uri: String) {
    wrapped.startPrefixMapping(prefix, uri)
  }

  @Throws(SAXException::class)
  override fun endPrefixMapping (prefix: String) {
    wrapped.endPrefixMapping(prefix)
  }

  @Throws(SAXException::class)
  override fun startElement (uri: String, localName: String, qName: String, atts: Attributes) {
    wrapped.startElement(uri, localName, qName, atts)
  }

  @Throws(SAXException::class)
  override fun endElement (uri: String, localName: String, qName: String) {
    wrapped.endElement(uri, localName, qName)
  }

  @Throws(SAXException::class)
  override fun characters (ch: CharArray, start: Int, length: Int) {
    wrapped.characters(ch, start, length)
  }

  @Throws(SAXException::class)
  override fun ignorableWhitespace (ch: CharArray, start: Int, length: Int) {
    wrapped.ignorableWhitespace(ch, start, length)
  }

  @Throws(SAXException::class)
  override fun processingInstruction (target: String, data: String?) {
    wrapped.processingInstruction(target, data)
  }

  @Throws(SAXException::class)
  override fun skippedEntity (name: String) {
    wrapped.skippedEntity(name)
  }
}
