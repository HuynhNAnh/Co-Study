package com.ute.co_study.ui.learner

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
import com.ute.co_study.databinding.ActivityLearnerBinding
import com.ute.co_study.repository.CoStudyRepository
import com.ute.co_study.ui.auth.AuthIntentKeys
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toast
import com.ute.co_study.viewmodel.CoStudyViewModel
import com.ute.co_study.viewmodel.CoStudyViewModelFactory

class LearnerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLearnerBinding

    private val currentUserId: Long by lazy {
        intent.getLongExtra(AuthIntentKeys.EXTRA_USER_ID, 0L)
    }
    private val database by lazy { CoStudyDatabase.getDatabase(this) }
    private val repository by lazy { CoStudyRepository(database.coStudyDao()) }
    private val viewModel: CoStudyViewModel by viewModels {
        CoStudyViewModelFactory(repository)
    }

    private var selectedTab: String = TAB_PARTNERS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (currentUserId <= 0L) {
            startActivity(AuthIntentKeys.createLogoutIntent(this))
            finish()
            return
        }

        binding = ActivityLearnerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.setCurrentUserId(currentUserId)
        selectedTab = savedInstanceState?.getString(KEY_SELECTED_TAB) ?: TAB_PARTNERS

        setupListeners()
        observeViewModel()
        updateTabHighlight()

        // Chỉ nạp Fragment khởi đầu 1 lần khi savedInstanceState == null (Bài 7)
        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                replace(R.id.fragmentContainer, PartnerListFragment())
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SELECTED_TAB, selectedTab)
    }

    private fun setupListeners() {
        with(binding) {
            btnTabPartners.setOnClickListener { switchTab(TAB_PARTNERS, PartnerListFragment()) }
            btnTabSessions.setOnClickListener { switchTab(TAB_SESSIONS, SessionListFragment()) }
            btnTabProfile.setOnClickListener { switchTab(TAB_PROFILE, LearnerProfileFragment()) }

            btnLogout.setOnClickListener {
                showConfirmDialog(
                    title = getString(R.string.confirm_logout_title),
                    message = getString(R.string.confirm_logout_message)
                ) {
                    startActivity(AuthIntentKeys.createLogoutIntent(this@LearnerActivity))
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
        val activeColor = ContextCompat.getColor(this, R.color.primary_green)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_secondary)
        styleTabButton(binding.btnTabPartners, selectedTab == TAB_PARTNERS, activeColor, inactiveColor)
        styleTabButton(binding.btnTabSessions, selectedTab == TAB_SESSIONS, activeColor, inactiveColor)
        styleTabButton(binding.btnTabProfile, selectedTab == TAB_PROFILE, activeColor, inactiveColor)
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
                if (me.blocked) {
                    toast(getString(R.string.err_account_blocked))
                    startActivity(AuthIntentKeys.createLogoutIntent(this))
                    finish()
                }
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
        private const val TAB_PARTNERS = "PARTNERS"
        private const val TAB_SESSIONS = "SESSIONS"
        private const val TAB_PROFILE = "PROFILE"
    }
}
