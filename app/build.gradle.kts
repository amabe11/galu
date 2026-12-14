import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
}

val rutaFirma = providers.environmentVariable("GALU_KEYSTORE_PROPERTIES").orNull
val archivoFirma = rutaFirma?.let { file(it) }
    ?: file("${System.getProperty("user.home")}/Documents/llaves/keystore.properties")
require(rutaFirma == null || archivoFirma.isFile) { "No se encontró GALU_KEYSTORE_PROPERTIES." }
val propiedadesFirma = if (archivoFirma.isFile) {
    Properties().apply { archivoFirma.inputStream().use { load(it) } }
} else {
    null
}

fun Properties.valorFirma(clave: String): String =
    requireNotNull(getProperty(clave)?.takeIf { it.isNotBlank() }) { "Falta $clave en keystore.properties." }

android {
    namespace = "com.galu.restaurante"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.galu.restaurante"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val firmaRelease = propiedadesFirma?.let { propiedades ->
        signingConfigs.create("galuRelease") {
            storeFile = archivoFirma.parentFile.resolve(propiedades.valorFirma("storeFile"))
            storePassword = propiedades.valorFirma("storePassword")
            keyAlias = propiedades.valorFirma("keyAlias")
            keyPassword = propiedades.valorFirma("keyPassword")
        }
    }
    buildTypes {
        release {
            signingConfig = firmaRelease
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp.core)
    implementation(libs.androidx.exifinterface)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.okhttp.mockwebserver)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
