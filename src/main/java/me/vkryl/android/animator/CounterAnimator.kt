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

import me.vkryl.android.DECELERATE_INTERPOLATOR
import me.vkryl.core.hashCode
import me.vkryl.core.isEmpty

open class CounterAnimator<T : CounterAnimator.TextDrawable> (
  callback: Callback<T>
) : Iterable<ListAnimator.Entry<CounterAnimator.Part<T>>> {
  interface TextDrawable {
    fun getWidth (): Int
    fun getHeight (): Int
    fun getText (): String
  }

  interface Callback<T : TextDrawable> {
    fun onItemsChanged (animator: CounterAnimator<*>)
    fun onCreateTextDrawable (text: String): T
  }

  open class Part<T : TextDrawable> (
    protected val index: Int,
    @JvmField val text: T
  ) : ListAnimator.Measurable, Animatable {
    @JvmField protected val verticalPosition = VariableFloat(POSITION_NORMAL.toFloat()) // 0f = center, -1f = top, 1f = bottom
    @JvmField protected var position = POSITION_NORMAL

    companion object {
      const val POSITION_UP = -1
      const val POSITION_NORMAL = 0
      const val POSITION_BOTTOM = 1
    }

    fun getVerticalPosition (): Float {
      return verticalPosition.get()
    }

    internal fun setVerticalPositionFrom (position: Int) {
      verticalPosition.setFrom(position.toFloat())
    }

    internal fun setVerticalPositionTo (position: Int) {
      this.position = position
    }

    override fun equals (other: Any?): Boolean {
      if (this === other) return true
      if (other == null || javaClass != other.javaClass) return false
      val part = other as Part<*>
      return index == part.index && text == part.text
    }

    override fun hashCode (): Int {
      return hashCode(index, text.getText())
    }

    override fun getWidth (): Int {
      return text.getWidth()
    }

    override fun getHeight (): Int {
      return text.getHeight()
    }

    override fun finishAnimation (applyFutureState: Boolean) {
      verticalPosition.finishAnimation(applyFutureState)
    }

    override fun applyAnimation (factor: Float): Boolean {
      return verticalPosition.applyAnimation(factor)
    }

    override fun hasChanges (): Boolean {
      return verticalPosition.differs(position.toFloat())
    }

    override fun prepareChanges () {
      verticalPosition.setTo(position.toFloat())
    }

    override fun applyChanges () {
      verticalPosition.set(position.toFloat())
    }
  }

  private val callback: Callback<T> = callback
  private val animator: ListAnimator<Part<T>> = ListAnimator(
    ListAnimator.Callback { callback.onItemsChanged(this) },
    DECELERATE_INTERPOLATOR,
    180L
  )

  private var count: Long = 0
  private var hasCounter = false

  open fun getWidth (): Float {
    return animator.getMetadata().getTotalWidth()
  }

  open fun setCounter (count: Long, textRepresentation: String, animated: Boolean) {
    setCounterImpl(count, toParts(textRepresentation), animated)
  }

  open fun hideCounter (animated: Boolean) {
    setCounterImpl(0, null, animated)
  }

  private fun toParts (textRepresentation: String?): List<Part<T>>? {
    if (!isEmpty(textRepresentation)) {
      val parts = ArrayList<Part<T>>(textRepresentation!!.length)
      var i = 0
      while (i < textRepresentation.length) {
        val codePoint = textRepresentation.codePointAt(i)
        val charCount = Character.charCount(codePoint)
        val part = textRepresentation.substring(i, i + charCount)
        parts.add(Part(parts.size, callback.onCreateTextDrawable(part)))
        i += charCount
      }
      return parts
    }
    return null
  }

  private fun setCounterImpl (count: Long, parts: List<Part<T>>?, animated: Boolean) {
    val hasCounter = parts != null && !parts.isEmpty()
    if (this.count != count || this.hasCounter != hasCounter) {
      val prevCount = this.count
      this.count = count
      this.hasCounter = hasCounter
      if (hasCounter) {
        this.animator.reset(parts, animated, object : ListAnimator.ResetCallback<Part<T>> {
          override fun onItemAdded (item: Part<T>, isReturned: Boolean) {
            if (prevCount != 0L && prevCount < count) {
              item.setVerticalPositionFrom(Part.POSITION_UP)
            } else if (prevCount > count) {
              item.setVerticalPositionFrom(Part.POSITION_BOTTOM)
            }
            item.setVerticalPositionTo(Part.POSITION_NORMAL)
          }

          override fun onItemRemoved (item: Part<T>) {
            if (count == 0L) {
              item.setVerticalPositionTo(Part.POSITION_NORMAL)
            } else if (prevCount < count) {
              item.setVerticalPositionTo(Part.POSITION_BOTTOM)
            } else if (prevCount > count) {
              item.setVerticalPositionTo(Part.POSITION_UP)
            }
          }
        })
      } else {
        this.animator.reset(null, animated)
      }
    }
  }

  override fun iterator (): Iterator<ListAnimator.Entry<Part<T>>> {
    return animator.iterator()
  }
}
