package dev.edgardeleonortega.leemostodos.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * LeemosTodos pixel art icons on a 16 × 16 grid. Each layer is one color with a path made of
 * rectangles; the black outline goes last to cover any seams between colors.
 *
 * Generated from the designs in design/iconos-pixel (one .svg per icon).
 */
object PixelIcons {
    /** folder.svg */
    val Folder: ImageVector by lazy {
        pixelIcon(
            "Folder",
            0xFFF6C445 to "M1,8h1.05v1.05h-1.05zM3,8h12.05v1.05h-12.05zM1,9h14.05v4.05h-14.05z",
            0xFFEA8C2E to "M1,3h1.05v1.05h-1.05zM5,3h1.05v1.05h-1.05zM1,4h6.05v1.05h-6.05zM1,5h14.05v1.05h-14.05zM1,6h1.05v1.05h-1.05zM1,13h14.05v1.05h-14.05z",
            0xFFFFE68F to "M2,7h13.05v1.05h-13.05zM2,8h1.05v1.05h-1.05z",
            0xFFF8BA6C to "M2,3h3.05v1.05h-3.05z",
            0xFF1B1B1F to "M1,2h5.05v1.05h-5.05zM0,3h1.05v4.05h-1.05zM6,3h1.05v1.05h-1.05zM7,4h8.05v1.05h-8.05zM15,5h1.05v1.05h-1.05zM2,6h14.05v1.05h-14.05zM0,7h2.05v1.05h-2.05zM15,7h1.05v7.05h-1.05zM0,8h1.05v6.05h-1.05zM1,14h14.05v1.05h-14.05z",
        )
    }

    /** folder_open.svg */
    val FolderOpen: ImageVector by lazy {
        pixelIcon(
            "FolderOpen",
            0xFFF6C445 to "M3,10h11.05v1.05h-11.05zM2,11h12.05v1.05h-12.05zM2,12h11.05v1.05h-11.05zM1,13h12.05v1.05h-12.05z",
            0xFFEA8C2E to "M1,2h1.05v1.05h-1.05zM5,2h1.05v1.05h-1.05zM1,3h6.05v1.05h-6.05zM1,4h13.05v1.05h-13.05zM1,5h2.05v1.05h-2.05zM1,6h1.05v3.05h-1.05z",
            0xFFFFE68F to "M3,9h12.05v1.05h-12.05zM2,10h1.05v1.05h-1.05zM1,12h1.05v1.05h-1.05z",
            0xFFFFFFFF to "M3,6h11.05v1.05h-11.05z",
            0xFFD4D4D8 to "M3,7h11.05v1.05h-11.05z",
            0xFFF8BA6C to "M2,2h3.05v1.05h-3.05z",
            0xFF1B1B1F to "M1,1h5.05v1.05h-5.05zM0,2h1.05v7.05h-1.05zM6,2h1.05v1.05h-1.05zM7,3h7.05v1.05h-7.05zM14,4h1.05v1.05h-1.05zM3,5h12.05v1.05h-12.05zM2,6h1.05v2.05h-1.05zM14,6h1.05v1.05h-1.05zM14,7h2.05v1.05h-2.05zM2,8h14.05v1.05h-14.05zM0,9h3.05v1.05h-3.05zM15,9h1.05v1.05h-1.05zM0,10h2.05v2.05h-2.05zM14,10h1.05v2.05h-1.05zM0,12h1.05v2.05h-1.05zM13,12h1.05v2.05h-1.05zM0,14h13.05v1.05h-13.05z",
        )
    }

    /** search.svg */
    val Search: ImageVector by lazy {
        pixelIcon(
            "Search",
            0xFFB5E3FD to "M6,3h3.05v1.05h-3.05zM4,4h6.05v2.05h-6.05zM3,6h7.05v2.05h-7.05zM4,8h5.05v1.05h-5.05z",
            0xFF62626B to "M4,1h5.05v1.05h-5.05zM2,2h2.05v1.05h-2.05zM9,2h2.05v1.05h-2.05zM2,3h1.05v1.05h-1.05zM10,3h1.05v1.05h-1.05zM1,4h1.05v4.05h-1.05zM11,4h1.05v4.05h-1.05zM2,8h1.05v1.05h-1.05zM10,8h1.05v1.05h-1.05zM2,9h2.05v1.05h-2.05zM9,9h2.05v1.05h-2.05zM4,10h5.05v1.05h-5.05z",
            0xFF6CC6FF to "M4,2h5.05v1.05h-5.05zM3,3h1.05v1.05h-1.05zM9,3h1.05v1.05h-1.05zM2,4h1.05v4.05h-1.05zM10,4h1.05v4.05h-1.05zM3,8h1.05v1.05h-1.05zM9,8h1.05v1.05h-1.05zM4,9h5.05v1.05h-5.05z",
            0xFFFFFFFF to "M4,3h2.05v1.05h-2.05zM3,4h1.05v2.05h-1.05z",
            0xFFD4A0FA to "M12,12h1.05v1.05h-1.05zM13,13h1.05v1.05h-1.05zM14,14h1.05v1.05h-1.05z",
            0xFFD4D4D8 to "M11,10h1.05v2.05h-1.05z",
            0xFFEBD1FF to "M13,12h1.05v1.05h-1.05zM14,13h1.05v1.05h-1.05z",
            0xFFB077F2 to "M12,13h1.05v1.05h-1.05zM13,14h1.05v1.05h-1.05z",
            0xFFA1A1AA to "M12,11h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M4,0h5.05v1.05h-5.05zM2,1h2.05v1.05h-2.05zM9,1h2.05v1.05h-2.05zM1,2h1.05v2.05h-1.05zM11,2h1.05v2.05h-1.05zM0,4h1.05v4.05h-1.05zM12,4h1.05v4.05h-1.05zM1,8h1.05v2.05h-1.05zM11,8h1.05v2.05h-1.05zM2,10h2.05v1.05h-2.05zM9,10h2.05v1.05h-2.05zM12,10h1.05v1.05h-1.05zM4,11h5.05v1.05h-5.05zM10,11h1.05v1.05h-1.05zM13,11h1.05v1.05h-1.05zM11,12h1.05v2.05h-1.05zM14,12h1.05v1.05h-1.05zM15,13h1.05v2.05h-1.05zM12,14h1.05v1.05h-1.05zM13,15h2.05v1.05h-2.05z",
        )
    }

    /** settings.svg */
    val Settings: ImageVector by lazy {
        pixelIcon(
            "Settings",
            0xFF2FA4D6 to "M8,2h1.05v1.05h-1.05zM12,2h1.05v1.05h-1.05zM3,3h10.05v1.05h-10.05zM3,4h4.05v1.05h-4.05zM10,4h3.05v1.05h-3.05zM3,5h3.05v1.05h-3.05zM11,5h2.05v1.05h-2.05zM3,6h2.05v1.05h-2.05zM12,6h2.05v4.05h-2.05zM2,7h3.05v2.05h-3.05zM1,9h4.05v1.05h-4.05zM3,10h3.05v1.05h-3.05zM11,10h2.05v1.05h-2.05zM3,11h4.05v1.05h-4.05zM10,11h2.05v1.05h-2.05zM2,12h10.05v1.05h-10.05zM2,13h1.05v1.05h-1.05zM7,13h1.05v1.05h-1.05z",
            0xFFB5E3FD to "M7,5h3.05v1.05h-3.05zM6,6h1.05v1.05h-1.05zM8,6h3.05v1.05h-3.05zM6,7h5.05v1.05h-5.05zM6,8h4.05v1.05h-4.05zM6,9h3.05v1.05h-3.05z",
            0xFF1C6EA4 to "M13,2h1.05v2.05h-1.05zM14,6h1.05v4.05h-1.05zM12,11h1.05v1.05h-1.05zM12,12h2.05v2.05h-2.05zM3,13h1.05v1.05h-1.05zM8,13h1.05v1.05h-1.05zM7,14h2.05v1.05h-2.05z",
            0xFF8ADAF2 to "M7,1h2.05v1.05h-2.05zM2,2h2.05v1.05h-2.05zM7,2h1.05v1.05h-1.05zM2,3h1.05v1.05h-1.05zM1,6h2.05v1.05h-2.05zM1,7h1.05v2.05h-1.05z",
            0xFF6CC6FF to "M10,8h1.05v1.05h-1.05zM9,9h2.05v1.05h-2.05zM7,10h3.05v1.05h-3.05z",
            0xFFFFFFFF to "M7,6h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M6,0h4.05v1.05h-4.05zM2,1h2.05v1.05h-2.05zM6,1h1.05v1.05h-1.05zM9,1h1.05v1.05h-1.05zM12,1h2.05v1.05h-2.05zM1,2h1.05v2.05h-1.05zM4,2h3.05v1.05h-3.05zM9,2h3.05v1.05h-3.05zM14,2h1.05v2.05h-1.05zM2,4h1.05v1.05h-1.05zM7,4h3.05v1.05h-3.05zM13,4h1.05v1.05h-1.05zM0,5h3.05v1.05h-3.05zM6,5h1.05v1.05h-1.05zM10,5h1.05v1.05h-1.05zM13,5h3.05v1.05h-3.05zM0,6h1.05v4.05h-1.05zM5,6h1.05v4.05h-1.05zM11,6h1.05v4.05h-1.05zM15,6h1.05v4.05h-1.05zM0,10h3.05v1.05h-3.05zM6,10h1.05v1.05h-1.05zM10,10h1.05v1.05h-1.05zM13,10h3.05v1.05h-3.05zM2,11h1.05v1.05h-1.05zM7,11h3.05v1.05h-3.05zM13,11h1.05v1.05h-1.05zM1,12h1.05v2.05h-1.05zM14,12h1.05v2.05h-1.05zM4,13h3.05v1.05h-3.05zM9,13h3.05v1.05h-3.05zM2,14h2.05v1.05h-2.05zM6,14h1.05v1.05h-1.05zM9,14h1.05v1.05h-1.05zM12,14h2.05v1.05h-2.05zM6,15h4.05v1.05h-4.05z",
        )
    }

    /** library.svg */
    val Library: ImageVector by lazy {
        pixelIcon(
            "Library",
            0xFF8B5A2B to "M1,13h14.05v1.05h-14.05z",
            0xFFE5484D to "M2,3h1.05v2.05h-1.05zM1,6h2.05v5.05h-2.05z",
            0xFFD4A0FA to "M14,3h1.05v2.05h-1.05zM13,6h2.05v5.05h-2.05z",
            0xFF3DB05C to "M8,4h1.05v2.05h-1.05zM7,7h2.05v4.05h-2.05z",
            0xFF6CC6FF to "M5,5h1.05v2.05h-1.05zM4,8h2.05v3.05h-2.05z",
            0xFFF6C445 to "M11,6h1.05v2.05h-1.05zM10,9h2.05v2.05h-2.05z",
            0xFFFF9C9C to "M1,3h1.05v2.05h-1.05zM1,5h2.05v1.05h-2.05z",
            0xFFEBD1FF to "M13,3h1.05v2.05h-1.05zM13,5h2.05v1.05h-2.05z",
            0xFF93E2A4 to "M7,4h1.05v2.05h-1.05zM7,6h2.05v1.05h-2.05z",
            0xFFB5E3FD to "M4,5h1.05v2.05h-1.05zM4,7h2.05v1.05h-2.05z",
            0xFFFFE68F to "M10,6h1.05v2.05h-1.05zM10,8h2.05v1.05h-2.05z",
            0xFFA3262B to "M1,11h2.05v1.05h-2.05z",
            0xFF1C6EA4 to "M4,11h2.05v1.05h-2.05z",
            0xFF23793D to "M7,11h2.05v1.05h-2.05z",
            0xFFB45F1C to "M10,11h2.05v1.05h-2.05z",
            0xFFB077F2 to "M13,11h2.05v1.05h-2.05z",
            0xFF1B1B1F to "M0,2h4.05v1.05h-4.05zM12,2h4.05v1.05h-4.05zM0,3h1.05v9.05h-1.05zM3,3h1.05v1.05h-1.05zM6,3h4.05v1.05h-4.05zM12,3h1.05v2.05h-1.05zM15,3h1.05v9.05h-1.05zM3,4h4.05v1.05h-4.05zM9,4h1.05v1.05h-1.05zM3,5h1.05v7.05h-1.05zM6,5h1.05v7.05h-1.05zM9,5h4.05v1.05h-4.05zM9,6h1.05v6.05h-1.05zM12,6h1.05v6.05h-1.05zM0,12h16.05v1.05h-16.05zM0,13h1.05v1.05h-1.05zM15,13h1.05v1.05h-1.05zM0,14h16.05v1.05h-16.05z",
        )
    }

    /** history.svg */
    val History: ImageVector by lazy {
        pixelIcon(
            "History",
            0xFFFFFFFF to "M7,3h2.05v1.05h-2.05zM5,4h2.05v1.05h-2.05zM8,4h3.05v1.05h-3.05zM4,5h3.05v1.05h-3.05zM8,5h4.05v1.05h-4.05zM3,6h4.05v3.05h-4.05zM8,6h5.05v2.05h-5.05zM11,8h2.05v1.05h-2.05zM3,9h10.05v2.05h-10.05zM4,11h8.05v1.05h-8.05zM5,12h6.05v1.05h-6.05zM7,13h2.05v1.05h-2.05z",
            0xFFD4D4D8 to "M6,2h1.05v1.05h-1.05zM8,2h2.05v1.05h-2.05zM4,3h3.05v1.05h-3.05zM9,3h3.05v1.05h-3.05zM3,4h2.05v1.05h-2.05zM11,4h2.05v1.05h-2.05zM3,5h1.05v1.05h-1.05zM12,5h1.05v1.05h-1.05zM2,6h1.05v2.05h-1.05zM13,6h1.05v2.05h-1.05zM2,9h1.05v2.05h-1.05zM13,9h1.05v2.05h-1.05zM3,11h1.05v1.05h-1.05zM12,11h1.05v1.05h-1.05zM3,12h2.05v1.05h-2.05zM11,12h2.05v1.05h-2.05zM4,13h3.05v1.05h-3.05zM9,13h3.05v1.05h-3.05zM6,14h1.05v1.05h-1.05zM8,14h2.05v1.05h-2.05z",
            0xFFE5484D to "M7,8h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M6,1h4.05v1.05h-4.05zM4,2h2.05v1.05h-2.05zM7,2h1.05v1.05h-1.05zM10,2h2.05v1.05h-2.05zM3,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM2,4h1.05v2.05h-1.05zM7,4h1.05v4.05h-1.05zM13,4h1.05v2.05h-1.05zM1,6h1.05v2.05h-1.05zM14,6h1.05v2.05h-1.05zM1,8h2.05v1.05h-2.05zM8,8h3.05v1.05h-3.05zM13,8h2.05v1.05h-2.05zM1,9h1.05v2.05h-1.05zM14,9h1.05v2.05h-1.05zM2,11h1.05v2.05h-1.05zM13,11h1.05v2.05h-1.05zM3,13h1.05v1.05h-1.05zM12,13h1.05v1.05h-1.05zM4,14h2.05v1.05h-2.05zM7,14h1.05v1.05h-1.05zM10,14h2.05v1.05h-2.05zM6,15h4.05v1.05h-4.05z",
        )
    }

    /** close.svg */
    val Close: ImageVector by lazy {
        pixelIcon(
            "Close",
            0xFFE5484D to "M4,3h1.05v1.05h-1.05zM11,3h2.05v1.05h-2.05zM5,4h1.05v1.05h-1.05zM10,4h2.05v1.05h-2.05zM6,5h1.05v1.05h-1.05zM9,5h2.05v1.05h-2.05zM7,6h3.05v1.05h-3.05zM7,7h2.05v1.05h-2.05zM6,8h4.05v1.05h-4.05zM5,9h2.05v1.05h-2.05zM9,9h2.05v1.05h-2.05zM4,10h2.05v1.05h-2.05zM10,10h2.05v1.05h-2.05zM3,11h2.05v1.05h-2.05zM11,11h2.05v1.05h-2.05zM3,12h1.05v1.05h-1.05zM12,12h1.05v1.05h-1.05z",
            0xFFFF9C9C to "M3,3h1.05v1.05h-1.05zM4,4h1.05v1.05h-1.05zM5,5h1.05v1.05h-1.05zM6,6h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M3,2h2.05v1.05h-2.05zM11,2h2.05v1.05h-2.05zM2,3h1.05v1.05h-1.05zM5,3h1.05v1.05h-1.05zM10,3h1.05v1.05h-1.05zM13,3h1.05v1.05h-1.05zM3,4h1.05v1.05h-1.05zM6,4h1.05v1.05h-1.05zM9,4h1.05v1.05h-1.05zM12,4h1.05v1.05h-1.05zM4,5h1.05v1.05h-1.05zM7,5h2.05v1.05h-2.05zM11,5h1.05v1.05h-1.05zM5,6h1.05v1.05h-1.05zM10,6h1.05v1.05h-1.05zM6,7h1.05v1.05h-1.05zM9,7h1.05v1.05h-1.05zM5,8h1.05v1.05h-1.05zM10,8h1.05v1.05h-1.05zM4,9h1.05v1.05h-1.05zM7,9h2.05v1.05h-2.05zM11,9h1.05v1.05h-1.05zM3,10h1.05v1.05h-1.05zM6,10h1.05v1.05h-1.05zM9,10h1.05v1.05h-1.05zM12,10h1.05v1.05h-1.05zM2,11h1.05v2.05h-1.05zM5,11h1.05v1.05h-1.05zM10,11h1.05v1.05h-1.05zM13,11h1.05v2.05h-1.05zM4,12h1.05v1.05h-1.05zM11,12h1.05v1.05h-1.05zM3,13h1.05v1.05h-1.05zM12,13h1.05v1.05h-1.05z",
        )
    }

    /** back.svg */
    val Back: ImageVector by lazy {
        pixelIcon(
            "Back",
            0xFF2FA4D6 to "M6,4h1.05v1.05h-1.05zM5,5h2.05v1.05h-2.05zM4,6h3.05v1.05h-3.05zM3,7h11.05v1.05h-11.05zM2,8h12.05v1.05h-12.05zM3,9h10.05v1.05h-10.05zM4,10h3.05v1.05h-3.05zM5,11h1.05v1.05h-1.05z",
            0xFF8ADAF2 to "M6,3h1.05v1.05h-1.05zM5,4h1.05v1.05h-1.05zM4,5h1.05v1.05h-1.05zM3,6h1.05v1.05h-1.05zM7,6h7.05v1.05h-7.05zM2,7h1.05v1.05h-1.05z",
            0xFF1C6EA4 to "M13,9h1.05v1.05h-1.05zM6,11h1.05v2.05h-1.05z",
            0xFF1B1B1F to "M6,2h2.05v1.05h-2.05zM5,3h1.05v1.05h-1.05zM7,3h1.05v2.05h-1.05zM4,4h1.05v1.05h-1.05zM3,5h1.05v1.05h-1.05zM7,5h8.05v1.05h-8.05zM2,6h1.05v1.05h-1.05zM14,6h1.05v4.05h-1.05zM1,7h1.05v2.05h-1.05zM2,9h1.05v1.05h-1.05zM3,10h1.05v1.05h-1.05zM7,10h8.05v1.05h-8.05zM4,11h1.05v1.05h-1.05zM7,11h1.05v2.05h-1.05zM5,12h1.05v1.05h-1.05zM6,13h2.05v1.05h-2.05z",
        )
    }

    /** forward.svg */
    val Forward: ImageVector by lazy {
        pixelIcon(
            "Forward",
            0xFF2FA4D6 to "M9,4h1.05v1.05h-1.05zM9,5h2.05v1.05h-2.05zM9,6h3.05v1.05h-3.05zM2,7h11.05v1.05h-11.05zM2,8h12.05v1.05h-12.05zM3,9h10.05v1.05h-10.05zM9,10h3.05v1.05h-3.05zM10,11h1.05v1.05h-1.05z",
            0xFF8ADAF2 to "M9,3h1.05v1.05h-1.05zM10,4h1.05v1.05h-1.05zM11,5h1.05v1.05h-1.05zM2,6h7.05v1.05h-7.05zM12,6h1.05v1.05h-1.05zM13,7h1.05v1.05h-1.05z",
            0xFF1C6EA4 to "M2,9h1.05v1.05h-1.05zM9,11h1.05v2.05h-1.05z",
            0xFF1B1B1F to "M8,2h2.05v1.05h-2.05zM8,3h1.05v2.05h-1.05zM10,3h1.05v1.05h-1.05zM11,4h1.05v1.05h-1.05zM1,5h8.05v1.05h-8.05zM12,5h1.05v1.05h-1.05zM1,6h1.05v4.05h-1.05zM13,6h1.05v1.05h-1.05zM14,7h1.05v2.05h-1.05zM13,9h1.05v1.05h-1.05zM1,10h8.05v1.05h-8.05zM12,10h1.05v1.05h-1.05zM8,11h1.05v2.05h-1.05zM11,11h1.05v1.05h-1.05zM10,12h1.05v1.05h-1.05zM8,13h2.05v1.05h-2.05z",
        )
    }

    /** chevron_right.svg */
    val ChevronRight: ImageVector by lazy {
        pixelIcon(
            "ChevronRight",
            0xFF2FA4D6 to "M7,3h1.05v1.05h-1.05zM7,4h2.05v1.05h-2.05zM8,5h2.05v1.05h-2.05zM9,6h2.05v1.05h-2.05zM10,7h3.05v1.05h-3.05zM10,8h2.05v1.05h-2.05zM9,9h2.05v1.05h-2.05zM8,10h2.05v1.05h-2.05zM7,11h2.05v1.05h-2.05zM7,12h1.05v1.05h-1.05z",
            0xFF1C6EA4 to "M12,8h1.05v1.05h-1.05zM11,9h1.05v1.05h-1.05zM10,10h1.05v1.05h-1.05zM9,11h1.05v1.05h-1.05zM8,12h1.05v1.05h-1.05z",
            0xFF8ADAF2 to "M8,3h1.05v1.05h-1.05zM9,4h1.05v1.05h-1.05zM10,5h1.05v1.05h-1.05zM11,6h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M7,2h2.05v1.05h-2.05zM6,3h1.05v2.05h-1.05zM9,3h1.05v1.05h-1.05zM10,4h1.05v1.05h-1.05zM7,5h1.05v1.05h-1.05zM11,5h1.05v1.05h-1.05zM8,6h1.05v1.05h-1.05zM12,6h1.05v1.05h-1.05zM9,7h1.05v2.05h-1.05zM13,7h1.05v2.05h-1.05zM8,9h1.05v1.05h-1.05zM12,9h1.05v1.05h-1.05zM7,10h1.05v1.05h-1.05zM11,10h1.05v1.05h-1.05zM6,11h1.05v2.05h-1.05zM10,11h1.05v1.05h-1.05zM9,12h1.05v1.05h-1.05zM7,13h2.05v1.05h-2.05z",
        )
    }

    /** chevron_left.svg */
    val ChevronLeft: ImageVector by lazy {
        pixelIcon(
            "ChevronLeft",
            0xFF2FA4D6 to "M8,3h1.05v1.05h-1.05zM7,4h2.05v1.05h-2.05zM6,5h2.05v1.05h-2.05zM5,6h2.05v1.05h-2.05zM3,7h3.05v1.05h-3.05zM4,8h2.05v1.05h-2.05zM5,9h2.05v1.05h-2.05zM6,10h2.05v1.05h-2.05zM7,11h2.05v1.05h-2.05zM8,12h1.05v1.05h-1.05z",
            0xFF1C6EA4 to "M3,8h1.05v1.05h-1.05zM4,9h1.05v1.05h-1.05zM5,10h1.05v1.05h-1.05zM6,11h1.05v1.05h-1.05zM7,12h1.05v1.05h-1.05z",
            0xFF8ADAF2 to "M7,3h1.05v1.05h-1.05zM6,4h1.05v1.05h-1.05zM5,5h1.05v1.05h-1.05zM4,6h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M7,2h2.05v1.05h-2.05zM6,3h1.05v1.05h-1.05zM9,3h1.05v2.05h-1.05zM5,4h1.05v1.05h-1.05zM4,5h1.05v1.05h-1.05zM8,5h1.05v1.05h-1.05zM3,6h1.05v1.05h-1.05zM7,6h1.05v1.05h-1.05zM2,7h1.05v2.05h-1.05zM6,7h1.05v2.05h-1.05zM3,9h1.05v1.05h-1.05zM7,9h1.05v1.05h-1.05zM4,10h1.05v1.05h-1.05zM8,10h1.05v1.05h-1.05zM5,11h1.05v1.05h-1.05zM9,11h1.05v2.05h-1.05zM6,12h1.05v1.05h-1.05zM7,13h2.05v1.05h-2.05z",
        )
    }

    /** refresh.svg */
    val Refresh: ImageVector by lazy {
        pixelIcon(
            "Refresh",
            0xFF3DB05C to "M8,1h1.05v1.05h-1.05zM8,2h2.05v1.05h-2.05zM7,3h4.05v1.05h-4.05zM5,4h7.05v1.05h-7.05zM4,5h2.05v1.05h-2.05zM10,5h1.05v1.05h-1.05zM2,6h1.05v1.05h-1.05zM4,6h1.05v1.05h-1.05zM2,7h3.05v1.05h-3.05zM2,8h2.05v1.05h-2.05zM12,8h2.05v1.05h-2.05zM2,9h3.05v2.05h-3.05zM11,9h3.05v1.05h-3.05zM11,10h1.05v1.05h-1.05zM13,10h1.05v1.05h-1.05zM3,11h3.05v1.05h-3.05zM10,11h2.05v1.05h-2.05zM4,12h6.05v1.05h-6.05zM5,13h6.05v1.05h-6.05z",
            0xFF93E2A4 to "M5,3h2.05v1.05h-2.05zM4,4h1.05v1.05h-1.05zM3,5h1.05v2.05h-1.05z",
            0xFF23793D to "M12,10h1.05v2.05h-1.05zM10,12h2.05v1.05h-2.05z",
            0xFF1B1B1F to "M8,0h1.05v1.05h-1.05zM7,1h1.05v1.05h-1.05zM9,1h1.05v1.05h-1.05zM5,2h3.05v1.05h-3.05zM10,2h1.05v1.05h-1.05zM4,3h1.05v1.05h-1.05zM11,3h1.05v1.05h-1.05zM3,4h1.05v1.05h-1.05zM12,4h1.05v1.05h-1.05zM2,5h1.05v1.05h-1.05zM6,5h4.05v1.05h-4.05zM11,5h1.05v1.05h-1.05zM1,6h1.05v5.05h-1.05zM5,6h1.05v2.05h-1.05zM10,6h1.05v1.05h-1.05zM12,7h2.05v1.05h-2.05zM4,8h1.05v1.05h-1.05zM11,8h1.05v1.05h-1.05zM14,8h1.05v3.05h-1.05zM5,9h1.05v2.05h-1.05zM10,9h1.05v2.05h-1.05zM2,11h1.05v1.05h-1.05zM6,11h4.05v1.05h-4.05zM13,11h1.05v1.05h-1.05zM3,12h1.05v1.05h-1.05zM12,12h1.05v1.05h-1.05zM4,13h1.05v1.05h-1.05zM11,13h1.05v1.05h-1.05zM5,14h6.05v1.05h-6.05z",
        )
    }

    /** more.svg */
    val More: ImageVector by lazy {
        pixelIcon(
            "More",
            0xFF62626B to "M8,2h1.05v1.05h-1.05zM7,3h2.05v1.05h-2.05zM8,7h1.05v1.05h-1.05zM7,8h2.05v1.05h-2.05zM8,12h1.05v1.05h-1.05zM7,13h2.05v1.05h-2.05z",
            0xFFA1A1AA to "M7,2h1.05v1.05h-1.05zM7,7h1.05v1.05h-1.05zM7,12h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M7,1h2.05v1.05h-2.05zM6,2h1.05v2.05h-1.05zM9,2h1.05v2.05h-1.05zM7,4h2.05v1.05h-2.05zM7,6h2.05v1.05h-2.05zM6,7h1.05v2.05h-1.05zM9,7h1.05v2.05h-1.05zM7,9h2.05v1.05h-2.05zM7,11h2.05v1.05h-2.05zM6,12h1.05v2.05h-1.05zM9,12h1.05v2.05h-1.05zM7,14h2.05v1.05h-2.05z",
        )
    }

    /** add.svg */
    val Add: ImageVector by lazy {
        pixelIcon(
            "Add",
            0xFF3DB05C to "M7,2h3.05v4.05h-3.05zM9,6h5.05v1.05h-5.05zM2,7h4.05v2.05h-4.05zM7,7h7.05v2.05h-7.05zM2,9h7.05v1.05h-7.05zM6,10h3.05v4.05h-3.05z",
            0xFF93E2A4 to "M6,2h1.05v4.05h-1.05zM2,6h7.05v1.05h-7.05zM6,7h1.05v2.05h-1.05z",
            0xFF23793D to "M9,9h5.05v1.05h-5.05zM9,10h1.05v4.05h-1.05z",
            0xFF1B1B1F to "M6,1h4.05v1.05h-4.05zM5,2h1.05v3.05h-1.05zM10,2h1.05v3.05h-1.05zM2,5h4.05v1.05h-4.05zM10,5h4.05v1.05h-4.05zM1,6h1.05v4.05h-1.05zM14,6h1.05v4.05h-1.05zM2,10h4.05v1.05h-4.05zM10,10h4.05v1.05h-4.05zM5,11h1.05v3.05h-1.05zM10,11h1.05v3.05h-1.05zM6,14h4.05v1.05h-4.05z",
        )
    }

    /** check_circle.svg */
    val CheckCircle: ImageVector by lazy {
        pixelIcon(
            "CheckCircle",
            0xFF3DB05C to "M7,1h2.05v1.05h-2.05zM6,2h6.05v1.05h-6.05zM4,3h9.05v1.05h-9.05zM4,4h10.05v1.05h-10.05zM3,5h8.05v1.05h-8.05zM13,5h1.05v1.05h-1.05zM2,6h8.05v1.05h-8.05zM12,6h2.05v1.05h-2.05zM1,7h3.05v1.05h-3.05zM6,7h3.05v1.05h-3.05zM11,7h4.05v1.05h-4.05zM1,8h4.05v1.05h-4.05zM7,8h1.05v1.05h-1.05zM10,8h5.05v1.05h-5.05zM2,9h4.05v1.05h-4.05zM9,9h5.05v1.05h-5.05zM2,10h5.05v1.05h-5.05zM8,10h5.05v1.05h-5.05zM2,11h10.05v1.05h-10.05zM13,11h1.05v1.05h-1.05zM3,12h8.05v1.05h-8.05zM4,13h6.05v1.05h-6.05zM11,13h1.05v1.05h-1.05zM7,14h2.05v1.05h-2.05z",
            0xFFFFFFFF to "M11,5h2.05v1.05h-2.05zM10,6h2.05v1.05h-2.05zM4,7h2.05v1.05h-2.05zM9,7h2.05v1.05h-2.05zM5,8h2.05v1.05h-2.05zM8,8h2.05v1.05h-2.05zM6,9h3.05v1.05h-3.05zM7,10h1.05v1.05h-1.05z",
            0xFF93E2A4 to "M4,2h2.05v1.05h-2.05zM3,3h1.05v1.05h-1.05zM2,4h2.05v1.05h-2.05zM2,5h1.05v1.05h-1.05z",
            0xFF23793D to "M13,10h1.05v1.05h-1.05zM12,11h1.05v1.05h-1.05zM11,12h2.05v1.05h-2.05zM10,13h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M7,0h2.05v1.05h-2.05zM4,1h3.05v1.05h-3.05zM9,1h3.05v1.05h-3.05zM3,2h1.05v1.05h-1.05zM12,2h1.05v1.05h-1.05zM2,3h1.05v1.05h-1.05zM13,3h1.05v1.05h-1.05zM1,4h1.05v3.05h-1.05zM14,4h1.05v3.05h-1.05zM0,7h1.05v2.05h-1.05zM15,7h1.05v2.05h-1.05zM1,9h1.05v3.05h-1.05zM14,9h1.05v3.05h-1.05zM2,12h1.05v1.05h-1.05zM13,12h1.05v1.05h-1.05zM3,13h1.05v1.05h-1.05zM12,13h1.05v1.05h-1.05zM4,14h3.05v1.05h-3.05zM9,14h3.05v1.05h-3.05zM7,15h2.05v1.05h-2.05z",
        )
    }

    /** info.svg */
    val Info: ImageVector by lazy {
        pixelIcon(
            "Info",
            0xFF2FA4D6 to "M7,1h2.05v1.05h-2.05zM6,2h6.05v1.05h-6.05zM4,3h3.05v2.05h-3.05zM9,3h4.05v1.05h-4.05zM9,4h5.05v1.05h-5.05zM3,5h11.05v1.05h-11.05zM2,6h4.05v1.05h-4.05zM9,6h5.05v1.05h-5.05zM1,7h6.05v2.05h-6.05zM9,7h6.05v2.05h-6.05zM2,9h5.05v1.05h-5.05zM9,9h5.05v1.05h-5.05zM2,10h4.05v1.05h-4.05zM10,10h3.05v1.05h-3.05zM2,11h10.05v1.05h-10.05zM13,11h1.05v1.05h-1.05zM3,12h8.05v1.05h-8.05zM4,13h6.05v1.05h-6.05zM11,13h1.05v1.05h-1.05zM7,14h2.05v1.05h-2.05z",
            0xFFFFFFFF to "M7,3h2.05v2.05h-2.05zM6,6h3.05v1.05h-3.05zM7,7h2.05v3.05h-2.05zM6,10h4.05v1.05h-4.05z",
            0xFF8ADAF2 to "M4,2h2.05v1.05h-2.05zM3,3h1.05v1.05h-1.05zM2,4h2.05v1.05h-2.05zM2,5h1.05v1.05h-1.05z",
            0xFF1C6EA4 to "M13,10h1.05v1.05h-1.05zM12,11h1.05v1.05h-1.05zM11,12h2.05v1.05h-2.05zM10,13h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M7,0h2.05v1.05h-2.05zM4,1h3.05v1.05h-3.05zM9,1h3.05v1.05h-3.05zM3,2h1.05v1.05h-1.05zM12,2h1.05v1.05h-1.05zM2,3h1.05v1.05h-1.05zM13,3h1.05v1.05h-1.05zM1,4h1.05v3.05h-1.05zM14,4h1.05v3.05h-1.05zM0,7h1.05v2.05h-1.05zM15,7h1.05v2.05h-1.05zM1,9h1.05v3.05h-1.05zM14,9h1.05v3.05h-1.05zM2,12h1.05v1.05h-1.05zM13,12h1.05v1.05h-1.05zM3,13h1.05v1.05h-1.05zM12,13h1.05v1.05h-1.05zM4,14h3.05v1.05h-3.05zM9,14h3.05v1.05h-3.05zM7,15h2.05v1.05h-2.05z",
        )
    }

    /** error.svg */
    val Error: ImageVector by lazy {
        pixelIcon(
            "Error",
            0xFFE5484D to "M7,1h2.05v1.05h-2.05zM6,2h6.05v1.05h-6.05zM4,3h3.05v2.05h-3.05zM9,3h4.05v1.05h-4.05zM9,4h5.05v3.05h-5.05zM3,5h4.05v1.05h-4.05zM2,6h5.05v1.05h-5.05zM1,7h6.05v1.05h-6.05zM9,7h6.05v1.05h-6.05zM1,8h14.05v1.05h-14.05zM2,9h5.05v2.05h-5.05zM9,9h5.05v1.05h-5.05zM9,10h4.05v1.05h-4.05zM2,11h10.05v1.05h-10.05zM13,11h1.05v1.05h-1.05zM3,12h8.05v1.05h-8.05zM4,13h6.05v1.05h-6.05zM11,13h1.05v1.05h-1.05zM7,14h2.05v1.05h-2.05z",
            0xFFFFFFFF to "M7,3h2.05v5.05h-2.05zM7,9h2.05v2.05h-2.05z",
            0xFFFF9C9C to "M4,2h2.05v1.05h-2.05zM3,3h1.05v1.05h-1.05zM2,4h2.05v1.05h-2.05zM2,5h1.05v1.05h-1.05z",
            0xFFA3262B to "M13,10h1.05v1.05h-1.05zM12,11h1.05v1.05h-1.05zM11,12h2.05v1.05h-2.05zM10,13h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M7,0h2.05v1.05h-2.05zM4,1h3.05v1.05h-3.05zM9,1h3.05v1.05h-3.05zM3,2h1.05v1.05h-1.05zM12,2h1.05v1.05h-1.05zM2,3h1.05v1.05h-1.05zM13,3h1.05v1.05h-1.05zM1,4h1.05v3.05h-1.05zM14,4h1.05v3.05h-1.05zM0,7h1.05v2.05h-1.05zM15,7h1.05v2.05h-1.05zM1,9h1.05v3.05h-1.05zM14,9h1.05v3.05h-1.05zM2,12h1.05v1.05h-1.05zM13,12h1.05v1.05h-1.05zM3,13h1.05v1.05h-1.05zM12,13h1.05v1.05h-1.05zM4,14h3.05v1.05h-3.05zM9,14h3.05v1.05h-3.05zM7,15h2.05v1.05h-2.05z",
        )
    }

    /** sort.svg */
    val Sort: ImageVector by lazy {
        pixelIcon(
            "Sort",
            0xFF8ADAF2 to "M1,3h14.05v1.05h-14.05zM1,7h10.05v1.05h-10.05zM1,11h6.05v1.05h-6.05z",
            0xFF2FA4D6 to "M1,4h14.05v1.05h-14.05zM1,8h10.05v1.05h-10.05zM1,12h6.05v1.05h-6.05z",
            0xFF1B1B1F to "M1,2h14.05v1.05h-14.05zM0,3h1.05v2.05h-1.05zM15,3h1.05v2.05h-1.05zM1,5h14.05v1.05h-14.05zM1,6h10.05v1.05h-10.05zM0,7h1.05v2.05h-1.05zM11,7h1.05v2.05h-1.05zM1,9h10.05v1.05h-10.05zM1,10h6.05v1.05h-6.05zM0,11h1.05v2.05h-1.05zM7,11h1.05v2.05h-1.05zM1,13h6.05v1.05h-6.05z",
        )
    }

    /** list.svg */
    val ListView: ImageVector by lazy {
        pixelIcon(
            "ListView",
            0xFFA1A1AA to "M5,2h10.05v1.05h-10.05zM5,7h10.05v1.05h-10.05zM5,12h10.05v1.05h-10.05z",
            0xFF62626B to "M5,3h10.05v1.05h-10.05zM5,8h10.05v1.05h-10.05zM5,13h10.05v1.05h-10.05z",
            0xFFF6C445 to "M2,2h1.05v1.05h-1.05zM1,3h2.05v1.05h-2.05zM2,7h1.05v1.05h-1.05zM1,8h2.05v1.05h-2.05zM2,12h1.05v1.05h-1.05zM1,13h2.05v1.05h-2.05z",
            0xFFFFE68F to "M1,2h1.05v1.05h-1.05zM1,7h1.05v1.05h-1.05zM1,12h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M1,1h2.05v1.05h-2.05zM5,1h10.05v1.05h-10.05zM0,2h1.05v2.05h-1.05zM3,2h2.05v2.05h-2.05zM15,2h1.05v2.05h-1.05zM1,4h2.05v1.05h-2.05zM5,4h10.05v1.05h-10.05zM1,6h2.05v1.05h-2.05zM5,6h10.05v1.05h-10.05zM0,7h1.05v2.05h-1.05zM3,7h2.05v2.05h-2.05zM15,7h1.05v2.05h-1.05zM1,9h2.05v1.05h-2.05zM5,9h10.05v1.05h-10.05zM1,11h2.05v1.05h-2.05zM5,11h10.05v1.05h-10.05zM0,12h1.05v2.05h-1.05zM3,12h2.05v2.05h-2.05zM15,12h1.05v2.05h-1.05zM1,14h2.05v1.05h-2.05zM5,14h10.05v1.05h-10.05z",
        )
    }

    /** grid.svg */
    val GridView: ImageVector by lazy {
        pixelIcon(
            "GridView",
            0xFF2FA4D6 to "M2,2h4.05v4.05h-4.05zM10,2h4.05v4.05h-4.05zM2,10h4.05v4.05h-4.05zM10,10h4.05v4.05h-4.05z",
            0xFF8ADAF2 to "M1,1h6.05v1.05h-6.05zM9,1h6.05v1.05h-6.05zM1,2h1.05v5.05h-1.05zM9,2h1.05v5.05h-1.05zM1,9h6.05v1.05h-6.05zM9,9h6.05v1.05h-6.05zM1,10h1.05v5.05h-1.05zM9,10h1.05v5.05h-1.05z",
            0xFF1C6EA4 to "M6,2h1.05v4.05h-1.05zM14,2h1.05v4.05h-1.05zM2,6h5.05v1.05h-5.05zM10,6h5.05v1.05h-5.05zM6,10h1.05v4.05h-1.05zM14,10h1.05v4.05h-1.05zM2,14h5.05v1.05h-5.05zM10,14h5.05v1.05h-5.05z",
            0xFF1B1B1F to "M1,0h6.05v1.05h-6.05zM9,0h6.05v1.05h-6.05zM0,1h1.05v6.05h-1.05zM7,1h2.05v6.05h-2.05zM15,1h1.05v6.05h-1.05zM1,7h6.05v2.05h-6.05zM9,7h6.05v2.05h-6.05zM0,9h1.05v6.05h-1.05zM7,9h2.05v6.05h-2.05zM15,9h1.05v6.05h-1.05zM1,15h6.05v1.05h-6.05zM9,15h6.05v1.05h-6.05z",
        )
    }

    /** delete.svg */
    val Delete: ImageVector by lazy {
        pixelIcon(
            "Delete",
            0xFFD4D4D8 to "M7,2h2.05v1.05h-2.05zM3,3h10.05v1.05h-10.05zM4,6h1.05v1.05h-1.05zM6,6h1.05v7.05h-1.05zM8,6h1.05v7.05h-1.05zM10,6h1.05v7.05h-1.05zM3,7h2.05v6.05h-2.05zM3,13h9.05v1.05h-9.05z",
            0xFFA1A1AA to "M13,3h1.05v1.05h-1.05zM2,4h11.05v1.05h-11.05zM5,6h1.05v7.05h-1.05zM7,6h1.05v7.05h-1.05zM9,6h1.05v7.05h-1.05zM11,6h1.05v7.05h-1.05z",
            0xFF62626B to "M13,4h1.05v1.05h-1.05zM12,6h1.05v8.05h-1.05z",
            0xFFFFFFFF to "M2,3h1.05v1.05h-1.05zM3,6h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M6,1h4.05v1.05h-4.05zM2,2h5.05v1.05h-5.05zM9,2h5.05v1.05h-5.05zM1,3h1.05v2.05h-1.05zM14,3h1.05v2.05h-1.05zM2,5h12.05v1.05h-12.05zM2,6h1.05v8.05h-1.05zM13,6h1.05v8.05h-1.05zM3,14h10.05v1.05h-10.05z",
        )
    }

    /** delete_forever.svg */
    val DeleteForever: ImageVector by lazy {
        pixelIcon(
            "DeleteForever",
            0xFFE5484D to "M7,2h2.05v1.05h-2.05zM3,3h10.05v1.05h-10.05zM4,6h1.05v1.05h-1.05zM6,6h1.05v2.05h-1.05zM8,6h1.05v3.05h-1.05zM10,6h1.05v1.05h-1.05zM3,7h2.05v6.05h-2.05zM10,8h1.05v4.05h-1.05zM6,9h1.05v2.05h-1.05zM8,11h1.05v2.05h-1.05zM6,12h1.05v1.05h-1.05zM3,13h9.05v1.05h-9.05z",
            0xFFA3262B to "M13,3h1.05v1.05h-1.05zM2,4h12.05v1.05h-12.05zM5,6h1.05v1.05h-1.05zM7,6h1.05v3.05h-1.05zM9,6h1.05v2.05h-1.05zM11,6h2.05v7.05h-2.05zM5,8h1.05v4.05h-1.05zM9,9h1.05v2.05h-1.05zM7,11h1.05v2.05h-1.05zM9,12h1.05v1.05h-1.05zM12,13h1.05v1.05h-1.05z",
            0xFFFFFFFF to "M5,7h1.05v1.05h-1.05zM10,7h1.05v1.05h-1.05zM6,8h1.05v1.05h-1.05zM9,8h1.05v1.05h-1.05zM7,9h2.05v2.05h-2.05zM6,11h1.05v1.05h-1.05zM9,11h1.05v1.05h-1.05zM5,12h1.05v1.05h-1.05zM10,12h1.05v1.05h-1.05z",
            0xFFFF9C9C to "M2,3h1.05v1.05h-1.05zM3,6h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M6,1h4.05v1.05h-4.05zM2,2h5.05v1.05h-5.05zM9,2h5.05v1.05h-5.05zM1,3h1.05v2.05h-1.05zM14,3h1.05v2.05h-1.05zM2,5h12.05v1.05h-12.05zM2,6h1.05v8.05h-1.05zM13,6h1.05v8.05h-1.05zM3,14h10.05v1.05h-10.05z",
        )
    }

    /** restore.svg */
    val Restore: ImageVector by lazy {
        pixelIcon(
            "Restore",
            0xFFD4D4D8 to "M7,2h2.05v1.05h-2.05zM3,3h10.05v1.05h-10.05zM4,6h1.05v1.05h-1.05zM10,6h1.05v1.05h-1.05zM3,7h2.05v1.05h-2.05zM3,8h1.05v1.05h-1.05zM3,9h2.05v4.05h-2.05zM10,10h1.05v3.05h-1.05zM3,13h4.05v1.05h-4.05zM9,13h3.05v1.05h-3.05z",
            0xFFA1A1AA to "M13,3h1.05v1.05h-1.05zM2,4h11.05v1.05h-11.05zM5,6h1.05v1.05h-1.05zM11,6h1.05v2.05h-1.05zM11,9h1.05v4.05h-1.05zM5,10h1.05v3.05h-1.05z",
            0xFF3DB05C to "M7,6h2.05v1.05h-2.05zM6,7h4.05v1.05h-4.05zM5,8h6.05v1.05h-6.05zM7,9h2.05v4.05h-2.05z",
            0xFF62626B to "M13,4h1.05v1.05h-1.05zM12,6h1.05v8.05h-1.05z",
            0xFFFFFFFF to "M2,3h1.05v1.05h-1.05zM3,6h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M6,1h4.05v1.05h-4.05zM2,2h5.05v1.05h-5.05zM9,2h5.05v1.05h-5.05zM1,3h1.05v2.05h-1.05zM14,3h1.05v2.05h-1.05zM2,5h12.05v1.05h-12.05zM2,6h1.05v8.05h-1.05zM6,6h1.05v1.05h-1.05zM9,6h1.05v1.05h-1.05zM13,6h1.05v8.05h-1.05zM5,7h1.05v1.05h-1.05zM10,7h1.05v1.05h-1.05zM4,8h1.05v1.05h-1.05zM11,8h1.05v1.05h-1.05zM5,9h2.05v1.05h-2.05zM9,9h2.05v1.05h-2.05zM6,10h1.05v3.05h-1.05zM9,10h1.05v3.05h-1.05zM7,13h2.05v1.05h-2.05zM3,14h10.05v1.05h-10.05z",
        )
    }

    /** copy.svg */
    val Copy: ImageVector by lazy {
        pixelIcon(
            "Copy",
            0xFFD4D4D8 to "M2,2h8.05v2.05h-8.05zM2,4h3.05v7.05h-3.05zM13,6h1.05v7.05h-1.05zM7,13h7.05v1.05h-7.05z",
            0xFFFFFFFF to "M6,5h8.05v1.05h-8.05zM6,6h7.05v1.05h-7.05zM6,7h1.05v1.05h-1.05zM6,8h7.05v1.05h-7.05zM6,9h1.05v1.05h-1.05zM6,10h7.05v1.05h-7.05zM6,11h1.05v1.05h-1.05zM6,12h7.05v1.05h-7.05zM6,13h1.05v1.05h-1.05z",
            0xFFA1A1AA to "M7,7h6.05v1.05h-6.05zM7,9h6.05v1.05h-6.05zM7,11h6.05v1.05h-6.05z",
            0xFF1B1B1F to "M1,1h10.05v1.05h-10.05zM1,2h1.05v9.05h-1.05zM10,2h1.05v2.05h-1.05zM5,4h10.05v1.05h-10.05zM5,5h1.05v6.05h-1.05zM14,5h1.05v9.05h-1.05zM1,11h5.05v1.05h-5.05zM5,12h1.05v2.05h-1.05zM5,14h10.05v1.05h-10.05z",
        )
    }

    /** cut.svg */
    val Cut: ImageVector by lazy {
        pixelIcon(
            "Cut",
            0xFFE5484D to "M3,10h3.05v1.05h-3.05zM11,10h3.05v1.05h-3.05zM2,11h1.05v2.05h-1.05zM5,11h1.05v2.05h-1.05zM10,11h1.05v2.05h-1.05zM13,11h1.05v2.05h-1.05zM2,13h4.05v1.05h-4.05zM10,13h4.05v1.05h-4.05z",
            0xFFA1A1AA to "M2,0h1.05v1.05h-1.05zM13,0h1.05v1.05h-1.05zM3,1h1.05v1.05h-1.05zM12,1h1.05v1.05h-1.05zM4,2h1.05v1.05h-1.05zM11,2h1.05v1.05h-1.05zM5,3h1.05v1.05h-1.05zM10,3h1.05v1.05h-1.05zM6,4h1.05v1.05h-1.05zM9,4h1.05v1.05h-1.05zM8,5h1.05v1.05h-1.05zM7,6h2.05v1.05h-2.05z",
            0xFFD4D4D8 to "M12,0h1.05v1.05h-1.05zM11,1h1.05v1.05h-1.05zM10,2h1.05v1.05h-1.05zM9,3h1.05v1.05h-1.05zM8,4h1.05v1.05h-1.05zM7,5h1.05v1.05h-1.05zM6,6h1.05v1.05h-1.05z",
            0xFFFFFFFF to "M3,0h1.05v1.05h-1.05zM4,1h1.05v1.05h-1.05zM5,2h1.05v1.05h-1.05zM6,3h1.05v1.05h-1.05zM7,4h1.05v1.05h-1.05zM9,6h1.05v1.05h-1.05z",
            0xFF62626B to "M7,7h2.05v2.05h-2.05z",
            0xFFFF9C9C to "M3,9h1.05v1.05h-1.05zM11,9h1.05v1.05h-1.05zM2,10h1.05v1.05h-1.05zM10,10h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M1,0h1.05v1.05h-1.05zM4,0h1.05v1.05h-1.05zM11,0h1.05v1.05h-1.05zM14,0h1.05v1.05h-1.05zM2,1h1.05v1.05h-1.05zM5,1h1.05v1.05h-1.05zM10,1h1.05v1.05h-1.05zM13,1h1.05v1.05h-1.05zM3,2h1.05v1.05h-1.05zM6,2h1.05v1.05h-1.05zM9,2h1.05v1.05h-1.05zM12,2h1.05v1.05h-1.05zM4,3h1.05v1.05h-1.05zM7,3h2.05v1.05h-2.05zM11,3h1.05v1.05h-1.05zM5,4h1.05v1.05h-1.05zM10,4h1.05v1.05h-1.05zM6,5h1.05v1.05h-1.05zM9,5h1.05v1.05h-1.05zM5,6h1.05v1.05h-1.05zM10,6h1.05v1.05h-1.05zM6,7h1.05v2.05h-1.05zM9,7h1.05v2.05h-1.05zM2,9h1.05v1.05h-1.05zM4,9h2.05v1.05h-2.05zM7,9h2.05v1.05h-2.05zM10,9h1.05v1.05h-1.05zM12,9h2.05v1.05h-2.05zM1,10h1.05v4.05h-1.05zM6,10h1.05v4.05h-1.05zM9,10h1.05v4.05h-1.05zM14,10h1.05v4.05h-1.05zM3,11h2.05v2.05h-2.05zM11,11h2.05v2.05h-2.05zM2,14h4.05v1.05h-4.05zM10,14h4.05v1.05h-4.05z",
        )
    }

    /** paste.svg */
    val Paste: ImageVector by lazy {
        pixelIcon(
            "Paste",
            0xFFFFFFFF to "M5,5h6.05v1.05h-6.05zM5,6h1.05v1.05h-1.05zM10,6h1.05v1.05h-1.05zM5,7h6.05v1.05h-6.05zM5,8h1.05v1.05h-1.05zM10,8h1.05v1.05h-1.05zM5,9h6.05v1.05h-6.05zM5,10h1.05v1.05h-1.05zM9,10h2.05v1.05h-2.05zM5,11h6.05v1.05h-6.05z",
            0xFF8B5A2B to "M3,4h1.05v9.05h-1.05zM12,4h1.05v9.05h-1.05zM3,13h10.05v1.05h-10.05z",
            0xFFA1A1AA to "M5,3h6.05v1.05h-6.05zM6,6h4.05v1.05h-4.05zM6,8h4.05v1.05h-4.05zM6,10h3.05v1.05h-3.05z",
            0xFFD4D4D8 to "M7,2h2.05v1.05h-2.05z",
            0xFFC48C5C to "M3,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M6,1h4.05v1.05h-4.05zM3,2h4.05v1.05h-4.05zM9,2h4.05v1.05h-4.05zM2,3h1.05v11.05h-1.05zM4,3h1.05v1.05h-1.05zM11,3h1.05v1.05h-1.05zM13,3h1.05v11.05h-1.05zM4,4h8.05v1.05h-8.05zM4,5h1.05v7.05h-1.05zM11,5h1.05v7.05h-1.05zM4,12h8.05v1.05h-8.05zM3,14h10.05v1.05h-10.05z",
        )
    }

    /** move.svg */
    val Move: ImageVector by lazy {
        pixelIcon(
            "Move",
            0xFFEA8C2E to "M1,3h1.05v1.05h-1.05zM5,3h1.05v1.05h-1.05zM1,4h6.05v1.05h-6.05zM1,5h14.05v1.05h-14.05zM1,6h1.05v1.05h-1.05zM1,13h8.05v1.05h-8.05zM10,13h5.05v1.05h-5.05z",
            0xFFF6C445 to "M1,8h1.05v3.05h-1.05zM12,8h3.05v1.05h-3.05zM13,9h2.05v2.05h-2.05zM1,11h2.05v1.05h-2.05zM12,11h3.05v1.05h-3.05zM1,12h7.05v1.05h-7.05zM11,12h4.05v1.05h-4.05z",
            0xFF3DB05C to "M9,7h1.05v1.05h-1.05zM9,8h2.05v1.05h-2.05zM3,9h9.05v2.05h-9.05zM9,11h2.05v1.05h-2.05zM9,12h1.05v1.05h-1.05z",
            0xFFFFE68F to "M2,7h6.05v1.05h-6.05zM11,7h4.05v1.05h-4.05zM2,8h1.05v1.05h-1.05z",
            0xFFF8BA6C to "M2,3h3.05v1.05h-3.05z",
            0xFF1B1B1F to "M1,2h5.05v1.05h-5.05zM0,3h1.05v4.05h-1.05zM6,3h1.05v1.05h-1.05zM7,4h8.05v1.05h-8.05zM15,5h1.05v1.05h-1.05zM2,6h14.05v1.05h-14.05zM0,7h2.05v1.05h-2.05zM8,7h1.05v1.05h-1.05zM10,7h1.05v1.05h-1.05zM15,7h1.05v7.05h-1.05zM0,8h1.05v6.05h-1.05zM3,8h6.05v1.05h-6.05zM11,8h1.05v1.05h-1.05zM2,9h1.05v2.05h-1.05zM12,9h1.05v2.05h-1.05zM3,11h6.05v1.05h-6.05zM11,11h1.05v1.05h-1.05zM8,12h1.05v1.05h-1.05zM10,12h1.05v1.05h-1.05zM9,13h1.05v1.05h-1.05zM1,14h14.05v1.05h-14.05z",
        )
    }

    /** new_folder.svg */
    val NewFolder: ImageVector by lazy {
        pixelIcon(
            "NewFolder",
            0xFFF6C445 to "M1,8h1.05v1.05h-1.05zM3,8h2.05v1.05h-2.05zM11,8h4.05v1.05h-4.05zM1,9h3.05v2.05h-3.05zM12,9h3.05v2.05h-3.05zM1,11h4.05v1.05h-4.05zM11,11h4.05v1.05h-4.05zM1,12h5.05v1.05h-5.05zM10,12h5.05v1.05h-5.05z",
            0xFFEA8C2E to "M1,3h1.05v1.05h-1.05zM5,3h1.05v1.05h-1.05zM1,4h6.05v1.05h-6.05zM1,5h14.05v1.05h-14.05zM1,6h1.05v1.05h-1.05zM1,13h6.05v1.05h-6.05zM9,13h6.05v1.05h-6.05z",
            0xFF3DB05C to "M7,7h2.05v2.05h-2.05zM5,9h6.05v2.05h-6.05zM7,11h2.05v2.05h-2.05z",
            0xFFFFE68F to "M2,7h4.05v1.05h-4.05zM10,7h5.05v1.05h-5.05zM2,8h1.05v1.05h-1.05z",
            0xFFF8BA6C to "M2,3h3.05v1.05h-3.05z",
            0xFF1B1B1F to "M1,2h5.05v1.05h-5.05zM0,3h1.05v4.05h-1.05zM6,3h1.05v1.05h-1.05zM7,4h8.05v1.05h-8.05zM15,5h1.05v1.05h-1.05zM2,6h14.05v1.05h-14.05zM0,7h2.05v1.05h-2.05zM6,7h1.05v1.05h-1.05zM9,7h1.05v1.05h-1.05zM15,7h1.05v7.05h-1.05zM0,8h1.05v6.05h-1.05zM5,8h2.05v1.05h-2.05zM9,8h2.05v1.05h-2.05zM4,9h1.05v2.05h-1.05zM11,9h1.05v2.05h-1.05zM5,11h2.05v1.05h-2.05zM9,11h2.05v1.05h-2.05zM6,12h1.05v1.05h-1.05zM9,12h1.05v1.05h-1.05zM7,13h2.05v1.05h-2.05zM1,14h14.05v1.05h-14.05z",
        )
    }

    /** rename.svg */
    val Rename: ImageVector by lazy {
        pixelIcon(
            "Rename",
            0xFFF6C445 to "M10,5h2.05v1.05h-2.05zM9,6h2.05v1.05h-2.05zM8,7h2.05v1.05h-2.05zM7,8h2.05v1.05h-2.05zM6,9h2.05v1.05h-2.05zM5,10h2.05v1.05h-2.05z",
            0xFFF59AC0 to "M13,1h2.05v1.05h-2.05zM12,2h3.05v1.05h-3.05zM12,3h2.05v1.05h-2.05z",
            0xFFFFE68F to "M10,4h1.05v1.05h-1.05zM9,5h1.05v1.05h-1.05zM8,6h1.05v1.05h-1.05zM7,7h1.05v1.05h-1.05zM6,8h1.05v1.05h-1.05zM5,9h1.05v1.05h-1.05z",
            0xFFC48C5C to "M4,10h1.05v1.05h-1.05zM3,11h3.05v1.05h-3.05zM3,12h2.05v1.05h-2.05z",
            0xFFA1A1AA to "M11,3h1.05v1.05h-1.05zM11,4h2.05v1.05h-2.05z",
            0xFF1B1B1F to "M13,0h2.05v1.05h-2.05zM12,1h1.05v1.05h-1.05zM15,1h1.05v2.05h-1.05zM11,2h1.05v1.05h-1.05zM10,3h1.05v1.05h-1.05zM14,3h1.05v1.05h-1.05zM9,4h1.05v1.05h-1.05zM13,4h1.05v1.05h-1.05zM8,5h1.05v1.05h-1.05zM12,5h1.05v1.05h-1.05zM7,6h1.05v1.05h-1.05zM11,6h1.05v1.05h-1.05zM6,7h1.05v1.05h-1.05zM10,7h1.05v1.05h-1.05zM5,8h1.05v1.05h-1.05zM9,8h1.05v1.05h-1.05zM4,9h1.05v1.05h-1.05zM8,9h1.05v1.05h-1.05zM3,10h1.05v1.05h-1.05zM7,10h1.05v1.05h-1.05zM2,11h1.05v2.05h-1.05zM6,11h1.05v1.05h-1.05zM5,12h1.05v1.05h-1.05zM2,13h3.05v1.05h-3.05z",
        )
    }

    /** share.svg */
    val Share: ImageVector by lazy {
        pixelIcon(
            "Share",
            0xFF3DB05C to "M10,1h3.05v1.05h-3.05zM9,2h1.05v1.05h-1.05zM11,2h3.05v1.05h-3.05zM9,3h5.05v2.05h-5.05zM10,5h3.05v1.05h-3.05zM3,6h3.05v1.05h-3.05zM2,7h1.05v1.05h-1.05zM4,7h3.05v1.05h-3.05zM2,8h5.05v2.05h-5.05zM3,10h3.05v1.05h-3.05zM10,10h3.05v1.05h-3.05zM9,11h1.05v1.05h-1.05zM11,11h3.05v1.05h-3.05zM9,12h5.05v2.05h-5.05zM10,14h3.05v1.05h-3.05z",
            0xFF93E2A4 to "M10,2h1.05v1.05h-1.05zM3,7h1.05v1.05h-1.05zM10,11h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M10,0h3.05v1.05h-3.05zM9,1h1.05v1.05h-1.05zM13,1h1.05v1.05h-1.05zM8,2h1.05v3.05h-1.05zM14,2h1.05v3.05h-1.05zM3,5h3.05v1.05h-3.05zM8,5h2.05v1.05h-2.05zM13,5h1.05v1.05h-1.05zM2,6h1.05v1.05h-1.05zM6,6h2.05v1.05h-2.05zM10,6h3.05v1.05h-3.05zM1,7h1.05v3.05h-1.05zM7,7h1.05v3.05h-1.05zM10,9h3.05v1.05h-3.05zM2,10h1.05v1.05h-1.05zM6,10h4.05v1.05h-4.05zM13,10h1.05v1.05h-1.05zM3,11h3.05v1.05h-3.05zM8,11h1.05v3.05h-1.05zM14,11h1.05v3.05h-1.05zM9,14h1.05v1.05h-1.05zM13,14h1.05v1.05h-1.05zM10,15h3.05v1.05h-3.05z",
        )
    }

    /** select_all.svg */
    val SelectAll: ImageVector by lazy {
        pixelIcon(
            "SelectAll",
            0xFFFFFFFF to "M2,2h11.05v3.05h-11.05zM2,5h8.05v1.05h-8.05zM12,5h1.05v1.05h-1.05zM2,6h7.05v1.05h-7.05zM11,6h2.05v1.05h-2.05zM2,7h6.05v1.05h-6.05zM10,7h3.05v1.05h-3.05zM2,8h2.05v1.05h-2.05zM6,8h1.05v1.05h-1.05zM9,8h4.05v1.05h-4.05zM2,9h3.05v1.05h-3.05zM8,9h5.05v1.05h-5.05zM2,10h4.05v1.05h-4.05zM7,10h6.05v1.05h-6.05zM2,11h11.05v2.05h-11.05z",
            0xFFD4D4D8 to "M13,2h1.05v11.05h-1.05zM2,13h12.05v1.05h-12.05z",
            0xFF3DB05C to "M10,5h2.05v1.05h-2.05zM9,6h2.05v1.05h-2.05zM8,7h2.05v1.05h-2.05zM4,8h2.05v1.05h-2.05zM7,8h2.05v1.05h-2.05zM5,9h3.05v1.05h-3.05zM6,10h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M1,1h14.05v1.05h-14.05zM1,2h1.05v12.05h-1.05zM14,2h1.05v12.05h-1.05zM1,14h14.05v1.05h-14.05z",
        )
    }

    /** box.svg */
    val Box: ImageVector by lazy {
        pixelIcon(
            "Box",
            0xFF8B5A2B to "M2,3h11.05v1.05h-11.05zM4,5h2.05v3.05h-2.05zM10,5h2.05v3.05h-2.05zM4,8h8.05v5.05h-8.05z",
            0xFFC48C5C to "M2,2h12.05v1.05h-12.05zM3,5h1.05v8.05h-1.05z",
            0xFFB45F1C to "M13,3h1.05v1.05h-1.05zM12,5h1.05v8.05h-1.05zM3,13h10.05v1.05h-10.05z",
            0xFFF6C445 to "M6,6h4.05v2.05h-4.05z",
            0xFFFFE68F to "M6,5h4.05v1.05h-4.05z",
            0xFF1B1B1F to "M1,1h14.05v1.05h-14.05zM1,2h1.05v2.05h-1.05zM14,2h1.05v2.05h-1.05zM1,4h14.05v1.05h-14.05zM2,5h1.05v9.05h-1.05zM13,5h1.05v9.05h-1.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** archive.svg */
    val Archive: ImageVector by lazy {
        pixelIcon(
            "Archive",
            0xFF8B5A2B to "M2,3h11.05v1.05h-11.05zM4,5h2.05v3.05h-2.05zM10,5h2.05v3.05h-2.05zM4,8h1.05v1.05h-1.05zM11,8h1.05v1.05h-1.05zM4,10h1.05v1.05h-1.05zM11,10h1.05v1.05h-1.05zM4,11h2.05v1.05h-2.05zM10,11h2.05v1.05h-2.05zM4,12h3.05v1.05h-3.05zM9,12h3.05v1.05h-3.05z",
            0xFFC48C5C to "M2,2h12.05v1.05h-12.05zM3,5h1.05v8.05h-1.05z",
            0xFF3DB05C to "M7,5h2.05v4.05h-2.05zM5,9h6.05v1.05h-6.05zM6,10h4.05v1.05h-4.05zM7,11h2.05v1.05h-2.05z",
            0xFFB45F1C to "M13,3h1.05v1.05h-1.05zM12,5h1.05v8.05h-1.05zM3,13h10.05v1.05h-10.05z",
            0xFF1B1B1F to "M1,1h14.05v1.05h-14.05zM1,2h1.05v2.05h-1.05zM14,2h1.05v2.05h-1.05zM1,4h14.05v1.05h-14.05zM2,5h1.05v9.05h-1.05zM6,5h1.05v3.05h-1.05zM9,5h1.05v3.05h-1.05zM13,5h1.05v9.05h-1.05zM5,8h2.05v1.05h-2.05zM9,8h2.05v1.05h-2.05zM4,9h1.05v1.05h-1.05zM11,9h1.05v1.05h-1.05zM5,10h1.05v1.05h-1.05zM10,10h1.05v1.05h-1.05zM6,11h1.05v1.05h-1.05zM9,11h1.05v1.05h-1.05zM7,12h2.05v1.05h-2.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** unarchive.svg */
    val Unarchive: ImageVector by lazy {
        pixelIcon(
            "Unarchive",
            0xFF8B5A2B to "M2,3h11.05v1.05h-11.05zM4,5h2.05v1.05h-2.05zM10,5h2.05v1.05h-2.05zM4,6h1.05v1.05h-1.05zM11,6h1.05v1.05h-1.05zM4,8h1.05v1.05h-1.05zM11,8h1.05v1.05h-1.05zM4,9h2.05v3.05h-2.05zM10,9h2.05v3.05h-2.05zM4,12h3.05v1.05h-3.05zM9,12h3.05v1.05h-3.05z",
            0xFFC48C5C to "M2,2h12.05v1.05h-12.05zM3,5h1.05v8.05h-1.05z",
            0xFF2FA4D6 to "M7,5h2.05v1.05h-2.05zM6,6h4.05v1.05h-4.05zM5,7h6.05v1.05h-6.05zM7,8h2.05v4.05h-2.05z",
            0xFFB45F1C to "M13,3h1.05v1.05h-1.05zM12,5h1.05v8.05h-1.05zM3,13h10.05v1.05h-10.05z",
            0xFF1B1B1F to "M1,1h14.05v1.05h-14.05zM1,2h1.05v2.05h-1.05zM14,2h1.05v2.05h-1.05zM1,4h14.05v1.05h-14.05zM2,5h1.05v9.05h-1.05zM6,5h1.05v1.05h-1.05zM9,5h1.05v1.05h-1.05zM13,5h1.05v9.05h-1.05zM5,6h1.05v1.05h-1.05zM10,6h1.05v1.05h-1.05zM4,7h1.05v1.05h-1.05zM11,7h1.05v1.05h-1.05zM5,8h2.05v1.05h-2.05zM9,8h2.05v1.05h-2.05zM6,9h1.05v3.05h-1.05zM9,9h1.05v3.05h-1.05zM7,12h2.05v1.05h-2.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** open_in_new.svg */
    val OpenInNew: ImageVector by lazy {
        pixelIcon(
            "OpenInNew",
            0xFFFFFFFF to "M2,6h6.05v1.05h-6.05zM2,7h5.05v1.05h-5.05zM11,7h1.05v1.05h-1.05zM2,8h6.05v1.05h-6.05zM10,8h2.05v1.05h-2.05zM2,9h10.05v4.05h-10.05z",
            0xFF3DB05C to "M9,1h6.05v1.05h-6.05zM13,2h2.05v1.05h-2.05zM12,3h3.05v1.05h-3.05zM11,4h2.05v1.05h-2.05zM14,4h1.05v3.05h-1.05zM10,5h2.05v1.05h-2.05zM9,6h2.05v1.05h-2.05zM8,7h2.05v1.05h-2.05z",
            0xFF2FA4D6 to "M2,4h8.05v1.05h-8.05zM2,5h7.05v1.05h-7.05z",
            0xFFD4D4D8 to "M2,13h10.05v1.05h-10.05z",
            0xFF1B1B1F to "M9,0h6.05v1.05h-6.05zM8,1h1.05v1.05h-1.05zM15,1h1.05v6.05h-1.05zM9,2h4.05v1.05h-4.05zM1,3h11.05v1.05h-11.05zM1,4h1.05v10.05h-1.05zM10,4h1.05v1.05h-1.05zM13,4h1.05v1.05h-1.05zM9,5h1.05v1.05h-1.05zM12,5h2.05v1.05h-2.05zM8,6h1.05v1.05h-1.05zM11,6h3.05v1.05h-3.05zM7,7h1.05v1.05h-1.05zM10,7h1.05v1.05h-1.05zM12,7h1.05v7.05h-1.05zM14,7h1.05v1.05h-1.05zM8,8h2.05v1.05h-2.05zM1,14h12.05v1.05h-12.05z",
        )
    }

    /** document.svg */
    val Document: ImageVector by lazy {
        pixelIcon(
            "Document",
            0xFFFFFFFF to "M3,2h7.05v1.05h-7.05zM3,3h1.05v1.05h-1.05zM9,3h1.05v1.05h-1.05zM3,4h7.05v1.05h-7.05zM3,5h1.05v1.05h-1.05zM12,5h1.05v1.05h-1.05zM3,6h10.05v1.05h-10.05zM3,7h1.05v1.05h-1.05zM12,7h1.05v1.05h-1.05zM3,8h10.05v1.05h-10.05zM3,9h1.05v1.05h-1.05zM12,9h1.05v1.05h-1.05zM3,10h10.05v1.05h-10.05zM3,11h1.05v1.05h-1.05zM10,11h3.05v1.05h-3.05zM3,12h10.05v1.05h-10.05z",
            0xFFA1A1AA to "M4,3h5.05v1.05h-5.05zM4,5h8.05v1.05h-8.05zM4,7h8.05v1.05h-8.05zM4,9h8.05v1.05h-8.05zM4,11h6.05v1.05h-6.05z",
            0xFFD4D4D8 to "M11,3h1.05v1.05h-1.05zM3,13h10.05v1.05h-10.05z",
            0xFF1B1B1F to "M2,1h9.05v1.05h-9.05zM2,2h1.05v12.05h-1.05zM10,2h2.05v1.05h-2.05zM10,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM10,4h4.05v1.05h-4.05zM13,5h1.05v9.05h-1.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** file.svg */
    val File: ImageVector by lazy {
        pixelIcon(
            "File",
            0xFFFFFFFF to "M3,2h7.05v3.05h-7.05zM3,5h10.05v8.05h-10.05z",
            0xFFD4D4D8 to "M11,3h1.05v1.05h-1.05zM3,13h10.05v1.05h-10.05z",
            0xFF1B1B1F to "M2,1h9.05v1.05h-9.05zM2,2h1.05v12.05h-1.05zM10,2h2.05v1.05h-2.05zM10,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM10,4h4.05v1.05h-4.05zM13,5h1.05v9.05h-1.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** fmt_pdf.svg */
    val FormatPdf: ImageVector by lazy {
        pixelIcon(
            "FormatPdf",
            0xFFFFFFFF to "M3,2h7.05v3.05h-7.05zM3,5h10.05v2.05h-10.05zM2,8h3.05v1.05h-3.05zM6,8h2.05v1.05h-2.05zM10,8h3.05v1.05h-3.05zM2,9h1.05v1.05h-1.05zM4,9h1.05v1.05h-1.05zM6,9h1.05v3.05h-1.05zM8,9h1.05v3.05h-1.05zM10,9h1.05v1.05h-1.05zM2,10h3.05v1.05h-3.05zM10,10h2.05v1.05h-2.05zM2,11h1.05v2.05h-1.05zM10,11h1.05v2.05h-1.05zM6,12h2.05v1.05h-2.05z",
            0xFFE5484D to "M1,9h1.05v3.05h-1.05zM3,9h1.05v1.05h-1.05zM5,9h1.05v2.05h-1.05zM7,9h1.05v3.05h-1.05zM9,9h1.05v3.05h-1.05zM11,9h4.05v1.05h-4.05zM12,10h3.05v1.05h-3.05zM3,11h3.05v1.05h-3.05zM11,11h4.05v1.05h-4.05z",
            0xFFA3262B to "M1,12h1.05v1.05h-1.05zM3,12h3.05v1.05h-3.05zM8,12h2.05v1.05h-2.05zM11,12h4.05v1.05h-4.05z",
            0xFFFF9C9C to "M1,8h1.05v1.05h-1.05zM5,8h1.05v1.05h-1.05zM8,8h2.05v1.05h-2.05zM13,8h2.05v1.05h-2.05z",
            0xFFD4D4D8 to "M11,3h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M2,1h9.05v1.05h-9.05zM2,2h1.05v5.05h-1.05zM10,2h2.05v1.05h-2.05zM10,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM10,4h4.05v1.05h-4.05zM13,5h1.05v2.05h-1.05zM0,7h16.05v1.05h-16.05zM0,8h1.05v5.05h-1.05zM15,8h1.05v5.05h-1.05zM0,13h16.05v1.05h-16.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** fmt_doc.svg */
    val FormatDoc: ImageVector by lazy {
        pixelIcon(
            "FormatDoc",
            0xFFFFFFFF to "M3,2h7.05v3.05h-7.05zM3,5h10.05v2.05h-10.05zM2,8h2.05v1.05h-2.05zM6,8h3.05v1.05h-3.05zM10,8h3.05v1.05h-3.05zM2,9h1.05v3.05h-1.05zM4,9h1.05v3.05h-1.05zM6,9h1.05v3.05h-1.05zM8,9h1.05v3.05h-1.05zM10,9h1.05v3.05h-1.05zM2,12h2.05v1.05h-2.05zM6,12h3.05v1.05h-3.05zM10,12h3.05v1.05h-3.05z",
            0xFF2FA4D6 to "M1,9h1.05v3.05h-1.05zM3,9h1.05v3.05h-1.05zM5,9h1.05v3.05h-1.05zM7,9h1.05v3.05h-1.05zM9,9h1.05v3.05h-1.05zM11,9h4.05v3.05h-4.05z",
            0xFF8ADAF2 to "M1,8h1.05v1.05h-1.05zM4,8h2.05v1.05h-2.05zM9,8h1.05v1.05h-1.05zM13,8h2.05v1.05h-2.05z",
            0xFF1C6EA4 to "M1,12h1.05v1.05h-1.05zM4,12h2.05v1.05h-2.05zM9,12h1.05v1.05h-1.05zM13,12h2.05v1.05h-2.05z",
            0xFFD4D4D8 to "M11,3h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M2,1h9.05v1.05h-9.05zM2,2h1.05v5.05h-1.05zM10,2h2.05v1.05h-2.05zM10,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM10,4h4.05v1.05h-4.05zM13,5h1.05v2.05h-1.05zM0,7h16.05v1.05h-16.05zM0,8h1.05v5.05h-1.05zM15,8h1.05v5.05h-1.05zM0,13h16.05v1.05h-16.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** fmt_xls.svg */
    val FormatXls: ImageVector by lazy {
        pixelIcon(
            "FormatXls",
            0xFFFFFFFF to "M3,2h7.05v3.05h-7.05zM3,5h10.05v2.05h-10.05zM2,8h1.05v2.05h-1.05zM4,8h1.05v2.05h-1.05zM6,8h1.05v4.05h-1.05zM10,8h3.05v1.05h-3.05zM10,9h1.05v1.05h-1.05zM3,10h1.05v1.05h-1.05zM10,10h3.05v1.05h-3.05zM2,11h1.05v2.05h-1.05zM4,11h1.05v2.05h-1.05zM12,11h1.05v1.05h-1.05zM6,12h3.05v1.05h-3.05zM10,12h3.05v1.05h-3.05z",
            0xFF3DB05C to "M1,9h1.05v1.05h-1.05zM3,9h1.05v1.05h-1.05zM5,9h1.05v1.05h-1.05zM7,9h3.05v2.05h-3.05zM11,9h4.05v1.05h-4.05zM1,10h2.05v1.05h-2.05zM4,10h2.05v1.05h-2.05zM13,10h2.05v2.05h-2.05zM1,11h1.05v1.05h-1.05zM3,11h1.05v1.05h-1.05zM5,11h1.05v1.05h-1.05zM7,11h5.05v1.05h-5.05z",
            0xFF93E2A4 to "M1,8h1.05v1.05h-1.05zM3,8h1.05v1.05h-1.05zM5,8h1.05v1.05h-1.05zM7,8h3.05v1.05h-3.05zM13,8h2.05v1.05h-2.05z",
            0xFF23793D to "M1,12h1.05v1.05h-1.05zM3,12h1.05v1.05h-1.05zM5,12h1.05v1.05h-1.05zM9,12h1.05v1.05h-1.05zM13,12h2.05v1.05h-2.05z",
            0xFFD4D4D8 to "M11,3h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M2,1h9.05v1.05h-9.05zM2,2h1.05v5.05h-1.05zM10,2h2.05v1.05h-2.05zM10,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM10,4h4.05v1.05h-4.05zM13,5h1.05v2.05h-1.05zM0,7h16.05v1.05h-16.05zM0,8h1.05v5.05h-1.05zM15,8h1.05v5.05h-1.05zM0,13h16.05v1.05h-16.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** fmt_ppt.svg */
    val FormatPpt: ImageVector by lazy {
        pixelIcon(
            "FormatPpt",
            0xFFFFFFFF to "M3,2h7.05v3.05h-7.05zM3,5h10.05v2.05h-10.05zM2,8h3.05v1.05h-3.05zM6,8h3.05v1.05h-3.05zM10,8h3.05v1.05h-3.05zM2,9h1.05v1.05h-1.05zM4,9h1.05v1.05h-1.05zM6,9h1.05v1.05h-1.05zM8,9h1.05v1.05h-1.05zM11,9h1.05v4.05h-1.05zM2,10h3.05v1.05h-3.05zM6,10h3.05v1.05h-3.05zM2,11h1.05v2.05h-1.05zM6,11h1.05v2.05h-1.05z",
            0xFFEA8C2E to "M1,9h1.05v3.05h-1.05zM3,9h1.05v1.05h-1.05zM5,9h1.05v2.05h-1.05zM7,9h1.05v1.05h-1.05zM9,9h2.05v2.05h-2.05zM12,9h3.05v3.05h-3.05zM3,11h3.05v1.05h-3.05zM7,11h4.05v1.05h-4.05z",
            0xFFB45F1C to "M1,12h1.05v1.05h-1.05zM3,12h3.05v1.05h-3.05zM7,12h4.05v1.05h-4.05zM12,12h3.05v1.05h-3.05z",
            0xFFF8BA6C to "M1,8h1.05v1.05h-1.05zM5,8h1.05v1.05h-1.05zM9,8h1.05v1.05h-1.05zM13,8h2.05v1.05h-2.05z",
            0xFFD4D4D8 to "M11,3h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M2,1h9.05v1.05h-9.05zM2,2h1.05v5.05h-1.05zM10,2h2.05v1.05h-2.05zM10,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM10,4h4.05v1.05h-4.05zM13,5h1.05v2.05h-1.05zM0,7h16.05v1.05h-16.05zM0,8h1.05v5.05h-1.05zM15,8h1.05v5.05h-1.05zM0,13h16.05v1.05h-16.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** fmt_txt.svg */
    val FormatTxt: ImageVector by lazy {
        pixelIcon(
            "FormatTxt",
            0xFFFFFFFF to "M3,2h7.05v3.05h-7.05zM3,5h10.05v2.05h-10.05zM2,8h3.05v1.05h-3.05zM6,8h1.05v2.05h-1.05zM8,8h1.05v2.05h-1.05zM10,8h3.05v1.05h-3.05zM3,9h1.05v4.05h-1.05zM11,9h1.05v4.05h-1.05zM7,10h1.05v1.05h-1.05zM6,11h1.05v2.05h-1.05zM8,11h1.05v2.05h-1.05z",
            0xFF62626B to "M1,9h2.05v3.05h-2.05zM4,9h2.05v1.05h-2.05zM7,9h1.05v1.05h-1.05zM9,9h2.05v1.05h-2.05zM12,9h3.05v3.05h-3.05zM4,10h3.05v1.05h-3.05zM8,10h3.05v1.05h-3.05zM4,11h2.05v1.05h-2.05zM7,11h1.05v1.05h-1.05zM9,11h2.05v1.05h-2.05z",
            0xFFA1A1AA to "M1,8h1.05v1.05h-1.05zM5,8h1.05v1.05h-1.05zM7,8h1.05v1.05h-1.05zM9,8h1.05v1.05h-1.05zM13,8h2.05v1.05h-2.05z",
            0xFFD4D4D8 to "M11,3h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M2,1h9.05v1.05h-9.05zM2,2h1.05v5.05h-1.05zM10,2h2.05v1.05h-2.05zM10,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM10,4h4.05v1.05h-4.05zM13,5h1.05v2.05h-1.05zM0,7h16.05v1.05h-16.05zM0,8h1.05v4.05h-1.05zM15,8h1.05v4.05h-1.05zM0,12h3.05v1.05h-3.05zM4,12h2.05v1.05h-2.05zM7,12h1.05v1.05h-1.05zM9,12h2.05v1.05h-2.05zM12,12h4.05v1.05h-4.05zM0,13h16.05v1.05h-16.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** fmt_cbr.svg */
    val FormatCbr: ImageVector by lazy {
        pixelIcon(
            "FormatCbr",
            0xFFFFFFFF to "M3,2h7.05v3.05h-7.05zM3,5h10.05v2.05h-10.05zM2,8h3.05v1.05h-3.05zM6,8h2.05v1.05h-2.05zM10,8h2.05v1.05h-2.05zM2,9h1.05v3.05h-1.05zM6,9h1.05v1.05h-1.05zM8,9h1.05v1.05h-1.05zM10,9h1.05v1.05h-1.05zM12,9h1.05v1.05h-1.05zM6,10h2.05v1.05h-2.05zM10,10h2.05v1.05h-2.05zM6,11h1.05v1.05h-1.05zM8,11h1.05v1.05h-1.05zM10,11h1.05v2.05h-1.05zM12,11h1.05v2.05h-1.05zM2,12h3.05v1.05h-3.05zM6,12h2.05v1.05h-2.05z",
            0xFFB077F2 to "M1,9h1.05v3.05h-1.05zM3,9h3.05v3.05h-3.05zM7,9h1.05v1.05h-1.05zM9,9h1.05v1.05h-1.05zM11,9h1.05v1.05h-1.05zM13,9h2.05v1.05h-2.05zM8,10h2.05v1.05h-2.05zM12,10h3.05v1.05h-3.05zM7,11h1.05v1.05h-1.05zM9,11h1.05v1.05h-1.05zM11,11h1.05v1.05h-1.05zM13,11h2.05v1.05h-2.05z",
            0xFFD4A0FA to "M1,8h1.05v1.05h-1.05zM5,8h1.05v1.05h-1.05zM8,8h2.05v1.05h-2.05zM12,8h3.05v1.05h-3.05z",
            0xFFD4D4D8 to "M11,3h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M2,1h9.05v1.05h-9.05zM2,2h1.05v5.05h-1.05zM10,2h2.05v1.05h-2.05zM10,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM10,4h4.05v1.05h-4.05zM13,5h1.05v2.05h-1.05zM0,7h16.05v1.05h-16.05zM0,8h1.05v4.05h-1.05zM15,8h1.05v4.05h-1.05zM0,12h2.05v1.05h-2.05zM5,12h1.05v1.05h-1.05zM8,12h2.05v1.05h-2.05zM11,12h1.05v1.05h-1.05zM13,12h3.05v1.05h-3.05zM0,13h16.05v1.05h-16.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** fmt_cbz.svg */
    val FormatCbz: ImageVector by lazy {
        pixelIcon(
            "FormatCbz",
            0xFFFFFFFF to "M3,2h7.05v3.05h-7.05zM3,5h10.05v2.05h-10.05zM2,8h3.05v1.05h-3.05zM6,8h2.05v1.05h-2.05zM10,8h3.05v1.05h-3.05zM2,9h1.05v3.05h-1.05zM6,9h1.05v1.05h-1.05zM8,9h1.05v1.05h-1.05zM12,9h1.05v1.05h-1.05zM6,10h2.05v1.05h-2.05zM11,10h1.05v1.05h-1.05zM6,11h1.05v1.05h-1.05zM8,11h1.05v1.05h-1.05zM10,11h1.05v1.05h-1.05zM2,12h3.05v1.05h-3.05zM6,12h2.05v1.05h-2.05zM10,12h3.05v1.05h-3.05z",
            0xFFB077F2 to "M1,9h1.05v3.05h-1.05zM3,9h3.05v3.05h-3.05zM7,9h1.05v1.05h-1.05zM9,9h3.05v1.05h-3.05zM13,9h2.05v1.05h-2.05zM8,10h3.05v1.05h-3.05zM12,10h3.05v1.05h-3.05zM7,11h1.05v1.05h-1.05zM9,11h1.05v1.05h-1.05zM11,11h4.05v1.05h-4.05z",
            0xFFD4A0FA to "M1,8h1.05v1.05h-1.05zM5,8h1.05v1.05h-1.05zM8,8h2.05v1.05h-2.05zM13,8h2.05v1.05h-2.05z",
            0xFFD4D4D8 to "M11,3h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M2,1h9.05v1.05h-9.05zM2,2h1.05v5.05h-1.05zM10,2h2.05v1.05h-2.05zM10,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM10,4h4.05v1.05h-4.05zM13,5h1.05v2.05h-1.05zM0,7h16.05v1.05h-16.05zM0,8h1.05v4.05h-1.05zM15,8h1.05v4.05h-1.05zM0,12h2.05v1.05h-2.05zM5,12h1.05v1.05h-1.05zM8,12h2.05v1.05h-2.05zM13,12h3.05v1.05h-3.05zM0,13h16.05v1.05h-16.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** fmt_fb2.svg */
    val FormatFb2: ImageVector by lazy {
        pixelIcon(
            "FormatFb2",
            0xFFFFFFFF to "M3,2h7.05v3.05h-7.05zM3,5h10.05v2.05h-10.05zM2,8h3.05v1.05h-3.05zM6,8h2.05v1.05h-2.05zM10,8h3.05v1.05h-3.05zM2,9h1.05v1.05h-1.05zM6,9h1.05v1.05h-1.05zM8,9h1.05v1.05h-1.05zM12,9h1.05v1.05h-1.05zM2,10h2.05v1.05h-2.05zM6,10h2.05v1.05h-2.05zM10,10h3.05v1.05h-3.05zM2,11h1.05v2.05h-1.05zM6,11h1.05v1.05h-1.05zM8,11h1.05v1.05h-1.05zM10,11h1.05v1.05h-1.05zM6,12h2.05v1.05h-2.05zM10,12h3.05v1.05h-3.05z",
            0xFF8B5A2B to "M1,9h1.05v3.05h-1.05zM3,9h3.05v1.05h-3.05zM7,9h1.05v1.05h-1.05zM9,9h3.05v1.05h-3.05zM13,9h2.05v2.05h-2.05zM4,10h2.05v1.05h-2.05zM8,10h2.05v1.05h-2.05zM3,11h3.05v1.05h-3.05zM7,11h1.05v1.05h-1.05zM9,11h1.05v1.05h-1.05zM11,11h4.05v1.05h-4.05z",
            0xFFB45F1C to "M1,12h1.05v1.05h-1.05zM3,12h3.05v1.05h-3.05zM8,12h2.05v1.05h-2.05zM13,12h2.05v1.05h-2.05z",
            0xFFC48C5C to "M1,8h1.05v1.05h-1.05zM5,8h1.05v1.05h-1.05zM8,8h2.05v1.05h-2.05zM13,8h2.05v1.05h-2.05z",
            0xFFD4D4D8 to "M11,3h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M2,1h9.05v1.05h-9.05zM2,2h1.05v5.05h-1.05zM10,2h2.05v1.05h-2.05zM10,3h1.05v1.05h-1.05zM12,3h1.05v1.05h-1.05zM10,4h4.05v1.05h-4.05zM13,5h1.05v2.05h-1.05zM0,7h16.05v1.05h-16.05zM0,8h1.05v5.05h-1.05zM15,8h1.05v5.05h-1.05zM0,13h16.05v1.05h-16.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** fmt_epub.svg */
    val FormatEpub: ImageVector by lazy {
        pixelIcon(
            "FormatEpub",
            0xFF3DB05C to "M6,3h6.05v1.05h-6.05zM6,4h1.05v3.05h-1.05zM11,4h1.05v3.05h-1.05zM6,7h6.05v7.05h-6.05z",
            0xFF23793D to "M4,2h2.05v12.05h-2.05z",
            0xFFFFFFFF to "M12,3h1.05v11.05h-1.05zM7,4h4.05v1.05h-4.05zM5,14h8.05v1.05h-8.05z",
            0xFFFFE68F to "M7,5h4.05v2.05h-4.05z",
            0xFF93E2A4 to "M6,2h6.05v1.05h-6.05z",
            0xFF1B1B1F to "M3,1h10.05v1.05h-10.05zM3,2h1.05v12.05h-1.05zM12,2h1.05v1.05h-1.05zM13,3h1.05v12.05h-1.05zM3,14h2.05v1.05h-2.05zM4,15h10.05v1.05h-10.05z",
        )
    }

    /** menu_book.svg */
    val MenuBook: ImageVector by lazy {
        pixelIcon(
            "MenuBook",
            0xFFFFFFFF to "M1,3h6.05v2.05h-6.05zM9,3h6.05v2.05h-6.05zM1,5h1.05v1.05h-1.05zM6,5h1.05v1.05h-1.05zM9,5h1.05v1.05h-1.05zM14,5h1.05v1.05h-1.05zM1,6h6.05v1.05h-6.05zM9,6h6.05v1.05h-6.05zM1,7h1.05v1.05h-1.05zM6,7h1.05v1.05h-1.05zM9,7h1.05v1.05h-1.05zM14,7h1.05v1.05h-1.05zM1,8h6.05v1.05h-6.05zM9,8h6.05v1.05h-6.05zM1,9h1.05v1.05h-1.05zM6,9h1.05v1.05h-1.05zM9,9h1.05v1.05h-1.05zM14,9h1.05v1.05h-1.05zM1,10h6.05v1.05h-6.05zM9,10h6.05v1.05h-6.05zM1,11h1.05v1.05h-1.05zM6,11h1.05v1.05h-1.05zM9,11h1.05v1.05h-1.05zM14,11h1.05v1.05h-1.05zM1,12h6.05v1.05h-6.05zM9,12h6.05v1.05h-6.05z",
            0xFF3DB05C to "M0,4h1.05v9.05h-1.05zM15,4h1.05v9.05h-1.05zM0,13h16.05v1.05h-16.05z",
            0xFFA1A1AA to "M2,5h4.05v1.05h-4.05zM10,5h4.05v1.05h-4.05zM2,7h4.05v1.05h-4.05zM10,7h4.05v1.05h-4.05zM2,9h4.05v1.05h-4.05zM10,9h4.05v1.05h-4.05zM2,11h4.05v1.05h-4.05zM10,11h4.05v1.05h-4.05z",
            0xFF1B1B1F to "M1,2h6.05v1.05h-6.05zM9,2h6.05v1.05h-6.05zM0,3h1.05v1.05h-1.05zM7,3h2.05v10.05h-2.05zM15,3h1.05v1.05h-1.05zM0,14h16.05v1.05h-16.05z",
        )
    }

    /** image.svg */
    val Image: ImageVector by lazy {
        pixelIcon(
            "Image",
            0xFFB5E3FD to "M1,4h14.05v1.05h-14.05zM1,5h9.05v2.05h-9.05zM12,5h3.05v1.05h-3.05zM13,6h2.05v1.05h-2.05zM1,7h4.05v1.05h-4.05zM6,7h5.05v1.05h-5.05zM12,7h3.05v2.05h-3.05zM1,8h3.05v1.05h-3.05zM7,8h4.05v1.05h-4.05zM1,9h2.05v1.05h-2.05zM8,9h2.05v1.05h-2.05zM13,9h2.05v1.05h-2.05zM1,10h1.05v1.05h-1.05zM14,10h1.05v1.05h-1.05z",
            0xFF23793D to "M11,8h1.05v1.05h-1.05zM10,9h3.05v1.05h-3.05zM9,10h5.05v1.05h-5.05zM9,11h6.05v1.05h-6.05zM1,12h14.05v1.05h-14.05z",
            0xFF3DB05C to "M5,8h2.05v1.05h-2.05zM4,9h4.05v1.05h-4.05zM2,10h7.05v1.05h-7.05zM1,11h8.05v1.05h-8.05z",
            0xFF6CC6FF to "M1,3h14.05v1.05h-14.05z",
            0xFFF6C445 to "M11,5h1.05v1.05h-1.05zM10,6h3.05v1.05h-3.05zM11,7h1.05v1.05h-1.05z",
            0xFF93E2A4 to "M5,7h1.05v1.05h-1.05zM4,8h1.05v1.05h-1.05zM3,9h1.05v1.05h-1.05z",
            0xFFFFE68F to "M10,5h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M0,2h16.05v1.05h-16.05zM0,3h1.05v10.05h-1.05zM15,3h1.05v10.05h-1.05zM0,13h16.05v1.05h-16.05z",
        )
    }

    /** movie.svg */
    val Movie: ImageVector by lazy {
        pixelIcon(
            "Movie",
            0xFF62626B to "M3,7h4.05v5.05h-4.05zM8,7h6.05v1.05h-6.05zM9,8h5.05v1.05h-5.05zM10,9h4.05v1.05h-4.05zM9,10h5.05v1.05h-5.05zM8,11h6.05v1.05h-6.05zM3,12h11.05v1.05h-11.05z",
            0xFFFFFFFF to "M2,3h2.05v1.05h-2.05zM6,3h2.05v1.05h-2.05zM10,3h2.05v1.05h-2.05zM3,4h2.05v1.05h-2.05zM7,4h2.05v1.05h-2.05zM11,4h2.05v1.05h-2.05zM7,7h1.05v1.05h-1.05zM7,8h2.05v1.05h-2.05zM7,9h3.05v1.05h-3.05zM7,10h2.05v1.05h-2.05zM7,11h1.05v1.05h-1.05z",
            0xFFA1A1AA to "M2,6h12.05v1.05h-12.05zM2,7h1.05v6.05h-1.05z",
            0xFF1B1B1F to "M1,2h14.05v1.05h-14.05zM1,3h1.05v1.05h-1.05zM4,3h2.05v1.05h-2.05zM8,3h2.05v1.05h-2.05zM12,3h3.05v1.05h-3.05zM1,4h2.05v1.05h-2.05zM5,4h2.05v1.05h-2.05zM9,4h2.05v1.05h-2.05zM13,4h2.05v1.05h-2.05zM1,5h14.05v1.05h-14.05zM1,6h1.05v7.05h-1.05zM14,6h1.05v7.05h-1.05zM1,13h14.05v1.05h-14.05z",
        )
    }

    /** music.svg */
    val Music: ImageVector by lazy {
        pixelIcon(
            "Music",
            0xFFD4A0FA to "M6,3h8.05v1.05h-8.05zM6,4h1.05v6.05h-1.05zM13,4h1.05v5.05h-1.05zM12,9h2.05v1.05h-2.05zM5,10h2.05v1.05h-2.05zM10,10h4.05v2.05h-4.05zM3,11h4.05v2.05h-4.05zM11,12h1.05v1.05h-1.05zM4,13h1.05v1.05h-1.05z",
            0xFFEBD1FF to "M6,2h8.05v1.05h-8.05zM11,9h1.05v1.05h-1.05zM4,10h1.05v1.05h-1.05z",
            0xFFB077F2 to "M12,12h1.05v1.05h-1.05zM5,13h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M6,1h8.05v1.05h-8.05zM5,2h1.05v7.05h-1.05zM14,2h1.05v10.05h-1.05zM7,4h6.05v1.05h-6.05zM7,5h1.05v8.05h-1.05zM12,5h1.05v3.05h-1.05zM11,8h2.05v1.05h-2.05zM4,9h2.05v1.05h-2.05zM10,9h1.05v1.05h-1.05zM3,10h1.05v1.05h-1.05zM9,10h1.05v2.05h-1.05zM2,11h1.05v2.05h-1.05zM10,12h1.05v1.05h-1.05zM13,12h1.05v1.05h-1.05zM3,13h1.05v1.05h-1.05zM6,13h1.05v1.05h-1.05zM11,13h2.05v1.05h-2.05zM4,14h2.05v1.05h-2.05z",
        )
    }

    /** android.svg */
    val Android: ImageVector by lazy {
        pixelIcon(
            "Android",
            0xFF3DB05C to "M5,4h6.05v1.05h-6.05zM4,5h8.05v1.05h-8.05zM3,6h2.05v1.05h-2.05zM6,6h4.05v1.05h-4.05zM11,6h2.05v1.05h-2.05zM3,7h10.05v1.05h-10.05zM2,8h12.05v1.05h-12.05zM2,10h1.05v1.05h-1.05zM13,10h1.05v1.05h-1.05zM2,11h12.05v4.05h-12.05z",
            0xFF93E2A4 to "M3,10h10.05v1.05h-10.05z",
            0xFFFFFFFF to "M5,6h1.05v1.05h-1.05zM10,6h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M4,1h1.05v2.05h-1.05zM11,1h1.05v1.05h-1.05zM10,2h1.05v1.05h-1.05zM5,3h6.05v1.05h-6.05zM4,4h1.05v1.05h-1.05zM11,4h1.05v1.05h-1.05zM3,5h1.05v1.05h-1.05zM12,5h1.05v1.05h-1.05zM2,6h1.05v2.05h-1.05zM13,6h1.05v2.05h-1.05zM1,8h1.05v1.05h-1.05zM14,8h1.05v1.05h-1.05zM1,9h14.05v1.05h-14.05zM1,10h1.05v5.05h-1.05zM14,10h1.05v5.05h-1.05zM2,15h12.05v1.05h-12.05z",
        )
    }

    /** phone.svg */
    val Phone: ImageVector by lazy {
        pixelIcon(
            "Phone",
            0xFF62626B to "M4,1h8.05v1.05h-8.05zM4,2h1.05v10.05h-1.05zM11,2h1.05v10.05h-1.05zM4,12h3.05v1.05h-3.05zM9,12h3.05v1.05h-3.05zM4,13h8.05v1.05h-8.05z",
            0xFFB5E3FD to "M6,3h4.05v1.05h-4.05zM6,4h1.05v1.05h-1.05zM8,4h2.05v1.05h-2.05zM6,5h4.05v6.05h-4.05z",
            0xFFA1A1AA to "M7,12h2.05v1.05h-2.05z",
            0xFF6CC6FF to "M7,4h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M4,0h8.05v1.05h-8.05zM3,1h1.05v13.05h-1.05zM12,1h1.05v13.05h-1.05zM5,2h6.05v1.05h-6.05zM5,3h1.05v8.05h-1.05zM10,3h1.05v8.05h-1.05zM5,11h6.05v1.05h-6.05zM4,14h8.05v1.05h-8.05z",
        )
    }

    /** sd_card.svg */
    val SdCard: ImageVector by lazy {
        pixelIcon(
            "SdCard",
            0xFF1C6EA4 to "M12,2h1.05v3.05h-1.05zM5,3h1.05v1.05h-1.05zM4,4h2.05v1.05h-2.05zM4,5h9.05v3.05h-9.05zM4,8h1.05v5.05h-1.05zM12,8h1.05v5.05h-1.05zM4,13h9.05v1.05h-9.05z",
            0xFFFFFFFF to "M6,9h5.05v1.05h-5.05zM6,10h1.05v1.05h-1.05zM10,10h1.05v1.05h-1.05zM6,11h5.05v1.05h-5.05z",
            0xFFF6C445 to "M6,2h1.05v3.05h-1.05zM8,2h1.05v3.05h-1.05zM10,2h1.05v3.05h-1.05z",
            0xFFA1A1AA to "M7,10h3.05v1.05h-3.05z",
            0xFF1B1B1F to "M6,1h7.05v1.05h-7.05zM5,2h1.05v1.05h-1.05zM7,2h1.05v3.05h-1.05zM9,2h1.05v3.05h-1.05zM11,2h1.05v3.05h-1.05zM13,2h1.05v12.05h-1.05zM4,3h1.05v1.05h-1.05zM3,4h1.05v10.05h-1.05zM5,8h7.05v1.05h-7.05zM5,9h1.05v3.05h-1.05zM11,9h1.05v3.05h-1.05zM5,12h7.05v1.05h-7.05zM4,14h9.05v1.05h-9.05z",
        )
    }

    /** download.svg */
    val Download: ImageVector by lazy {
        pixelIcon(
            "Download",
            0xFF3DB05C to "M8,1h1.05v6.05h-1.05zM4,7h8.05v1.05h-8.05zM5,8h6.05v1.05h-6.05zM6,9h4.05v1.05h-4.05zM7,10h2.05v1.05h-2.05z",
            0xFF62626B to "M2,13h12.05v1.05h-12.05z",
            0xFF93E2A4 to "M7,1h1.05v6.05h-1.05z",
            0xFFA1A1AA to "M2,10h1.05v3.05h-1.05zM13,10h1.05v3.05h-1.05z",
            0xFF1B1B1F to "M7,0h2.05v1.05h-2.05zM6,1h1.05v5.05h-1.05zM9,1h1.05v5.05h-1.05zM4,6h3.05v1.05h-3.05zM9,6h3.05v1.05h-3.05zM3,7h1.05v1.05h-1.05zM12,7h1.05v1.05h-1.05zM4,8h1.05v1.05h-1.05zM11,8h1.05v1.05h-1.05zM2,9h1.05v1.05h-1.05zM5,9h1.05v1.05h-1.05zM10,9h1.05v1.05h-1.05zM13,9h1.05v1.05h-1.05zM1,10h1.05v4.05h-1.05zM3,10h1.05v2.05h-1.05zM6,10h1.05v1.05h-1.05zM9,10h1.05v1.05h-1.05zM12,10h1.05v2.05h-1.05zM14,10h1.05v4.05h-1.05zM7,11h2.05v1.05h-2.05zM3,12h10.05v1.05h-10.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** camera.svg */
    val Camera: ImageVector by lazy {
        pixelIcon(
            "Camera",
            0xFF62626B to "M5,4h6.05v1.05h-6.05zM1,6h6.05v1.05h-6.05zM9,6h3.05v1.05h-3.05zM14,6h1.05v1.05h-1.05zM1,7h4.05v5.05h-4.05zM11,7h4.05v5.05h-4.05zM1,12h6.05v1.05h-6.05zM9,12h6.05v1.05h-6.05zM1,13h14.05v1.05h-14.05z",
            0xFFA1A1AA to "M5,3h6.05v1.05h-6.05zM1,5h14.05v1.05h-14.05z",
            0xFFB5E3FD to "M7,7h2.05v1.05h-2.05zM7,8h3.05v1.05h-3.05zM6,9h4.05v1.05h-4.05zM6,10h3.05v1.05h-3.05zM7,11h2.05v1.05h-2.05z",
            0xFFF6C445 to "M12,6h2.05v1.05h-2.05z",
            0xFFFFFFFF to "M6,8h1.05v1.05h-1.05z",
            0xFF6CC6FF to "M9,10h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M5,2h6.05v1.05h-6.05zM4,3h1.05v1.05h-1.05zM11,3h1.05v1.05h-1.05zM1,4h4.05v1.05h-4.05zM11,4h4.05v1.05h-4.05zM0,5h1.05v9.05h-1.05zM15,5h1.05v9.05h-1.05zM7,6h2.05v1.05h-2.05zM5,7h2.05v1.05h-2.05zM9,7h2.05v1.05h-2.05zM5,8h1.05v3.05h-1.05zM10,8h1.05v3.05h-1.05zM5,11h2.05v1.05h-2.05zM9,11h2.05v1.05h-2.05zM7,12h2.05v1.05h-2.05zM1,14h14.05v1.05h-14.05z",
        )
    }

    /** pie_chart.svg */
    val PieChart: ImageVector by lazy {
        pixelIcon(
            "PieChart",
            0xFFF6C445 to "M2,6h2.05v1.05h-2.05zM1,7h6.05v1.05h-6.05zM1,8h7.05v1.05h-7.05zM2,9h6.05v2.05h-6.05zM2,11h5.05v1.05h-5.05zM3,12h4.05v1.05h-4.05zM4,13h3.05v1.05h-3.05z",
            0xFFE5484D to "M8,8h7.05v1.05h-7.05zM8,9h6.05v2.05h-6.05zM7,11h7.05v1.05h-7.05zM7,12h6.05v1.05h-6.05zM7,13h5.05v1.05h-5.05zM7,14h2.05v1.05h-2.05z",
            0xFF2FA4D6 to "M7,1h2.05v1.05h-2.05zM4,2h6.05v1.05h-6.05zM3,3h7.05v1.05h-7.05zM2,4h7.05v2.05h-7.05zM4,6h5.05v1.05h-5.05zM7,7h1.05v1.05h-1.05z",
            0xFF3DB05C to "M10,2h2.05v1.05h-2.05zM10,3h3.05v1.05h-3.05zM9,4h5.05v3.05h-5.05zM8,7h7.05v1.05h-7.05z",
            0xFF1B1B1F to "M7,0h2.05v1.05h-2.05zM4,1h3.05v1.05h-3.05zM9,1h3.05v1.05h-3.05zM3,2h1.05v1.05h-1.05zM12,2h1.05v1.05h-1.05zM2,3h1.05v1.05h-1.05zM13,3h1.05v1.05h-1.05zM1,4h1.05v3.05h-1.05zM14,4h1.05v3.05h-1.05zM0,7h1.05v2.05h-1.05zM15,7h1.05v2.05h-1.05zM1,9h1.05v3.05h-1.05zM14,9h1.05v3.05h-1.05zM2,12h1.05v1.05h-1.05zM13,12h1.05v1.05h-1.05zM3,13h1.05v1.05h-1.05zM12,13h1.05v1.05h-1.05zM4,14h3.05v1.05h-3.05zM9,14h3.05v1.05h-3.05zM7,15h2.05v1.05h-2.05z",
        )
    }

    /** language.svg */
    val Language: ImageVector by lazy {
        pixelIcon(
            "Language",
            0xFF2FA4D6 to "M7,1h2.05v1.05h-2.05zM5,2h7.05v1.05h-7.05zM7,3h6.05v1.05h-6.05zM7,4h2.05v2.05h-2.05zM12,4h2.05v3.05h-2.05zM2,5h1.05v1.05h-1.05zM2,6h2.05v1.05h-2.05zM6,6h3.05v1.05h-3.05zM1,7h3.05v2.05h-3.05zM6,7h9.05v2.05h-9.05zM2,9h7.05v2.05h-7.05zM13,9h1.05v3.05h-1.05zM2,11h3.05v1.05h-3.05zM7,11h2.05v1.05h-2.05zM3,12h2.05v1.05h-2.05zM7,12h6.05v1.05h-6.05zM4,13h8.05v1.05h-8.05zM7,14h2.05v1.05h-2.05z",
            0xFF3DB05C to "M4,3h3.05v1.05h-3.05zM3,4h4.05v2.05h-4.05zM9,4h3.05v3.05h-3.05zM4,6h2.05v3.05h-2.05zM9,9h4.05v3.05h-4.05zM5,11h2.05v2.05h-2.05z",
            0xFF8ADAF2 to "M4,2h1.05v1.05h-1.05zM3,3h1.05v1.05h-1.05zM2,4h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M7,0h2.05v1.05h-2.05zM4,1h3.05v1.05h-3.05zM9,1h3.05v1.05h-3.05zM3,2h1.05v1.05h-1.05zM12,2h1.05v1.05h-1.05zM2,3h1.05v1.05h-1.05zM13,3h1.05v1.05h-1.05zM1,4h1.05v3.05h-1.05zM14,4h1.05v3.05h-1.05zM0,7h1.05v2.05h-1.05zM15,7h1.05v2.05h-1.05zM1,9h1.05v3.05h-1.05zM14,9h1.05v3.05h-1.05zM2,12h1.05v1.05h-1.05zM13,12h1.05v1.05h-1.05zM3,13h1.05v1.05h-1.05zM12,13h1.05v1.05h-1.05zM4,14h3.05v1.05h-3.05zM9,14h3.05v1.05h-3.05zM7,15h2.05v1.05h-2.05z",
        )
    }

    /** swap.svg */
    val Swap: ImageVector by lazy {
        pixelIcon(
            "Swap",
            0xFF3DB05C to "M11,1h1.05v1.05h-1.05zM11,2h2.05v1.05h-2.05zM11,3h3.05v1.05h-3.05zM1,4h14.05v2.05h-14.05zM11,6h3.05v1.05h-3.05zM11,7h2.05v1.05h-2.05zM11,8h1.05v1.05h-1.05z",
            0xFF2FA4D6 to "M4,7h1.05v1.05h-1.05zM3,8h2.05v1.05h-2.05zM2,9h3.05v1.05h-3.05zM1,10h14.05v2.05h-14.05zM2,12h3.05v1.05h-3.05zM3,13h2.05v1.05h-2.05zM4,14h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M11,0h1.05v1.05h-1.05zM10,1h1.05v2.05h-1.05zM12,1h1.05v1.05h-1.05zM13,2h1.05v1.05h-1.05zM1,3h10.05v1.05h-10.05zM14,3h1.05v1.05h-1.05zM0,4h1.05v2.05h-1.05zM15,4h1.05v2.05h-1.05zM1,6h10.05v1.05h-10.05zM14,6h1.05v1.05h-1.05zM3,7h1.05v1.05h-1.05zM5,7h1.05v2.05h-1.05zM10,7h1.05v2.05h-1.05zM13,7h1.05v1.05h-1.05zM2,8h1.05v1.05h-1.05zM12,8h1.05v1.05h-1.05zM1,9h1.05v1.05h-1.05zM5,9h10.05v1.05h-10.05zM0,10h1.05v2.05h-1.05zM15,10h1.05v2.05h-1.05zM1,12h1.05v1.05h-1.05zM5,12h10.05v1.05h-10.05zM2,13h1.05v1.05h-1.05zM5,13h1.05v2.05h-1.05zM3,14h1.05v1.05h-1.05zM4,15h1.05v1.05h-1.05z",
        )
    }

    /** format_size.svg */
    val FormatSize: ImageVector by lazy {
        pixelIcon(
            "FormatSize",
            0xFF2FA4D6 to "M4,2h2.05v3.05h-2.05zM3,5h1.05v3.05h-1.05zM6,5h1.05v3.05h-1.05zM2,8h1.05v1.05h-1.05zM7,8h1.05v1.05h-1.05zM2,9h6.05v1.05h-6.05zM2,10h1.05v1.05h-1.05zM7,10h1.05v1.05h-1.05zM1,11h1.05v3.05h-1.05zM8,11h1.05v3.05h-1.05z",
            0xFFEA8C2E to "M10,8h4.05v1.05h-4.05zM13,9h1.05v1.05h-1.05zM10,10h4.05v1.05h-4.05zM10,11h1.05v2.05h-1.05zM13,11h1.05v2.05h-1.05zM10,13h4.05v1.05h-4.05z",
            0xFF1B1B1F to "M4,1h2.05v1.05h-2.05zM3,2h1.05v3.05h-1.05zM6,2h1.05v3.05h-1.05zM2,5h1.05v3.05h-1.05zM4,5h2.05v3.05h-2.05zM7,5h1.05v3.05h-1.05zM10,7h4.05v1.05h-4.05zM1,8h1.05v3.05h-1.05zM3,8h4.05v1.05h-4.05zM8,8h2.05v1.05h-2.05zM14,8h1.05v6.05h-1.05zM8,9h1.05v1.05h-1.05zM10,9h3.05v1.05h-3.05zM3,10h4.05v1.05h-4.05zM8,10h2.05v1.05h-2.05zM0,11h1.05v3.05h-1.05zM2,11h1.05v3.05h-1.05zM7,11h1.05v3.05h-1.05zM9,11h1.05v3.05h-1.05zM11,11h2.05v2.05h-2.05zM1,14h1.05v1.05h-1.05zM8,14h1.05v1.05h-1.05zM10,14h4.05v1.05h-4.05z",
        )
    }

    /** zoom_in.svg */
    val ZoomIn: ImageVector by lazy {
        pixelIcon(
            "ZoomIn",
            0xFF62626B to "M4,1h5.05v1.05h-5.05zM2,2h2.05v1.05h-2.05zM9,2h2.05v1.05h-2.05zM2,3h1.05v1.05h-1.05zM10,3h1.05v1.05h-1.05zM1,4h1.05v4.05h-1.05zM11,4h1.05v4.05h-1.05zM2,8h1.05v1.05h-1.05zM10,8h1.05v1.05h-1.05zM2,9h2.05v1.05h-2.05zM9,9h2.05v1.05h-2.05zM4,10h5.05v1.05h-5.05z",
            0xFF6CC6FF to "M4,2h5.05v1.05h-5.05zM3,3h1.05v1.05h-1.05zM9,3h1.05v1.05h-1.05zM2,4h1.05v4.05h-1.05zM10,4h1.05v4.05h-1.05zM3,8h1.05v1.05h-1.05zM9,8h1.05v1.05h-1.05zM4,9h2.05v1.05h-2.05zM8,9h1.05v1.05h-1.05z",
            0xFF1C6EA4 to "M6,4h2.05v2.05h-2.05zM4,6h6.05v2.05h-6.05zM6,8h2.05v2.05h-2.05z",
            0xFFB5E3FD to "M6,3h3.05v1.05h-3.05zM4,4h2.05v2.05h-2.05zM8,4h2.05v2.05h-2.05zM3,6h1.05v2.05h-1.05zM4,8h2.05v1.05h-2.05zM8,8h1.05v1.05h-1.05z",
            0xFFFFFFFF to "M4,3h2.05v1.05h-2.05zM3,4h1.05v2.05h-1.05z",
            0xFFD4A0FA to "M12,12h1.05v1.05h-1.05zM13,13h1.05v1.05h-1.05zM14,14h1.05v1.05h-1.05z",
            0xFFD4D4D8 to "M11,10h1.05v2.05h-1.05z",
            0xFFEBD1FF to "M13,12h1.05v1.05h-1.05zM14,13h1.05v1.05h-1.05z",
            0xFFB077F2 to "M12,13h1.05v1.05h-1.05zM13,14h1.05v1.05h-1.05z",
            0xFFA1A1AA to "M12,11h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M4,0h5.05v1.05h-5.05zM2,1h2.05v1.05h-2.05zM9,1h2.05v1.05h-2.05zM1,2h1.05v2.05h-1.05zM11,2h1.05v2.05h-1.05zM0,4h1.05v4.05h-1.05zM12,4h1.05v4.05h-1.05zM1,8h1.05v2.05h-1.05zM11,8h1.05v2.05h-1.05zM2,10h2.05v1.05h-2.05zM9,10h2.05v1.05h-2.05zM12,10h1.05v1.05h-1.05zM4,11h5.05v1.05h-5.05zM10,11h1.05v1.05h-1.05zM13,11h1.05v1.05h-1.05zM11,12h1.05v2.05h-1.05zM14,12h1.05v1.05h-1.05zM15,13h1.05v2.05h-1.05zM12,14h1.05v1.05h-1.05zM13,15h2.05v1.05h-2.05z",
        )
    }

    /** zoom_out.svg */
    val ZoomOut: ImageVector by lazy {
        pixelIcon(
            "ZoomOut",
            0xFF62626B to "M4,1h5.05v1.05h-5.05zM2,2h2.05v1.05h-2.05zM9,2h2.05v1.05h-2.05zM2,3h1.05v1.05h-1.05zM10,3h1.05v1.05h-1.05zM1,4h1.05v4.05h-1.05zM11,4h1.05v4.05h-1.05zM2,8h1.05v1.05h-1.05zM10,8h1.05v1.05h-1.05zM2,9h2.05v1.05h-2.05zM9,9h2.05v1.05h-2.05zM4,10h5.05v1.05h-5.05z",
            0xFF6CC6FF to "M4,2h5.05v1.05h-5.05zM3,3h1.05v1.05h-1.05zM9,3h1.05v1.05h-1.05zM2,4h1.05v4.05h-1.05zM10,4h1.05v4.05h-1.05zM3,8h1.05v1.05h-1.05zM9,8h1.05v1.05h-1.05zM4,9h5.05v1.05h-5.05z",
            0xFFB5E3FD to "M6,3h3.05v1.05h-3.05zM4,4h6.05v2.05h-6.05zM3,6h1.05v2.05h-1.05zM4,8h5.05v1.05h-5.05z",
            0xFF1C6EA4 to "M4,6h6.05v2.05h-6.05z",
            0xFFFFFFFF to "M4,3h2.05v1.05h-2.05zM3,4h1.05v2.05h-1.05z",
            0xFFD4A0FA to "M12,12h1.05v1.05h-1.05zM13,13h1.05v1.05h-1.05zM14,14h1.05v1.05h-1.05z",
            0xFFD4D4D8 to "M11,10h1.05v2.05h-1.05z",
            0xFFEBD1FF to "M13,12h1.05v1.05h-1.05zM14,13h1.05v1.05h-1.05z",
            0xFFB077F2 to "M12,13h1.05v1.05h-1.05zM13,14h1.05v1.05h-1.05z",
            0xFFA1A1AA to "M12,11h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M4,0h5.05v1.05h-5.05zM2,1h2.05v1.05h-2.05zM9,1h2.05v1.05h-2.05zM1,2h1.05v2.05h-1.05zM11,2h1.05v2.05h-1.05zM0,4h1.05v4.05h-1.05zM12,4h1.05v4.05h-1.05zM1,8h1.05v2.05h-1.05zM11,8h1.05v2.05h-1.05zM2,10h2.05v1.05h-2.05zM9,10h2.05v1.05h-2.05zM12,10h1.05v1.05h-1.05zM4,11h5.05v1.05h-5.05zM10,11h1.05v1.05h-1.05zM13,11h1.05v1.05h-1.05zM11,12h1.05v2.05h-1.05zM14,12h1.05v1.05h-1.05zM15,13h1.05v2.05h-1.05zM12,14h1.05v1.05h-1.05zM13,15h2.05v1.05h-2.05z",
        )
    }

    /** storage.svg */
    val Storage: ImageVector by lazy {
        pixelIcon(
            "Storage",
            0xFF2FA4D6 to "M2,5h1.05v1.05h-1.05zM12,5h1.05v1.05h-1.05zM3,6h10.05v1.05h-10.05zM4,7h8.05v1.05h-8.05zM3,9h1.05v1.05h-1.05zM12,9h1.05v1.05h-1.05zM3,10h10.05v1.05h-10.05zM4,11h8.05v1.05h-8.05z",
            0xFF8ADAF2 to "M4,2h1.05v1.05h-1.05zM7,2h5.05v1.05h-5.05zM2,3h12.05v1.05h-12.05zM4,4h8.05v1.05h-8.05zM3,5h1.05v1.05h-1.05zM2,6h1.05v2.05h-1.05zM2,9h1.05v3.05h-1.05z",
            0xFF1C6EA4 to "M13,5h1.05v2.05h-1.05zM3,7h1.05v1.05h-1.05zM12,7h2.05v1.05h-2.05zM4,8h8.05v1.05h-8.05zM13,9h1.05v2.05h-1.05zM3,11h1.05v1.05h-1.05zM12,11h2.05v1.05h-2.05zM4,12h8.05v1.05h-8.05z",
            0xFFFFFFFF to "M5,2h2.05v1.05h-2.05z",
            0xFF1B1B1F to "M4,1h8.05v1.05h-8.05zM2,2h2.05v1.05h-2.05zM12,2h2.05v1.05h-2.05zM1,3h1.05v1.05h-1.05zM14,3h1.05v1.05h-1.05zM1,4h3.05v1.05h-3.05zM12,4h3.05v1.05h-3.05zM1,5h1.05v3.05h-1.05zM4,5h8.05v1.05h-8.05zM14,5h1.05v3.05h-1.05zM1,8h3.05v1.05h-3.05zM12,8h3.05v1.05h-3.05zM1,9h1.05v3.05h-1.05zM4,9h8.05v1.05h-8.05zM14,9h1.05v3.05h-1.05zM1,12h3.05v1.05h-3.05zM12,12h3.05v1.05h-3.05zM4,13h8.05v1.05h-8.05z",
        )
    }

    /** moon.svg */
    val Moon: ImageVector by lazy {
        pixelIcon(
            "Moon",
            0xFFF6C445 to "M8,2h1.05v1.05h-1.05zM6,3h2.05v1.05h-2.05zM4,4h3.05v1.05h-3.05zM4,5h2.05v1.05h-2.05zM3,6h3.05v3.05h-3.05zM3,9h4.05v1.05h-4.05zM3,10h5.05v1.05h-5.05zM3,11h6.05v1.05h-6.05zM5,12h8.05v1.05h-8.05z",
            0xFFFFE68F to "M6,2h2.05v1.05h-2.05zM14,2h1.05v1.05h-1.05zM4,3h2.05v1.05h-2.05zM3,4h1.05v2.05h-1.05zM2,6h1.05v4.05h-1.05zM12,7h1.05v1.05h-1.05z",
            0xFFB45F1C to "M14,11h1.05v1.05h-1.05zM4,12h1.05v1.05h-1.05zM13,12h1.05v1.05h-1.05zM6,13h6.05v1.05h-6.05z",
            0xFF1B1B1F to "M6,1h4.05v1.05h-4.05zM14,1h1.05v1.05h-1.05zM4,2h2.05v1.05h-2.05zM9,2h1.05v1.05h-1.05zM13,2h1.05v1.05h-1.05zM15,2h1.05v1.05h-1.05zM3,3h1.05v1.05h-1.05zM8,3h1.05v1.05h-1.05zM14,3h1.05v1.05h-1.05zM2,4h1.05v2.05h-1.05zM7,4h1.05v1.05h-1.05zM6,5h1.05v4.05h-1.05zM1,6h1.05v4.05h-1.05zM12,6h1.05v1.05h-1.05zM11,7h1.05v1.05h-1.05zM13,7h1.05v1.05h-1.05zM12,8h1.05v1.05h-1.05zM7,9h1.05v1.05h-1.05zM2,10h1.05v2.05h-1.05zM8,10h1.05v1.05h-1.05zM14,10h2.05v1.05h-2.05zM9,11h5.05v1.05h-5.05zM15,11h1.05v1.05h-1.05zM3,12h1.05v1.05h-1.05zM14,12h1.05v1.05h-1.05zM4,13h2.05v1.05h-2.05zM12,13h2.05v1.05h-2.05zM6,14h6.05v1.05h-6.05z",
        )
    }

    /** bookmark.svg */
    val Bookmark: ImageVector by lazy {
        pixelIcon(
            "Bookmark",
            0xFFE5484D to "M6,2h6.05v1.05h-6.05zM5,3h7.05v7.05h-7.05zM5,10h6.05v1.05h-6.05zM4,11h3.05v1.05h-3.05zM9,11h2.05v1.05h-2.05zM4,12h2.05v1.05h-2.05zM10,12h1.05v1.05h-1.05zM4,13h1.05v1.05h-1.05z",
            0xFFA3262B to "M11,10h1.05v3.05h-1.05zM7,11h2.05v1.05h-2.05zM6,12h1.05v1.05h-1.05zM9,12h1.05v1.05h-1.05zM5,13h1.05v1.05h-1.05zM10,13h2.05v1.05h-2.05zM4,14h1.05v1.05h-1.05zM11,14h1.05v1.05h-1.05z",
            0xFFFF9C9C to "M4,2h2.05v1.05h-2.05zM4,3h1.05v8.05h-1.05z",
            0xFF1B1B1F to "M3,1h10.05v1.05h-10.05zM3,2h1.05v13.05h-1.05zM12,2h1.05v13.05h-1.05zM7,12h2.05v1.05h-2.05zM6,13h1.05v1.05h-1.05zM9,13h1.05v1.05h-1.05zM5,14h1.05v1.05h-1.05zM10,14h1.05v1.05h-1.05zM3,15h2.05v1.05h-2.05zM11,15h2.05v1.05h-2.05z",
        )
    }

    /** bookmark_border.svg */
    val BookmarkBorder: ImageVector by lazy {
        pixelIcon(
            "BookmarkBorder",
            0xFFD4D4D8 to "M6,2h6.05v1.05h-6.05zM5,3h7.05v7.05h-7.05zM5,10h6.05v1.05h-6.05zM4,11h3.05v1.05h-3.05zM9,11h3.05v1.05h-3.05zM4,12h2.05v1.05h-2.05zM10,12h1.05v1.05h-1.05zM4,13h1.05v1.05h-1.05z",
            0xFFA1A1AA to "M11,10h1.05v1.05h-1.05zM7,11h2.05v1.05h-2.05zM6,12h1.05v1.05h-1.05zM9,12h1.05v1.05h-1.05zM11,12h1.05v1.05h-1.05zM5,13h1.05v1.05h-1.05zM10,13h2.05v1.05h-2.05zM4,14h1.05v1.05h-1.05zM11,14h1.05v1.05h-1.05z",
            0xFFFFFFFF to "M4,2h2.05v1.05h-2.05zM4,3h1.05v8.05h-1.05z",
            0xFF1B1B1F to "M3,1h10.05v1.05h-10.05zM3,2h1.05v13.05h-1.05zM12,2h1.05v13.05h-1.05zM7,12h2.05v1.05h-2.05zM6,13h1.05v1.05h-1.05zM9,13h1.05v1.05h-1.05zM5,14h1.05v1.05h-1.05zM10,14h1.05v1.05h-1.05zM3,15h2.05v1.05h-2.05zM11,15h2.05v1.05h-2.05z",
        )
    }

    /** words.svg */
    val Words: ImageVector by lazy {
        pixelIcon(
            "Words",
            0xFFFFFFFF to "M1,4h9.05v1.05h-9.05zM1,5h4.05v1.05h-4.05zM7,5h4.05v1.05h-4.05zM1,6h3.05v1.05h-3.05zM8,6h4.05v1.05h-4.05zM1,7h2.05v5.05h-2.05zM5,7h2.05v2.05h-2.05zM9,7h4.05v5.05h-4.05zM5,10h2.05v2.05h-2.05zM1,12h12.05v1.05h-12.05zM1,13h1.05v1.05h-1.05zM12,13h1.05v1.05h-1.05zM1,14h12.05v1.05h-12.05z",
            0xFF1C6EA4 to "M5,5h2.05v1.05h-2.05zM4,6h4.05v1.05h-4.05zM3,7h2.05v2.05h-2.05zM7,7h2.05v2.05h-2.05zM3,9h6.05v1.05h-6.05zM3,10h2.05v2.05h-2.05zM7,10h2.05v2.05h-2.05z",
            0xFFF6C445 to "M12,2h2.05v1.05h-2.05zM11,3h4.05v1.05h-4.05zM11,4h3.05v1.05h-3.05zM12,5h1.05v1.05h-1.05z",
            0xFFD4D4D8 to "M2,13h10.05v1.05h-10.05z",
            0xFFFFE68F to "M12,1h1.05v1.05h-1.05zM11,2h1.05v1.05h-1.05zM10,3h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M12,0h1.05v1.05h-1.05zM11,1h1.05v1.05h-1.05zM13,1h1.05v1.05h-1.05zM10,2h1.05v1.05h-1.05zM14,2h1.05v1.05h-1.05zM0,3h10.05v1.05h-10.05zM15,3h1.05v1.05h-1.05zM0,4h1.05v11.05h-1.05zM10,4h1.05v1.05h-1.05zM14,4h1.05v1.05h-1.05zM11,5h1.05v1.05h-1.05zM13,5h1.05v1.05h-1.05zM12,6h2.05v1.05h-2.05zM13,7h1.05v8.05h-1.05zM0,15h14.05v1.05h-14.05z",
        )
    }

    /** cat_manga.svg */
    val CategoryManga: ImageVector by lazy {
        pixelIcon(
            "CategoryManga",
            0xFFFFFFFF to "M3,2h8.05v2.05h-8.05zM3,4h3.05v1.05h-3.05zM9,4h2.05v1.05h-2.05zM3,5h2.05v3.05h-2.05zM10,5h1.05v3.05h-1.05zM3,8h3.05v1.05h-3.05zM9,8h2.05v1.05h-2.05zM3,9h8.05v1.05h-8.05zM3,10h1.05v1.05h-1.05zM6,10h1.05v1.05h-1.05zM10,10h1.05v1.05h-1.05zM3,11h8.05v1.05h-8.05zM3,12h1.05v1.05h-1.05zM8,12h3.05v1.05h-3.05z",
            0xFFE5484D to "M6,4h3.05v1.05h-3.05zM5,5h5.05v1.05h-5.05zM5,6h2.05v1.05h-2.05zM8,6h2.05v1.05h-2.05zM5,7h5.05v1.05h-5.05zM6,8h3.05v1.05h-3.05z",
            0xFF62626B to "M12,2h1.05v12.05h-1.05z",
            0xFFD4D4D8 to "M3,13h8.05v1.05h-8.05z",
            0xFFFF9C9C to "M7,6h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M2,1h12.05v1.05h-12.05zM2,2h1.05v12.05h-1.05zM11,2h1.05v12.05h-1.05zM13,2h1.05v12.05h-1.05zM4,10h2.05v1.05h-2.05zM7,10h3.05v1.05h-3.05zM4,12h4.05v1.05h-4.05zM2,14h12.05v1.05h-12.05z",
        )
    }

    /** cat_comics.svg */
    val CategoryComics: ImageVector by lazy {
        pixelIcon(
            "CategoryComics",
            0xFFF6C445 to "M11,2h2.05v1.05h-2.05zM3,3h3.05v1.05h-3.05zM7,3h2.05v1.05h-2.05zM10,3h4.05v5.05h-4.05zM3,4h2.05v1.05h-2.05zM7,4h1.05v3.05h-1.05zM2,5h3.05v2.05h-3.05zM2,7h4.05v1.05h-4.05zM7,7h2.05v1.05h-2.05zM2,8h12.05v1.05h-12.05zM2,9h4.05v1.05h-4.05zM7,9h2.05v1.05h-2.05zM10,9h4.05v1.05h-4.05zM3,10h10.05v1.05h-10.05zM5,11h2.05v1.05h-2.05zM6,12h1.05v1.05h-1.05zM5,13h1.05v1.05h-1.05z",
            0xFFE5484D to "M6,3h1.05v1.05h-1.05zM9,3h1.05v1.05h-1.05zM5,4h2.05v3.05h-2.05zM8,4h2.05v3.05h-2.05zM6,7h1.05v1.05h-1.05zM9,7h1.05v1.05h-1.05zM6,9h1.05v1.05h-1.05zM9,9h1.05v1.05h-1.05z",
            0xFFFFE68F to "M3,2h8.05v1.05h-8.05zM2,3h1.05v2.05h-1.05z",
            0xFF1B1B1F to "M3,1h10.05v1.05h-10.05zM2,2h1.05v1.05h-1.05zM13,2h1.05v1.05h-1.05zM1,3h1.05v7.05h-1.05zM14,3h1.05v7.05h-1.05zM2,10h1.05v1.05h-1.05zM13,10h1.05v1.05h-1.05zM3,11h2.05v1.05h-2.05zM7,11h6.05v1.05h-6.05zM5,12h1.05v1.05h-1.05zM7,12h1.05v1.05h-1.05zM4,13h1.05v1.05h-1.05zM6,13h1.05v1.05h-1.05zM3,14h2.05v1.05h-2.05z",
        )
    }

    /** cat_books.svg */
    val CategoryBooks: ImageVector by lazy {
        pixelIcon(
            "CategoryBooks",
            0xFF3DB05C to "M2,12h7.05v2.05h-7.05zM10,12h4.05v2.05h-4.05z",
            0xFF1C6EA4 to "M3,9h2.05v2.05h-2.05zM6,9h7.05v2.05h-7.05z",
            0xFFE5484D to "M4,6h6.05v2.05h-6.05zM11,6h1.05v2.05h-1.05z",
            0xFFB077F2 to "M5,3h2.05v2.05h-2.05zM8,3h3.05v2.05h-3.05z",
            0xFFF6C445 to "M7,3h1.05v2.05h-1.05zM10,6h1.05v2.05h-1.05zM5,9h1.05v2.05h-1.05zM9,12h1.05v2.05h-1.05z",
            0xFF1B1B1F to "M4,2h8.05v1.05h-8.05zM4,3h1.05v2.05h-1.05zM11,3h1.05v2.05h-1.05zM3,5h10.05v1.05h-10.05zM3,6h1.05v2.05h-1.05zM12,6h1.05v2.05h-1.05zM2,8h12.05v1.05h-12.05zM2,9h1.05v2.05h-1.05zM13,9h1.05v2.05h-1.05zM1,11h14.05v1.05h-14.05zM1,12h1.05v2.05h-1.05zM14,12h1.05v2.05h-1.05zM1,14h14.05v1.05h-14.05z",
        )
    }

    /** cat_articles.svg */
    val CategoryArticles: ImageVector by lazy {
        pixelIcon(
            "CategoryArticles",
            0xFFFFFFFF to "M2,2h10.05v1.05h-10.05zM2,3h1.05v2.05h-1.05zM11,3h1.05v2.05h-1.05zM2,5h10.05v1.05h-10.05zM2,6h1.05v1.05h-1.05zM7,6h1.05v1.05h-1.05zM11,6h1.05v3.05h-1.05zM2,7h6.05v1.05h-6.05zM2,8h1.05v1.05h-1.05zM7,8h1.05v1.05h-1.05zM2,9h10.05v1.05h-10.05zM2,10h1.05v1.05h-1.05zM11,10h1.05v1.05h-1.05zM2,11h10.05v1.05h-10.05zM2,12h1.05v1.05h-1.05zM11,12h1.05v1.05h-1.05zM2,13h10.05v1.05h-10.05z",
            0xFFA1A1AA to "M3,6h4.05v1.05h-4.05zM3,8h4.05v1.05h-4.05zM3,10h8.05v1.05h-8.05zM3,12h8.05v1.05h-8.05z",
            0xFF1C6EA4 to "M3,3h8.05v2.05h-8.05z",
            0xFFD4D4D8 to "M13,3h1.05v12.05h-1.05z",
            0xFF6CC6FF to "M8,6h3.05v3.05h-3.05z",
            0xFF1B1B1F to "M1,1h12.05v1.05h-12.05zM1,2h1.05v12.05h-1.05zM12,2h2.05v1.05h-2.05zM12,3h1.05v11.05h-1.05zM14,3h1.05v12.05h-1.05zM1,14h12.05v1.05h-12.05zM2,15h13.05v1.05h-13.05z",
        )
    }

    /** cat_other.svg */
    val CategoryOther: ImageVector by lazy {
        pixelIcon(
            "CategoryOther",
            0xFFEA8C2E to "M5,5h9.05v1.05h-9.05zM3,6h11.05v1.05h-11.05zM2,7h2.05v2.05h-2.05zM6,7h8.05v2.05h-8.05zM3,9h11.05v1.05h-11.05zM4,10h10.05v1.05h-10.05z",
            0xFFFFFFFF to "M4,7h2.05v2.05h-2.05z",
            0xFFF8BA6C to "M4,5h1.05v1.05h-1.05z",
            0xFF1B1B1F to "M4,4h11.05v1.05h-11.05zM3,5h1.05v1.05h-1.05zM14,5h1.05v6.05h-1.05zM2,6h1.05v1.05h-1.05zM1,7h1.05v2.05h-1.05zM2,9h1.05v1.05h-1.05zM3,10h1.05v1.05h-1.05zM4,11h11.05v1.05h-11.05z",
        )
    }
}

private fun pixelIcon(name: String, vararg layers: Pair<Long, String>): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 16f,
        viewportHeight = 16f,
    )
    for ((color, path) in layers) {
        builder.addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = SolidColor(Color(color)),
        )
    }
    return builder.build()
}
