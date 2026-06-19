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

package me.vkryl.android

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.telephony.TelephonyManager
import androidx.annotation.IntDef
import androidx.core.content.ContextCompat
import me.vkryl.core.contains
import me.vkryl.core.isEmpty
import me.vkryl.core.mergeLong
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader

internal object EmulatorDetector {
  private fun interface Test<T> {
    fun runTest (data: T): Boolean
  }

  private var testDetails = 0

  fun runTests (context: Context, allowUnsafe: Boolean): Long {
    val advancedTests = mutableListOf<Test<Context>>(
      Test { isTestLabDevice(it) },
      Test { runBasicTests(it) },
      Test { AppInstallationUtil.isInstalledByEmulatorSoftware(it) },
      Test { runPackageNameTest(it) },
      Test { runBstTest(it) },
      Test { runTelephonyTests(it) },
      Test { runPopularEmulatorsTest(it) },
      Test { runQemuDriversTest(it) },
      Test { runPipesTest(it) },
      Test { runX86EmulatorTest(it) },
      Test { runEmuInputDevicesTest(it) }
    )
    if (allowUnsafe) {
      advancedTests.add(Test { runIpTest(it) })
    }
    var index = 0
    for (test in advancedTests) {
      testDetails = 0
      val testId = ++index
      try {
        val result = test.runTest(context)
        if (result) {
          return mergeLong(testDetails, testId)
        }
      } catch (ignored: Throwable) { }
    }
    return 0
  }

  private fun runBasicTests (context: Context): Boolean {
    var rating = 0

    if (Build.PRODUCT.contains("sdk") ||
      Build.PRODUCT.contains("Andy") ||
      Build.PRODUCT.contains("ttVM_Hdragon") ||
      Build.PRODUCT.contains("google_sdk") ||
      Build.PRODUCT.contains("Droid4X") ||
      Build.PRODUCT.contains("nox") ||
      Build.PRODUCT.contains("sdk_x86") ||
      Build.PRODUCT.contains("sdk_google") ||
      Build.PRODUCT.contains("vbox86p")) {
      rating++
    }

    if (Build.MANUFACTURER == "unknown" ||
      Build.MANUFACTURER == "Genymotion" ||
      Build.MANUFACTURER.contains("Andy") ||
      Build.MANUFACTURER.contains("MIT") ||
      Build.MANUFACTURER.contains("nox") ||
      Build.MANUFACTURER.contains("TiantianVM")) {
      rating++
    }

    if (Build.BRAND == "generic" ||
      Build.BRAND == "generic_x86" ||
      Build.BRAND == "TTVM" ||
      Build.BRAND.contains("Andy")) {
      rating++
    }

    if (Build.DEVICE.contains("generic") ||
      Build.DEVICE.contains("generic_x86") ||
      Build.DEVICE.contains("Andy") ||
      Build.DEVICE.contains("ttVM_Hdragon") ||
      Build.DEVICE.contains("Droid4X") ||
      Build.DEVICE.contains("nox") ||
      Build.DEVICE.contains("generic_x86_64") ||
      Build.DEVICE.contains("vbox86p")) {
      rating++
    }

    if (Build.MODEL == "sdk" ||
      Build.MODEL == "google_sdk" ||
      Build.MODEL.contains("Droid4X") ||
      Build.MODEL.contains("TiantianVM") ||
      Build.MODEL.contains("Andy") ||
      Build.MODEL == "Android SDK built for x86_64" ||
      Build.MODEL == "Android SDK built for x86") {
      rating++
    }

    if (Build.HARDWARE == "goldfish" ||
      Build.HARDWARE == "vbox86" ||
      Build.HARDWARE.contains("nox") ||
      Build.HARDWARE.contains("ttVM_x86")) {
      rating++
    }

    if (Build.FINGERPRINT.contains("generic/sdk/generic") ||
      Build.FINGERPRINT.contains("generic_x86/sdk_x86/generic_x86") ||
      Build.FINGERPRINT.contains("Andy") ||
      Build.FINGERPRINT.contains("ttVM_Hdragon") ||
      Build.FINGERPRINT.contains("generic_x86_64") ||
      Build.FINGERPRINT.contains("generic/google_sdk/generic") ||
      Build.FINGERPRINT.contains("vbox86p") ||
      Build.FINGERPRINT.contains("generic/vbox86p/vbox86p")) {
      rating++
    }

    return rating > 3
  }

  private val PACKAGE_NAMES = arrayOf(
    "com.google.android.launcher.layouts.genymotion",
    "com.bluestacks",
    "com.bignox.app",
    "com.vphone.launcher"
  )

  private fun runPackageNameTest (context: Context): Boolean {
    val packageManager = context.packageManager
    for (packageName in PACKAGE_NAMES) {
      val tryIntent = packageManager.getLaunchIntentForPackage(packageName)
      if (tryIntent != null) {
        val resolveInfos = packageManager.queryIntentActivities(tryIntent, PackageManager.MATCH_DEFAULT_ONLY)
        if (resolveInfos.isNotEmpty()) {
          return true
        }
      }
    }
    return false
  }

  private fun runBstTest (context: Context): Boolean {
    val sharedFolder = File(Environment
      .getExternalStorageDirectory().toString()
      + File.separatorChar
      + "windows"
      + File.separatorChar
      + "BstSharedFolder")
    return sharedFolder.exists()
  }

  private val OPENGL_RENDERERS = arrayOf(
    "android emulator", "bluestacks", "genymotion",
    "translator", "droid4x", "koplayer", "ldplayer",
    "primeos", "smartgaga"
    // "andy", "nox", "memu", "mumu",
  )

  fun isEmulatedOpenGLRenderer (renderer: String?): Boolean {
    if (isEmpty(renderer)) {
      return false
    }
    val lowered = renderer!!.lowercase()
    for (knownRenderer in OPENGL_RENDERERS) {
      if (lowered.contains(knownRenderer)) {
        return true
      }
    }
    return false
  }

  private fun runTelephonyTests (context: Context): Boolean {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
      return false
    }
    val packageManager = context.packageManager
    if (!packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) {
      return false
    }

    val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    val tests = listOf<Test<TelephonyManager>>(
      Test { testOperatorName(it) },
      Test { testPhoneNumber(it) },
      Test { testDeviceId(it) },
      Test { testSubscriberId(it) }
    )
    var index = 0
    for (test in tests) {
      try {
        val result = test.runTest(telephonyManager)
        if (result) {
          testDetails = index
          return true
        }
      } catch (ignored: Throwable) { }
      index++
    }
    return false
  }

  private const val OPERATOR_NAME = "android"

  private fun testOperatorName (telephonyManager: TelephonyManager): Boolean {
    val operatorName = telephonyManager.networkOperatorName
    return !isEmpty(operatorName) && OPERATOR_NAME == operatorName
  }

  private val PHONE_NUMBERS = arrayOf(
    "15555215554", "15555215556", "15555215558", "15555215560", "15555215562", "15555215564",
    "15555215566", "15555215568", "15555215570", "15555215572", "15555215574", "15555215576",
    "15555215578", "15555215580", "15555215582", "15555215584"
  )

  @Suppress("DEPRECATION")
  private fun testPhoneNumber (telephonyManager: TelephonyManager): Boolean {
    val phoneNumber = telephonyManager.line1Number
    return !isEmpty(phoneNumber) && contains(PHONE_NUMBERS, phoneNumber)
  }

  private val DEVICE_IDS = arrayOf(
    "000000000000000",
    "e21833235b6eef10",
    "012345678912345"
  )

  @Suppress("DEPRECATION")
  private fun testDeviceId (telephonyManager: TelephonyManager): Boolean {
    val deviceId = telephonyManager.deviceId
    return !isEmpty(deviceId) && contains(DEVICE_IDS, deviceId.lowercase())
  }

  private val SUBSCRIBER_IDS = arrayOf(
    "310260000000000"
  )

  private fun testSubscriberId (telephonyManager: TelephonyManager): Boolean {
    val subscriberId = telephonyManager.subscriberId
    return !isEmpty(subscriberId) && contains(SUBSCRIBER_IDS, subscriberId)
  }

  // QEMU Drivers

  private val QEMU_DRIVERS = arrayOf("goldfish")

  private fun runQemuDriversTest (context: Context): Boolean {
    val driverFiles = arrayOf(
      File("/proc/tty/drivers"),
      File("/proc/cpuinfo")
    )
    for (driverFile in driverFiles) {
      if (driverFile.exists() && driverFile.canRead()) {
        val data = ByteArray(1024)
        try {
          FileInputStream(driverFile).use { input ->
            var bytesRead = 0
            while (input.read(data).also { bytesRead = it } != -1) {
              val driverData = String(data, 0, bytesRead, Charsets.UTF_8)
              for (knownQemuDriver in QEMU_DRIVERS) {
                if (driverData.contains(knownQemuDriver)) {
                  return true
                }
              }
            }
          }
        } catch (ignored: Throwable) { }
      }
    }
    return false
  }

  @Retention(AnnotationRetention.SOURCE)
  @IntDef(
    EmulatorType.GENYMOTION,
    EmulatorType.ANDY,
    EmulatorType.NOX,
    EmulatorType.BLUESTACKS,
    EmulatorType.PIPES,
    EmulatorType.X86
  )
  private annotation class EmulatorType {
    companion object {
      const val GENYMOTION = 1
      const val ANDY = 2
      const val NOX = 3
      const val BLUESTACKS = 4
      const val PIPES = 5
      const val X86 = 6
    }
  }

  private fun testFiles (context: Context, targets: Array<String>, @EmulatorType type: Int): Boolean {
    for (pipe in targets) {
      val qemuFile: File =
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
          if ((pipe.contains("/") && type == EmulatorType.NOX) || type == EmulatorType.BLUESTACKS) {
            File(Environment.getExternalStorageDirectory().toString() + pipe)
          } else {
            File(pipe)
          }
        } else {
          File(pipe)
        }
      if (qemuFile.exists()) {
        return true
      }
    }
    return false
  }

  private val GENYMOTION_FILES = arrayOf(
    "/dev/socket/genyd",
    "/dev/socket/baseband_genyd"
  )

  private val ANDY_FILES = arrayOf(
    "fstab.andy",
    "ueventd.andy.rc"
  )

  private val NOX_FILES = arrayOf(
    "fstab.nox",
    "init.nox.rc",
    "ueventd.nox.rc",
    "/BigNoxGameHD",
    "/YSLauncher"
  )

  private val BLUESTACKS_FILES = arrayOf(
    "/Android/data/com.bluestacks.home",
    "/Android/data/com.bluestacks.settings"
  )

  private fun runPopularEmulatorsTest (context: Context): Boolean {
    return testFiles(context, GENYMOTION_FILES, EmulatorType.GENYMOTION) ||
      testFiles(context, ANDY_FILES, EmulatorType.ANDY) ||
      testFiles(context, NOX_FILES, EmulatorType.NOX) ||
      testFiles(context, BLUESTACKS_FILES, EmulatorType.BLUESTACKS)
  }

  private val PIPES = arrayOf(
    "/dev/socket/qemud",
    "/dev/qemu_pipe"
  )

  private fun runPipesTest (context: Context): Boolean {
    return testFiles(context, PIPES, EmulatorType.PIPES)
  }

  private val X86_FILES = arrayOf(
    "ueventd.android_x86.rc",
    "x86.prop",
    "ueventd.ttVM_x86.rc",
    "init.ttVM_x86.rc",
    "fstab.ttVM_x86",
    "fstab.vbox86",
    "init.vbox86.rc",
    "ueventd.vbox86.rc"
  )

  private fun runX86EmulatorTest (context: Context): Boolean {
    return testQEmuProps(context) && testFiles(context, X86_FILES, EmulatorType.X86)
  }

  // IP Address

  private const val IP = "10.0.2.15"

  private fun runIpTest (context: Context): Boolean {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.INTERNET) != PackageManager.PERMISSION_GRANTED) {
      return false
    }
    var ipDetected = false
    val args = arrayOf("/system/bin/netcfg")
    val stringBuilder = StringBuilder()
    try {
      val builder = ProcessBuilder(*args)
      builder.directory(File("/system/bin/"))
      builder.redirectErrorStream(true)
      val process = builder.start()
      process.inputStream.use { input ->
        val re = ByteArray(1024)
        var bytesRead = 0
        while (input.read(re).also { bytesRead = it } != -1) {
          stringBuilder.append(String(re, 0, bytesRead, Charsets.UTF_8))
        }
      }
    } catch (t: Throwable) {
      t.printStackTrace()
    }

    val netData = stringBuilder.toString()

    if (!isEmpty(netData)) {
      val array = netData.split("\n")
      for (lan in array) {
        if ((lan.contains("wlan0") || lan.contains("tunl0") || lan.contains("eth0")) && lan.contains(IP)) {
          ipDetected = true
          break
        }
      }
    }
    return ipDetected
  }

  // QEMU Properties

  private class Property (val name: String, val seekValue: String?)

  private val QEMU_PROPERTIES = arrayOf(
    Property("init.svc.qemud", null),
    Property("init.svc.qemu-props", null),
    Property("qemu.hw.mainkeys", null),
    Property("qemu.sf.fake_camera", null),
    Property("qemu.sf.lcd_density", null),
    Property("ro.bootloader", "unknown"),
    Property("ro.bootmode", "unknown"),
    Property("ro.hardware", "goldfish"),
    Property("ro.kernel.android.qemud", null),
    Property("ro.kernel.qemu.gles", null),
    Property("ro.kernel.qemu", "1"),
    Property("ro.product.device", "generic"),
    Property("ro.product.model", "sdk"),
    Property("ro.product.name", "sdk"),
    Property("ro.serialno", null)
  )

  private const val MIN_PROPERTIES_THRESHOLD = 5

  private fun getSystemProperty (context: Context, property: String): String? {
    try {
      val classLoader = context.classLoader
      @Suppress("PrivateApi")
      val systemProperties = classLoader.loadClass("android.os.SystemProperties")
      val get = systemProperties.getMethod("get", String::class.java)
      return get.invoke(systemProperties, property) as String?
    } catch (exception: Exception) {
      // empty catch
    }
    return null
  }

  private fun testQEmuProps (context: Context): Boolean {
    var foundProps = 0
    for (property in QEMU_PROPERTIES) {
      val propertyValue = getSystemProperty(context, property.name)
      if (propertyValue != null && (property.seekValue == null || propertyValue.contains(property.seekValue))) {
        foundProps++
      }
    }
    return foundProps >= MIN_PROPERTIES_THRESHOLD
  }

  // EMU Input devices

  private const val NAME_PREFIX = "N: Name=\""
  private const val INPUT_DEVICES_FILE = "/proc/bus/input/devices"
  private val RESTRICTED_DEVICES = arrayOf(
    "bluestacks", "memuhyperv", "virtualbox"
  )

  private fun runEmuInputDevicesTest (context: Context): Boolean {
    val deviceNames = getEmuInputDevicesNames()

    if (deviceNames != null && deviceNames.isNotEmpty()) {
      for (deviceName in deviceNames) {
        for (restrictedDeviceName in RESTRICTED_DEVICES) {
          if (deviceName.lowercase().contains(restrictedDeviceName)) {
            return true
          }
        }
      }
    }

    return false
  }

  private fun getEmuInputDevicesNames (): List<String>? {
    val devicesFile = File(INPUT_DEVICES_FILE)

    if (!devicesFile.canRead()) {
      return null
    }

    val lines = ArrayList<String>()
    try {
      BufferedReader(InputStreamReader(FileInputStream(devicesFile))).use { r ->
        var line: String? = null
        while (r.readLine().also { line = it } != null) {
          val currentLine = line!!
          if (currentLine.startsWith(NAME_PREFIX)) {
            val name = currentLine.substring(NAME_PREFIX.length, currentLine.length - 1)
            if (!isEmpty(name)) {
              lines.add(name)
            }
          }
        }
      }
    } catch (ignored: Throwable) { }
    return lines
  }
}
