package com.segugio.spike.onboarding

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class OnboardingPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {
    override fun getItemCount(): Int = OnboardingData.STEPS_COUNT
    override fun createFragment(position: Int): Fragment =
        OnboardingStepFragment.newInstance(position)
}
