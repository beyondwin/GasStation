import java.net.URI

plugins {
    id("gasstation.android.application.compose")
    id("gasstation.android.hilt")
}

val opinetApiKey = providers.gradleProperty("opinet.apikey").orElse("").get()
val stationEndpointMode = providers.gradleProperty("gasstation.stationEndpointMode").orElse("direct")
val proxyBaseUrl = providers.gradleProperty("gasstation.proxyBaseUrl").orElse("")

val verifyProdDeployment = tasks.register("verifyProdDeployment") {
    group = "verification"
    description = "Check endpoint configuration for a deployable production build."
    val mode = stationEndpointMode.get().lowercase()
    val hasKey = opinetApiKey.isNotBlank()
    val proxy = proxyBaseUrl.get()
    doLast {
        when (mode) {
            "direct" -> check(hasKey) { "Direct prod deployment requires opinet.apikey." }

            "proxy" -> {
                val url = runCatching { URI(proxy) }.getOrNull()
                check(
                    url != null && url.scheme == "https" && !url.host.isNullOrBlank() &&
                        url.userInfo == null && url.query == null && url.fragment == null &&
                        (url.path.isEmpty() || url.path.endsWith("/")) && (url.port == -1 || url.port in 1..65535),
                ) { "Prod deployment requires a valid HTTPS gasstation.proxyBaseUrl ending with /." }
            }

            else -> error("Unknown gasstation.stationEndpointMode. Choose direct or proxy.")
        }
    }
}

if (providers.gradleProperty("gasstation.deployment").orNull == "true") {
    tasks.matching { it.name == "preProdReleaseBuild" }.configureEach { dependsOn(verifyProdDeployment) }
}

android {
    namespace = "com.gasstation"
    flavorDimensions += "environment"

    defaultConfig {
        applicationId = "com.gasstation"
        versionCode = 13
        versionName = "1.6.1"
        testInstrumentationRunnerArguments["clearPackageData"] = "true"
        buildConfigField("String", "STATION_ENDPOINT_MODE", "\"${stationEndpointMode.get()}\"")
        buildConfigField("String", "PROXY_BASE_URL", "\"${proxyBaseUrl.get()}\"")
    }

    productFlavors {
        create("demo") {
            dimension = "environment"
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
            testInstrumentationRunner = "com.gasstation.HiltTestRunner"
            testInstrumentationRunnerArguments["useTestStorageService"] = "true"
            buildConfigField("boolean", "DEMO_MODE", "true")
            buildConfigField("String", "OPINET_API_KEY", "\"\"")
        }
        create("prod") {
            dimension = "environment"
            buildConfigField("boolean", "DEMO_MODE", "false")
            val directKey = if (stationEndpointMode.get().equals("proxy", ignoreCase = true)) "" else opinetApiKey
            buildConfigField("String", "OPINET_API_KEY", "\"$directKey\"")
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }

        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
            isProfileable = true
        }
    }

    packaging {
        // proj4j and jakarta.inject-api both ship this attribution file; keep both texts.
        resources.merges += "META-INF/NOTICE.md"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
    }

    sourceSets.getByName("androidTest").kotlin.directories.add("src/testDemo/java/com/gasstation/test/shared")
    sourceSets.getByName("androidTestDemo").kotlin.directories.add("src/demoAndroidTest/kotlin")
}

// AppIconSourceContractTest compares the launcher vectors with the approved SVG.
tasks.withType<Test>().configureEach {
    inputs.file(rootProject.layout.projectDirectory.file("web/demo/assets/mark.svg"))
        .withPropertyName("approvedAppIcon")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    implementation(project(":core:database"))
    implementation(project(":core:location"))
    implementation(project(":core:model"))
    implementation(project(":core:observability"))
    implementation(project(":core:network"))
    implementation(project(":domain:settings"))
    implementation(project(":domain:station"))
    implementation(project(":data:settings"))
    implementation(project(":data:station"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:station-list"))
    implementation(project(":feature:watchlist"))
    implementation(project(":core:designsystem"))

    implementation(libs.timber)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.profileinstaller)

    testImplementation(libs.hilt.android.testing)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)
    testImplementation(libs.androidx.navigation.testing)
    testImplementation(libs.androidx.test.rules)
    kspTest(libs.hilt.android.compiler)

    androidTestImplementation(project(":domain:location"))
    androidTestImplementation(libs.hilt.android.testing)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.uiautomator)
    androidTestUtil(libs.androidx.test.orchestrator)
    androidTestUtil(libs.androidx.test.services)
    kspAndroidTest(libs.hilt.android.compiler)
}
