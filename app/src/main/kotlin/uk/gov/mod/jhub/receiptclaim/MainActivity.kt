package uk.gov.mod.jhub.receiptclaim

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var repository: ReceiptRepository
    private lateinit var totalAmountView: TextView
    private lateinit var receiptListView: LinearLayout
    private lateinit var emptyStateView: TextView

    private val receipts = mutableListOf<Receipt>()
    private var pendingPhotoPath: String? = null

    private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale.UK)
    private val dateFormatter = DateTimeFormatter
        .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(Locale.UK)
        .withZone(ZoneId.systemDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = ReceiptRepository(this)
        pendingPhotoPath = savedInstanceState?.getString(KEY_PENDING_PHOTO_PATH)
        receipts.addAll(repository.load())

        window.statusBarColor = COLOR_BACKGROUND
        window.navigationBarColor = COLOR_BACKGROUND
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR

        buildLayout()
        renderReceipts()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_PENDING_PHOTO_PATH, pendingPhotoPath)
    }

    private fun buildLayout() {
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(COLOR_BACKGROUND)
            isFillViewport = true
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(20),
                dp(18) + systemDimension("status_bar_height"),
                dp(20),
                dp(28) + systemDimension("navigation_bar_height")
            )
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val title = TextView(this).apply {
            text = getString(R.string.app_name)
            setTextColor(COLOR_TEXT)
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
        }

        val totalPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBackground(COLOR_SURFACE, dp(1), COLOR_BORDER)
            setPadding(dp(18), dp(16), dp(18), dp(16))
            layoutParams = marginLayout(
                top = dp(20),
                bottom = dp(14),
                width = ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val totalLabel = TextView(this).apply {
            text = "Running total"
            setTextColor(COLOR_MUTED)
            textSize = 14f
            includeFontPadding = false
        }

        totalAmountView = TextView(this).apply {
            setTextColor(COLOR_TEXT)
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            layoutParams = marginLayout(top = dp(6))
        }

        val addReceiptButton = Button(this).apply {
            text = "Add receipt"
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(COLOR_PRIMARY)
            minHeight = dp(50)
            setOnClickListener { launchCamera() }
            layoutParams = marginLayout(bottom = dp(22), width = ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val listLabel = TextView(this).apply {
            text = "Receipts"
            setTextColor(COLOR_TEXT)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            layoutParams = marginLayout(bottom = dp(10))
        }

        emptyStateView = TextView(this).apply {
            text = "No receipts captured"
            setTextColor(COLOR_MUTED)
            textSize = 16f
            gravity = Gravity.CENTER
            background = roundedBackground(COLOR_SURFACE, dp(1), COLOR_BORDER)
            setPadding(dp(16), dp(28), dp(16), dp(28))
            layoutParams = marginLayout(width = ViewGroup.LayoutParams.MATCH_PARENT)
        }

        receiptListView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        totalPanel.addView(totalLabel)
        totalPanel.addView(totalAmountView)
        container.addView(title)
        container.addView(totalPanel)
        container.addView(addReceiptButton)
        container.addView(listLabel)
        container.addView(emptyStateView)
        container.addView(receiptListView)
        scrollView.addView(container)
        setContentView(scrollView)
    }

    private fun renderReceipts() {
        val totalPence = receipts.sumOf { it.amountPence }
        totalAmountView.text = formatCurrency(totalPence)

        receiptListView.removeAllViews()
        emptyStateView.visibility = if (receipts.isEmpty()) View.VISIBLE else View.GONE

        receipts.forEach { receipt ->
            receiptListView.addView(receiptRow(receipt))
        }
    }

    private fun receiptRow(receipt: Receipt): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBackground(COLOR_SURFACE, dp(1), COLOR_BORDER)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = marginLayout(bottom = dp(12), width = ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val imageSize = dp(84)
        val thumbnail = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "Receipt photo"
            setBackgroundColor(COLOR_IMAGE_BACKGROUND)
            setImageBitmap(decodeReceiptBitmap(File(receipt.imagePath), imageSize))
            layoutParams = LinearLayout.LayoutParams(imageSize, imageSize)
        }

        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(14)
                marginEnd = dp(8)
            }
        }

        val amount = TextView(this).apply {
            text = formatCurrency(receipt.amountPence)
            setTextColor(COLOR_TEXT)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
        }

        val capturedAt = TextView(this).apply {
            text = formatDate(receipt.capturedAtEpochMillis)
            setTextColor(COLOR_MUTED)
            textSize = 14f
            includeFontPadding = false
            layoutParams = marginLayout(top = dp(7))
        }

        val deleteButton = Button(this).apply {
            text = "Delete"
            setTextColor(COLOR_DANGER)
            minWidth = dp(74)
            minHeight = dp(44)
            setOnClickListener { confirmDelete(receipt) }
        }

        details.addView(amount)
        details.addView(capturedAt)
        row.addView(thumbnail)
        row.addView(details)
        row.addView(deleteButton)
        return row
    }

    private fun launchCamera() {
        val photoFile = repository.createPhotoFile()
        val photoUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", photoFile)
        val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }

        pendingPhotoPath = photoFile.absolutePath
        grantCameraUriPermissions(cameraIntent, photoUri)

        try {
            @Suppress("DEPRECATION")
            startActivityForResult(cameraIntent, REQUEST_CAPTURE_RECEIPT)
        } catch (exception: ActivityNotFoundException) {
            pendingPhotoPath = null
            photoFile.delete()
            Toast.makeText(this, "No camera app is available", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("startActivityForResult is still adequate for this small native sample.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_CAPTURE_RECEIPT) {
            return
        }

        val photoFile = pendingPhotoPath?.let(::File)
        pendingPhotoPath = null

        if (resultCode == RESULT_OK && photoFile != null && photoFile.exists() && photoFile.length() > 0) {
            showAmountDialog(photoFile, System.currentTimeMillis())
        } else {
            photoFile?.delete()
        }
    }

    private fun showAmountDialog(photoFile: File, capturedAtEpochMillis: Long) {
        val input = EditText(this).apply {
            hint = "0.00"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setSingleLine(true)
            setSelectAllOnFocus(true)
            setPadding(dp(4), dp(10), dp(4), dp(10))
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Claim amount")
            .setView(input)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel") { _, _ -> photoFile.delete() }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val amountPence = parsePence(input.text.toString())
                if (amountPence == null) {
                    input.error = "Enter a valid amount"
                    return@setOnClickListener
                }

                saveReceipt(photoFile, amountPence, capturedAtEpochMillis)
                dialog.dismiss()
            }

            input.requestFocus()
            input.postDelayed({
                val inputMethodManager = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                inputMethodManager.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
            }, 200)
        }

        dialog.setOnCancelListener { photoFile.delete() }
        dialog.show()
    }

    private fun saveReceipt(photoFile: File, amountPence: Long, capturedAtMillis: Long) {
        val receipt = Receipt(
            id = UUID.randomUUID().toString(),
            imagePath = photoFile.absolutePath,
            amountPence = amountPence,
            capturedAtEpochMillis = capturedAtMillis
        )

        receipts.add(0, receipt)
        repository.save(receipts)
        renderReceipts()
        Toast.makeText(this, "Receipt saved", Toast.LENGTH_SHORT).show()
    }

    private fun confirmDelete(receipt: Receipt) {
        AlertDialog.Builder(this)
            .setTitle("Delete receipt?")
            .setMessage("This removes the receipt photo and claim amount from this device.")
            .setPositiveButton("Delete") { _, _ ->
                repository.deletePhoto(receipt)
                receipts.removeAll { it.id == receipt.id }
                repository.save(receipts)
                renderReceipts()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun parsePence(rawValue: String): Long? {
        val normalised = rawValue.trim().replace(",", "")
        if (normalised.isBlank()) {
            return null
        }

        return runCatching {
            val amount = BigDecimal(normalised).setScale(2, RoundingMode.HALF_UP)
            if (amount <= BigDecimal.ZERO) {
                null
            } else {
                amount.movePointRight(2).longValueExact()
            }
        }.getOrNull()
    }

    private fun formatCurrency(amountPence: Long): String {
        return currencyFormatter.format(BigDecimal(amountPence).movePointLeft(2))
    }

    private fun formatDate(epochMillis: Long): String {
        return dateFormatter.format(Instant.ofEpochMilli(epochMillis))
    }

    private fun decodeReceiptBitmap(file: File, targetSize: Int): Bitmap? {
        if (!file.exists()) {
            return null
        }

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, bounds)

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > targetSize || bounds.outHeight / sampleSize > targetSize) {
            sampleSize *= 2
        }

        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        )
    }

    private fun grantCameraUriPermissions(intent: Intent, uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        @Suppress("DEPRECATION")
        val cameraActivities = packageManager.queryIntentActivities(intent, 0)
        cameraActivities.forEach { resolveInfo ->
            grantUriPermission(resolveInfo.activityInfo.packageName, uri, flags)
        }
    }

    private fun roundedBackground(fillColor: Int, strokeWidth: Int, strokeColor: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(fillColor)
            setStroke(strokeWidth, strokeColor)
        }
    }

    private fun marginLayout(
        top: Int = 0,
        bottom: Int = 0,
        width: Int = ViewGroup.LayoutParams.WRAP_CONTENT
    ): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = top
            bottomMargin = bottom
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun systemDimension(resourceName: String): Int {
        val resourceId = resources.getIdentifier(resourceName, "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    companion object {
        private const val REQUEST_CAPTURE_RECEIPT = 4001
        private const val KEY_PENDING_PHOTO_PATH = "pendingPhotoPath"

        private val COLOR_BACKGROUND = Color.rgb(246, 247, 248)
        private val COLOR_SURFACE = Color.WHITE
        private val COLOR_PRIMARY = Color.rgb(24, 100, 74)
        private val COLOR_TEXT = Color.rgb(30, 37, 44)
        private val COLOR_MUTED = Color.rgb(94, 103, 112)
        private val COLOR_BORDER = Color.rgb(218, 224, 229)
        private val COLOR_DANGER = Color.rgb(158, 42, 43)
        private val COLOR_IMAGE_BACKGROUND = Color.rgb(230, 235, 238)
    }
}
