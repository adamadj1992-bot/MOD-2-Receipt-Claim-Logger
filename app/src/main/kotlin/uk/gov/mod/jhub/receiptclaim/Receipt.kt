package uk.gov.mod.jhub.receiptclaim

import org.json.JSONObject

data class Receipt(
    val id: String,
    val imagePath: String,
    val amountPence: Long,
    val capturedAtEpochMillis: Long
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("imagePath", imagePath)
        .put("amountPence", amountPence)
        .put("capturedAtEpochMillis", capturedAtEpochMillis)

    companion object {
        fun fromJson(json: JSONObject): Receipt = Receipt(
            id = json.getString("id"),
            imagePath = json.getString("imagePath"),
            amountPence = json.getLong("amountPence"),
            capturedAtEpochMillis = json.getLong("capturedAtEpochMillis")
        )
    }
}

