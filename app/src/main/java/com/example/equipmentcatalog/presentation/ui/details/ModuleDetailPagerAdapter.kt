package com.example.equipmentcatalog.presentation.ui.details

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter

class ModuleDetailPagerAdapter(
    fragment: Fragment,
    private val moduleId: Int
) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> ModuleInfoFragment.newInstance(moduleId)
            1 -> ModuleMovesFragment.newInstance(
                moduleId = moduleId,
                moduleName = "",
                currentLocationId = null,
                currentLocationName = null
            )
            else -> ModuleVerificationsFragment.newInstance(moduleId)
        }
    }
}