package com.houstd.app.util

import android.content.Context
import android.net.Uri
import com.houstd.app.data.repository.HoustdRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object OcrHelper {

    /**
     * Extracts text from a local image Uri by sending it to the Houstd Laravel backend,
     * which in turn queries OCR.Space.
     */
    suspend fun recognizeText(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val result = HoustdRepository.scanOcrDocument(context, uri.toString())
        if (result.isSuccess) {
            return@withContext result.getOrDefault("")
        } else {
            return@withContext ""
        }
    }
}
