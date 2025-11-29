package com.example.anittheft

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.anittheft.databinding.ActivityMainBinding
import com.example.anittheft.services.ChargerService
import com.example.anittheft.services.MotionService
import com.example.anittheft.services.PocketService
import com.example.anittheft.utils.hideNavigationBar

class MainActivity : AppCompatActivity() {

    private var _binding: ActivityMainBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        _binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("AntiTheftPrefs", MODE_PRIVATE)

        updateUI()

        binding.btnPocket.setOnClickListener {
            toggleService(
                PocketService::class.java,
                "pocket_active",
                binding.btnPocket,
                binding.statusPocket,
                "#6366F1"
            )
        }
        binding.btnCharger.setOnClickListener {
            toggleService(
                ChargerService::class.java,
                "charger_active",
                binding.btnCharger,
                binding.statusCharger,
                "#10B981"
            )
        }

        binding.btnMotion.setOnClickListener {
            toggleService(
                MotionService::class.java,
                "motion_active",
                binding.btnMotion,
                binding.statusMotion,
                "#F59E0B"
            )
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun toggleService(
        serviceClass: Class<*>,
        key: String,
        button: android.widget.Button,
        statusView: android.widget.TextView,
        activeColor: String
    ) {
        val isActive = prefs.getBoolean(key, false)
        val intent = Intent(this, serviceClass)

        if (isActive) {
            stopService(intent)
            prefs.edit { putBoolean(key, false) }
        } else {
            ContextCompat.startForegroundService(this, intent)
            prefs.edit { putBoolean(key, true) }
        }
        updateButtonState(button, statusView, !isActive, activeColor)
    }

    private fun updateUI() {
        updateButtonState(
            binding.btnPocket,
            binding.statusPocket,
            prefs.getBoolean("pocket_active", false),
            "#6366F1"
        )
        updateButtonState(
            binding.btnCharger,
            binding.statusCharger,
            prefs.getBoolean("charger_active", false),
            "#10B981"
        )
        updateButtonState(
            binding.btnMotion,
            binding.statusMotion,
            prefs.getBoolean("motion_active", false),
            "#F59E0B"
        )
    }

    private fun updateButtonState(
        button: android.widget.Button,
        statusView: android.widget.TextView,
        isActive: Boolean,
        activeColor: String
    ) {
        if (isActive) {
            button.text = getString(R.string.stop)
            button.setBackgroundColor("#EF4444".toColorInt())

            statusView.text = getString(R.string.active)
            statusView.setTextColor("#10B981".toColorInt())
            statusView.setBackgroundResource(R.drawable.status_badge_active)
        } else {
            button.text = getString(R.string.start)
            button.setBackgroundColor(activeColor.toColorInt())

            statusView.text = getString(R.string.inactive)
            statusView.setTextColor("#EF4444".toColorInt())
            statusView.setBackgroundResource(R.drawable.status_badge_inactive)
        }
    }

    override fun onResume() {
        super.onResume()
        hideNavigationBar()
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}