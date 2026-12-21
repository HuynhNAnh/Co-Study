package com.ute.co_study.ui.auth

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.ute.co_study.CoStudyApplication
import com.ute.co_study.R
import com.ute.co_study.data.remote.SyncState
import com.ute.co_study.data.remote.SyncStatus
import com.ute.co_study.databinding.ActivityLoginBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Role
import com.ute.co_study.ui.admin.AdminActivity
import com.ute.co_study.ui.learner.LearnerActivity
import com.ute.co_study.ui.moderator.ModeratorActivity
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.viewmodel.CoStudyViewModel
import com.ute.co_study.viewmodel.CoStudyViewModelFactory

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    private val repository by lazy { (application as CoStudyApplication).repository }
    private val viewModel: CoStudyViewModel by viewModels {
        CoStudyViewModelFactory(repository)
    }

    // Activity Result API (Bài 3): Mở màn hình Đăng ký và đón email trả về
    private val registerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = result.data?.getStringExtra(AuthIntentKeys.EXTRA_REGISTERED_EMAIL).orEmpty()
            if (email.isNotEmpty()) {
                binding.edtEmail.setText(email)
                binding.edtPassword.text?.clear()
                binding.tilEmail.error = null
                binding.tilPassword.error = null
                binding.edtPassword.requestFocus()
                toast(getString(R.string.msg_register_returned, email))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.ensureSampleCatalogData()
        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        with(binding) {
            // Chọn nhanh tài khoản mẫu để kiểm thử phân quyền 3 giao diện
            rgDemoAccount.setOnCheckedChangeListener { _, checkedId ->
                val demoEmail = when (checkedId) {
                    R.id.rbLearnerAnh -> "anh@costudy.local"
                    R.id.rbLearnerBinh -> "binh@costudy.local"
                    R.id.rbModerator -> "mod@costudy.local"
                    R.id.rbAdmin -> "admin@costudy.local"
                    else -> null
                }
                demoEmail?.let { email ->
                    edtEmail.setText(email)
                    edtPassword.setText("123456")
                    tilEmail.error = null
                    tilPassword.error = null
                }
            }

            btnLogin.setOnClickListener {
                performLogin()
            }

            btnGoRegister.setOnClickListener {
                val intent = Intent(this@LoginActivity, RegisterActivity::class.java)
                registerLauncher.launch(intent)
            }

            tvSyncStatus.setOnClickListener {
                if (viewModel.isRemoteEnabled) {
                    viewModel.syncNow()
                }
            }
        }
    }

    private fun performLogin() {
        val email = binding.edtEmail.trimmedText()
        val password = binding.edtPassword.text?.toString().orEmpty()

        binding.tilEmail.error = null
        binding.tilPassword.error = null

        if (email.isBlank()) {
            binding.tilEmail.error = getString(R.string.err_email_empty)
            binding.edtEmail.requestFocus()
            return
        }
        if (!email.contains("@")) {
            binding.tilEmail.error = getString(R.string.err_email_invalid)
            binding.edtEmail.requestFocus()
            return
        }
        if (password.isBlank()) {
            binding.tilPassword.error = getString(R.string.err_password_empty)
            binding.edtPassword.requestFocus()
            return
        }

        binding.btnLogin.isEnabled = false
        viewModel.login(email, password)
    }

    private fun observeViewModel() {
        viewModel.loggedInAccount.observe(this) { account ->
            account?.let {
                viewModel.clearLoginResult()
                routeByRole(it)
            }
        }

        viewModel.syncState.observe(this) { state ->
            renderSyncStatus(state)
        }

        viewModel.notice.observe(this) { message ->
            message?.let {
                binding.btnLogin.isEnabled = true
                toast(it)
                viewModel.clearNotice()
            }
        }
    }

    private fun renderSyncStatus(state: SyncState) {
        val (textRes, fgRes, bgRes) = when (state.status) {
            SyncStatus.OFFLINE_LOCAL -> Triple(
                R.string.sync_status_local,
                R.color.text_secondary,
                R.color.surface_muted
            )
            SyncStatus.SYNCING -> Triple(
                R.string.sync_status_syncing,
                R.color.status_warning,
                R.color.status_warning_bg
            )
            SyncStatus.CONNECTED -> Triple(
                if (state.realtimeConnected) R.string.sync_status_realtime else R.string.sync_status_connected,
                R.color.status_success,
                R.color.status_success_bg
            )
            SyncStatus.ERROR -> Triple(
                R.string.sync_status_error,
                R.color.status_danger,
                R.color.status_danger_bg
            )
        }
        binding.tvSyncStatus.text = getString(textRes)
        binding.tvSyncStatus.setTextColor(ContextCompat.getColor(this, fgRes))
        binding.tvSyncStatus.background?.mutate()?.setTint(ContextCompat.getColor(this, bgRes))
    }

    // Explicit Intent (Bài 3): Điều hướng vào đúng giao diện theo vai trò tài khoản
    private fun routeByRole(account: Account) {
        val destinationClass = when (account.role) {
            Role.ADMIN -> AdminActivity::class.java
            Role.MODERATOR -> ModeratorActivity::class.java
            else -> LearnerActivity::class.java
        }
        val intent = Intent(this, destinationClass).apply {
            putExtra(AuthIntentKeys.EXTRA_USER_ID, account.id)
            putExtra(AuthIntentKeys.EXTRA_ACCOUNT_LOCKED, account.blocked)
        }
        startActivity(intent)
        finish()
    }
}
