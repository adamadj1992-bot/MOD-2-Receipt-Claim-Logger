package uk.gov.mod.jhub.receiptclaim

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReceiptRepository(context: Context) {
    private val appContext = context.applicationContext
    private val receiptFile = File(appContext.filesDir, RECEIPT_FILE_NAME)

    val photoDirectory: File = File(appContext.filesDir, PHOTO_DIRECTORY_NAME).apply {
        mkdirs()
    }

    fun load(): MutableList<Receipt> {
        if (!receiptFile.exists()) {
            return mutableListOf()
        }

        return runCatching {
            val jsonArray = JSONArray(receiptFile.readText())
            MutableList(jsonArray.length()) { index ->
                Receipt.fromJson(jsonArray.getJSONObject(index))
            }.filter { File(it.imagePath).exists() }
                .sortedByDescending { it.capturedAtEpochMillis }
                .toMutableList()
        }.getOrDefault(mutableListOf())
    }

    fun save(receipts: List<Receipt>) {
        val jsonArray = JSONArray()
        receipts.forEach { receipt ->
            jsonArray.put(receipt.toJson())
        }
        receiptFile.writeText(jsonArray.toString(2))
    }

    fun createPhotoFile(): File {
        photoDirectory.mkdirs()
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.UK).format(Date())
        return File(photoDirectory, "receipt_$timestamp.jpg")
    }

    fun deletePhoto(receipt: Receipt) {
        File(receipt.imagePath).delete()
    }

    companion object {
        private const val RECEIPT_FILE_NAME = "receipts.json"
        private const val PHOTO_DIRECTORY_NAME = "receipt_photos"
    }
}

