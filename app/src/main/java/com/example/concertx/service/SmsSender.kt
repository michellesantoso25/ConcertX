package com.example.concertx

import android.Manifest
import android.content.Context
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import java.security.SecureRandom

/** OTP delivery through Android SMS Manager, as required by the project brief. */
object SmsSender {
    private val secureRandom = SecureRandom()

    fun generateOtp(): String = secureRandom.nextInt(1_000_000).toString().padStart(6, '0')

    fun sendOtpSms(context: Context, phone: String, code: String) {
        check(ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            "SMS permission has not been granted"
        }
        @Suppress("DEPRECATION")
        SmsManager.getDefault().sendTextMessage(
            toE164(phone), null, context.getString(R.string.sms_otp_message, code), null, null
        )
    }

    fun verifyOtp(expected: String, entered: String): Boolean = expected == entered

    private fun toE164(phone: String): String {
        val cleaned = phone.replace(Regex("[^0-9+]"), "")
        return when {
            cleaned.startsWith("+") -> cleaned
            cleaned.startsWith("0") -> "+62${cleaned.substring(1)}"
            cleaned.startsWith("62") -> "+$cleaned"
            else -> "+62$cleaned"
        }
    }
}
