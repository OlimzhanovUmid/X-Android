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
 * File created on 11/27/2017
 */

package me.vkryl.android.widget

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import me.vkryl.android.animator.Animated
import me.vkryl.core.lambda.RunnableData
import kotlin.math.max

open class FrameLayoutFix : FrameLayout, Animated {
  // INIT-ORDER: these are touched by onMeasure/onLayout which can run during the
  // super View constructor, before any init logic further down. Declare them first.
  private val mMatchParentChildren = ArrayList<View>()
  private var mMeasureAllChildren = false
  private var pendingAction: Runnable? = null
  private var exceptionCallback: RunnableData<RuntimeException>? = null

  constructor(context: Context) : super(context)

  constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)

  constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

  override fun setMeasureAllChildren (measureAll: Boolean) {
    super.setMeasureAllChildren(measureAll)
    this.mMeasureAllChildren = measureAll
  }

  protected open override fun onMeasure (widthMeasureSpec: Int, heightMeasureSpec: Int) {
    var count = childCount

    val measureMatchParentChildren =
      MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.EXACTLY ||
        MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.EXACTLY
    mMatchParentChildren.clear()

    var maxHeight = 0
    var maxWidth = 0
    var childState = 0

    for (i in 0 until count) {
      val child = getChildAt(i)
      if (child == null) {
        continue
      }
      if (mMeasureAllChildren || child.visibility != View.GONE) {
        measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0)
        val lp = child.layoutParams as FrameLayout.LayoutParams
        maxWidth = max(maxWidth,
          child.measuredWidth + lp.leftMargin + lp.rightMargin)
        maxHeight = max(maxHeight,
          child.measuredHeight + lp.topMargin + lp.bottomMargin)
        childState = combineMeasuredStates(childState, child.measuredState)
        if (measureMatchParentChildren) {
          if (lp.width == FrameLayout.LayoutParams.MATCH_PARENT ||
            lp.height == FrameLayout.LayoutParams.MATCH_PARENT) {
            mMatchParentChildren.add(child)
          }
        }
      }
    }

    val paddingLeft = getPaddingLeft()
    val paddingTop = getPaddingTop()
    val paddingRight = getPaddingRight()
    val paddingBottom = getPaddingBottom()

    // Account for padding too
    maxWidth += paddingLeft + paddingRight
    maxHeight += paddingTop + paddingBottom

    // Check against our minimum height and width
    maxHeight = max(maxHeight, getSuggestedMinimumHeight())
    maxWidth = max(maxWidth, getSuggestedMinimumWidth())

    // Check against our foreground's minimum height and width
    val drawable = getForeground()
    if (drawable != null) {
      maxHeight = max(maxHeight, drawable.minimumHeight)
      maxWidth = max(maxWidth, drawable.minimumWidth)
    }

    setMeasuredDimension(resolveSizeAndState(maxWidth, widthMeasureSpec, childState),
      resolveSizeAndState(maxHeight, heightMeasureSpec,
        childState shl MEASURED_HEIGHT_STATE_SHIFT))

    count = mMatchParentChildren.size
    if (count > 1) {
      for (i in 0 until count) {
        val child = mMatchParentChildren[i]
        val lp = child.layoutParams as ViewGroup.MarginLayoutParams

        val childWidthMeasureSpec: Int
        if (lp.width == FrameLayout.LayoutParams.MATCH_PARENT) {
          val width = max(0, measuredWidth
            - paddingLeft - paddingRight
            - lp.leftMargin - lp.rightMargin)
          childWidthMeasureSpec = MeasureSpec.makeMeasureSpec(
            width, MeasureSpec.EXACTLY)
        } else {
          childWidthMeasureSpec = getChildMeasureSpec(widthMeasureSpec,
            paddingLeft + paddingRight +
              lp.leftMargin + lp.rightMargin,
            lp.width)
        }

        val childHeightMeasureSpec: Int
        if (lp.height == FrameLayout.LayoutParams.MATCH_PARENT) {
          val height = max(0, measuredHeight
            - paddingTop - paddingBottom
            - lp.topMargin - lp.bottomMargin)
          childHeightMeasureSpec = MeasureSpec.makeMeasureSpec(
            height, MeasureSpec.EXACTLY)
        } else {
          childHeightMeasureSpec = getChildMeasureSpec(heightMeasureSpec,
            paddingTop + paddingBottom +
              lp.topMargin + lp.bottomMargin,
            lp.height)
        }

        child.measure(childWidthMeasureSpec, childHeightMeasureSpec)
      }
    }
  }

  override fun runOnceViewBecomesReady (view: View, action: Runnable) {
    this.pendingAction = action
  }

  protected open override fun onLayout (changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
    try {
      super.onLayout(changed, left, top, right, bottom)
    } catch (e: NullPointerException) {
      handleLayoutException(e)
    }
    val action = pendingAction
    if (action != null) {
      action.run()
      pendingAction = null
    }
  }

  fun setLayoutExceptionCallback (callback: RunnableData<RuntimeException>?) {
    this.exceptionCallback = callback
  }

  protected open fun handleLayoutException (e: RuntimeException) {
    val callback = exceptionCallback
    if (callback != null) {
      callback.runWithData(e)
    } else {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        throw e
      // for some reason getChildAt(i) returned null, therefore exception occurred
      e.printStackTrace()
    }
  }

  companion object {
    @JvmStatic
    fun newParams (width: Int, height: Int): FrameLayout.LayoutParams {
      return FrameLayout.LayoutParams(width, height)
    }

    @JvmStatic
    fun newParams (width: Int, height: Int, gravity: Int): FrameLayout.LayoutParams {
      return FrameLayout.LayoutParams(width, height, gravity)
    }

    @JvmStatic
    fun newParams (width: Int, height: Int, gravity: Int, left: Int, top: Int, right: Int, bottom: Int): FrameLayout.LayoutParams {
      val params = FrameLayout.LayoutParams(width, height, gravity)
      params.leftMargin = left
      params.topMargin = top
      params.rightMargin = right
      params.bottomMargin = bottom
      return params
    }

    @JvmStatic
    fun newParams (source: ViewGroup.LayoutParams): FrameLayout.LayoutParams {
      return if (source is FrameLayout.LayoutParams) {
        newParams(source)
      } else if (source is ViewGroup.MarginLayoutParams) {
        newParams(source)
      } else {
        newParams(source.width, source.height)
      }
    }

    @JvmStatic
    fun newParams (source: ViewGroup.LayoutParams, newGravity: Int): FrameLayout.LayoutParams {
      val params: FrameLayout.LayoutParams
      if (source is FrameLayout.LayoutParams) {
        params = newParams(source)
      } else if (source is ViewGroup.MarginLayoutParams) {
        params = newParams(source)
      } else {
        params = newParams(source.width, source.height)
      }
      params.gravity = newGravity
      return params
    }

    private fun newParams (source: FrameLayout.LayoutParams): FrameLayout.LayoutParams {
      val params = FrameLayout.LayoutParams(source.width, source.height, source.gravity)
      params.leftMargin = source.leftMargin
      params.topMargin = source.topMargin
      params.rightMargin = source.rightMargin
      params.bottomMargin = source.bottomMargin
      return params
    }

    private fun newParams (source: ViewGroup.MarginLayoutParams): FrameLayout.LayoutParams {
      val params = FrameLayout.LayoutParams(source.width, source.height)
      params.leftMargin = source.leftMargin
      params.topMargin = source.topMargin
      params.rightMargin = source.rightMargin
      params.bottomMargin = source.bottomMargin
      return params
    }
  }
}
