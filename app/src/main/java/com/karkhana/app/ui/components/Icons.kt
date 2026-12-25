package com.karkhana.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// Crisp, zero-bloat inline vector icons (avoids bundling the large material-icons-extended artifact)
object AppIcons {
    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private val stroke = SolidColor(Color.Black)

    val Add: ImageVector by lazy {
        icon("Add") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Back: ImageVector by lazy {
        icon("Back") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 18f); lineTo(9f, 12f); lineTo(15f, 6f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            path(stroke = stroke, strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 13f); lineTo(9f, 17f); lineTo(19f, 7f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Site: ImageVector by lazy {
        icon("Site") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 21f); lineTo(21f, 21f)
                moveTo(5f, 21f); lineTo(5f, 7f); lineTo(12f, 3f); lineTo(19f, 7f); lineTo(19f, 21f)
                moveTo(9f, 21f); lineTo(9f, 13f); lineTo(15f, 13f); lineTo(15f, 21f)
            }
        }
    }

    val Warehouse: ImageVector by lazy {
        icon("Warehouse") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 21f); lineTo(21f, 21f)
                moveTo(4f, 21f); lineTo(4f, 9f); lineTo(12f, 4f); lineTo(20f, 9f); lineTo(20f, 21f)
                moveTo(8f, 13f); lineTo(16f, 13f)
                moveTo(8f, 17f); lineTo(16f, 17f)
            }
        }
    }

    val Workers: ImageVector by lazy {
        icon("Workers") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(16f, 21f); lineTo(16f, 19f); curveTo(16f, 16.8f, 14.2f, 15f, 12f, 15f); lineTo(7f, 15f); curveTo(4.8f, 15f, 3f, 16.8f, 3f, 19f); lineTo(3f, 21f)
                moveTo(9.5f, 4f); arcTo(3.5f, 3.5f, 0f, true, true, 9.5f, 11f); arcTo(3.5f, 3.5f, 0f, true, true, 9.5f, 4f); close()
                moveTo(21f, 21f); lineTo(21f, 19f); curveTo(21f, 17.3f, 19.9f, 15.8f, 18.3f, 15.3f)
                moveTo(16f, 4.3f); arcTo(3.2f, 3.2f, 0f, false, true, 16f, 10.7f)
            }
        }
    }

    val Person: ImageVector by lazy {
        icon("Person") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 21f); lineTo(20f, 19f); curveTo(20f, 16.8f, 18.2f, 15f, 16f, 15f); lineTo(8f, 15f); curveTo(5.8f, 15f, 4f, 16.8f, 4f, 19f); lineTo(4f, 21f)
                moveTo(12f, 3f); arcTo(4f, 4f, 0f, true, true, 12f, 11f); arcTo(4f, 4f, 0f, true, true, 12f, 3f); close()
            }
        }
    }

    val Wrench: ImageVector by lazy {
        icon("Wrench") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14.7f, 6.3f)
                arcTo(4f, 4f, 0f, false, false, 9.2f, 11.8f)
                lineTo(4f, 17f)
                lineTo(7f, 20f)
                lineTo(12.2f, 14.8f)
                arcTo(4f, 4f, 0f, false, false, 17.7f, 9.3f)
                lineTo(15f, 12f)
                lineTo(12f, 9f)
                close()
            }
        }
    }

    val Swap: ImageVector by lazy {
        icon("Swap") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 10f); lineTo(19f, 10f); lineTo(15f, 6f)
                moveTo(17f, 14f); lineTo(5f, 14f); lineTo(9f, 18f)
            }
        }
    }

    val Box: ImageVector by lazy {
        icon("Box") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(20f, 7.5f); lineTo(20f, 16.5f); lineTo(12f, 21f); lineTo(4f, 16.5f); lineTo(4f, 7.5f); close()
                moveTo(12f, 12f); lineTo(20f, 7.5f)
                moveTo(12f, 12f); lineTo(4f, 7.5f)
                moveTo(12f, 12f); lineTo(12f, 21f)
            }
        }
    }

    val Rupee: ImageVector by lazy {
        icon("Rupee") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 5f); lineTo(18f, 5f)
                moveTo(6f, 9.5f); lineTo(18f, 9.5f)
                moveTo(9f, 5f); curveTo(14.5f, 5f, 14.5f, 13.5f, 6f, 13.5f); lineTo(14.5f, 20f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        icon("Camera") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 8f); lineTo(7.5f, 8f); lineTo(9f, 5f); lineTo(15f, 5f); lineTo(16.5f, 8f); lineTo(20f, 8f)
                lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(12f, 10f); arcTo(3f, 3f, 0f, true, true, 12f, 16f); arcTo(3f, 3f, 0f, true, true, 12f, 10f); close()
            }
        }
    }

    val Gallery: ImageVector by lazy {
        icon("Gallery") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(4f, 16f); lineTo(9f, 11f); lineTo(14f, 16f); lineTo(17f, 13f); lineTo(20f, 16f)
                moveTo(8.5f, 7.1f); arcTo(1.2f, 1.2f, 0f, true, true, 8.5f, 9.5f); arcTo(1.2f, 1.2f, 0f, true, true, 8.5f, 7.1f); close()
            }
        }
    }

    val Calendar: ImageVector by lazy {
        icon("Calendar") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 20f); lineTo(4f, 20f); close()
                moveTo(8f, 3f); lineTo(8f, 7f)
                moveTo(16f, 3f); lineTo(16f, 7f)
                moveTo(4f, 10f); lineTo(20f, 10f)
            }
        }
    }

    val Share: ImageVector by lazy {
        icon("Share") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 3f); arcTo(2.5f, 2.5f, 0f, true, true, 18f, 8f); arcTo(2.5f, 2.5f, 0f, true, true, 18f, 3f); close()
                moveTo(6f, 9.5f); arcTo(2.5f, 2.5f, 0f, true, true, 6f, 14.5f); arcTo(2.5f, 2.5f, 0f, true, true, 6f, 9.5f); close()
                moveTo(18f, 16f); arcTo(2.5f, 2.5f, 0f, true, true, 18f, 21f); arcTo(2.5f, 2.5f, 0f, true, true, 18f, 16f); close()
                moveTo(8.2f, 11f); lineTo(15.8f, 6.8f)
                moveTo(8.2f, 13f); lineTo(15.8f, 17.2f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            // Symmetric rounded 8-tooth precision gear + closed circular core
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 15.1f)
                arcTo(3.1f, 3.1f, 0f, true, true, 12f, 8.9f)
                arcTo(3.1f, 3.1f, 0f, true, true, 12f, 15.1f)
                close()
                moveTo(18.66f, 10.21f)
                lineTo(21.31f, 10.11f)
                lineTo(21.31f, 13.89f)
                lineTo(18.66f, 13.79f)
                lineTo(17.98f, 15.45f)
                lineTo(19.92f, 17.24f)
                lineTo(17.24f, 19.92f)
                lineTo(15.45f, 17.98f)
                lineTo(13.79f, 18.66f)
                lineTo(13.89f, 21.31f)
                lineTo(10.11f, 21.31f)
                lineTo(10.21f, 18.66f)
                lineTo(8.55f, 17.98f)
                lineTo(6.76f, 19.92f)
                lineTo(4.08f, 17.24f)
                lineTo(6.02f, 15.45f)
                lineTo(5.34f, 13.79f)
                lineTo(2.69f, 13.89f)
                lineTo(2.69f, 10.11f)
                lineTo(5.34f, 10.21f)
                lineTo(6.02f, 8.55f)
                lineTo(4.08f, 6.76f)
                lineTo(6.76f, 4.08f)
                lineTo(8.55f, 6.02f)
                lineTo(10.21f, 5.34f)
                lineTo(10.11f, 2.69f)
                lineTo(13.89f, 2.69f)
                lineTo(13.79f, 5.34f)
                lineTo(15.45f, 6.02f)
                lineTo(17.24f, 4.08f)
                lineTo(19.92f, 6.76f)
                lineTo(17.98f, 8.55f)
                close()
            }
        }
    }

    val Edit: ImageVector by lazy {
        icon("Edit") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 20f); lineTo(8f, 19f); lineTo(19f, 8f); lineTo(16f, 5f); lineTo(5f, 16f); close()
                moveTo(13.5f, 7.5f); lineTo(16.5f, 10.5f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        icon("Delete") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(9f, 7f); lineTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 7f)
                moveTo(6f, 7f); lineTo(7f, 20f); lineTo(17f, 20f); lineTo(18f, 7f)
            }
        }
    }

    val Warning: ImageVector by lazy {
        icon("Warning") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 4f); lineTo(21f, 19f); lineTo(3f, 19f); close()
                moveTo(12f, 10f); lineTo(12f, 14f)
                moveTo(12f, 16.8f); lineTo(12f, 17f)
            }
        }
    }

    val Phone: ImageVector by lazy {
        icon("Phone") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 3f); lineTo(9.5f, 3f); lineTo(11f, 7.5f); lineTo(8.5f, 9.5f)
                curveTo(9.6f, 12.2f, 11.8f, 14.4f, 14.5f, 15.5f)
                lineTo(16.5f, 13f); lineTo(21f, 14.5f); lineTo(21f, 17.5f)
                curveTo(21f, 19.4f, 19.4f, 21f, 17.5f, 21f)
                curveTo(9.5f, 21f, 3f, 14.5f, 3f, 6.5f)
                curveTo(3f, 4.6f, 4.6f, 3f, 6.5f, 3f); close()
            }
        }
    }

    val Backup: ImageVector by lazy {
        icon("Backup") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 4f); lineTo(12f, 15f)
                moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f)
                moveTo(4f, 19f); lineTo(20f, 19f)
            }
        }
    }

    val Restore: ImageVector by lazy {
        icon("Restore") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 15f); lineTo(12f, 4f)
                moveTo(7.5f, 8.5f); lineTo(12f, 4f); lineTo(16.5f, 8.5f)
                moveTo(4f, 19f); lineTo(20f, 19f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
            }
        }
    }

    val ArrowUpRight: ImageVector by lazy {
        icon("ArrowUpRight") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 17f); lineTo(17f, 7f)
                moveTo(9f, 7f); lineTo(17f, 7f); lineTo(17f, 15f)
            }
        }
    }

    val ArrowDownLeft: ImageVector by lazy {
        icon("ArrowDownLeft") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(17f, 7f); lineTo(7f, 17f)
                moveTo(15f, 17f); lineTo(7f, 17f); lineTo(7f, 9f)
            }
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                // Closed circle centered at (11, 11) with radius 6.5 (no seam)
                moveTo(11f, 4.5f)
                arcTo(6.5f, 6.5f, 0f, true, true, 11f, 17.5f)
                arcTo(6.5f, 6.5f, 0f, true, true, 11f, 4.5f)
                close()
                // Handle starting right on the circumference (11 + 6.5*0.707 = 15.6)
                moveTo(15.6f, 15.6f)
                lineTo(20.2f, 20.2f)
            }
        }
    }

    val Info: ImageVector by lazy {
        icon("Info") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 12f, 21f)
                arcTo(9f, 9f, 0f, true, true, 12f, 3f)
                close()
                moveTo(12f, 11f); lineTo(12f, 16f)
                moveTo(12f, 7.8f); lineTo(12f, 8f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        icon("Sun") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 8f)
                arcTo(4f, 4f, 0f, true, true, 12f, 16f)
                arcTo(4f, 4f, 0f, true, true, 12f, 8f)
                close()
                moveTo(12f, 2.2f); lineTo(12f, 4.5f)
                moveTo(12f, 19.5f); lineTo(12f, 21.8f)
                moveTo(2.2f, 12f); lineTo(4.5f, 12f)
                moveTo(19.5f, 12f); lineTo(21.8f, 12f)
                moveTo(5.1f, 5.1f); lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f); lineTo(18.9f, 18.9f)
                moveTo(18.9f, 5.1f); lineTo(17.3f, 6.7f)
                moveTo(6.7f, 17.3f); lineTo(5.1f, 18.9f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        icon("Moon") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20.5f, 14.2f)
                arcTo(8.5f, 8.5f, 0f, true, true, 9.8f, 3.5f)
                arcTo(6.8f, 6.8f, 0f, false, false, 20.5f, 14.2f)
                close()
            }
        }
    }

    /** Clean donut/pie icon for the Overall profit & totals tab */
    val PieChart: ImageVector by lazy {
        icon("PieChart") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21.2f, 15.9f)
                arcTo(10f, 10f, 0f, true, true, 8f, 2.8f)
                moveTo(22f, 12f)
                arcTo(10f, 10f, 0f, false, false, 12f, 2f)
                lineTo(12f, 12f)
                close()
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        icon("ArrowUp") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 19f); lineTo(12f, 5f)
                moveTo(6f, 11f); lineTo(12f, 5f); lineTo(18f, 11f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        icon("ArrowDown") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(6f, 13f); lineTo(12f, 19f); lineTo(18f, 13f)
            }
        }
    }

    val Pin: ImageVector by lazy {
        icon("Pin") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 4f); lineTo(15f, 4f)
                moveTo(10f, 4f); lineTo(9f, 10f); lineTo(6f, 13f); lineTo(6f, 14.5f); lineTo(18f, 14.5f); lineTo(18f, 13f); lineTo(15f, 10f); lineTo(14f, 4f)
                moveTo(12f, 14.5f); lineTo(12f, 20.5f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        icon("Eye") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2.5f, 12f)
                curveTo(5.2f, 6.8f, 8.6f, 5f, 12f, 5f)
                curveTo(15.4f, 5f, 18.8f, 6.8f, 21.5f, 12f)
                curveTo(18.8f, 17.2f, 15.4f, 19f, 12f, 19f)
                curveTo(8.6f, 19f, 5.2f, 17.2f, 2.5f, 12f)
                close()
                moveTo(12f, 9f)
                arcTo(3f, 3f, 0f, true, true, 12f, 15f)
                arcTo(3f, 3f, 0f, true, true, 12f, 9f)
                close()
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        icon("EyeOff") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 3f); lineTo(21f, 21f)
                moveTo(10.6f, 10.6f)
                arcTo(3f, 3f, 0f, false, false, 14.8f, 14.8f)
                moveTo(9.9f, 5.3f)
                curveTo(10.6f, 5.1f, 11.3f, 5f, 12f, 5f)
                curveTo(15.4f, 5f, 18.8f, 6.8f, 21.5f, 12f)
                curveTo(20.6f, 13.7f, 19.6f, 15.1f, 18.4f, 16.2f)
                moveTo(6.1f, 7.3f)
                curveTo(4.7f, 8.5f, 3.5f, 10.1f, 2.5f, 12f)
                curveTo(5.2f, 17.2f, 8.6f, 19f, 12f, 19f)
                curveTo(13.5f, 19f, 14.9f, 18.6f, 16.3f, 17.9f)
            }
        }
    }

    val MoreVert: ImageVector by lazy {
        icon("MoreVert") {
            path(fill = stroke) {
                moveTo(12f, 5f); arcTo(1.6f, 1.6f, 0f, true, true, 12f, 8.2f); arcTo(1.6f, 1.6f, 0f, true, true, 12f, 5f); close()
                moveTo(12f, 10.4f); arcTo(1.6f, 1.6f, 0f, true, true, 12f, 13.6f); arcTo(1.6f, 1.6f, 0f, true, true, 12f, 10.4f); close()
                moveTo(12f, 15.8f); arcTo(1.6f, 1.6f, 0f, true, true, 12f, 19f); arcTo(1.6f, 1.6f, 0f, true, true, 12f, 15.8f); close()
            }
        }
    }

    /** Multi-color Brush Devanagari "का" brand mark matching the V2 adaptive launcher icon */
    val KarkhanaMark: ImageVector by lazy {
        ImageVector.Builder(
            name = "KarkhanaMark",
            defaultWidth = 38.dp,
            defaultHeight = 38.dp,
            viewportWidth = 100f,
            viewportHeight = 100f
        ).apply {
            // Signal Vermilion seal dot
            path(fill = SolidColor(Color(0xFFFF4520))) {
                moveTo(80f, 17.5f)
                arcTo(6.5f, 6.5f, 0f, true, false, 80.01f, 17.5f)
                close()
            }
            // Bold off-white shirorekha top bar
            path(
                stroke = SolidColor(Color(0xFFF4F4F0)),
                strokeLineWidth = 8.5f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(16f, 26f)
                lineTo(68f, 26f)
            }
            // Volt Lime vertical stem
            path(
                stroke = SolidColor(Color(0xFFC6F432)),
                strokeLineWidth = 9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(44f, 26f)
                lineTo(44f, 78f)
            }
            // Volt Lime left loop
            path(
                stroke = SolidColor(Color(0xFFC6F432)),
                strokeLineWidth = 8.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(44f, 46f)
                curveTo(30f, 34f, 15f, 44f, 18f, 58f)
                curveTo(21f, 71f, 37f, 68f, 44f, 56f)
            }
            // Volt Lime right hooked leg
            path(
                stroke = SolidColor(Color(0xFFC6F432)),
                strokeLineWidth = 8.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(44f, 48f)
                curveTo(58f, 38f, 68f, 48f, 64f, 63f)
                curveTo(62f, 69f, 57f, 72f, 53f, 70f)
            }
            // Off-white aa matra stroke
            path(
                stroke = SolidColor(Color(0xFFF4F4F0)),
                strokeLineWidth = 8.5f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(77f, 38f)
                lineTo(77f, 78f)
            }
        }.build()
    }
}
