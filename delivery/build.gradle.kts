import groovy.json.JsonSlurper

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

@Suppress("UNCHECKED_CAST")
val gsMap = JsonSlurper().parse(file("../app/google-services.json")) as Map<String, Any>
@Suppress("UNCHECKED_CAST")
val projectInfo = gsMap["project_info"] as Map<String, Any>
@Suppress("UNCHECKED_CAST")
val primaryClient = (gsMap["client"] as List<Map<String, Any>>).first()
@Suppress("UNCHECKED_CAST")
val clientInfo = primaryClient["client_info"] as Map<String, Any>
@Suppress("UNCHECKED_CAST")
val webClientId = (primaryClient["oauth_client"] as List<Map<String, Any>>)
  .first { (it["client_type"] as Number).toInt() == 3 }["client_id"] as String
@Suppress("UNCHECKED_CAST")
val apiKey = (primaryClient["api_key"] as List<Map<String, Any>>).first()["current_key"] as String

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.ansheats.delivery"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"
    buildConfigField("String", "LOCKED_ROLE", "\"DELIVERY\"")
    resValue("string", "google_app_id", clientInfo["mobilesdk_app_id"] as String)
    resValue("string", "google_api_key", apiKey)
    resValue("string", "project_id", projectInfo["project_id"] as String)
    resValue("string", "gcm_defaultSenderId", projectInfo["project_number"] as String)
    resValue("string", "google_storage_bucket", projectInfo["storage_bucket"] as String)
    resValue("string", "default_web_client_id", webClientId)
  }

  sourceSets["main"].apply {
    java.directories.add("../app/src/main/java")
    kotlin.directories.add("../app/src/main/java")
    res.directories.add("../app/src/main/res")
  }

  signingConfigs {
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    debug {
      signingConfig = signingConfigs.getByName("debugConfig")
    }
    release {
      isMinifyEnabled = false
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
    resValues = true
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.coil.compose)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.play.services.location)
  implementation(libs.stream.webrtc.android)
}
