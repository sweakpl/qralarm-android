package com.sweak.qralarm.features.add_edit_alarm.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.sweak.qralarm.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.io.IOException

/**
 * Writes the default QR code image as a PNG to [uri], a document the user picked. Returns false
 * when the document can't be opened or written; any other exception is rethrown.
 */
suspend fun writeDefaultCodeImage(context: Context, uri: Uri): Boolean =
    withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openFileDescriptor(uri, "w")?.use {
                val qrCodeImageBitmap =
                    BitmapFactory.decodeResource(context.resources, R.drawable.qr_code)

                qrCodeImageBitmap.compress(
                    Bitmap.CompressFormat.PNG,
                    95,
                    FileOutputStream(it.fileDescriptor)
                )
            } ?: false
        } catch (e: Exception) {
            if (e is IOException || e is IllegalArgumentException) false else throw e
        }
    }
