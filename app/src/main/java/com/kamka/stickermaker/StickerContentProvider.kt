package com.kamka.stickermaker

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File

class StickerContentProvider : ContentProvider() {

    private val authority = "com.kamka.stickermaker.stickercontentprovider"

    private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(authority, "metadata", METADATA)
        addURI(authority, "metadata/*", METADATA_ID)
        addURI(authority, "stickers/*", STICKERS)
        addURI(authority, "stickers_asset/*/*", STICKER_ASSET)
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        return when (uriMatcher.match(uri)) {
            METADATA, METADATA_ID -> {
                val cursor = MatrixCursor(
                    arrayOf(
                        "sticker_pack_identifier",
                        "sticker_pack_name",
                        "sticker_pack_publisher",
                        "sticker_pack_icon",
                        "android_play_store_link",
                        "ios_app_download_link",
                        "publisher_email",
                        "publisher_website",
                        "privacy_policy_website",
                        "license_agreement_website",
                        "image_data_version",
                        "avoid_cache",
                        "animated_sticker_pack"
                    )
                )
                val ctx = context ?: return cursor
                val publisher = ctx.getString(R.string.default_publisher)
                cursor.addRow(
                    arrayOf(
                        "pack_1",
                        "Benim Paketim",
                        publisher,
                        "tray.webp",
                        "",
                        "",
                        "",
                        "",
                        "",
                        "",
                        "1",
                        0,
                        0
                    )
                )
                cursor
            }
            STICKERS -> {
                val cursor = MatrixCursor(
                    arrayOf(
                        "sticker_file_name",
                        "sticker_emojis"
                    )
                )
                val dir = getPackDir()
                dir.listFiles { file -> file.name.endsWith(".webp") && file.name != "tray.webp" }
                    ?.sortedBy { it.name }
                    ?.forEach { file ->
                        cursor.addRow(arrayOf(file.name, "😀"))
                    }
                cursor
            }
            else -> null
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        if (uriMatcher.match(uri) == STICKER_ASSET) {
            val segments = uri.pathSegments
            if (segments.size >= 3) {
                val fileName = segments[2]
                val file = File(getPackDir(), fileName)
                if (file.exists()) {
                    return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                }
            }
        }
        return null
    }

    private fun getPackDir(): File {
        val baseDir = File(context!!.filesDir, "stickers/pack_1")
        if (!baseDir.exists()) baseDir.mkdirs()
        return baseDir
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    companion object {
        private const val METADATA = 1
        private const val METADATA_ID = 2
        private const val STICKERS = 3
        private const val STICKER_ASSET = 4
    }
}
