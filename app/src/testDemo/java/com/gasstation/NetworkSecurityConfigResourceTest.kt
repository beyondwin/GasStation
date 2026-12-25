package com.gasstation

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class NetworkSecurityConfigResourceTest {
    @Test
    fun `application uses the network security config without app wide cleartext`() {
        val manifest = projectFile("app/src/main/AndroidManifest.xml", "src/main/AndroidManifest.xml")
            .readText()

        assertTrue(manifest.contains("android:networkSecurityConfig=\"@xml/network_security_config\""))
        assertTrue(!manifest.contains("android:usesCleartextTraffic=\"true\""))
    }

    @Test
    fun `network security config blocks cleartext for every host`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val xml = application.resources.getXml(R.xml.network_security_config)
        val cleartextRules = mutableListOf<Pair<String, Boolean>>()

        var event = xml.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && xml.name in setOf("base-config", "domain-config")) {
                cleartextRules += xml.name to xml.getAttributeBooleanValue(null, "cleartextTrafficPermitted", true)
            }
            event = xml.next()
        }

        assertEquals(listOf("base-config" to false), cleartextRules)
    }

    private fun projectFile(vararg candidates: String): File = candidates.map(::File).firstOrNull(File::exists)
        ?: error("Could not find any project file candidate: ${candidates.joinToString()}")
}
