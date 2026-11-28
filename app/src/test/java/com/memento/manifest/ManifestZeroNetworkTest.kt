package com.memento.manifest

import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ManifestZeroNetworkTest {

    @Test
    fun mergedManifestHasZeroNetworkPermissionsAndAllRequiredPermissions() {
        val manifestFile = resolveMergedManifest()
        val permissions = extractUsesPermissions(manifestFile)

        val forbiddenPermissions = setOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_WIFI_STATE",
            "android.permission.CHANGE_NETWORK_STATE",
            "android.permission.CHANGE_WIFI_STATE",
        )
        val foundForbidden = permissions.intersect(forbiddenPermissions)
        assertTrue(
            "Merged manifest (${manifestFile.path}) contains forbidden network permissions: $foundForbidden",
            foundForbidden.isEmpty(),
        )

        val requiredPermissions = setOf(
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.RECEIVE_BOOT_COMPLETED",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
            "android.permission.VIBRATE",
        )
        val missingRequired = requiredPermissions - permissions
        assertTrue(
            "Merged manifest (${manifestFile.path}) is missing required permissions: $missingRequired. Found: $permissions",
            missingRequired.isEmpty(),
        )
    }

    private fun resolveMergedManifest(): File {
        val candidates = listOf(
            "build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml",
            "build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml",
            "app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml",
            "app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml",
        )
        return candidates
            .map(::File)
            .firstOrNull { it.isFile && it.length() > 0L }
            ?: error(
                "Merged debug AndroidManifest.xml not found from working dir '${File(".").absolutePath}'. " +
                    "Checked: ${candidates.joinToString()}",
            )
    }

    private fun extractUsesPermissions(manifestFile: File): Set<String> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val doc = factory.newDocumentBuilder().parse(manifestFile)
        val androidNs = "http://schemas.android.com/apk/res/android"
        val tags = listOf("uses-permission", "uses-permission-sdk-23")
        val result = linkedSetOf<String>()
        for (tag in tags) {
            val nodes = doc.getElementsByTagName(tag)
            for (i in 0 until nodes.length) {
                val el = nodes.item(i) as? Element ?: continue
                val name = el.getAttributeNS(androidNs, "name").ifEmpty {
                    el.getAttribute("android:name")
                }
                if (name.isNotBlank()) {
                    result.add(name)
                }
            }
        }
        return result
    }
}
