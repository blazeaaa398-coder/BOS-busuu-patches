package app.morphe.patches.googlephotos.misc.telemetry

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patches.shared.compat.AppCompatibilities
import org.w3c.dom.Element

/**
 * BOS addition (2027-01-01), modelled on the bearinmindcat Google Photos
 * "Remove telemetry" manifest half (target 8.1) and Akash MGP's
 * "Remove telemetry & analytics" (8.3/8.4): deregister the reporting-only
 * Phenotype libraries (Clearcut logging, Primes performance, surveys),
 * remove their receivers and the advertising ID permission, and switch
 * Firebase Analytics, Crashlytics and Cronet telemetry off in the manifest.
 *
 * Manifest-only on purpose: no bytecode hooks, so MicroG-RE sign-in,
 * unlimited backup and on-device AI model download are untouched. The
 * Photos package's own Phenotype registration/assets (used by the GmsCore
 * support patch) are not touched, only the three reporting packages.
 * Counts are tolerant across 8.3/8.4: whatever is present is removed,
 * but the patch fails loudly if it found nothing to do at all.
 */
private val PHENOTYPE_PACKAGES = listOf(
    "com.google.android.gms.clearcut_client",
    "com.google.android.libraries.performance.primes",
    "com.google.android.libraries.surveys",
)

private val PHENOTYPE_KEY = Regex(
    """com\.google\.android\.gms\.phenotype\.(?:heterodyne_info\.binarypb|registration\.binarypb|registration\.xml):(.+)""",
)

private val RECEIVERS = setOf(
    "com.google.android.libraries.performance.primes.transmitter.LifeboatReceiver",
    "com.google.android.apps.photos.analytics.install.InstallReceiver",
)

private const val CRONET_TELEMETRY = "android.net.http.EnableTelemetry"
private const val AD_ID = "com.google.android.gms.permission.AD_ID"

/** Firebase switches: collection off for good, whatever the app asks later, and no advertising ID. */
private val FIREBASE_OFF = mapOf(
    "firebase_analytics_collection_deactivated" to "true",
    "firebase_analytics_collection_enabled" to "false",
    "google_analytics_adid_collection_enabled" to "false",
    "firebase_crashlytics_collection_enabled" to "false",
)

@Suppress("unused")
val photosRemoveTelemetryPatch = resourcePatch(
    name = "Remove telemetry & analytics",
    description = "Stops Firebase Analytics, Crashlytics, logging, performance reports, surveys and Cronet telemetry, and removes the advertising ID permission.",
    default = true,
) {
    compatibleWith(AppCompatibilities.GOOGLE_PHOTOS)

    execute {
        var keys = 0
        var receivers = 0
        var permissions = 0
        var cronet = 0
        document("AndroidManifest.xml").use { manifest ->
            fun all(tag: String) = manifest.getElementsByTagName(tag)
                .let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }

            val doomed = all("meta-data").filter { element ->
                PHENOTYPE_KEY.matchEntire(element.getAttribute("android:name"))
                    ?.groupValues?.get(1) in PHENOTYPE_PACKAGES
            } + all("receiver").filter { it.getAttribute("android:name") in RECEIVERS } +
                all("uses-permission").filter { it.getAttribute("android:name") == AD_ID }
            for (element in doomed) {
                when (element.tagName) {
                    "meta-data" -> keys++
                    "receiver" -> receivers++
                    else -> permissions++
                }
                element.parentNode.removeChild(element)
            }

            // Cronet, Photos' HTTP engine, reports its own usage while this is true.
            for (element in all("meta-data").filter { it.getAttribute("android:name") == CRONET_TELEMETRY }) {
                element.setAttribute("android:value", "false")
                cronet++
            }

            val application = all("application").single()
            for ((name, value) in FIREBASE_OFF) {
                val element = all("meta-data").firstOrNull { it.getAttribute("android:name") == name }
                    ?: manifest.createElement("meta-data").also {
                        application.appendChild(it)
                        it.setAttribute("android:name", name)
                    }
                element.setAttribute("android:value", value)
            }
        }

        var assets = 0
        for (pkg in PHENOTYPE_PACKAGES) {
            val path = "assets/phenotype/${pkg.replace('.', '_')}_package_metadata.binarypb"
            if (!get(path).exists()) continue
            delete(path)
            assets++
        }

        if (keys == 0 && receivers == 0 && permissions == 0 && assets == 0) {
            throw PatchException(
                "Remove telemetry found nothing to remove (no Phenotype keys, receivers, " +
                    "ad ID permission or assets); Photos manifest layout changed",
            )
        }
    }
}
