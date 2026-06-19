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

import android.view.animation.Interpolator

open class ReplaceAnimator<T> (
  callback: Callback,
  interpolator: Interpolator?,
  duration: Long
) : Iterable<ListAnimator.Entry<T>> {
  fun interface Callback {
    fun onItemChanged (animator: ReplaceAnimator<*>)

    fun hasChanges (animator: ReplaceAnimator<*>): Boolean {
      return false
    }
    fun onForceApplyChanges (animator: ReplaceAnimator<*>) { }
    fun onPrepareMetadataAnimation (animator: ReplaceAnimator<*>) { }
    fun onApplyMetadataAnimation (animator: ReplaceAnimator<*>, factor: Float): Boolean {
      return false
    }
    fun onFinishMetadataAnimation (animator: ReplaceAnimator<*>, applyFuture: Boolean) { }
  }

  private val list: ListAnimator<T> = ListAnimator(object : ListAnimator.Callback {
    override fun onItemsChanged (animator: ListAnimator<*>) {
      callback.onItemChanged(this@ReplaceAnimator)
    }

    override fun hasChanges (animator: ListAnimator<*>): Boolean {
      return callback.hasChanges(this@ReplaceAnimator)
    }

    override fun onForceApplyChanges (animator: ListAnimator<*>) {
      callback.onForceApplyChanges(this@ReplaceAnimator)
    }

    override fun onPrepareMetadataAnimation (animator: ListAnimator<*>) {
      callback.onPrepareMetadataAnimation(this@ReplaceAnimator)
    }

    override fun onApplyMetadataAnimation (animator: ListAnimator<*>, factor: Float): Boolean {
      return callback.onApplyMetadataAnimation(this@ReplaceAnimator, factor)
    }

    override fun onFinishMetadataAnimation (animator: ListAnimator<*>, applyFuture: Boolean) {
      callback.onFinishMetadataAnimation(this@ReplaceAnimator, applyFuture)
    }
  }, interpolator, duration)

  constructor (callback: Callback) : this(callback, null, 0)

  fun replace (item: T?, animated: Boolean) {
    this.list.reset(if (item != null) listOf(item) else null, animated)
  }

  fun singleton (): ListAnimator.Entry<T>? {
    var singleton: ListAnimator.Entry<T>? = null
    for (entry in this.list) {
      if (entry.isAffectingList()) {
        if (singleton == null) {
          singleton = entry
        } else {
          throw IllegalStateException() // Should be always either 0, or 1.
        }
      }
    }
    return singleton
  }

  fun singletonItem (): T? {
    val entry = singleton()
    return entry?.item
  }

  fun isEmpty (): Boolean {
    return singleton() == null
  }

  fun getMetadata (): ListAnimator.Metadata {
    return list.getMetadata()
  }

  fun measure (animated: Boolean) {
    list.measure(animated)
  }

  fun applyAnimation (factor: Float) {
    this.list.applyAnimation(factor)
  }

  fun clear (animated: Boolean) {
    this.list.clear(animated)
  }

  fun stopAnimation (applyFuture: Boolean) {
    this.list.stopAnimation(applyFuture)
  }

  override fun iterator (): Iterator<ListAnimator.Entry<T>> {
    return list.iterator()
  }
}
