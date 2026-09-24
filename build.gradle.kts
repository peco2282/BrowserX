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
  compileOnly("org.jetbrains.intellij.deps.jcef:jcef:137.0.17-gf354b0e-chromium-137.0.7151.104-api-1.21-261-b50")
}

idea {
  module {
    isDownloadSources = true
    isDownloadJavadoc = true
  }
}
