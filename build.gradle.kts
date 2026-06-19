plugins {
  id(libs.plugins.android.library.get().pluginId)
  id("tgx-module")
}

dependencies {
  implementation(libs.androidx.core.ktx)
  implementation(project(":vkryl:core"))
}

android {
  namespace = "me.vkryl.android"
}