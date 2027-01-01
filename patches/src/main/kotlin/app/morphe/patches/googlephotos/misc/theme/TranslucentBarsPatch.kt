package app.morphe.patches.googlephotos.misc.theme

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patches.shared.compat.AppCompatibilities
import org.w3c.dom.Element

/**
 * Translucent bottom bar with a glass-like tint. Honest limit: a resource
 * patch cannot add real backdrop blur / Liquid Glass refraction (that needs
 * Compose libraries or app code changes a patch cannot ship). This only
 * makes the bottom navigation background translucent, so content/window
 * behind it shows through with a dark (night) or light (day) tint.
 * Default OFF: visual result depends on Photos' layout and must be checked
 * on device; enable it manually to try.
 */
@Suppress("unused")
val translucentBarsPatch = resourcePatch(
    name = "Translucent bars (glass tint)",
    description = "Makes the bottom bar translucent with a glass-like tint. No real blur: a patch cannot add Liquid Glass refraction, only transparency. Off by default, try it and check readability.",
    default = false,
) {
    compatibleWith(AppCompatibilities.GOOGLE_PHOTOS)

    execute {
        decode("res/values-night*/colors*.xml", "res/values/colors*.xml")
        val res = get("res")
        if (!res.isDirectory) throw PatchException("Decoded res directory was not found.")

        var changed = 0
        res.listFiles().orEmpty()
            .filter { it.isDirectory && (it.name == "values" || it.name.startsWith("values-night")) }
            .forEach { dir ->
                val night = dir.name.startsWith("values-night")
                val tint = if (night) "#59000000" else "#59ffffff"
                dir.listFiles().orEmpty()
                    .filter { it.isFile && it.name.startsWith("colors") && it.extension == "xml" }
                    .forEach { file ->
                        if ("photos_theme_bottom_nav_background" !in file.readText()) return@forEach
                        document("res/${dir.name}/${file.name}").use { doc ->
                            val colors = doc.getElementsByTagName("color")
                            for (i in 0 until colors.length) {
                                val color = colors.item(i) as? Element ?: continue
                                if (color.getAttribute("name") == "photos_theme_bottom_nav_background") {
                                    color.textContent = tint
                                    changed++
                                }
                            }
                        }
                    }
            }
        if (changed == 0) throw PatchException("Bottom bar background color was not found.")
    }
}
