package app.morphe.patches.shared.compat

import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

internal object AppCompatibilities {

    val BUSUU = Compatibility(
        name = "Busuu",
        packageName = "com.busuu.android.enc",
        appIconColor = 0x116EEE,
        targets = listOf(
            AppTarget("32.44.1(1717099)"),
        ),
    )
}
