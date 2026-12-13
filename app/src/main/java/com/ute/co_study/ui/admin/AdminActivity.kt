package com.ute.co_study.ui.admin

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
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
import com.ute.co_study.ui.moderator.ReportDetailFragment
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.visibleIf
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

    private var selectedTab: String = TAB_HOME
    private var adminFullName: String = ""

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
        viewModel.ensureSampleCatalogData()
        selectedTab = savedInstanceState?.getString(KEY_SELECTED_TAB) ?: TAB_HOME

        setupListeners()
        observeViewModel()
        updateTabHighlight()

        supportFragmentManager.addOnBackStackChangedListener {
            syncTopAndBottomChrome()
        }

        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                replace(R.id.fragmentContainer, AdminHomeFragment())
            }
        }
        syncTopAndBottomChrome()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SELECTED_TAB, selectedTab)
    }

    fun openHomeTab() = switchTab(TAB_HOME, AdminHomeFragment())

    fun openAccountsTab() = switchTab(TAB_ACCOUNTS, AdminAccountsFragment())

    fun openSkillsTab() = switchTab(TAB_SKILLS, AdminSkillsFragment())

    fun openReportsTab() = switchTab(TAB_REPORTS, ModerationListFragment())

    fun openProfileTab() = switchTab(TAB_PROFILE, AdminProfileFragment())

    fun openAccountDetail(accountId: Long) {
        supportFragmentManager.setFragmentResult(
            AdminAccountDetailFragment.RESULT_KEY_ACCOUNT,
            bundleOf(AdminAccountDetailFragment.KEY_ACCOUNT_ID to accountId)
        )
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragmentContainer, AdminAccountDetailFragment())
            addToBackStack(null)
        }
    }

    fun openReportDetail(reportId: Long) {
        supportFragmentManager.setFragmentResult(
            ReportDetailFragment.RESULT_KEY_REPORT,
            bundleOf(ReportDetailFragment.KEY_REPORT_ID to reportId)
        )
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragmentContainer, ReportDetailFragment())
            addToBackStack(null)
        }
    }

    fun openSystemConfig() {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragmentContainer, AdminConfigFragment())
            addToBackStack(null)
        }
    }

    fun openAuditJournal() {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragmentContainer, AdminJournalFragment())
            addToBackStack(null)
        }
    }

    fun updateSubScreenHeader(title: String, subtitle: String = "") {
        if (supportFragmentManager.backStackEntryCount > 0) {
            binding.tvTopTitle.text = title
            binding.tvTopTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
            binding.tvTopSubtitle.text = subtitle
            binding.tvTopSubtitle.visibleIf(subtitle.isNotBlank())
        }
    }

    fun requestLogout() {
        showConfirmDialog(
            title = getString(R.string.confirm_logout_title),
            message = getString(R.string.confirm_logout_message)
        ) {
            startActivity(AuthIntentKeys.createLogoutIntent(this@AdminActivity))
            finish()
        }
    }

    private fun setupListeners() {
        with(binding) {
            btnTabHome.setOnClickListener { openHomeTab() }
            btnTabAccounts.setOnClickListener { openAccountsTab() }
            btnTabSkills.setOnClickListener { openSkillsTab() }
            btnTabReports.setOnClickListener { openReportsTab() }
            btnTabProfile.setOnClickListener { openProfileTab() }

            btnBackNav.setOnClickListener {
                supportFragmentManager.popBackStack()
            }

            btnLogout.setOnClickListener {
                requestLogout()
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
        syncTopAndBottomChrome()
    }

    private fun syncTopAndBottomChrome() {
        val isSubScreen = supportFragmentManager.backStackEntryCount > 0
        val hideTopBarForProfile = !isSubScreen && selectedTab == TAB_PROFILE
        with(binding) {
            layoutTopBar.visibleIf(!hideTopBarForProfile)
            topDivider.visibleIf(!hideTopBarForProfile)
            btnBackNav.visibleIf(isSubScreen)
            imgBrandLogo.visibleIf(!isSubScreen)
            btnLogout.visibleIf(!isSubScreen)
            layoutBottomTabs.visibleIf(!isSubScreen)
            bottomDivider.visibleIf(!isSubScreen)
            if (!isSubScreen) {
                tvTopTitle.text = getString(R.string.toolbar_admin)
                tvTopTitle.setTextColor(ContextCompat.getColor(this@AdminActivity, R.color.primary_green))
                tvTopSubtitle.text = adminFullName
                tvTopSubtitle.visibleIf(adminFullName.isNotBlank())
            }
        }
    }

    private fun updateTabHighlight() {
        val activeBg = ContextCompat.getColor(this, R.color.primary_green)
        val activeFg = ContextCompat.getColor(this, R.color.white)
        val inactiveFg = ContextCompat.getColor(this, R.color.text_secondary)
        styleTabButton(binding.btnTabHome, selectedTab == TAB_HOME, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabAccounts, selectedTab == TAB_ACCOUNTS, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabSkills, selectedTab == TAB_SKILLS, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabReports, selectedTab == TAB_REPORTS, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabProfile, selectedTab == TAB_PROFILE, activeBg, activeFg, inactiveFg)
    }

    private fun styleTabButton(
        button: MaterialButton,
        active: Boolean,
        activeBg: Int,
        activeFg: Int,
        inactiveFg: Int
    ) {
        val fgColor = if (active) activeFg else inactiveFg
        button.setTextColor(fgColor)
        button.iconTint = ColorStateList.valueOf(fgColor)
        button.backgroundTintList = ColorStateList.valueOf(if (active) activeBg else Color.TRANSPARENT)
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(this) { accounts ->
            val me = accounts.find { it.id == currentUserId }
            if (me != null) {
                adminFullName = me.fullName
                if (supportFragmentManager.backStackEntryCount == 0) {
                    binding.tvTopSubtitle.text = me.fullName
                    binding.tvTopSubtitle.visibleIf(me.fullName.isNotBlank())
                }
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
        private const val TAB_HOME = "HOME"
        private const val TAB_ACCOUNTS = "ACCOUNTS"
        private const val TAB_SKILLS = "SKILLS"
        private const val TAB_REPORTS = "REPORTS"
        private const val TAB_PROFILE = "PROFILE"
    }
}
