// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.google.services) apply false
}

tasks.register("buildAnshApps") {
  group = "build"
  description = "Builds all 4 standalone AnshEats APKs and copies them to anshapps/ and src/."
  dependsOn(
    ":customer:assembleDebug",
    ":partner:assembleDebug",
    ":delivery:assembleDebug",
    ":admin:assembleDebug",
  )

  val rootPath = layout.projectDirectory.asFile.absolutePath

  doFirst {
    val keystore = File(rootPath, "debug.keystore")
    val keystoreB64 = File(rootPath, "debug.keystore.base64")
    if (!keystore.exists() && keystoreB64.exists()) {
      val cleaned = keystoreB64.readText().replace("\\s+".toRegex(), "")
      keystore.writeBytes(java.util.Base64.getDecoder().decode(cleaned))
    }
  }

  doLast {
    val outputs = listOf(
      "customer/build/outputs/apk/debug/customer-debug.apk" to "AnshEats-Customer.apk",
      "partner/build/outputs/apk/debug/partner-debug.apk" to "AnshEats-Partner.apk",
      "delivery/build/outputs/apk/debug/delivery-debug.apk" to "AnshEats-Delivery.apk",
      "admin/build/outputs/apk/debug/admin-debug.apk" to "AnshEats-Admin.apk",
    )
    listOf(File(rootPath, "anshapps"), File(rootPath, "src")).forEach { targetDir ->
      targetDir.mkdirs()
      outputs.forEach { (srcPath, destName) ->
        val srcFile = File(rootPath, srcPath)
        if (srcFile.exists()) {
          srcFile.copyTo(File(targetDir, destName), overwrite = true)
        }
      }
    }
    println("AnshApps ready in anshapps/ and src/:")
    outputs.forEach { (_, destName) -> println(" - $destName") }
  }
}

