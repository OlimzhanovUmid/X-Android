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
 * File created on 03/10/18
 */

package me.vkryl.android.util

import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.View

class ViewHandler : Handler(Looper.getMainLooper()) {
  fun invalidate (view: View, delay: Long) {
    val msg = Message.obtain(this, ACTION_INVALIDATE, view)
    if (delay > 0) {
      sendMessageDelayed(msg, delay)
    } else {
      sendMessage(msg)
    }
  }

  fun cancelInvalidate (view: View) {
    removeMessages(ACTION_INVALIDATE, view)
  }

  override fun handleMessage (msg: Message) {
    when (msg.what) {
      ACTION_INVALIDATE -> {
        val obj = msg.obj
        if (obj is View) {
          obj.invalidate()
        } else if (obj is ViewProvider) {
          obj.invalidate()
        }
      }
    }
  }

  companion object {
    private const val ACTION_INVALIDATE = 0
    private const val ACTION_REQUEST_LAYOUT = 1
  }
}
