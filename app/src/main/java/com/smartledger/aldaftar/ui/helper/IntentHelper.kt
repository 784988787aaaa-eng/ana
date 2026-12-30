package com.smartledger.aldaftar.ui.helper

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

fun dialPhoneNumber(context: Context, phoneNumber: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
        context.startActivity(intent)
    } catch (e: Exception) {
        android.util.Log.e("IntentHelper", "Failed to launch dialer", e)
        Toast.makeText(context, context.getString(com.smartledger.aldaftar.R.string.toast_operation_failed), Toast.LENGTH_SHORT).show()
    }
}

fun openWhatsAppChat(context: Context, phoneNumber: String, message: String) {
    try {
        val cleanNumber = phoneNumber.replace("+", "").replace(" ", "").trim()
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://api.whatsapp.com/send?phone=$cleanNumber&text=${Uri.encode(message)}")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        android.util.Log.e("IntentHelper", "Failed to launch WhatsApp", e)
        Toast.makeText(context, context.getString(com.smartledger.aldaftar.R.string.toast_operation_failed), Toast.LENGTH_SHORT).show()
    }
}

