package com.example.concertx.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.concertx.BuildConfig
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

    private var userId = -1
    private var phone = ""
    private var isSending = false
    private var pendingResend = false

    // State OTP. Waktu memakai SystemClock.elapsedRealtime() (jam monotonik), bukan jam dinding,
    // supaya mengubah jam HP / sinkronisasi waktu tidak bisa memperpanjang masa berlaku kode.
    private var otpCode = ""
    private var otpSentAt = 0L        // elapsedRealtime saat OTP berhasil dikirim (0 = belum pernah)
    private var resendCount = 0       // jumlah resend yang BERHASIL (maks 3)
    private var cooldownEndAt = 0L    // elapsedRealtime saat cooldown resend selesai
    private var countDownTimer: CountDownTimer? = null

    private val smsPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                dispatchOtp(pendingResend)
            } else {
                isSending = false
                refreshResendUi()
                toast(R.string.error_sms_permission)
            }
        }

    companion object {
        const val EXTRA_USER_ID = "userId"
        private const val COOLDOWN_MS = 30_000L // cooldown resend 30 detik
        private const val OTP_EXPIRY_MS = 3 * 60 * 1000L // OTP kedaluwarsa 3 menit
        private const val MAX_RESEND = 3 // maks 3x resend per login

        private const val KEY_CODE = "otp_code"
        private const val KEY_SENT_AT = "otp_sent_at"
        private const val KEY_RESEND_COUNT = "otp_resend_count"
        private const val KEY_COOLDOWN_END = "otp_cooldown_end"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp)
        debugLog("onCreate, dibuat ulang = ${savedInstanceState != null}")

        etOtp = findViewById(R.id.etOtp)
        btnVerify = findViewById(R.id.btnVerify)
        tvResend = findViewById(R.id.tvResend)
        tvOtpSubtitle = findViewById(R.id.tvOtpSubtitle)
        findViewById<android.view.View>(R.id.btnBack).setOnClickListener { finish() }

        val db = DatabaseHelper(this)
        userId = intent.getIntExtra(EXTRA_USER_ID, -1)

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

        tvOtpSubtitle.text = getString(R.string.otp_subtitle, maskedPhone)

        btnVerify.setOnClickListener { verifyOtp() }

        tvResend.setOnClickListener {
            if (canResend()) sendOtp(isResend = true)
        }

        if (savedInstanceState != null) {
            // Layar diputar / activity dibuat ulang: pulihkan state, JANGAN kirim OTP lagi
            otpCode = savedInstanceState.getString(KEY_CODE, "")
            otpSentAt = savedInstanceState.getLong(KEY_SENT_AT)
            resendCount = savedInstanceState.getInt(KEY_RESEND_COUNT)
            cooldownEndAt = savedInstanceState.getLong(KEY_COOLDOWN_END)
            startCooldownTimer()
        } else {
            sendOtp(isResend = false)
        }
        refreshResendUi()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_CODE, otpCode)
        outState.putLong(KEY_SENT_AT, otpSentAt)
        outState.putInt(KEY_RESEND_COUNT, resendCount)
        outState.putLong(KEY_COOLDOWN_END, cooldownEndAt)
    }

    private fun canResend(): Boolean =
        !isSending &&
                resendCount < MAX_RESEND &&
                SystemClock.elapsedRealtime() >= cooldownEndAt

    private fun sendOtp(isResend: Boolean) {
        if (isSending) return

        isSending = true
        pendingResend = isResend
        refreshResendUi()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            smsPermissionRequest.launch(Manifest.permission.SEND_SMS)
            return
        }
        dispatchOtp(isResend)
    }

    private fun dispatchOtp(isResend: Boolean) {
        // Kode BARU dibuat tiap kirim; kode lama langsung tidak berlaku.
        val newCode = SmsSender.generateOtp()
        debugLog("DEBUG OTP code = $newCode (resend = $isResend)")
        try {
            SmsSender.sendOtpSms(this, phone, newCode)
        } catch (error: Exception) {
            android.util.Log.e("OTP", "Send OTP failed", error)
            // Di build debug (emulator) tetap lanjut supaya alur OTP bisa diuji.
            if (!BuildConfig.DEBUG) {
                // Gagal kirim: kode lama (kalau ada) tidak diubah dan hitungan resend tidak terpakai
                isSending = false
                refreshResendUi()
                toast(R.string.error_sms_failed)
                return
            }
        }

        otpCode = newCode
        otpSentAt = SystemClock.elapsedRealtime()
        if (isResend) resendCount++
        cooldownEndAt = otpSentAt + COOLDOWN_MS
        isSending = false

        toast(R.string.otp_sent)
        startCooldownTimer()
        refreshResendUi()
    }

    private fun verifyOtp() {
        val code = etOtp.text.toString().trim()
        debugLog(
            "verify: typed='$code' (len=${code.length}) expected='$otpCode' " +
                    "umur=${SystemClock.elapsedRealtime() - otpSentAt}ms sentAt=$otpSentAt"
        )

        if (code.isEmpty()) {
            etOtp.error = getString(R.string.error_otp_empty)
            return
        }

        val expired = otpSentAt == 0L ||
                SystemClock.elapsedRealtime() - otpSentAt >= OTP_EXPIRY_MS
        if (expired) {
            otpCode = "" // kode kedaluwarsa tidak bisa dipakai lagi
            toast(R.string.error_otp_expired)
            return
        }

        if (!SmsSender.verifyOtp(otpCode, code)) {
            toast(R.string.error_otp_invalid)
            return
        }

        otpCode = "" // kode hanya berlaku sekali
        SessionManager(this).saveSession(userId)
        toast(R.string.otp_verified)
        val homeIntent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    // ---------- Cooldown & tombol Resend ----------

    private fun startCooldownTimer() {
        countDownTimer?.cancel()
        val remaining = cooldownEndAt - SystemClock.elapsedRealtime()
        if (remaining <= 0) return

        countDownTimer = object : CountDownTimer(remaining, 1000) {
            override fun onTick(millisUntilFinished: Long) = refreshResendUi()
            override fun onFinish() = refreshResendUi()
        }.start()
    }

    private fun refreshResendUi() {
        val remainingSec =
            ((cooldownEndAt - SystemClock.elapsedRealtime() + 999) / 1000).toInt()

        when {
            resendCount >= MAX_RESEND -> {
                tvResend.text = getString(R.string.resend_exhausted)
                setResendActive(false)
            }
            remainingSec > 0 -> {
                tvResend.text = getString(R.string.resend_code_wait, remainingSec)
                setResendActive(false)
            }
            else -> {
                tvResend.text = getString(R.string.resend_code)
                setResendActive(!isSending)
            }
        }
    }

    private fun setResendActive(active: Boolean) {
        tvResend.isEnabled = active
        tvResend.setTextColor(
            ContextCompat.getColor(this, if (active) R.color.cx_blue else R.color.cx_text_muted)
        )
    }

    private fun debugLog(message: String) {
        if (BuildConfig.DEBUG) android.util.Log.d("OTP", message)
    }

    override fun onDestroy() {
        countDownTimer?.cancel()
        super.onDestroy()
    }
}