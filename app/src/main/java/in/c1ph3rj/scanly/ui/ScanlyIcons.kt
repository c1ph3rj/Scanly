package `in`.c1ph3rj.scanly.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Shared menu symbols on a 24-unit grid. Icon supplies the theme and state tint. */
object ScanlyIcons {
    private const val FRAME = "M3 8V5Q3 3 5 3H8 M16 3H19Q21 3 21 5V8 " +
        "M21 16V19Q21 21 19 21H16 M8 21H5Q3 21 3 19V16 "
    private const val PAGE = "M7.5 2.5H14L19.5 8V19.5Q19.5 21.5 17.5 21.5H6.5Q4.5 21.5 4.5 19.5V4.5Q4.5 2.5 7.5 2.5Z M14 3V8H19 "
    private const val RING = "M21.5 12A9.5 9.5 0 1 1 2.5 12A9.5 9.5 0 1 1 21.5 12Z "

    val Scan by symbol(FRAME + "M8 7H16V17H8Z M2 12H22")
    val DetectEdges by symbol(FRAME + "M7 8L16 6L17.5 16L8 18Z")
    val RecognizeText by symbol(FRAME + "M7 8H17 M7 12H17 M7 16H13")
    val Appearance by symbol(
        "M21.5 11.5C21.5 6.5 17 2.5 12 2.5A9.5 9.5 0 0 0 12 21.5" +
            "C14 21.5 15 20 14 18.5C12.7 16.5 13.5 15 16 15H18Q21.5 15 21.5 11.5Z " +
            "M7 10h.6 M11.2 6.8h.6 M16 9h.6 M7.8 15h.6",
    )
    val Language by symbol("M2 6H15 M8.5 3V6 M12 6Q11 13 3 17 M5 9Q6.5 12.5 10 15 " +
        "M12 21L17 9L22 21 M14 17H20")
    val Storage by symbol("M3 14L5.5 5.5Q6 4 7.5 4H16.5Q18 4 18.5 5.5L21 14 " +
        "M5 13H19Q21 13 21 15V18Q21 20 19 20H5Q3 20 3 18V15Q3 13 5 13Z M16 16.5H17.5")
    val RecentlyDeleted by symbol("M3 6H21 M9 6V3H15V6 M5 6L6 19Q6.2 21 8 21H16Q17.8 21 18 19L19 6 " +
        "M12 17V10 M9 13L12 10L15 13")
    val Tag by symbol("M3 5Q3 3 5 3H12L21 12Q22 13 21 14L14 21Q13 22 12 21L3 12Z " +
        "M9 7.8A1.2 1.2 0 1 1 6.6 7.8A1.2 1.2 0 1 1 9 7.8Z")
    val NamingTemplate by symbol(PAGE + "M10 11L9 18 M15 11L14 18 M7.8 13H16.5 M7.5 16H16.2")
    val Widgets by symbol("M3 4H10V11H3Z M17.5 2L22 6.5L17.5 11L13 6.5Z M3 15H10V22H3Z M14 15H21V22H14Z")
    val ActionsBar by symbol("M5 6H19Q22 6 22 9V15Q22 18 19 18H5Q2 18 2 15V9Q2 6 5 6Z " +
        "M6 11V13 M10 11V13 M14 11V13 M18 11V13")
    val Help by symbol(RING + "M9 9A3 3 0 1 1 13.5 11.6Q12 12.5 12 14 M12 17.5v.2")
    val Feedback by symbol("M6 4H18Q21 4 21 7V14Q21 17 18 17H10L4 21V17Q2.5 16 2.5 14V7Q2.5 4 6 4Z " +
        "M7 9H16 M7 12.5H13")
    val Rate by symbol("M12 2.5L15 8.5L21.8 9.5L16.9 14.3L18 21L12 17.8L6 21L7.1 14.3L2.2 9.5L9 8.5Z")
    val About by symbol(RING + "M12 11V17 M12 7v.2")
    val Privacy by symbol("M12 2L20 5V11Q20 17.5 12 22Q4 17.5 4 11V5Z M8.5 11.5L11 14L16 9")
    val Terms by symbol(PAGE + "M8 12H16 M8 16H14")
    val RemoveDocument by symbol(PAGE + "M9 12L15 18 M15 12L9 18")
    val RemoveFolder by symbol("M2.5 6Q2.5 4 4.5 4H9L12 7H19.5Q21.5 7 21.5 9V18Q21.5 20 19.5 20H4.5" +
        "Q2.5 20 2.5 18Z M9.5 11L14.5 16 M14.5 11L9.5 16")
    val Tools by symbol("M3 9Q3 7 5 7H19Q21 7 21 9V18Q21 20 19 20H5Q3 20 3 18Z " +
        "M8 7V5Q8 3 10 3H14Q16 3 16 5V7 M3 12H21 M8 11V14 M16 11V14")

    val Export by symbol("M4 12V19Q4 21 6 21H18Q20 21 20 19V12 M12 15V3 M7 8L12 3L17 8")
    val Watermark by symbol("M3 21H21 M3 18V16Q3 13 6 13H10L9 7A3.2 3.2 0 1 1 15 7L14 13H18Q21 13 21 16V18Z")
    val Merge by symbol("M3 21V16Q3 12 7 12H17Q21 12 21 16V21 M12 12V3L7 8 M12 3L17 8")

    private const val CLOCK = "M15 12A6.5 6.5 0 1 1 2 12A6.5 6.5 0 0 1 15 12Z M8.5 8.5V12L11 14 "
    private const val CALENDAR = "M2 6H14V19H2Z M2 10H14 M5 4V7 M11 4V7 "
    private const val UP = "M19 20V4 M16 7L19 4L22 7"
    private const val DOWN = "M19 4V20 M16 17L19 20L22 17"
    val RecentlyUpdated by symbol(CLOCK + DOWN)
    val OldestUpdated by symbol(CLOCK + UP)
    val NewestCreated by symbol(CALENDAR + DOWN)
    val OldestCreated by symbol(CALENDAR + UP)
    val NameAscending by symbol("M4 10L7 3L10 10 M5 8H9 M4 14H10L4 21H10 " + DOWN)
    val NameDescending by symbol("M4 3H10L4 10H10 M4 21L7 14L10 21 M5 19H9 " + DOWN)

    private fun symbol(data: String) = lazy {
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ).build()
    }
}
