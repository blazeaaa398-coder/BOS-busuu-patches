package app.morphe.patches.googlephotos.misc.theme

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patches.shared.compat.AppCompatibilities
import org.w3c.dom.Element
import java.io.File

private const val NIGHT_BACKGROUND = "bos_photos_icon_background_night"

// Same night gradient as the BOS Brave dark launcher icon: top a little
// lighter, bottom falling into shadow, so the icon looks convex in the dock.
private val NIGHT_BACKGROUND_DRAWABLE = """
    <?xml version="1.0" encoding="utf-8"?>
    <shape xmlns:android="http://schemas.android.com/apk/res/android"
        android:shape="rectangle">
        <gradient
            android:type="linear"
            android:angle="270"
            android:startColor="#ff383838"
            android:centerColor="#ff262626"
            android:centerY="0.5"
            android:endColor="#ff141414" />
    </shape>
""".trimIndent()

/**
 * Dark launcher icon in night mode, like the BOS Brave icon: the stock
 * colour pinwheel on a black-grey gradient instead of the white background.
 *
 * Photos' launcher icon is an adaptive icon: pinwheel foreground over a
 * white background layer. This patch adds night-qualified copies of every
 * adaptive launcher icon with the background swapped for the gradient
 * drawable, keeping foreground and monochrome (themed icon) layers as-is.
 * The day icon is not
 * touched. Whether the launcher picks the night variant up and redraws on
 * a theme change depends on the launcher (ColorOS included) and can only
 * be checked on the device.
 */
@Suppress("unused")
val darkLauncherIconPatch = resourcePatch(
    name = "Dark launcher icon",
    description = "In night mode the launcher icon is dark like the BOS Brave icon: colour pinwheel on a grey gradient, lighter at the top and falling into shadow at the bottom, instead of the white background.",
    default = true,
) {
    compatibleWith(AppCompatibilities.GOOGLE_PHOTOS)

    execute {
        decode("res/mipmap*", "res/drawable*")
        val res = get("res")
        if (!res.isDirectory) throw PatchException("Decoded res directory was not found.")

        File(res, "drawable-night/$NIGHT_BACKGROUND.xml").apply {
            parentFile.mkdirs()
            writeText(NIGHT_BACKGROUND_DRAWABLE)
        }

        var written = 0
        val iconDirs = res.listFiles().orEmpty()
            .filter { it.isDirectory && (it.name.startsWith("mipmap") || it.name.startsWith("drawable")) }
            .filter { !it.name.contains("-night") }
        for (dir in iconDirs) {
            val xmlFiles = dir.listFiles().orEmpty()
                .filter { it.isFile && it.extension == "xml" && it.readText().contains("<adaptive-icon") }
            for (icon in xmlFiles) {
                var foreground: Element? = null
                var monochrome: Element? = null
                document("res/${dir.name}/${icon.name}").use { xml ->
                    foreground = xml.getElementsByTagName("foreground").item(0) as? Element
                    monochrome = xml.getElementsByTagName("monochrome").item(0) as? Element
                }
                val fg = foreground ?: continue

                fun attrsOf(element: Element): String {
                    val attrs = element.attributes
                    return (0 until attrs.length).joinToString(" ") { index ->
                        val attr = attrs.item(index)
                        "${attr.nodeName}=\"${attr.nodeValue}\""
                    }
                }
                fun layer(tag: String, element: Element): String {
                    val rendered = attrsOf(element)
                    // Foreground/monochrome may wrap an <inset> child instead
                    // of carrying android:drawable directly (Photos does).
                    val children = (0 until element.childNodes.length)
                        .mapNotNull { element.childNodes.item(it) as? Element }
                    if (children.isEmpty()) return "    <$tag $rendered />"
                    val inner = children.joinToString("\n") { child ->
                        "        <${child.tagName} ${attrsOf(child)} />"
                    }
                    return "    <$tag $rendered>\n$inner\n    </$tag>"
                }

                val nightIcon = buildString {
                    appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
                    appendLine("<adaptive-icon xmlns:android=\"http://schemas.android.com/apk/res/android\">")
                    appendLine("    <background android:drawable=\"@drawable/$NIGHT_BACKGROUND\" />")
                    appendLine(layer("foreground", fg))
                    monochrome?.let { appendLine(layer("monochrome", it)) }
                    appendLine("</adaptive-icon>")
                }

                // Night qualifier goes before density/version:
                // mipmap-anydpi-v26 -> mipmap-night-anydpi-v26.
                val parts = dir.name.split("-").toMutableList()
                parts.add(1, "night")
                val nightDir = parts.joinToString("-")
                File(res, "$nightDir/${icon.name}").apply {
                    parentFile.mkdirs()
                    writeText(nightIcon)
                }
                written++
            }
        }
        if (written == 0) {
            // Fallback: Photos 8.3/8.4 ships the adaptive icon at
            // res/mipmap-v26/photos_launchericon_release_adaptive.xml with a
            // <bitmap> foreground. If decoding missed it, write the night
            // variant by its known name instead of failing the whole patch.
            val fallback = buildString {
                appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
                appendLine("<adaptive-icon xmlns:android=\"http://schemas.android.com/apk/res/android\">")
                appendLine("    <background android:drawable=\"@drawable/$NIGHT_BACKGROUND\" />")
                appendLine("    <foreground>")
                appendLine("        <bitmap android:src=\"@mipmap/adaptiveproduct_photos_foreground_color_108\" />")
                appendLine("    </foreground>")
                appendLine("    <monochrome android:drawable=\"@drawable/photos_launchericon_release_monochrome\" />")
                appendLine("</adaptive-icon>")
            }
            File(res, "mipmap-night-v26/photos_launchericon_release_adaptive.xml").apply {
                parentFile.mkdirs()
                writeText(fallback)
            }
        }

    }
}
