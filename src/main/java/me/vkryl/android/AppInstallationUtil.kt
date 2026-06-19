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

import android.content.Context
import android.os.Build
import androidx.annotation.IntDef
import me.vkryl.core.isEmpty

object AppInstallationUtil {
  const val VENDOR_GOOGLE_PLAY = "com.android.vending"
  const val VENDOR_GALAXY_STORE = "com.sec.android.app.samsungapps"
  const val VENDOR_HUAWEI_APPGALLERY = "com.huawei.appmarket"
  const val VENDOR_AMAZON_APPSTORE = "com.amazon.venezia"
  const val VENDOR_MEMU_PLAYER_1 = "com.microvirt.download"
  const val VENDOR_MEMU_PLAYER_2 = "com.microvirt.tools"

  @Retention(AnnotationRetention.SOURCE)
  @IntDef(
    InstallerId.UNKNOWN,
    InstallerId.GOOGLE_PLAY,
    InstallerId.GALAXY_STORE,
    InstallerId.HUAWEI_APPGALLERY,
    InstallerId.AMAZON_APPSTORE,
    InstallerId.MEMU_EMULATOR
  )
  annotation class InstallerId {
    companion object {
      const val UNKNOWN = 0
      const val GOOGLE_PLAY = 1
      const val GALAXY_STORE = 2
      const val HUAWEI_APPGALLERY = 3
      const val AMAZON_APPSTORE = 4
      const val MEMU_EMULATOR = 5
    }
  }

  private var installerId: Int? = null

  @JvmStatic
  @InstallerId
  @Synchronized
  fun getInstallerId (context: Context): Int {
    if (installerId == null) {
      installerId = getInstallerIdImpl(context)
    }
    return installerId!!
  }

  @InstallerId
  private fun toInstallerId (packageName: String?): Int {
    if (!isEmpty(packageName)) {
      when (packageName) {
        VENDOR_GOOGLE_PLAY -> return InstallerId.GOOGLE_PLAY
        VENDOR_GALAXY_STORE -> return InstallerId.GALAXY_STORE
        VENDOR_HUAWEI_APPGALLERY -> return InstallerId.HUAWEI_APPGALLERY
        VENDOR_AMAZON_APPSTORE -> return InstallerId.AMAZON_APPSTORE
        VENDOR_MEMU_PLAYER_1, VENDOR_MEMU_PLAYER_2 -> return InstallerId.MEMU_EMULATOR
      }
    }
    return InstallerId.UNKNOWN
  }

  @InstallerId
  private fun getInstallerIdImpl (context: Context): Int {
    val installerPackageName = getInstallerPackageName(context)
    return toInstallerId(installerPackageName)
  }

  // Checks initiator and installer id for current app installation

  @JvmStatic
  fun getInitiatorPackageName (context: Context): String? {
    val packageName = context.packageName
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      try {
        val sourceInfo = context.packageManager.getInstallSourceInfo(packageName)
        val initiatingId = sourceInfo.initiatingPackageName
        if (!isEmpty(initiatingId)) {
          return initiatingId
        }
      } catch (t: Throwable) {
        android.util.Log.e("x-core", "Unable to determine initiator package name", t)
        t.printStackTrace()
      }
    }
    return null
  }

  @JvmStatic
  @Suppress("DEPRECATION")
  fun getInstallerPackageName (context: Context): String? {
    val packageName = context.packageName
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      try {
        val sourceInfo = context.packageManager.getInstallSourceInfo(packageName)
        val installerId = sourceInfo.installingPackageName
        if (!isEmpty(installerId)) {
          return installerId
        }
        val initiatingId = sourceInfo.initiatingPackageName
        if (!isEmpty(initiatingId)) {
          return initiatingId
        }
      } catch (t: Throwable) {
        android.util.Log.e("x-core", "Unable to determine installer package via modern API", t)
        t.printStackTrace()
      }
    }
    return try {
      val installerPackageName = context.packageManager.getInstallerPackageName(packageName)
      if (isEmpty(installerPackageName)) null else installerPackageName
    } catch (t: Throwable) {
      android.util.Log.e("x-core", "Unable to determine installer package", t)
      null
    }
  }

  @JvmStatic
  fun prettifyPackageName (packageName: String): String {
    return when (toInstallerId(packageName)) {
      InstallerId.UNKNOWN -> packageName
      InstallerId.GOOGLE_PLAY -> "Google Play"
      InstallerId.GALAXY_STORE -> "Galaxy Store"
      InstallerId.HUAWEI_APPGALLERY -> "Huawei AppGallery"
      InstallerId.AMAZON_APPSTORE -> "Amazon AppStore"
      InstallerId.MEMU_EMULATOR -> "MEmu Emulator"
      else -> throw UnsupportedOperationException()
    }
  }

  // Checks whether app is installed from unofficial source (e.g. directly via an APK)

  @JvmStatic
  fun isAppSideLoaded (context: Context): Boolean {
    return when (getInstallerId(context)) {
      InstallerId.UNKNOWN, InstallerId.MEMU_EMULATOR -> true
      else -> false
    }
  }

  // Checks whether app is installed by emulator software

  @JvmStatic
  fun isInstalledByEmulatorSoftware (context: Context): Boolean {
    return getInstallerId(context) == InstallerId.MEMU_EMULATOR
  }

  // Do not allow in-app updates from Google Play, if we are installed from market that doesn't allow it

  @JvmStatic
  fun allowInAppGooglePlayUpdates (context: Context): Boolean {
    return when (getInstallerId(context)) {
      InstallerId.UNKNOWN, InstallerId.GOOGLE_PLAY, InstallerId.MEMU_EMULATOR ->
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
      InstallerId.GALAXY_STORE, InstallerId.HUAWEI_APPGALLERY, InstallerId.AMAZON_APPSTORE -> false
      else -> throw UnsupportedOperationException()
    }
  }

  // Do not allow in-app updates via Telegram channel, unless it's a direct APK installation

  @JvmStatic
  fun allowInAppTelegramUpdates (context: Context): Boolean {
    return when (getInstallerId(context)) {
      InstallerId.UNKNOWN, InstallerId.MEMU_EMULATOR -> true
      InstallerId.AMAZON_APPSTORE, InstallerId.GALAXY_STORE, InstallerId.GOOGLE_PLAY, InstallerId.HUAWEI_APPGALLERY -> false
      else -> throw UnsupportedOperationException()
    }
  }

  // Do not allow non-store URLs for compliance

  class DownloadUrl (@InstallerId @JvmField val installerId: Int, @JvmField val url: String?) {
    constructor(url: String?) : this(InstallerId.UNKNOWN, url)
  }

  class PublicMarketUrls (
    @JvmField val defaultDownloadUrl: String?,
    @JvmField val googlePlayUrl: String?,
    @JvmField val galaxyStoreUrl: String?,
    @JvmField val huaweiAppGalleryUrl: String?,
    @JvmField val amazonAppStoreUrl: String?
  ) {
    fun toDownloadUrl (@InstallerId installerId: Int, serverSuggestedDownloadUrl: String?): DownloadUrl {
      when (installerId) {
        InstallerId.UNKNOWN, InstallerId.MEMU_EMULATOR -> { } // primary distribution channel, no need to force URL.
        InstallerId.GOOGLE_PLAY ->
          if (!isEmpty(googlePlayUrl)) return DownloadUrl(installerId, googlePlayUrl)
        InstallerId.GALAXY_STORE ->
          if (!isEmpty(galaxyStoreUrl)) return DownloadUrl(installerId, galaxyStoreUrl)
        InstallerId.HUAWEI_APPGALLERY ->
          if (!isEmpty(huaweiAppGalleryUrl)) return DownloadUrl(installerId, huaweiAppGalleryUrl)
        InstallerId.AMAZON_APPSTORE ->
          if (!isEmpty(amazonAppStoreUrl)) return DownloadUrl(installerId, amazonAppStoreUrl)
      }
      if (!isEmpty(serverSuggestedDownloadUrl)) {
        return DownloadUrl(InstallerId.UNKNOWN, serverSuggestedDownloadUrl)
      }
      if (!isEmpty(defaultDownloadUrl)) {
        return DownloadUrl(InstallerId.UNKNOWN, defaultDownloadUrl)
      }
      throw UnsupportedOperationException()
    }
  }
}
