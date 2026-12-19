import java.nio.file.Files
import java.nio.file.Path as NioPath
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.jvm.toolchain.JvmVendorSpec

plugins {
    `kotlin-dsl`
}

val testKitAapt2Version = "9.4.1-15978811"

// 159 MB. Without this seed every run downloads it again, and Maven Central answers 429.
val testKitRobolectricRuntime = "org.robolectric/nativeruntime-dist-compat/1.0.20"
val testKitAapt2Artifacts =
    mapOf(
        "aapt2-$testKitAapt2Version-linux.jar" to
            "f5bebd466ecf14d341fd465f2756a16d86052f29eb4532003d5ff7bcffd08de5",
        "aapt2-$testKitAapt2Version-osx.jar" to
            "eb93ce9d0fa121333f12395b3ab30822c5cdb9155737f20d342fe71809757059",
        "aapt2-$testKitAapt2Version.pom" to
            "8a84707f3dcf60c5ab7fd4638f60dafdf9d0345217e3b35141628f00684e55d0",
    )

fun NioPath.sha256(): String =
    MessageDigest
        .getInstance("SHA-256")
        .digest(Files.readAllBytes(this))
        .joinToString("") { byte -> "%02x".format(byte) }

fun deleteClosedTree(root: NioPath) {
    if (!Files.exists(root)) return
    check(Files.isDirectory(root) && !Files.isSymbolicLink(root)) {
        "TestKit read-only dependency-cache output is unsafe: $root"
    }
    val paths = Files.walk(root).use { stream -> stream.toList() }
    paths.forEach { path ->
        check(!Files.isSymbolicLink(path)) {
            "TestKit read-only dependency-cache output contains a symbolic link: $path"
        }
    }
    paths.asReversed().forEach(Files::delete)
}

fun copyClosedCacheTree(
    source: NioPath,
    destination: NioPath,
) {
    check(Files.isDirectory(source) && !Files.isSymbolicLink(source)) {
        "TestKit dependency-cache seed source is missing or unsafe: $source"
    }
    Files.walk(source).use { paths ->
        paths.sorted().forEach { path ->
            check(!Files.isSymbolicLink(path)) {
                "TestKit dependency-cache seed source contains a symbolic link: $path"
            }
            val relative = source.relativize(path)
            val name = path.fileName?.toString().orEmpty()
            if (name.endsWith(".lock") || name == "gc.properties") return@forEach
            val target = destination.resolve(relative)
            if (Files.isDirectory(path)) {
                Files.createDirectories(target)
            } else {
                check(Files.isRegularFile(path)) {
                    "TestKit dependency-cache seed source entry is not a regular file: $path"
                }
                Files.createDirectories(target.parent)
                Files.copy(path, target, StandardCopyOption.COPY_ATTRIBUTES)
            }
        }
    }
}

fun seedInventory(modulesRoot: NioPath): String {
    check(Files.isDirectory(modulesRoot) && !Files.isSymbolicLink(modulesRoot)) {
        "TestKit read-only dependency cache is missing or unsafe: $modulesRoot"
    }
    val inventoryPaths =
        Files.walk(modulesRoot).use { paths -> paths.sorted().toList() }
    inventoryPaths.forEach { path ->
        check(!Files.isSymbolicLink(path)) {
            "TestKit read-only dependency cache contains a symbolic link: $path"
        }
    }
    val rows =
        inventoryPaths
            .asSequence()
            .filter { path -> Files.isRegularFile(path) }
            .map { path ->
                val relative = modulesRoot.relativize(path).toString().replace(File.separatorChar, '/')
                check(!relative.endsWith(".lock") && !relative.endsWith("/gc.properties")) {
                    "TestKit read-only dependency cache contains mutable Gradle state: $relative"
                }
                "$relative\t${path.sha256()}\t${Files.size(path)}"
            }.toList()
    check(rows.isNotEmpty()) { "TestKit read-only dependency cache is empty" }
    return rows.joinToString(separator = "\n", postfix = "\n")
}

fun requireExactAapt2Artifacts(artifactRoot: NioPath) {
    check(Files.isDirectory(artifactRoot) && !Files.isSymbolicLink(artifactRoot)) {
        "Exact TestKit AAPT2 cache entry is missing or unsafe: $artifactRoot"
    }
    val artifactPaths = Files.walk(artifactRoot).use { paths -> paths.toList() }
    artifactPaths.forEach { path ->
        check(!Files.isSymbolicLink(path)) { "Exact TestKit AAPT2 cache entry is a symbolic link: $path" }
    }
    val artifacts = artifactPaths.filter { path -> Files.isRegularFile(path) }
    check(artifacts.size == testKitAapt2Artifacts.size) {
        "Exact TestKit AAPT2 cache artifact count differs"
    }
    check(artifacts.map { path -> path.fileName.toString() }.toSet() == testKitAapt2Artifacts.keys) {
        "Exact TestKit AAPT2 cache artifact inventory differs"
    }
    artifacts.forEach { artifact ->
        val expected = testKitAapt2Artifacts.getValue(artifact.fileName.toString())
        check(artifact.sha256() == expected) {
            "Exact TestKit AAPT2 cache artifact checksum differs: ${artifact.fileName}"
        }
    }
}

group = "com.gasstation.buildlogic"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
    implementation(libs.findLibrary("android-gradlePlugin").get())
    implementation(libs.findLibrary("kotlin-gradlePlugin").get())
    implementation(libs.findLibrary("kotlin-compose-gradlePlugin").get())
    implementation(libs.findLibrary("ksp-gradlePlugin").get())
    implementation(libs.findLibrary("hilt-gradlePlugin").get())
    implementation(libs.findLibrary("spotless-gradlePlugin").get())
    implementation(libs.findLibrary("roborazzi-gradlePlugin").get())
    implementation("org.jacoco:org.jacoco.core:0.8.16")
    implementation(libs.findLibrary("asm").get())
    implementation(libs.findLibrary("pitest-gradlePlugin").get())
    testImplementation(gradleTestKit())
    testImplementation(libs.findLibrary("junit").get())
}

// TestKit projects intentionally exercise dependency versions which are not selected by the
// production graph. Keep each seed isolated so Gradle conflict resolution cannot hide an older
// fixture version while preparing the read-only dependency cache.
val testKitDependencySeeds =
    listOf(
        "com.google.android:android:4.1.1.4",
        "androidx.annotation:annotation-experimental:1.6.0",
        "androidx.annotation:annotation-jvm:1.11.0",
        "androidx.core:core-ktx:1.19.0",
        "com.google.guava:guava:33.8.0-jre",
        "org.junit:junit-bom:6.1.3",
        "org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0",
        "org.jetbrains.kotlinx:kotlinx-coroutines-test-jvm:1.11.0",
        "com.android.tools.build:aapt2:$testKitAapt2Version:linux",
        "com.android.tools.build:aapt2:$testKitAapt2Version:osx",
        "com.android.tools.build:aapt2:$testKitAapt2Version@pom",
        testKitRobolectricRuntime.replace('/', ':'),
    ).mapIndexed { index, coordinate ->
        configurations.create("testKitVerificationSeed$index") {
            isCanBeConsumed = false
            isCanBeResolved = true
        }.also { configuration -> dependencies.add(configuration.name, coordinate) }
    }

val testKitReadOnlyDependencyCache =
    layout.buildDirectory.dir("testkit-read-only-dependency-cache")

val prepareTestKitReadOnlyDependencyCache =
    tasks.register("prepareTestKitReadOnlyDependencyCache") {
        group = "verification"
        description = "Copies AAPT2 and the Robolectric runtime into a TestKit-safe shared read-only dependency seed."
        notCompatibleWithConfigurationCache("TestKit read-only dependency-cache preparation is a fresh seed")
        outputs.dir(testKitReadOnlyDependencyCache)
        outputs.upToDateWhen { false }
        doLast {
            testKitDependencySeeds.forEach { configuration -> configuration.files.forEach(File::getName) }
            val sourceModules = gradle.gradleUserHomeDir.toPath().resolve("caches/modules-2")
            val sourceAapt2 =
                sourceModules.resolve(
                    "files-2.1/com.android.tools.build/aapt2/$testKitAapt2Version",
                )
            requireExactAapt2Artifacts(sourceAapt2)

            val metadataCandidates =
                Files.list(sourceModules).use { paths ->
                    paths
                        .filter { path ->
                            Files.isDirectory(path) &&
                                path.fileName.toString().startsWith("metadata-") &&
                                Files.isRegularFile(
                                    path.resolve(
                                        "descriptors/com.android.tools.build/aapt2/$testKitAapt2Version/" +
                                            "d4e342018b23d58be902a60e67105aa1/descriptor.bin",
                                    ),
                                )
                        }.toList()
                }
            check(metadataCandidates.size == 1) {
                "Exact TestKit AAPT2 Gradle metadata-cache generation differs: $metadataCandidates"
            }

            val seedRoot = testKitReadOnlyDependencyCache.get().asFile.toPath()
            deleteClosedTree(seedRoot)
            val destinationModules = seedRoot.resolve("modules-2")
            copyClosedCacheTree(
                metadataCandidates.single(),
                destinationModules.resolve(metadataCandidates.single().fileName),
            )
            copyClosedCacheTree(
                sourceAapt2,
                destinationModules.resolve(
                    "files-2.1/com.android.tools.build/aapt2/$testKitAapt2Version",
                ),
            )
            copyClosedCacheTree(
                sourceModules.resolve("files-2.1/$testKitRobolectricRuntime"),
                destinationModules.resolve("files-2.1/$testKitRobolectricRuntime"),
            )
            val manifest = seedInventory(destinationModules)
            Files.writeString(seedRoot.resolve("seed-manifest.tsv"), manifest, Charsets.UTF_8)
        }
    }

val verifyTestKitReadOnlyDependencyCache =
    tasks.register("verifyTestKitReadOnlyDependencyCache") {
        group = "verification"
        description = "Rehashes the immutable TestKit AAPT2 dependency seed after nested builds."
        notCompatibleWithConfigurationCache("TestKit read-only dependency-cache verification rehashes live files")
        doLast {
            val seedRoot = testKitReadOnlyDependencyCache.get().asFile.toPath()
            val manifest = seedRoot.resolve("seed-manifest.tsv")
            check(Files.isRegularFile(manifest) && !Files.isSymbolicLink(manifest)) {
                "TestKit read-only dependency-cache manifest is missing or unsafe"
            }
            check(Files.readString(manifest, Charsets.UTF_8) == seedInventory(seedRoot.resolve("modules-2"))) {
                "TestKit read-only dependency cache changed during nested builds"
            }
            requireExactAapt2Artifacts(
                seedRoot.resolve(
                    "modules-2/files-2.1/com.android.tools.build/aapt2/$testKitAapt2Version",
                ),
            )
        }
    }

// Resolve both nested-build toolchains through Gradle's vendor-aware discovery.
// TestKit disables its own discovery, so the outer Test task must supply both.
val testKitJavaToolchains = extensions.getByType<JavaToolchainService>()
val testKitCompileJavaLauncher = testKitJavaToolchains.launcherFor {
    languageVersion.set(JavaLanguageVersion.of(17))
    vendor.set(JvmVendorSpec.ADOPTIUM)
}
val testKitRuntimeJavaLauncher = testKitJavaToolchains.launcherFor {
    languageVersion.set(JavaLanguageVersion.of(21))
    vendor.set(JvmVendorSpec.ADOPTIUM)
}

// Hosted CI runs "1/3", "2/3" and "3/3" on separate runners. Without the variable every test runs.
val conventionTestShard = providers.environmentVariable("GASSTATION_CONVENTION_TEST_SHARD")

tasks.withType<Test>().configureEach {
    if (conventionTestShard.isPresent) {
        val shard = conventionTestShard.get()
        val match =
            checkNotNull(Regex("([1-9])/([1-9])").matchEntire(shard)) { "Invalid convention test shard: $shard" }
        val (index, total) = match.destructured.toList().map(String::toInt)
        check(index <= total) { "Invalid convention test shard: $shard" }
        inputs.property("conventionTestShard", shard)
        val classesDirs = testClassesDirs
        val testClasses by lazy {
            classesDirs.asFileTree.files.map { it.name }.filter { it.endsWith("Test.class") }.sorted()
        }
        // Every class name maps to exactly one shard. Names outside the list fall into the last one.
        exclude { element ->
            val className = element.name.removeSuffix(".class").substringBefore('$')
            !element.isDirectory &&
                Math.floorMod(testClasses.indexOf("$className.class"), total) != index - 1
        }
    }
    dependsOn(prepareTestKitReadOnlyDependencyCache)
    finalizedBy(verifyTestKitReadOnlyDependencyCache)
    inputs.property("testKitCompileJavaHome", testKitCompileJavaLauncher.map { it.metadata.installationPath.asFile.canonicalPath })
    inputs.property("testKitCompileJavaVersion", testKitCompileJavaLauncher.map { it.metadata.javaRuntimeVersion })
    inputs.property("testKitRuntimeJavaHome", testKitRuntimeJavaLauncher.map { it.metadata.installationPath.asFile.canonicalPath })
    inputs.property("testKitRuntimeJavaVersion", testKitRuntimeJavaLauncher.map { it.metadata.javaRuntimeVersion })
    doFirst {
        environment("JAVA_HOME_17_X64", testKitCompileJavaLauncher.get().metadata.installationPath.asFile.canonicalPath)
        environment("JAVA_HOME_21_X64", testKitRuntimeJavaLauncher.get().metadata.installationPath.asFile.canonicalPath)
    }
    environment(
        "GRADLE_RO_DEP_CACHE",
        testKitReadOnlyDependencyCache.get().asFile.absolutePath,
    )
    // All tests on one hosted runner took 36 to 52 minutes, so the outer limit is 75 minutes.
    // Nested module Test tasks keep their own 15-minute timeout.
    timeout.set(Duration.ofMinutes(75))
    maxParallelForks = 5
    systemProperty("gasstation.convention.test.maxParallelForks", maxParallelForks)
}

gradlePlugin {
    plugins {
        register("gasStationAndroidApplicationCompose") {
            id = "gasstation.android.application.compose"
            implementationClass = "GasStationAndroidApplicationComposeConventionPlugin"
        }
        register("gasStationAndroidLibrary") {
            id = "gasstation.android.library"
            implementationClass = "GasStationAndroidLibraryConventionPlugin"
        }
        register("gasStationAndroidLibraryCompose") {
            id = "gasstation.android.library.compose"
            implementationClass = "GasStationAndroidLibraryComposeConventionPlugin"
        }
        register("gasStationJvmLibrary") {
            id = "gasstation.jvm.library"
            implementationClass = "GasStationJvmLibraryConventionPlugin"
        }
        register("gasStationAndroidHilt") {
            id = "gasstation.android.hilt"
            implementationClass = "GasStationAndroidHiltConventionPlugin"
        }
        register("gasStationAndroidRoom") {
            id = "gasstation.android.room"
            implementationClass = "GasStationAndroidRoomConventionPlugin"
        }
        register("androidSpotless") {
            id = "gasstation.spotless"
            implementationClass = "GasStationSpotlessConventionPlugin"
        }
        register("roborazzi") {
            id = "gasstation.roborazzi"
            implementationClass = "GasStationRoborazziConventionPlugin"
        }
        register("gasStationRootQuality") {
            id = "gasstation.root.quality"
            implementationClass =
                "com.gasstation.buildlogic.quality.GasStationRootQualityConventionPlugin"
        }
        register("gasStationJvmMutation") {
            id = "gasstation.jvm.mutation"
            implementationClass =
                "com.gasstation.buildlogic.quality.mutation.GasStationJvmMutationConventionPlugin"
        }
    }
}
