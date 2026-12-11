package com.ute.co_study.ui.admin

import android.content.res.ColorStateList
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commit
import com.google.android.material.button.MaterialButton
import com.ute.co_study.R
import com.ute.co_study.data.CoStudyDatabase
import com.ute.co_study.databinding.ActivityAdminBinding
import com.ute.co_study.repository.CoStudyRepository
import com.ute.co_study.ui.auth.AuthIntentKeys
import com.ute.co_study.ui.moderator.ModerationListFragment
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toast
import com.ute.co_study.viewmodel.CoStudyViewModel
import com.ute.co_study.viewmodel.CoStudyViewModelFactory

class AdminActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminBinding

    private val currentUserId: Long by lazy {
        intent.getLongExtra(AuthIntentKeys.EXTRA_USER_ID, 0L)
    }
    private val database by lazy { CoStudyDatabase.getDatabase(this) }
    private val repository by lazy { CoStudyRepository(database.coStudyDao()) }
    private val viewModel: CoStudyViewModel by viewModels {
        CoStudyViewModelFactory(repository)
    }

    private var selectedTab: String = TAB_ACCOUNTS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (currentUserId <= 0L) {
            startActivity(AuthIntentKeys.createLogoutIntent(this))
            finish()
            return
        }

        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.setCurrentUserId(currentUserId)
        selectedTab = savedInstanceState?.getString(KEY_SELECTED_TAB) ?: TAB_ACCOUNTS

        setupListeners()
        observeViewModel()
        updateTabHighlight()

        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                replace(R.id.fragmentContainer, AdminAccountsFragment())
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SELECTED_TAB, selectedTab)
    }

    private fun setupListeners() {
        with(binding) {
            btnTabAccounts.setOnClickListener { switchTab(TAB_ACCOUNTS, AdminAccountsFragment()) }
            btnTabSkills.setOnClickListener { switchTab(TAB_SKILLS, AdminSkillsFragment()) }
            btnTabReports.setOnClickListener { switchTab(TAB_REPORTS, ModerationListFragment()) }

            btnLogout.setOnClickListener {
                showConfirmDialog(
                    title = getString(R.string.confirm_logout_title),
                    message = getString(R.string.confirm_logout_message)
                ) {
                    startActivity(AuthIntentKeys.createLogoutIntent(this@AdminActivity))
                    finish()
                }
            }
        }
    }

    private fun switchTab(tabKey: String, fragment: Fragment) {
        selectedTab = tabKey
        updateTabHighlight()
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragmentContainer, fragment)
        }
    }

    private fun updateTabHighlight() {
        val activeColor = ContextCompat.getColor(this, R.color.role_admin)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_secondary)
        styleTabButton(binding.btnTabAccounts, selectedTab == TAB_ACCOUNTS, activeColor, inactiveColor)
        styleTabButton(binding.btnTabSkills, selectedTab == TAB_SKILLS, activeColor, inactiveColor)
        styleTabButton(binding.btnTabReports, selectedTab == TAB_REPORTS, activeColor, inactiveColor)
    }

    private fun styleTabButton(
        button: MaterialButton,
        active: Boolean,
        activeColor: Int,
        inactiveColor: Int
    ) {
        val color = if (active) activeColor else inactiveColor
        button.setTextColor(color)
        button.iconTint = ColorStateList.valueOf(color)
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(this) { accounts ->
            val me = accounts.find { it.id == currentUserId }
            if (me != null) {
                binding.toolbar.subtitle = me.fullName
            }
        }

        viewModel.notice.observe(this) { message ->
            message?.let {
                toast(it)
                viewModel.clearNotice()
            }
        }
    }

    companion object {
        private const val KEY_SELECTED_TAB = "KEY_SELECTED_TAB"
        private const val TAB_ACCOUNTS = "ACCOUNTS"
        private const val TAB_SKILLS = "SKILLS"
        private const val TAB_REPORTS = "REPORTS"
    }
}
