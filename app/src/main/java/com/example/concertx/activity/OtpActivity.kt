package com.example.concertx.activity

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.concertx.DatabaseHelper
import com.example.concertx.R
import com.example.concertx.SessionManager
import com.example.concertx.SmsSender
import com.example.concertx.toast

class OtpActivity : AppCompatActivity() {
    private lateinit var etOtp: EditText
    private lateinit var btnVerify: Button
    private lateinit var tvResend: TextView
    private lateinit var tvOtpSubtitle: TextView

    private var phone = ""
    private var isSending = false
    private var resendCount = 0
    private var otpSentTimestamp: Long = 0L
    private var otpCode = ""
    private var countDownTimer: CountDownTimer? = null
    private var pendingResend = false
    private val smsPermissionRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) dispatchOtp(pendingResend)
        else {
            isSending = false
            tvResend.isEnabled = true
            toast(R.string.error_sms_permission)
        }
    }

    companion object {
        const val EXTRA_USER_ID = "userId"
        private const val COOLDOWN_MS = 30000L // 30 secs cooldown
        private const val OTP_EXPIRY_MS = 3 * 60 * 1000L // otp expires in 3 mins
        private const val MAX_RESEND = 3 //max 3 attempts per login
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp)

        etOtp = findViewById(R.id.etOtp)
        btnVerify = findViewById(R.id.btnVerify)
        tvResend = findViewById(R.id.tvResend)
        tvOtpSubtitle = findViewById(R.id.tvOtpSubtitle)
        findViewById<android.view.View>(R.id.btnBack).setOnClickListener { finish() }

        val db = DatabaseHelper(this)
        val userId = intent.getIntExtra(EXTRA_USER_ID, -1)

        if (userId == -1) {
            Toast.makeText(this, "User ID not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        phone = db.getPhone(userId)

        if (phone.isBlank()) {
            Toast.makeText(this, "Phone number not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val maskedPhone = if (phone.length > 3) {
            "*".repeat(phone.length - 3) + phone.takeLast(3)
        } else {
            phone
        }

        tvOtpSubtitle.text = getString(
            R.string.otp_subtitle,
            maskedPhone
        )

        btnVerify.setOnClickListener {
            verifyOtp()
        }

        tvResend.setOnClickListener {
            if (!isSending && resendCount < MAX_RESEND) {
                sendOtp(isResend = true)
            }
        }

        sendOtp(isResend = false)
    }

    private fun sendOtp(isResend: Boolean) {
        if (isSending) return

        isSending = true
        tvResend.isEnabled = false
        pendingResend = isResend
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            smsPermissionRequest.launch(Manifest.permission.SEND_SMS)
            return
        }
        dispatchOtp(isResend)
    }

    private fun dispatchOtp(isResend: Boolean) {
        if (isResend && resendCount >= MAX_RESEND) {
            isSending = false
            tvResend.isEnabled = false
            return
        }
        if (isResend) resendCount++
        try {
            otpCode = SmsSender.generateOtp()
            SmsSender.sendOtpSms(this, phone, otpCode)
            otpSentTimestamp = System.currentTimeMillis()
            isSending = false
            toast(R.string.otp_sent)
            startCooldownTimer()
        } catch (error: Exception) {
            isSending = false
            tvResend.isEnabled = resendCount < MAX_RESEND
            if (resendCount >= MAX_RESEND) tvResend.text = getString(R.string.resend_exhausted)
            android.util.Log.e("OTP", "Send OTP failed", error)
            toast(R.string.error_sms_failed)
        }
    }

    private fun verifyOtp() {
        val code = etOtp.text.toString().trim()

        if (code.isEmpty()) {
            etOtp.error = getString(R.string.error_otp_empty)
            return
        }
        if (otpSentTimestamp == 0L ||
            System.currentTimeMillis() - otpSentTimestamp >= OTP_EXPIRY_MS
        ) {
            toast(R.string.error_otp_expired)
            return
        }

        if (!SmsSender.verifyOtp(otpCode, code)) {
            toast(R.string.error_otp_invalid)
            return
        }
        val userId = intent.getIntExtra(EXTRA_USER_ID, -1)
        if (userId == -1) { toast(R.string.error_user_not_found); return }
        SessionManager(this).saveSession(userId)
        toast(R.string.otp_verified)
        val homeIntent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    private fun startCooldownTimer() {
        countDownTimer?.cancel()

        tvResend.isEnabled = false

        countDownTimer = object : CountDownTimer(COOLDOWN_MS, 1000) {

            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished / 1000).toInt()

                tvResend.text = getString(
                    R.string.resend_code_wait,
                    seconds
                )
            }

            override fun onFinish() {
                if (resendCount < MAX_RESEND) {
                    tvResend.text = getString(R.string.resend_code)
                    tvResend.isEnabled = true
                } else {
                    tvResend.text = getString(R.string.resend_exhausted)
                    tvResend.isEnabled = false
                }
            }
        }.start()
    }

    override fun onDestroy() {
        countDownTimer?.cancel()
        super.onDestroy()
    }
}
