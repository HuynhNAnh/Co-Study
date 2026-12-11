package com.ute.co_study.ui.moderator

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.commit
import com.ute.co_study.R
import com.ute.co_study.data.CoStudyDatabase
import com.ute.co_study.databinding.ActivityModeratorBinding
import com.ute.co_study.repository.CoStudyRepository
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
    private val database by lazy { CoStudyDatabase.getDatabase(this) }
    private val repository by lazy { CoStudyRepository(database.coStudyDao()) }
    private val viewModel: CoStudyViewModel by viewModels {
        CoStudyViewModelFactory(repository)
    }

    private var userFullName: String = ""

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

        binding.btnBackNav.setOnClickListener {
            supportFragmentManager.popBackStack()
        }

        binding.btnLogout.setOnClickListener {
            showConfirmDialog(
                title = getString(R.string.confirm_logout_title),
                message = getString(R.string.confirm_logout_message)
            ) {
                startActivity(AuthIntentKeys.createLogoutIntent(this))
                finish()
            }
        }

        supportFragmentManager.addOnBackStackChangedListener {
            syncTopChrome()
        }

        observeViewModel()

        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                replace(R.id.fragmentContainer, ModerationListFragment())
            }
        }
        syncTopChrome()
    }

    fun updateSubScreenHeader(title: String) {
        if (supportFragmentManager.backStackEntryCount > 0) {
            binding.tvTopTitle.text = title
            binding.tvTopTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
        }
    }

    private fun syncTopChrome() {
        val isSubScreen = supportFragmentManager.backStackEntryCount > 0
        with(binding) {
            btnBackNav.visibleIf(isSubScreen)
            imgBrandLogo.visibleIf(!isSubScreen)
            btnLogout.visibleIf(!isSubScreen)
            if (!isSubScreen) {
                tvTopTitle.text = getString(R.string.toolbar_moderator)
                tvTopTitle.setTextColor(ContextCompat.getColor(this@ModeratorActivity, R.color.role_moderator))
                tvTopSubtitle.text = userFullName
                tvTopSubtitle.visibleIf(userFullName.isNotBlank())
            }
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(this) { accounts ->
            val me = accounts.find { it.id == currentUserId }
            if (me != null) {
                userFullName = me.fullName
                binding.tvTopSubtitle.text = me.fullName
                binding.tvTopSubtitle.visibleIf(me.fullName.isNotBlank())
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
}
