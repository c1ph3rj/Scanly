package `in`.c1ph3rj.scanly.feature.help

import androidx.annotation.StringRes
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.feature.tools.ToolActionId

/** Headings (and filter chips) of Help & FAQ, in screen order. */
enum class HelpGroup(@param:StringRes val titleRes: Int) {
    SCAN(R.string.home_scan),
    PDF(R.string.document_menu_pdf_tools),
    UTILITIES(R.string.tools_utilities),
    LIBRARY(R.string.library_library),
    EXPORT(R.string.document_detail_export_share),
    APP(R.string.shared_scanly),
}

/** One question. Text is resolved on screen, so it follows the in-app language. */
data class HelpQuestion(
    val id: String,
    @param:StringRes val questionRes: Int,
    @param:StringRes val answerRes: Int,
)

/**
 * One section of Help & FAQ. A section for a tool carries its [tool] and reuses the name and caption
 * of its Tools tile; holding that tile opens the section.
 */
data class HelpTopic(
    val id: String,
    val group: HelpGroup,
    @param:StringRes val titleRes: Int,
    @param:StringRes val captionRes: Int? = null,
    val tool: ToolActionId? = null,
    val questions: List<HelpQuestion>,
)

/** Everything Help & FAQ explains. The wording is in `values/strings_help.xml`. */
object HelpCatalog {
    val topics: List<HelpTopic> = listOf(
        HelpTopic(
            id = "scan",
            group = HelpGroup.SCAN,
            titleRes = R.string.tools_catalog_scan_a_document,
            captionRes = R.string.tools_catalog_camera_with_edge_detection,
            tool = ToolActionId.Scan,
            questions = listOf(
                HelpQuestion("scan_start", R.string.help_scan_start_question, R.string.help_scan_start_answer),
                HelpQuestion("scan_auto", R.string.help_scan_auto_question, R.string.help_scan_auto_answer),
                HelpQuestion("scan_add_pages", R.string.help_scan_add_pages_question, R.string.help_scan_add_pages_answer),
                HelpQuestion("scan_modes", R.string.help_scan_modes_question, R.string.help_scan_modes_answer),
            ),
        ),
        HelpTopic(
            id = "id_card",
            group = HelpGroup.SCAN,
            titleRes = R.string.tools_catalog_scan_id_card,
            captionRes = R.string.tools_catalog_front_and_back,
            tool = ToolActionId.ScanIdCard,
            questions = listOf(
                HelpQuestion("id_scan", R.string.help_id_scan_question, R.string.help_id_scan_answer),
                HelpQuestion("id_shape", R.string.help_id_shape_question, R.string.help_id_shape_answer),
                HelpQuestion("id_layout", R.string.help_id_layout_question, R.string.help_id_layout_answer),
                HelpQuestion("id_glare", R.string.help_id_glare_question, R.string.help_id_glare_answer),
            ),
        ),
        HelpTopic(
            id = "book",
            group = HelpGroup.SCAN,
            titleRes = R.string.tools_catalog_scan_book,
            captionRes = R.string.tools_catalog_page_by_page,
            tool = ToolActionId.ScanBook,
            questions = listOf(
                HelpQuestion("book_scan", R.string.help_book_scan_question, R.string.help_book_scan_answer),
                HelpQuestion("book_layout", R.string.help_book_layout_question, R.string.help_book_layout_answer),
            ),
        ),
        HelpTopic(
            id = "pages",
            group = HelpGroup.SCAN,
            titleRes = R.string.help_topic_pages,
            questions = listOf(
                HelpQuestion("page_crop", R.string.help_page_crop_question, R.string.help_page_crop_answer),
                HelpQuestion("page_filters", R.string.help_page_filters_question, R.string.help_page_filters_answer),
                HelpQuestion("page_order", R.string.help_page_order_question, R.string.help_page_order_answer),
                HelpQuestion("page_split", R.string.help_page_split_question, R.string.help_page_split_answer),
            ),
        ),
        HelpTopic(
            id = "pdf_import",
            group = HelpGroup.PDF,
            titleRes = R.string.pdf_import_add_to_library,
            captionRes = R.string.tools_catalog_pdf_to_editable_scan,
            tool = ToolActionId.PdfImport,
            questions = listOf(
                HelpQuestion("pdf_import", R.string.help_pdf_import_question, R.string.help_pdf_import_answer),
            ),
        ),
        HelpTopic(
            id = "pdf_reader",
            group = HelpGroup.PDF,
            titleRes = R.string.tools_catalog_read_pdf,
            captionRes = R.string.tools_catalog_open_any_pdf,
            tool = ToolActionId.PdfReader,
            questions = listOf(
                HelpQuestion("pdf_read", R.string.help_pdf_read_question, R.string.help_pdf_read_answer),
                HelpQuestion("pdf_open_with", R.string.help_pdf_open_with_question, R.string.help_pdf_open_with_answer),
            ),
        ),
        HelpTopic(
            id = "images_to_pdf",
            group = HelpGroup.PDF,
            titleRes = R.string.tools_catalog_images_to_pdf,
            captionRes = R.string.tools_catalog_from_gallery,
            tool = ToolActionId.Import,
            questions = listOf(
                HelpQuestion("images_to_pdf", R.string.help_images_to_pdf_question, R.string.help_images_to_pdf_answer),
                HelpQuestion("images_share", R.string.help_images_share_question, R.string.help_images_share_answer),
            ),
        ),
        HelpTopic(
            id = "pdf_to_images",
            group = HelpGroup.PDF,
            titleRes = R.string.pdf_to_images_pdf_to_jpg,
            captionRes = R.string.tools_catalog_pages_as_images,
            tool = ToolActionId.PdfToImages,
            questions = listOf(
                HelpQuestion("pdf_to_images", R.string.help_pdf_to_images_question, R.string.help_pdf_to_images_answer),
            ),
        ),
        HelpTopic(
            id = "pdf_merge",
            group = HelpGroup.PDF,
            titleRes = R.string.tools_catalog_merge,
            captionRes = R.string.tools_catalog_combine_files,
            tool = ToolActionId.PdfMerge,
            questions = listOf(
                HelpQuestion("pdf_merge", R.string.help_pdf_merge_question, R.string.help_pdf_merge_answer),
            ),
        ),
        HelpTopic(
            id = "pdf_split",
            group = HelpGroup.PDF,
            titleRes = R.string.tools_catalog_split,
            captionRes = R.string.tools_catalog_cut_into_parts,
            tool = ToolActionId.PdfSplit,
            questions = listOf(
                HelpQuestion("pdf_split", R.string.help_pdf_split_question, R.string.help_pdf_split_answer),
            ),
        ),
        HelpTopic(
            id = "pdf_compress",
            group = HelpGroup.PDF,
            titleRes = R.string.pdf_compress_compress,
            captionRes = R.string.tools_catalog_make_it_smaller,
            tool = ToolActionId.PdfCompress,
            questions = listOf(
                HelpQuestion("pdf_compress", R.string.help_pdf_compress_question, R.string.help_pdf_compress_answer),
            ),
        ),
        HelpTopic(
            id = "pdf_password",
            group = HelpGroup.PDF,
            titleRes = R.string.pdf_reader_password,
            captionRes = R.string.tools_catalog_lock_or_unlock,
            tool = ToolActionId.PdfPassword,
            questions = listOf(
                HelpQuestion("pdf_lock", R.string.help_pdf_lock_question, R.string.help_pdf_lock_answer),
                HelpQuestion("pdf_unlock", R.string.help_pdf_unlock_question, R.string.help_pdf_unlock_answer),
            ),
        ),
        HelpTopic(
            id = "pdf_sign",
            group = HelpGroup.PDF,
            titleRes = R.string.page_image_preview_sign,
            captionRes = R.string.tools_catalog_sign_any_pdf,
            tool = ToolActionId.PdfSign,
            questions = listOf(
                HelpQuestion("pdf_sign", R.string.help_pdf_sign_question, R.string.help_pdf_sign_answer),
                HelpQuestion("scan_sign", R.string.help_scan_sign_question, R.string.help_scan_sign_answer),
                HelpQuestion("sign_legal", R.string.help_sign_legal_question, R.string.help_sign_legal_answer),
            ),
        ),
        HelpTopic(
            id = "pdf_watermark",
            group = HelpGroup.PDF,
            titleRes = R.string.pdf_watermark_watermark,
            captionRes = R.string.tools_catalog_stamp_text,
            tool = ToolActionId.PdfWatermark,
            questions = listOf(
                HelpQuestion("pdf_watermark", R.string.help_pdf_watermark_question, R.string.help_pdf_watermark_answer),
            ),
        ),
        HelpTopic(
            id = "qr",
            group = HelpGroup.UTILITIES,
            titleRes = R.string.tools_catalog_qr_barcode,
            captionRes = R.string.tools_catalog_scan_or_create,
            tool = ToolActionId.Qr,
            questions = listOf(
                HelpQuestion("qr_scan", R.string.help_qr_scan_question, R.string.help_qr_scan_answer),
                HelpQuestion("qr_create", R.string.help_qr_create_question, R.string.help_qr_create_answer),
            ),
        ),
        HelpTopic(
            id = "image_text",
            group = HelpGroup.UTILITIES,
            titleRes = R.string.image_text_image_to_text,
            captionRes = R.string.tools_catalog_photos_scans,
            tool = ToolActionId.ImageText,
            questions = listOf(
                HelpQuestion("image_text", R.string.help_image_text_question, R.string.help_image_text_answer),
            ),
        ),
        HelpTopic(
            id = "signatures",
            group = HelpGroup.UTILITIES,
            titleRes = R.string.tools_catalog_my_signatures,
            captionRes = R.string.tools_catalog_create_manage,
            tool = ToolActionId.Signatures,
            questions = listOf(
                HelpQuestion("signatures", R.string.help_signatures_question, R.string.help_signatures_answer),
            ),
        ),
        HelpTopic(
            id = "search",
            group = HelpGroup.LIBRARY,
            titleRes = R.string.library_search_library,
            questions = listOf(
                HelpQuestion("search_find", R.string.help_search_find_question, R.string.help_search_find_answer),
                HelpQuestion("search_filters", R.string.help_search_filters_question, R.string.help_search_filters_answer),
            ),
        ),
        HelpTopic(
            id = "organise",
            group = HelpGroup.LIBRARY,
            titleRes = R.string.library_folder_shelf_organise_scans,
            questions = listOf(
                HelpQuestion("folders", R.string.help_folders_question, R.string.help_folders_answer),
                HelpQuestion("tags", R.string.help_tags_question, R.string.help_tags_answer),
                HelpQuestion("naming", R.string.help_naming_question, R.string.help_naming_answer),
            ),
        ),
        HelpTopic(
            id = "text",
            group = HelpGroup.LIBRARY,
            titleRes = R.string.settings_text_recognition,
            questions = listOf(
                HelpQuestion("text_engines", R.string.help_text_engines_question, R.string.help_text_engines_answer),
                HelpQuestion("text_correct", R.string.help_text_correct_question, R.string.help_text_correct_answer),
                HelpQuestion("text_missing", R.string.help_text_missing_question, R.string.help_text_missing_answer),
            ),
        ),
        HelpTopic(
            id = "trash",
            group = HelpGroup.LIBRARY,
            titleRes = R.string.recently_deleted_recently_deleted,
            questions = listOf(
                HelpQuestion("trash", R.string.help_trash_question, R.string.help_trash_answer),
            ),
        ),
        HelpTopic(
            id = "export",
            group = HelpGroup.EXPORT,
            titleRes = R.string.pdf_export_save_or_share,
            questions = listOf(
                HelpQuestion("export_save", R.string.help_export_save_question, R.string.help_export_save_answer),
                HelpQuestion("export_options", R.string.help_export_options_question, R.string.help_export_options_answer),
                HelpQuestion(
                    "export_searchable",
                    R.string.help_export_searchable_question,
                    R.string.help_export_searchable_answer,
                ),
                HelpQuestion("export_tools", R.string.help_export_tools_question, R.string.help_export_tools_answer),
                HelpQuestion("export_folder", R.string.help_export_folder_question, R.string.help_export_folder_answer),
            ),
        ),
        HelpTopic(
            id = "troubleshooting",
            group = HelpGroup.APP,
            titleRes = R.string.help_topic_troubleshooting,
            questions = listOf(
                HelpQuestion("trouble_blurry", R.string.help_trouble_blurry_question, R.string.help_trouble_blurry_answer),
                HelpQuestion("trouble_edges", R.string.help_trouble_edges_question, R.string.help_trouble_edges_answer),
            ),
        ),
        HelpTopic(
            id = "tools_home",
            group = HelpGroup.APP,
            titleRes = R.string.settings_hub_sub_screens_tools,
            questions = listOf(
                HelpQuestion("tools_home", R.string.help_tools_home_question, R.string.help_tools_home_answer),
            ),
        ),
        HelpTopic(
            id = "widgets",
            group = HelpGroup.APP,
            titleRes = R.string.settings_hub_sub_screens_widgets,
            questions = listOf(
                HelpQuestion("widgets", R.string.help_widgets_question, R.string.help_widgets_answer),
            ),
        ),
        HelpTopic(
            id = "privacy",
            group = HelpGroup.APP,
            titleRes = R.string.help_topic_privacy,
            questions = listOf(
                HelpQuestion("privacy_offline", R.string.help_privacy_offline_question, R.string.help_privacy_offline_answer),
                HelpQuestion("privacy_backup", R.string.help_privacy_backup_question, R.string.help_privacy_backup_answer),
                HelpQuestion("storage_space", R.string.help_storage_space_question, R.string.help_storage_space_answer),
            ),
        ),
        HelpTopic(
            id = "tablets",
            group = HelpGroup.APP,
            titleRes = R.string.help_topic_tablets,
            questions = listOf(
                HelpQuestion("tablets", R.string.help_tablets_question, R.string.help_tablets_answer),
            ),
        ),
    )

    /** The section that explains [tool]. Every tool has one (see HelpCatalogTest). */
    fun topicFor(tool: ToolActionId): HelpTopic? = topics.firstOrNull { it.tool == tool }

    /** The section for a route argument holding a [ToolActionId] name; null when it isn't a tool. */
    fun topicForToolId(toolId: String?): HelpTopic? =
        ToolActionId.entries.firstOrNull { it.name == toolId }?.let(::topicFor)
}
