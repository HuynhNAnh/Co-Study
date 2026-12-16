import java.io.StringReader
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    id("com.google.devtools.ksp") version "2.3.6"
}

fun loadSecretProperty(key: String): String {
    val fromGradleProp = providers.gradleProperty(key).orNull?.trim().orEmpty()
    if (fromGradleProp.isNotEmpty()) return fromGradleProp

    val candidateFiles = listOf("supabase.properties", "local.properties")
    for (fileName in candidateFiles) {
        val content = providers.fileContents(rootProject.layout.projectDirectory.file(fileName)).asText.orNull
        if (!content.isNullOrBlank()) {
            val props = Properties().apply { load(StringReader(content)) }
            val value = props.getProperty(key)?.trim().orEmpty()
            if (value.isNotEmpty()) return value
        }
    }
    return ""
}

fun escapeBuildConfigString(value: String): String {
    return value.replace("\\", "\\\\").replace("\"", "\\\"")
}

val supabaseUrl = escapeBuildConfigString(loadSecretProperty("SUPABASE_URL"))
val supabaseAnonKey = escapeBuildConfigString(
    loadSecretProperty("SUPABASE_ANON_KEY").ifEmpty { loadSecretProperty("SUPABASE_PUBLISHABLE_KEY") }
)

android {
    namespace = "com.ute.co_study"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.ute.co_study"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    val roomVersion = "2.8.4"
    val lifecycleVersion = "2.10.0"
    val retrofitVersion = "2.11.0"
    val okHttpVersion = "4.12.0"

    // Room Persistence Library + KSP (Offline Cache - Single Source of Truth)
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // REST API (Retrofit 2 + Gson + OkHttp) cho Supabase PostgREST, Storage & Realtime WebSocket
    implementation("com.squareup.retrofit2:retrofit:$retrofitVersion")
    implementation("com.squareup.retrofit2:converter-gson:$retrofitVersion")
    implementation("com.squareup.okhttp3:okhttp:$okHttpVersion")
    implementation("com.squareup.okhttp3:logging-interceptor:$okHttpVersion")

    // Tải & cache ảnh từ Supabase Storage URL / tệp cục bộ
    implementation("io.coil-kt:coil:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // Fragment, RecyclerView & Lifecycle (ViewModel + LiveData)
    implementation("androidx.fragment:fragment-ktx:1.8.9")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:$lifecycleVersion")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:$lifecycleVersion")

    // Core AndroidX & Material UI
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation("androidx.room:room-testing:$roomVersion")
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
