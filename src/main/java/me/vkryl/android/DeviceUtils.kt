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

@file:JvmName("DeviceUtils")

package me.vkryl.android

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager

/**
 * Detects if app is currently running on emulator, or real device.
 * @return 0 if current device is a real device, non-zero value in other cases
 */
fun detectEmulator (activity: Activity, allowUnsafe: Boolean): Long {
  val context = activity.applicationContext
  return EmulatorDetector.runTests(context, allowUnsafe)
}

fun isApplicationInstalled (context: Context, packageName: String, allowPastInstallations: Boolean): Boolean {
  return try {
    var flags = 0
    if (allowPastInstallations) {
      flags = flags or PackageManager.MATCH_UNINSTALLED_PACKAGES
    }
    context.packageManager.getApplicationInfo(packageName, flags)
    true
  } catch (t: Throwable) {
    false
  }
}

fun isTestLabDevice (context: Context): Boolean {
  try {
    val testLabSetting = android.provider.Settings.System.getString(context.contentResolver, "firebase.test.lab")
    return "true" == testLabSetting
  } catch (ignored: Throwable) { }
  return false
}
