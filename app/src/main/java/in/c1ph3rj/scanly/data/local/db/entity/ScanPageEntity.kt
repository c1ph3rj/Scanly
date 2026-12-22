package `in`.c1ph3rj.scanly.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "scan_pages",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["documentId", "pageIndex"], unique = true),
        Index(value = ["documentId"]),
    ],
)
data class ScanPageEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val pageIndex: Int,
    val rawImagePath: String?,
    val processedImagePath: String?,
    val thumbnailPath: String?,
    val rotationDegrees: Int,
    val cropTopLeftX: Float?,
    val cropTopLeftY: Float?,
    val cropTopRightX: Float?,
    val cropTopRightY: Float?,
    val cropBottomRightX: Float?,
    val cropBottomRightY: Float?,
    val cropBottomLeftX: Float?,
    val cropBottomLeftY: Float?,
    val filterPreset: String,
    val filterBrightness: Float = 0f,
    val filterContrast: Float = 0f,
    val filterSaturation: Float = 0f,
    val filterSharpness: Float = 0f,
    val filterIntensity: Float = 1f,
    /** [AiPageTools.sharpen]; added in schema 15. */
    @ColumnInfo(defaultValue = "0")
    val filterAiSharpen: Boolean = false,
    /** [PageFilterAdjustments.straighten]; added in schema 16. */
    @ColumnInfo(defaultValue = "0")
    val straightenText: Boolean = false,
    /** [PageFilterAdjustments.removeShowThrough]; added in schema 16. */
    @ColumnInfo(defaultValue = "0")
    val removeShowThrough: Boolean = false,
    /** [AiCleanup] storage value; added in schema 17. */
    @ColumnInfo(defaultValue = "off")
    val aiCleanup: String = "off",
    /** [AiPageTools.flatten]; added in schema 17. */
    @ColumnInfo(defaultValue = "0")
    val aiFlatten: Boolean = false,
    val processingState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    /**
     * Set when the page is in Recently deleted. A trashed page keeps its row (text, signatures,
     * files) but moves to a negative [pageIndex] so live pages stay numbered 0..n-1.
     */
    val deletedAtMillis: Long? = null,
    /** The page's index before it was deleted, so restore puts it back where it was. */
    val deletedFromIndex: Int? = null,
    /** [ScanMode] storage value the page was captured in. */
    @ColumnInfo(defaultValue = "document")
    val scanMode: String = "document",
    /** Shared by the front and back pages of one ID card; null for other pages. */
    val idCardPairId: String? = null,
    /** [IdCardSide] storage value; null for non-ID pages. */
    val idCardSide: String? = null,
)
