import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

fun isUsableLanIp(ip: String): Boolean {
    if (!Regex("""^(?:\d{1,3}\.){3}\d{1,3}$""").matches(ip)) return false
    if (ip.startsWith("127.")) return false
    if (ip.startsWith("169.254.")) return false
    val lastOctet = ip.substringAfterLast('.').toIntOrNull() ?: return false
    // .0 = adresse réseau, .255 = broadcast — jamais une IP d'hôte
    if (lastOctet == 0 || lastOctet == 255) return false
    return true
}

fun readApiHostOverride(): String? {
    val file = rootProject.file("local.properties")
    if (!file.exists()) return null
    val props = Properties()
    file.inputStream().use { props.load(it) }
    val host = props.getProperty("geopeople.api.host")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    // adb reverse USB : 127.0.0.1 sur le téléphone → localhost du PC
    if (host == "127.0.0.1") return host
    return host.takeIf { isUsableLanIp(it) }
}

fun runCommand(vararg command: String): String? =
    try {
        ProcessBuilder(*command)
            .redirectErrorStream(true)
            .start()
            .inputStream
            .bufferedReader()
            .readText()
            .trim()
            .ifEmpty { null }
    } catch (_: Exception) {
        null
    }

fun detectBuildMachineIp(): String {
    val os = System.getProperty("os.name").orEmpty().lowercase()

    if (os.contains("mac")) {
        listOf("en0", "en1").forEach { iface ->
            runCommand("ipconfig", "getifaddr", iface)?.let { ip ->
                if (isUsableLanIp(ip)) return ip
            }
        }
    }

    if (os.contains("win")) {
        val output = runCommand("cmd", "/c", "ipconfig") ?: ""
        Regex("""(?:(?:IPv4|Adresse IPv4)[^:]*:\s*)(\d{1,3}(?:\.\d{1,3}){3})""", RegexOption.IGNORE_CASE)
            .findAll(output)
            .map { it.groupValues[1] }
            .firstOrNull { isUsableLanIp(it) }
            ?.let { return it }
    }

    if (os.contains("linux") || os.contains("nix")) {
        runCommand("sh", "-c", "ip -4 -o addr show scope global | awk '{print $4}' | cut -d/ -f1")
            ?.lineSequence()
            ?.map { it.trim() }
            ?.firstOrNull { isUsableLanIp(it) }
            ?.let { return it }

        runCommand("hostname", "-I")
            ?.split(Regex("""\s+"""))
            ?.firstOrNull { isUsableLanIp(it) }
            ?.let { return it }
    }

    return "10.0.2.2"
}

// geopeople.api.host dans local.properties :
// - IP LAN du PC (ex. 172.20.10.2) si le téléphone peut joindre le PC sur le même réseau
// - 127.0.0.1 avec « adb reverse tcp:8080 tcp:8080 » (USB / hotspot iPhone)
val apiHost: String = (readApiHostOverride() ?: detectBuildMachineIp()).also {
    println("GeoPeople: API_HOST=$it (émulateur → 10.0.2.2 à l'exécution ; override → geopeople.api.host)")
}

android {
    namespace = "fr.android.geopeople"
    compileSdk = 36

    defaultConfig {
        applicationId = "fr.android.geopeople"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        buildToolsVersion = "36.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "API_HOST", "\"$apiHost\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation("org.osmdroid:osmdroid-android:6.1.20")
    implementation("androidx.activity:activity-ktx:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.navigation:navigation-compose:2.9.8")
    implementation("androidx.compose.material:material-icons-extended:1.6.0")
}
