package com.gasstation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

class AppIconSourceContractTest {
    @Test
    fun `launcher palette uses exact Drive tokens`() {
        val colors = projectFile("app/src/main/res/values/colors.xml").readText()

        assertTrue(colors.contains("""<color name="ic_launcher_background">#FFDC00</color>"""))
        assertTrue(colors.contains("""<color name="ic_launcher_foreground_fill">#FF17191C</color>"""))
        assertFalse(colors.contains("#FFFED70A"))
        assertFalse(colors.contains("#FF111111"))
    }

    @Test
    fun `static splash and monochrome icons share one refined silhouette`() {
        val colorVector = projectFile("app/src/main/res/drawable/ic_brand_drop.xml").readText()
        val monochromeVector = projectFile("app/src/main/res/drawable/ic_brand_drop_monochrome.xml").readText()
        val splashForeground = projectFile("app/src/main/res/drawable/ic_splash_foreground.xml").readText()

        val approvedMark = projectFile("docs/design-assets/drive/assets/mark.svg").readText()
        val approvedPath = approvedMark.substringAfter(" d=\"").substringBefore('"')
        assertEquals(approvedPath, pathData(colorVector))
        assertTrue(colorVector.contains("""android:fillType="evenOdd""""))
        assertTrue(monochromeVector.contains("""android:fillType="evenOdd""""))
        assertTrue(splashForeground.contains("""android:drawable="@drawable/ic_splash_wordmark""""))
        assertTrue(colorVector.contains("""android:name="drop_path""""))
        assertEquals(pathData(colorVector), pathData(monochromeVector))
        assertTrue(splashForeground.contains("""android:drawable="@drawable/ic_brand_drop""""))
        assertFalse(projectFileExists("app/src/main/res/drawable-v31/ic_splash_signal_pulse_vector.xml"))
        assertFalse(projectFileExists("app/src/main/res/animator-v31/splash_ring_alpha.xml"))
        assertFalse(projectFileExists("app/src/main/res/animator-v31/splash_ring_scale.xml"))
    }

    @Test
    fun `android 12 splash has no startup blocking animator override`() {
        assertFalse(projectFileExists("app/src/main/res/drawable-v31/ic_splash_foreground.xml"))
        assertFalse(projectFileExists("app/src/main/res/animator-v31/splash_drop_scale.xml"))
        assertFalse(projectFileExists("app/src/main/res/animator-v31/splash_drop_alpha.xml"))
    }

    @Test
    fun `legacy launcher pngs are regenerated at canonical densities`() {
        val expectedSizes = mapOf(
            "mdpi" to 48,
            "hdpi" to 72,
            "xhdpi" to 96,
            "xxhdpi" to 144,
            "xxxhdpi" to 192,
        )

        expectedSizes.forEach { (density, expectedSize) ->
            val file = projectFile("app/src/main/res/mipmap-$density/ic_launcher.png")
            val image = ImageIO.read(file)
            assertNotNull("$density launcher must decode", image)
            assertEquals("$density width", expectedSize, image.width)
            assertEquals("$density height", expectedSize, image.height)
            val ink = 0xFF17191C.toInt()
            val yellow = 0xFFFFDC00.toInt()
            val center = expectedSize / 2
            assertEquals("$density full bleed", yellow, image.getRGB(0, 0))
            assertEquals("$density drop", ink, image.getRGB(center, expectedSize / 4))
            assertEquals("$density arrow cutout", yellow, image.getRGB(center, center))
            assertEquals("$density closed base", ink, image.getRGB(center, expectedSize * 3 / 4))
        }
    }

    private fun pathData(xml: String): String = requireNotNull(
        Regex("""android:pathData="([^"]+)"""").find(xml),
    ).groupValues[1]

    private fun projectFile(path: String): File = File(projectRoot(), path)
        .takeIf(File::exists)
        ?: error("Could not find project file: $path from ${projectRoot()}")

    private fun projectFileExists(path: String): Boolean = File(projectRoot(), path).exists()

    private fun projectRoot(): File {
        val workingDirectory = File(requireNotNull(System.getProperty("user.dir"))).absoluteFile
        return generateSequence(workingDirectory) { it.parentFile }
            .firstOrNull { File(it, "settings.gradle.kts").isFile }
            ?: error("Could not find project root from $workingDirectory")
    }
}
