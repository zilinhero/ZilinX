plugins { id("com.android.application") }
android {
    namespace = "io.github.zilinhero.zilinx"
    compileSdk = 37
    defaultConfig {
        applicationId = "io.github.zilinhero.zilinx"
        minSdk = 32
        targetSdk = 36
        versionCode = 17
        versionName = "3.0.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging { resources { merges += "META-INF/xposed/*" } }
    buildTypes { release { isMinifyEnabled = false } }
}
dependencies {
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("io.github.libxposed:service:102.0.0")
}
