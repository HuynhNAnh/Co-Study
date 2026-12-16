package com.ute.co_study.ui.moderator

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commit
import com.google.android.material.button.MaterialButton
import com.ute.co_study.CoStudyApplication
import com.ute.co_study.R
import com.ute.co_study.databinding.ActivityModeratorBinding
import com.ute.co_study.model.Role
import com.ute.co_study.ui.auth.AuthIntentKeys
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import com.ute.co_study.viewmodel.CoStudyViewModelFactory

class ModeratorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityModeratorBinding

    private val currentUserId: Long by lazy {
        intent.getLongExtra(AuthIntentKeys.EXTRA_USER_ID, 0L)
    }
    private val repository by lazy { (application as CoStudyApplication).repository }
    private val viewModel: CoStudyViewModel by viewModels {
        CoStudyViewModelFactory(repository)
    }

    private var selectedTab: String = TAB_HOME
    private var userFullName: String = ""
    private var unreadNotificationCount: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (currentUserId <= 0L) {
            startActivity(AuthIntentKeys.createLogoutIntent(this))
            finish()
            return
        }

        binding = ActivityModeratorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.setCurrentUserId(currentUserId)
        viewModel.ensureModeratorDemoData()
        selectedTab = savedInstanceState?.getString(KEY_SELECTED_TAB) ?: TAB_HOME

        binding.tvTopUnreadBadge.background?.mutate()?.setTint(
            ContextCompat.getColor(this, R.color.role_moderator_light)
        )

        setupListeners()
        observeViewModel()
        updateTabHighlight()

        supportFragmentManager.addOnBackStackChangedListener {
            syncTopAndBottomChrome()
        }

        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                replace(R.id.fragmentContainer, ModeratorHomeFragment())
            }
        }
        syncTopAndBottomChrome()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SELECTED_TAB, selectedTab)
    }

    fun openHomeTab() = switchTab(TAB_HOME, ModeratorHomeFragment())

    fun openReportsTab(initialFilterId: Int = 0) {
        val forceReplace = initialFilterId != 0
        switchTab(TAB_REPORTS, ModerationListFragment.newInstance(initialFilterId), forceReplace)
    }

    fun openProofsTab() = switchTab(TAB_PROOFS, ModeratorSkillProofListFragment())

    fun openAlertsTab() = switchTab(TAB_ALERTS, ModeratorNotificationsFragment())

    fun openProfileTab() = switchTab(TAB_PROFILE, ModeratorProfileFragment())

    fun openReportDetail(reportId: Long) {
        if (reportId <= 0L) {
            openReportsTab()
            return
        }
        supportFragmentManager.setFragmentResult(
            ReportDetailFragment.RESULT_KEY_REPORT,
            Bundle().apply { putLong(ReportDetailFragment.KEY_REPORT_ID, reportId) }
        )
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragmentContainer, ReportDetailFragment())
            addToBackStack(null)
        }
    }

    fun openSkillProofDetail(proofId: Long) {
        if (proofId <= 0L) {
            openProofsTab()
            return
        }
        supportFragmentManager.setFragmentResult(
            SkillProofDetailFragment.RESULT_KEY_PROOF,
            Bundle().apply { putLong(SkillProofDetailFragment.KEY_PROOF_ID, proofId) }
        )
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragmentContainer, SkillProofDetailFragment())
            addToBackStack(null)
        }
    }

    fun openProgressLookup(learnerId: Long = -1L) {
        supportFragmentManager.setFragmentResult(
            ModeratorProgressLookupFragment.RESULT_KEY_LOOKUP,
            Bundle().apply { putLong(ModeratorProgressLookupFragment.KEY_LEARNER_ID, learnerId) }
        )
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragmentContainer, ModeratorProgressLookupFragment())
            addToBackStack(null)
        }
    }

    fun updateSubScreenHeader(title: String, subtitle: String = "") {
        if (supportFragmentManager.backStackEntryCount > 0) {
            binding.tvTopTitle.text = title
            binding.tvTopTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
            val subText = subtitle.ifBlank { userFullName }
            binding.tvTopSubtitle.text = subText
            binding.tvTopSubtitle.visibleIf(subText.isNotBlank())
        }
    }

    fun requestLogout() {
        showConfirmDialog(
            title = getString(R.string.confirm_logout_title),
            message = getString(R.string.confirm_logout_message)
        ) {
            startActivity(AuthIntentKeys.createLogoutIntent(this))
            finish()
        }
    }

    private fun setupListeners() {
        with(binding) {
            btnTabModHome.setOnClickListener { openHomeTab() }
            btnTabModReports.setOnClickListener { openReportsTab() }
            btnTabModProofs.setOnClickListener { openProofsTab() }
            btnTabModAlerts.setOnClickListener { openAlertsTab() }
            btnTabModProfile.setOnClickListener { openProfileTab() }

            tvTopUnreadBadge.setOnClickListener { openAlertsTab() }

            btnBackNav.setOnClickListener {
                supportFragmentManager.popBackStack()
            }

            btnLogout.setOnClickListener {
                requestLogout()
            }
        }
    }

    private fun switchTab(tabKey: String, fragment: Fragment, forceReplace: Boolean = false) {
        // Bấm lại đúng tab hiện tại khi không có màn phụ thì giữ nguyên trạng thái đang xem
        if (!forceReplace && selectedTab == tabKey && supportFragmentManager.backStackEntryCount == 0) {
            return
        }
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
            tvTopUnreadBadge.visibleIf(!isSubScreen && !hideTopBarForProfile && unreadNotificationCount > 0)
            layoutBottomTabs.visibleIf(!isSubScreen)
            bottomDivider.visibleIf(!isSubScreen)

            if (!isSubScreen) {
                tvTopTitle.text = getString(R.string.toolbar_moderator)
                tvTopTitle.setTextColor(ContextCompat.getColor(this@ModeratorActivity, R.color.role_moderator))
                tvTopSubtitle.text = userFullName
                tvTopSubtitle.visibleIf(userFullName.isNotBlank())
            }
        }
    }

    private fun updateTabHighlight() {
        val activeBg = ContextCompat.getColor(this, R.color.role_moderator)
        val activeFg = ContextCompat.getColor(this, R.color.white)
        val inactiveFg = ContextCompat.getColor(this, R.color.text_secondary)
        styleTabButton(binding.btnTabModHome, selectedTab == TAB_HOME, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabModReports, selectedTab == TAB_REPORTS, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabModProofs, selectedTab == TAB_PROOFS, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabModAlerts, selectedTab == TAB_ALERTS, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabModProfile, selectedTab == TAB_PROFILE, activeBg, activeFg, inactiveFg)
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
                userFullName = me.fullName
                if (supportFragmentManager.backStackEntryCount == 0) {
                    binding.tvTopSubtitle.text = me.fullName
                    binding.tvTopSubtitle.visibleIf(me.fullName.isNotBlank())
                }
                if (me.blocked) {
                    toast(getString(R.string.err_account_blocked))
                    startActivity(AuthIntentKeys.createLogoutIntent(this))
                    finish()
                } else if (me.role != Role.MODERATOR) {
                    toast(getString(R.string.err_role_changed))
                    startActivity(AuthIntentKeys.createLogoutIntent(this))
                    finish()
                }
            }
        }

        viewModel.allModerationNotifications.observe(this) { notifications ->
            unreadNotificationCount = notifications.count { !it.isRead }
            binding.tvTopUnreadBadge.text = getString(R.string.mod_unread_pill, unreadNotificationCount)
            val isSubScreen = supportFragmentManager.backStackEntryCount > 0
            val hideTopBarForProfile = !isSubScreen && selectedTab == TAB_PROFILE
            binding.tvTopUnreadBadge.visibleIf(!isSubScreen && !hideTopBarForProfile && unreadNotificationCount > 0)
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
        private const val TAB_REPORTS = "REPORTS"
        private const val TAB_PROOFS = "PROOFS"
        private const val TAB_ALERTS = "ALERTS"
        private const val TAB_PROFILE = "PROFILE"
    }
}
