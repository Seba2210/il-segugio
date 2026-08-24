package com.segugio.spike.onboarding

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.segugio.spike.R
import com.segugio.spike.dashboard.DashboardActivity

class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var txtProgress: TextView

    companion object {
        private const val PREFS_NAME = "segugio_onboarding"
        private const val KEY_COMPLETED = "onboarding_completed"

        fun isCompleted(context: Context): Boolean {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_COMPLETED, false)
        }

        private fun markCompleted(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_COMPLETED, true)
                .apply()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Se l'onboarding è già stato completato una volta, si va dritti alla
        // Dashboard: non ha senso rifare i 5 passi ogni volta che si riapre l'app.
        if (isCompleted(this)) {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_onboarding)

        viewPager = findViewById(R.id.viewPager)
        txtProgress = findViewById(R.id.txtProgressDots)
        viewPager.adapter = OnboardingPagerAdapter(this)
        viewPager.isUserInputEnabled = false // l'avanzamento avviene solo tramite i pulsanti, non con lo swipe

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                txtProgress.text = getString(R.string.onboard_step_counter, position + 1, OnboardingData.STEPS_COUNT)
            }
        })
    }

    fun goToNextStep() {
        val next = viewPager.currentItem + 1
        if (next < OnboardingData.STEPS_COUNT) {
            viewPager.currentItem = next
        } else {
            finishOnboarding()
        }
    }

    fun finishOnboarding() {
        markCompleted(this)
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }
}
