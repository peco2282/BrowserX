import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
  id("org.jetbrains.kotlin.jvm")
  id("org.jetbrains.changelog")
  id("org.jetbrains.intellij.platform")
  idea
}

repositories {
  mavenCentral()
  intellijPlatform {
    defaultRepositories()
    jetbrainsRuntime()
  }
}

// Read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
dependencies {
  testImplementation(libs.junit)

  // IntelliJ Platform Gradle Plugin Dependencies Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html
  intellijPlatform {
    intellijIdea("2026.2")

    jetbrainsRuntime()
    bundledModule("intellij.platform.ui.jcef")
    testFramework(TestFrameworkType.Platform)

    // Add plugin dependencies for compilation here, for example:
    // bundledPlugin("com.intellij.java")
  }
  compileOnly("com.jetbrains.intellij.libraries:libraries-jcef:261.26222.72")
//  compileOnly("com.jetbrains.intellij.libraries:libraries-jcef:262.8665.258")
}

idea {
  module {
    isDownloadSources = true
    isDownloadJavadoc = true
  }
}
