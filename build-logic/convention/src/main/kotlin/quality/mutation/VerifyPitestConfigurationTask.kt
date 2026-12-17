package com.gasstation.buildlogic.quality.mutation

import com.gasstation.buildlogic.quality.coverage.canonicalCoverageJson
import com.gasstation.buildlogic.quality.mutation.blockingMutationThreshold
import info.solidsoft.gradle.pitest.fileCollectionIdentity
import info.solidsoft.gradle.pitest.validateEffectivePitestSurface
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

abstract class VerifyPitestConfigurationTask : DefaultTask() {
    @get:Input abstract val projectPathInput: Property<String>
    @get:Input abstract val targetGlob: Property<String>
    @get:Input abstract val pitestVersion: Property<String>
    @get:Input abstract val threads: Property<Int>
    @get:Input @get:Optional abstract val mutationThreshold: Property<Int>
    @get:Input abstract val effectiveValues: MapProperty<String, String>
    @get:Input abstract val expectedEffectiveValues: MapProperty<String, String>
    @get:Internal abstract val repositoryRoot: DirectoryProperty
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val actualSourceDirs: ConfigurableFileCollection
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val expectedSourceDirs: ConfigurableFileCollection
    @get:InputFiles @get:Classpath abstract val actualAdditionalClasspath: ConfigurableFileCollection
    @get:InputFiles @get:Classpath abstract val expectedAdditionalClasspath: ConfigurableFileCollection
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val actualMutableCodePaths: ConfigurableFileCollection
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val expectedMutableCodePaths: ConfigurableFileCollection
    @get:InputFiles @get:Classpath abstract val actualLaunchClasspath: ConfigurableFileCollection
    @get:InputFiles @get:Classpath abstract val expectedLaunchClasspath: ConfigurableFileCollection
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val originalSourceDirs: ConfigurableFileCollection
    @get:InputFiles @get:Classpath abstract val originalAdditionalClasspath: ConfigurableFileCollection
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val originalMutableCodePaths: ConfigurableFileCollection
    @get:InputFiles @get:Classpath abstract val originalLaunchClasspath: ConfigurableFileCollection
    @get:Input abstract val directPitestGuardMarker: Property<String>
    @get:OutputFile abstract val outputFile: RegularFileProperty

    @TaskAction
    fun verify() {
        val expectedTarget = "com.gasstation.domain.${projectPathInput.get().substringAfterLast(':')}.*"
        if (targetGlob.get() != expectedTarget) throw GradleException("PIT target package differs from closed module mapping")
        if (pitestVersion.get() != "1.25.7") throw GradleException("PIT engine must be 1.25.7")
        if (threads.get() != 2) throw GradleException("PIT threads must be exactly 2")
        if (mutationThreshold.orNull != blockingMutationThreshold(projectPathInput.get())) {
            throw GradleException("PIT native mutation threshold differs from the blocking contract")
        }
        if (directPitestGuardMarker.get() != "RejectDirectPitestAction:first") {
            throw GradleException("Direct PIT guard marker differs from the closed contract")
        }
        val values = effectiveValues.get()
        val expected = expectedEffectiveValues.get()
        validateEffectivePitestSurface(expected, values)
        val root = repositoryRoot.get().asFile
        val collectionIdentities = sortedMapOf(
            "pit.sourceDirs" to fileCollectionIdentity(actualSourceDirs, root),
            "pit.additionalClasspath" to fileCollectionIdentity(actualAdditionalClasspath, root),
            "pit.mutableCodePaths" to fileCollectionIdentity(actualMutableCodePaths, root),
            "pit.launchClasspath" to fileCollectionIdentity(actualLaunchClasspath, root),
        )
        val expectedCollectionIdentities = sortedMapOf(
            "pit.sourceDirs" to fileCollectionIdentity(expectedSourceDirs, root),
            "pit.additionalClasspath" to fileCollectionIdentity(expectedAdditionalClasspath, root),
            "pit.mutableCodePaths" to fileCollectionIdentity(expectedMutableCodePaths, root),
            "pit.launchClasspath" to fileCollectionIdentity(expectedLaunchClasspath, root),
        )
        if (collectionIdentities != expectedCollectionIdentities) {
            throw GradleException("PIT effective classpath/source surface differs from the closed contract")
        }
        val originalCollectionIdentities = sortedMapOf(
            "pit.sourceDirs" to fileCollectionIdentity(originalSourceDirs, root),
            "pit.additionalClasspath" to fileCollectionIdentity(originalAdditionalClasspath, root),
            "pit.mutableCodePaths" to fileCollectionIdentity(originalMutableCodePaths, root),
            "pit.launchClasspath" to fileCollectionIdentity(originalLaunchClasspath, root),
        )
        val changedOriginal = expectedCollectionIdentities.keys.filter {
            expectedCollectionIdentities[it] != originalCollectionIdentities[it]
        }
        if (changedOriginal.isNotEmpty()) {
            throw GradleException(
                "PIT original effective classpath/source surface differs: ${changedOriginal.sorted().joinToString(",")}",
            )
        }
        val serializedSurface = values.toMutableMap().also { surface ->
            surface.putAll(collectionIdentities)
            surface["java.classpath"] = collectionIdentities.getValue("pit.launchClasspath")
            surface["java.bootstrapClasspath"] = ""
            surface["derivedCli.sourceDirs"] = collectionIdentities.getValue("pit.sourceDirs")
            surface["derivedCli.mutableCodePaths"] = collectionIdentities.getValue("pit.mutableCodePaths")
        }.toSortedMap()
        val payload = sortedMapOf<String, Any?>(
            "mutationThreshold" to mutationThreshold.orNull,
            "projectPath" to projectPathInput.get(),
            "values" to serializedSurface,
        )
        val destination = outputFile.get().asFile
        destination.parentFile.mkdirs()
        destination.writeBytes(canonicalCoverageJson(payload) + byteArrayOf('\n'.code.toByte()))
    }
}
