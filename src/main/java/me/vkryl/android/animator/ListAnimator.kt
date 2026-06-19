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
import android.view.animation.Interpolator
import java.util.Collections
import me.vkryl.android.util.ViewProvider
import me.vkryl.core.addSorted
import me.vkryl.core.clamp
import me.vkryl.core.lambda.Destroyable
import me.vkryl.core.removeSorted
import kotlin.math.max

class ListAnimator<T> : Iterable<ListAnimator.Entry<T>> {
  class Entry<T> (@JvmField val item: T, index: Int, isVisible: Boolean) : Comparable<Entry<T>> {
    internal var index: Int = index

    internal val position: VariableFloat = VariableFloat(index.toFloat())
    internal val visibility: VariableFloat = VariableFloat(if (isVisible) 1f else 0f)
    internal val measuredPositionRect: VariableRect = VariableRect()
    internal val measuredSpacingStart: VariableFloat = VariableFloat(0f)

    private var isBeingRemoved = false

    init {
      finishAnimation(false)
    }

    fun isJunk (): Boolean {
      return getVisibility() == 0f && !isAffectingList()
    }

    internal fun onPrepareRemove () {
      visibility.setTo(0f)
      isBeingRemoved = true
    }

    internal fun onPrepareAppear () {
      visibility.setTo(1f)
      isBeingRemoved = false
    }

    override fun compareTo (other: Entry<T>): Int {
      return Integer.compare(index, other.index)
    }

    fun getPosition (): Float {
      return position.get()
    }

    fun getIndex (): Int {
      return index
    }

    fun getVisibility (): Float {
      return clamp(visibility.get())
    }

    // State

    fun isAffectingList (): Boolean {
      return !isBeingRemoved
    }

    internal fun onRecycled () {
      if (item is Destroyable) {
        item.performDestroy()
      }
    }

    // Measured

    fun getRectF (): RectF {
      return measuredPositionRect.toRectF()
    }

    fun getSpacingStart (): Float {
      return measuredSpacingStart.get()
    }

    // Animation

    internal fun finishAnimation (applyFutureState: Boolean) {
      this.position.finishAnimation(applyFutureState)
      this.visibility.finishAnimation(applyFutureState)
      this.measuredPositionRect.finishAnimation(applyFutureState)
      this.measuredSpacingStart.finishAnimation(applyFutureState)
      if (item is Animatable) {
        item.finishAnimation(applyFutureState)
      }
    }

    internal fun applyAnimation (factor: Float): Boolean {
      var haveChanges: Boolean
      haveChanges = position.applyAnimation(factor)
      haveChanges = visibility.applyAnimation(factor) || haveChanges
      haveChanges = measuredPositionRect.applyAnimation(factor) || haveChanges
      haveChanges = measuredSpacingStart.applyAnimation(factor) || haveChanges
      if (item is Animatable) {
        haveChanges = item.applyAnimation(factor) || haveChanges
      }
      return haveChanges
    }
  }

  interface Measurable {
    fun getSpacingStart (isFirst: Boolean): Int = 0
    fun getSpacingEnd (isLast: Boolean): Int = 0

    fun getWidth (): Int
    fun getHeight (): Int
  }

  interface MetadataCallback {
    fun hasChanges (animator: ListAnimator<*>): Boolean {
      return false
    }
    fun onForceApplyChanges (animator: ListAnimator<*>) { }
    fun onPrepareMetadataAnimation (animator: ListAnimator<*>) { }
    fun onApplyMetadataAnimation (animator: ListAnimator<*>, factor: Float): Boolean {
      return false
    }
    fun onFinishMetadataAnimation (animator: ListAnimator<*>, applyFuture: Boolean) { }
  }

  fun interface Callback : MetadataCallback {
    fun onItemsChanged (animator: ListAnimator<*>)
  }

  class Metadata internal constructor (private val context: ListAnimator<*>, internal val metadataCallback: MetadataCallback) {
    internal val size = VariableFloat(0f)
    internal val totalVisibility = VariableFloat(0f)
    internal val maxItemWidth = VariableFloat(0f)
    internal val maxItemHeight = VariableFloat(0f)
    internal val totalWidth = VariableFloat(0f)
    internal val totalHeight = VariableFloat(0f)

    fun applyAnimation (factor: Float): Boolean {
      var haveChanges: Boolean
      haveChanges = size.applyAnimation(factor)
      haveChanges = maxItemWidth.applyAnimation(factor) || haveChanges
      haveChanges = maxItemHeight.applyAnimation(factor) || haveChanges
      haveChanges = totalWidth.applyAnimation(factor) || haveChanges
      haveChanges = totalHeight.applyAnimation(factor) || haveChanges
      haveChanges = totalVisibility.applyAnimation(factor) || haveChanges
      haveChanges = metadataCallback.onApplyMetadataAnimation(context, factor) || haveChanges
      return haveChanges
    }

    fun finishAnimation (applyFuture: Boolean) {
      size.finishAnimation(applyFuture)
      maxItemWidth.finishAnimation(applyFuture)
      maxItemHeight.finishAnimation(applyFuture)
      totalWidth.finishAnimation(applyFuture)
      totalHeight.finishAnimation(applyFuture)
      totalVisibility.finishAnimation(applyFuture)
      metadataCallback.onFinishMetadataAnimation(context, applyFuture)
    }

    internal fun setSize (size: Int, animated: Boolean) {
      if (animated) {
        this.size.setTo(size.toFloat())
        this.totalVisibility.setTo(if (size > 0) 1.0f else 0.0f)
      } else {
        this.size.set(size.toFloat())
        this.totalVisibility.set(if (size > 0) 1.0f else 0.0f)
      }
    }

    fun getMaximumItemWidth (): Float {
      return maxItemWidth.get()
    }

    fun getMaximumItemHeight (): Float {
      return maxItemHeight.get()
    }

    fun getTotalWidth (): Float {
      return totalWidth.get()
    }

    fun getTotalHeight (): Float {
      return totalHeight.get()
    }

    fun getSize (): Float {
      return size.get()
    }

    fun getTotalVisibility (): Float {
      return totalVisibility.get()
    }
  }

  private val callback: Callback
  private val entries: ArrayList<Entry<T>>
  private val animator: FactorAnimator?
  private val metadata: Metadata
  private val actualList: ArrayList<Entry<T>> // list after all animations finished

  constructor (provider: ViewProvider) : this(Callback { provider.invalidate() })

  constructor (callback: Callback) : this(callback, null, 0)

  constructor (callback: Callback, interpolator: Interpolator?, duration: Long) {
    this.callback = callback
    this.metadata = Metadata(this, callback)
    this.entries = ArrayList()
    this.actualList = ArrayList()
    this.animator = if (interpolator != null && duration > 0) {
      FactorAnimator(0, object : FactorAnimator.Target {
        override fun onFactorChanged (id: Int, factor: Float, fraction: Float, callee: FactorAnimator?) {
          applyAnimation(factor)
        }

        override fun onFactorChangeFinished (id: Int, finalFactor: Float, callee: FactorAnimator?) {
          applyAnimation(finalFactor)
        }
      }, interpolator, duration)
    } else {
      null
    }
  }

  fun size (): Int {
    return entries.size
  }

  fun getEntry (index: Int): Entry<T> {
    return entries[index]
  }

  fun getMetadata (): Metadata {
    return metadata
  }

  fun applyAnimation (factor: Float) {
    var haveChanges = metadata.applyAnimation(factor)
    for (entry in entries) {
      haveChanges = entry.applyAnimation(factor) || haveChanges
    }
    if (haveChanges) {
      callback.onItemsChanged(this)
      if (factor == 1f) {
        removeJunk(true)
      }
    }
  }

  override fun iterator (): Iterator<Entry<T>> {
    return entries.iterator()
  }

  private fun removeJunk (applyFuture: Boolean) {
    var haveRemovedEntries = false
    for (i in entries.indices.reversed()) {
      val entry = entries[i]
      entry.finishAnimation(applyFuture)
      if (entry.isJunk()) {
        entries.removeAt(i)
        entry.onRecycled()
        haveRemovedEntries = true
      }
    }
    if (haveRemovedEntries) {
      entries.trimToSize()
    }
    metadata.finishAnimation(applyFuture)
  }

  fun stopAnimation (applyFuture: Boolean) {
    if (animator != null) {
      animator.cancel()
      removeJunk(applyFuture)
      animator.forceFactor(0f)
    } else {
      removeJunk(applyFuture)
    }
  }

  private fun indexOfItem (item: T): Int {
    var index = 0
    if (item == null) {
      for (entry in entries) {
        if (entry.item == null)
          return index
        index++
      }
    } else {
      for (entry in entries) {
        if (item == entry.item)
          return index
        index++
      }
    }
    return -1
  }

  fun clear (animated: Boolean) {
    reset(null, animated)
  }

  private var foundListChanges = false

  private fun onBeforeListChanged () {
    if (!foundListChanges) {
      foundListChanges = true
      stopAnimation(false)
    }
  }

  private fun onApplyListChanges () {
    if (foundListChanges) {
      foundListChanges = false
      if (animator != null) {
        animator.animateTo(1f)
      }
    } else {
      if (animator == null) {
        for (entry in entries) {
          entry.visibility.setFrom(entry.visibility.get())
          entry.position.setFrom(entry.position.get())
        }
      }
    }
  }

  fun measure (animated: Boolean) {
    if (!animated) {
      stopAnimation(true)
    }
    measureImpl(animated)
    if (animated) {
      onApplyListChanges()
    }
  }

  fun measureImpl (animated: Boolean) {
    var totalWidth = 0
    var totalHeight = 0
    var maxItemWidth = 0
    var maxItemHeight = 0
    for (entry in actualList) {
      if (entry.item is Measurable) {
        val measurable = entry.item

        val isFirst = entry.index == 0
        val isLast = entry.index + 1 == actualList.size

        val spacingStart = measurable.getSpacingStart(isFirst)
        val spacingEnd = measurable.getSpacingEnd(isLast)

        val itemWidth = measurable.getWidth()
        val itemHeight = measurable.getHeight()

        val left = totalWidth
        val top = totalHeight

        val width = spacingStart + itemWidth + spacingEnd
        val height = spacingStart + itemHeight + spacingEnd

        totalWidth += width
        totalHeight += height

        if (animated && entry.getVisibility() > 0f) {
          if (entry.measuredPositionRect.differs(left.toFloat(), top.toFloat(), totalWidth.toFloat(), totalHeight.toFloat())) {
            onBeforeListChanged()
            entry.measuredPositionRect.setTo(left.toFloat(), top.toFloat(), totalWidth.toFloat(), totalHeight.toFloat())
          }
          if (entry.measuredSpacingStart.differs(spacingStart.toFloat())) {
            onBeforeListChanged()
            entry.measuredSpacingStart.setTo(spacingStart.toFloat())
          }
        } else {
          entry.measuredPositionRect.set(left.toFloat(), top.toFloat(), totalWidth.toFloat(), totalHeight.toFloat())
          entry.measuredSpacingStart.set(spacingStart.toFloat())
        }

        maxItemWidth = max(maxItemWidth, itemWidth)
        maxItemHeight = max(maxItemHeight, itemHeight)
      }
    }

    var haveChanges = false
    if (animated) {
      for (entry in entries) {
        if (entry.item is Animatable && entry.item.hasChanges()) {
          haveChanges = true
          break
        }
      }
    }
    if (haveChanges) {
      onBeforeListChanged()
    }

    for (entry in entries) {
      if (entry.item is Animatable) {
        val animatable = entry.item
        if (animated) {
          if (animatable.hasChanges()) {
            animatable.prepareChanges()
          }
        } else {
          animatable.applyChanges()
        }
      }
    }

    if (animated) {
      if (metadata.totalWidth.differs(totalWidth.toFloat())) {
        onBeforeListChanged()
        metadata.totalWidth.setTo(totalWidth.toFloat())
      }
      if (metadata.totalHeight.differs(totalHeight.toFloat())) {
        onBeforeListChanged()
        metadata.totalHeight.setTo(totalHeight.toFloat())
      }
      if (metadata.maxItemWidth.differs(maxItemWidth.toFloat())) {
        onBeforeListChanged()
        metadata.maxItemWidth.setTo(maxItemWidth.toFloat())
      }
      if (metadata.maxItemHeight.differs(maxItemHeight.toFloat())) {
        onBeforeListChanged()
        metadata.maxItemHeight.setTo(maxItemHeight.toFloat())
      }
      if (metadata.metadataCallback.hasChanges(this)) {
        onBeforeListChanged()
        metadata.metadataCallback.onPrepareMetadataAnimation(this)
      }
    } else {
      metadata.totalWidth.set(totalWidth.toFloat())
      metadata.totalHeight.set(totalHeight.toFloat())
      metadata.maxItemWidth.set(maxItemWidth.toFloat())
      metadata.maxItemHeight.set(maxItemHeight.toFloat())
      metadata.metadataCallback.onForceApplyChanges(this)
    }
  }

  interface ResetCallback<T> {
    fun onItemRemoved (item: T) // item is now removing
    fun onItemAdded (item: T, isReturned: Boolean) // item is now adding
  }

  fun reset (newItems: List<T>?, animated: Boolean) {
    reset(newItems, animated, null)
  }

  fun compareContents (items: List<T>?): Boolean {
    if (items == null || items.isEmpty()) {
      return this.actualList.isEmpty()
    } else {
      if (this.actualList.size != items.size)
        return false
      for (i in items.indices) {
        if (this.actualList[i] != items[i])
          return false
      }
      return true
    }
  }

  fun reset (newItems: List<T>?, animated: Boolean, resetCallback: ResetCallback<T>?) {
    if (!animated) {
      stopAnimation(false)
      for (i in entries.indices.reversed()) {
        entries[i].onRecycled()
      }
      entries.clear()
      actualList.clear()
      val size = newItems?.size ?: 0
      if (size > 0) {
        entries.ensureCapacity(size)
        actualList.ensureCapacity(size)
        for (item in newItems!!) {
          val entry = Entry(item, actualList.size, true)
          entries.add(entry)
          actualList.add(entry)
        }
        entries.trimToSize()
        actualList.trimToSize()
      }
      metadata.setSize(size, false)
      measureImpl(false)
      callback.onItemsChanged(this)
      return
    }

    if (compareContents(newItems))
      return

    onBeforeListChanged()

    var needSort = false
    if (newItems != null && !newItems.isEmpty()) {
      // First, detect removals & changes

      var foundItemCount = 0

      var needSortActual = false
      for (i in entries.indices) {
        val entry = entries[i]
        val newIndex = newItems.indexOf(entry.item)
        if (newIndex != -1) {
          foundItemCount++
          if (entry.position.differs(newIndex.toFloat())) {
            onBeforeListChanged()
            entry.position.setTo(newIndex.toFloat())
          }
          if (entry.index != newIndex) {
            entry.index = newIndex
            needSort = true
            needSortActual = needSortActual || entry.isAffectingList()
          }
          if (entry.visibility.differs(1f)) {
            onBeforeListChanged()
            entry.onPrepareAppear()
            actualList.add(entry)
            needSortActual = true
            metadata.setSize(actualList.size, true)
            if (resetCallback != null) {
              resetCallback.onItemAdded(entry.item, true)
            }
          }
        } else {
          if (entry.visibility.differs(0f)) {
            onBeforeListChanged()
            entry.onPrepareRemove()
            val removed = if (needSortActual) actualList.remove(entry) else actualList.removeSorted(entry)
            if (!removed) {
              throw IllegalArgumentException()
            }
            metadata.setSize(actualList.size, true)
            if (resetCallback != null) {
              resetCallback.onItemRemoved(entry.item)
            }
          }
        }
      }

      if (needSortActual) {
        Collections.sort(actualList)
      }

      // Second, find additions

      if (foundItemCount < newItems.size) {
        entries.ensureCapacity(entries.size + (newItems.size - foundItemCount))
        var index = 0
        for (newItem in newItems) {
          val existingIndex = indexOfItem(newItem)
          if (existingIndex == -1) {
            if (index != entries.size) {
              needSort = true
            }
            onBeforeListChanged()
            val entry = Entry(newItem, index, false)
            entry.onPrepareAppear()
            entries.add(entry)
            actualList.addSorted(entry)
            metadata.setSize(actualList.size, true)
            if (resetCallback != null) {
              resetCallback.onItemAdded(entry.item, false)
            }
          }
          index++
        }
      }
    } else {
      if (!foundListChanges) {
        // Triggering the removeJunk call
        for (entry in entries) {
          if (entry.visibility.differs(0f)) {
            onBeforeListChanged()
            break
          }
        }
      }
      if (foundListChanges) {
        for (entry in entries) {
          if (entry.visibility.differs(0f)) {
            onBeforeListChanged()
            entry.onPrepareRemove()
            actualList.removeSorted(entry)
            metadata.setSize(actualList.size, true)
            if (resetCallback != null) {
              resetCallback.onItemRemoved(entry.item)
            }
          }
        }
      }
    }

    // Then, sort and run animation, if needed

    if (needSort) {
      Collections.sort(entries)
    }

    measureImpl(true)

    onApplyListChanges()
  }

  open class MeasurableEntry<T : Measurable> protected constructor (@JvmField val content: T) : Measurable, Destroyable {
    final override fun getSpacingStart (isFirst: Boolean): Int {
      return content.getSpacingStart(isFirst)
    }

    final override fun getSpacingEnd (isLast: Boolean): Int {
      return content.getSpacingEnd(isLast)
    }

    final override fun getWidth (): Int {
      return content.getWidth()
    }

    final override fun getHeight (): Int {
      return content.getHeight()
    }

    override fun performDestroy () {
      if (content is Destroyable) {
        content.performDestroy()
      }
    }
  }
}
