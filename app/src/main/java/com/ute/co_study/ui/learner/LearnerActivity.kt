package com.ute.co_study.ui.learner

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
import com.ute.co_study.CoStudyApplication
import com.ute.co_study.R
import com.ute.co_study.databinding.ActivityLearnerBinding
import com.ute.co_study.model.Role
import com.ute.co_study.ui.auth.AuthIntentKeys
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel
import com.ute.co_study.viewmodel.CoStudyViewModelFactory

class LearnerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLearnerBinding

    private val currentUserId: Long by lazy {
        intent.getLongExtra(AuthIntentKeys.EXTRA_USER_ID, 0L)
    }
    private val repository by lazy { (application as CoStudyApplication).repository }
    private val viewModel: CoStudyViewModel by viewModels {
        CoStudyViewModelFactory(repository)
    }

    private var selectedTab: String = TAB_HOME
    private var learnerFullName: String = ""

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
        viewModel.ensureSampleCatalogData()
        selectedTab = savedInstanceState?.getString(KEY_SELECTED_TAB) ?: TAB_HOME

        setupListeners()
        observeViewModel()
        updateTabHighlight()

        supportFragmentManager.addOnBackStackChangedListener {
            syncTopAndBottomChrome()
        }

        // Chỉ nạp Fragment khởi đầu 1 lần khi savedInstanceState == null (Bài 7)
        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                replace(R.id.fragmentContainer, LearnerHomeFragment())
            }
        }
        syncTopAndBottomChrome()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SELECTED_TAB, selectedTab)
    }

    fun openHomeTab() = switchTab(TAB_HOME, LearnerHomeFragment())

    fun openPartnersTab() = switchTab(TAB_PARTNERS, PartnerListFragment())

    fun openMessagesTab() = switchTab(TAB_MESSAGES, ChatListFragment())

    fun openSessionsTab() = switchTab(TAB_SESSIONS, SessionListFragment())

    fun openProfileTab() = switchTab(TAB_PROFILE, LearnerProfileFragment())

    fun openPartnerDetail(partnerId: Long) {
        supportFragmentManager.setFragmentResult(
            PartnerDetailFragment.RESULT_KEY_PARTNER,
            bundleOf(PartnerDetailFragment.KEY_PARTNER_ID to partnerId)
        )
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragmentContainer, PartnerDetailFragment())
            addToBackStack(null)
        }
    }

    fun openChatWithPartner(partnerId: Long) {
        supportFragmentManager.setFragmentResult(
            ChatFragment.RESULT_KEY_CHAT,
            bundleOf(ChatFragment.KEY_PARTNER_ID to partnerId)
        )
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragmentContainer, ChatFragment())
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

    fun setSubScreenAction(
        label: String,
        iconRes: Int,
        contentDescription: String = label,
        onClick: () -> Unit
    ) {
        if (supportFragmentManager.backStackEntryCount > 0) {
            with(binding.btnTopAction) {
                text = label
                this.contentDescription = contentDescription
                setIconResource(iconRes)
                setOnClickListener { onClick() }
                visibleIf(true)
            }
        }
    }

    fun clearSubScreenAction() {
        with(binding.btnTopAction) {
            setOnClickListener(null)
            visibleIf(false)
        }
    }

    fun requestLogout() {
        showConfirmDialog(
            title = getString(R.string.confirm_logout_title),
            message = getString(R.string.confirm_logout_message)
        ) {
            startActivity(AuthIntentKeys.createLogoutIntent(this@LearnerActivity))
            finish()
        }
    }

    private fun setupListeners() {
        with(binding) {
            btnTabHome.setOnClickListener { openHomeTab() }
            btnTabPartners.setOnClickListener { openPartnersTab() }
            btnTabMessages.setOnClickListener { openMessagesTab() }
            btnTabSessions.setOnClickListener { openSessionsTab() }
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
                clearSubScreenAction()
                tvTopTitle.text = getString(R.string.toolbar_learner)
                tvTopTitle.setTextColor(ContextCompat.getColor(this@LearnerActivity, R.color.primary_green))
                tvTopSubtitle.text = learnerFullName
                tvTopSubtitle.visibleIf(learnerFullName.isNotBlank())
            }
        }
    }

    private fun updateTabHighlight() {
        val activeBg = ContextCompat.getColor(this, R.color.primary_green)
        val activeFg = ContextCompat.getColor(this, R.color.white)
        val inactiveFg = ContextCompat.getColor(this, R.color.text_secondary)
        styleTabButton(binding.btnTabHome, selectedTab == TAB_HOME, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabPartners, selectedTab == TAB_PARTNERS, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabMessages, selectedTab == TAB_MESSAGES, activeBg, activeFg, inactiveFg)
        styleTabButton(binding.btnTabSessions, selectedTab == TAB_SESSIONS, activeBg, activeFg, inactiveFg)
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
                learnerFullName = me.fullName
                if (supportFragmentManager.backStackEntryCount == 0) {
                    binding.tvTopSubtitle.text = me.fullName
                    binding.tvTopSubtitle.visibleIf(me.fullName.isNotBlank())
                }
                if (me.blocked) {
                    toast(getString(R.string.err_account_blocked))
                    startActivity(AuthIntentKeys.createLogoutIntent(this))
                    finish()
                } else if (me.role != Role.LEARNER) {
                    toast(getString(R.string.err_role_changed))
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
        private const val TAB_PARTNERS = "PARTNERS"
        private const val TAB_MESSAGES = "MESSAGES"
        private const val TAB_SESSIONS = "SESSIONS"
        private const val TAB_PROFILE = "PROFILE"
    }
}
