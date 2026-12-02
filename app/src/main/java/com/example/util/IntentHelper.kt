package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri

object IntentHelper {

    fun launchUpiPayment(
        context: Context,
        upiId: String,
        merchantName: String,
        note: String,
        amount: Int,
        onNoUpiAppFound: () -> Unit
    ) {
        val uri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", upiId)
            .appendQueryParameter("pn", merchantName)
            .appendQueryParameter("tn", note)
            .appendQueryParameter("am", amount.toString())
            .appendQueryParameter("cu", "INR")
            .build()

        val intent = Intent(Intent.ACTION_VIEW, uri)
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(Intent.createChooser(intent, "Pay with UPI App"))
        } else {
            onNoUpiAppFound()
        }
    }

    fun openExternalUrl(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase() ?: return false
        if (scheme != "https" && scheme != "http") return false
        val intent = Intent(Intent.ACTION_VIEW, parsed)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openSmsComposer(context: Context, phone: String, body: String): Boolean {
        val cleaned = phone.replace(Regex("[^0-9+]"), "")
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$cleaned")
            putExtra("sms_body", body)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun dialPhone(context: Context, phone: String): Boolean {
        val cleaned = phone.replace(Regex("[^0-9+]"), "")
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareInstalledApk(context: Context): Boolean {
        return runCatching {
            val sourceApk = java.io.File(context.applicationInfo.sourceDir)
            val cacheDir = java.io.File(context.cacheDir, "pdfs").apply { mkdirs() }
            val outApk = java.io.File(cacheDir, "SmartCoaching.apk")
            sourceApk.copyTo(outApk, overwrite = true)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outApk
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Smart Coaching Management APK")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Smart Coaching APK"))
            true
        }.getOrDefault(false)
    }
}
