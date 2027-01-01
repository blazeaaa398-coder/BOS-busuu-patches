package app.morphe.patches.googlephotos.misc.theme

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patches.shared.compat.AppCompatibilities
import org.w3c.dom.Element
import java.io.File
import javax.imageio.ImageIO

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

private fun gradientRgb(y: Int, height: Int): Int {
    val t = if (height <= 1) 0.0 else y.toDouble() / (height - 1)
    val stops = arrayOf(
        doubleArrayOf(0.0, 0x38.toDouble()),
        doubleArrayOf(0.5, 0x26.toDouble()),
        doubleArrayOf(1.0, 0x14.toDouble()),
    )
    val value = if (t <= 0.5) {
        stops[0][1] + (stops[1][1] - stops[0][1]) * (t / 0.5)
    } else {
        stops[1][1] + (stops[2][1] - stops[1][1]) * ((t - 0.5) / 0.5)
    }
    val grey = value.toInt().coerceIn(0, 255)
    return (grey shl 16) or (grey shl 8) or grey
}

/**
 * Dark launcher icon in night mode, like the BOS Brave icon: the stock
 * colour pinwheel on a black-grey gradient instead of the white background.
 *
 * Photos' launcher icon is an adaptive icon: pinwheel foreground over a
 * white background layer. This patch adds night-qualified copies of every
 * adaptive launcher icon with the background swapped for the gradient
 * drawable, keeping foreground and monochrome (themed icon) layers as-is.
 * Night-qualified copies of the known launcher PNGs are also written with
 * opaque near-white pixels recoloured to the same gradient by height, so
 * legacy/flat icon variants do not stay white either. The day icon is not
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
        val res = this["res"]
        if (!res.isDirectory) throw PatchException("Decoded res directory was not found.")

        resourceFile("res/drawable-night/$NIGHT_BACKGROUND.xml").apply {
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
                if (fg.getAttribute("android:drawable").isEmpty()) continue

                fun layer(tag: String, element: Element): String {
                    val attrs = element.attributes
                    val rendered = (0 until attrs.length).joinToString(" ") { index ->
                        val attr = attrs.item(index)
                        "${attr.nodeName}=\"${attr.nodeValue}\""
                    }
                    return "    <$tag $rendered />"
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
                resourceFile("res/$nightDir/${icon.name}").apply {
                    parentFile.mkdirs()
                    writeText(nightIcon)
                }
                written++
            }
        }
        if (written == 0) throw PatchException("No adaptive launcher icon found in Google Photos.")

        // Night copies of the known launcher PNGs with baked-in white
        // recoloured to the gradient. Transparent pixels stay transparent,
        // so a pinwheel-only foreground is unchanged apart from any opaque
        // near-white parts.
        val pngNames = listOf(
            "adaptiveproduct_photos_2025_foreground_color_108.png",
            "product_logo_photos_2025_launcher_color_48.png",
            "product_logo_photos_2025_round_launcher_color_48.png",
        )
        for (density in listOf("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")) {
            for (name in pngNames) {
                val source = File(res, "mipmap-$density/$name")
                if (!source.isFile) continue
                val image = ImageIO.read(source) ?: continue
                var changed = false
                for (y in 0 until image.height) {
                    val gradient = gradientRgb(y, image.height)
                    for (x in 0 until image.width) {
                        val argb = image.getRGB(x, y)
                        val alpha = argb ushr 24
                        if (alpha < 200) continue
                        val r = (argb shr 16) and 0xff
                        val g = (argb shr 8) and 0xff
                        val b = argb and 0xff
                        if (r >= 240 && g >= 240 && b >= 240) {
                            image.setRGB(x, y, (alpha shl 24) or gradient)
                            changed = true
                        }
                    }
                }
                if (!changed) continue
                val target = resourceFile("res/mipmap-night-$density/$name")
                target.parentFile.mkdirs()
                target.outputStream().use { out ->
                    if (!ImageIO.write(image, "png", out)) {
                        throw PatchException("Could not write night launcher icon $name.")
                    }
                }
            }
        }
    }
}
