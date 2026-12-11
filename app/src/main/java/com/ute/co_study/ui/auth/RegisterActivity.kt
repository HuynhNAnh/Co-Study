package com.ute.co_study.ui.auth

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.ute.co_study.R
import com.ute.co_study.data.CoStudyDatabase
import com.ute.co_study.databinding.ActivityRegisterBinding
import com.ute.co_study.repository.CoStudyRepository
import com.ute.co_study.utils.toast
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.viewmodel.CoStudyViewModel
import com.ute.co_study.viewmodel.CoStudyViewModelFactory

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    private val database by lazy { CoStudyDatabase.getDatabase(this) }
    private val repository by lazy { CoStudyRepository(database.coStudyDao()) }
    private val viewModel: CoStudyViewModel by viewModels {
        CoStudyViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        with(binding) {
            toolbar.setNavigationOnClickListener { finish() }

            // CheckBox bật/tắt nút Đăng ký (Bài 4)
            cbTerms.setOnCheckedChangeListener { _, isChecked ->
                btnRegister.isEnabled = isChecked
            }

            btnRegister.setOnClickListener {
                performRegister()
            }
        }
    }

    private fun performRegister() {
        val fullName = binding.edtFullName.trimmedText()
        val email = binding.edtEmail.trimmedText()
        val password = binding.edtPassword.text?.toString().orEmpty()

        binding.tilFullName.error = null
        binding.tilEmail.error = null
        binding.tilPassword.error = null

        if (fullName.isBlank()) {
            binding.tilFullName.error = getString(R.string.err_name_empty)
            binding.edtFullName.requestFocus()
            return
        }
        if (email.isBlank() || !email.contains("@")) {
            binding.tilEmail.error = getString(R.string.err_email_invalid)
            binding.edtEmail.requestFocus()
            return
        }
        if (password.length < 6) {
            binding.tilPassword.error = getString(R.string.err_password_short)
            binding.edtPassword.requestFocus()
            return
        }

        binding.btnRegister.isEnabled = false
        viewModel.registerLearner(fullName, email, password)
    }

    private fun observeViewModel() {
        viewModel.registeredEmail.observe(this) { email ->
            email?.let {
                toast(getString(R.string.msg_register_success))
                val resultIntent = Intent().putExtra(AuthIntentKeys.EXTRA_REGISTERED_EMAIL, it)
                setResult(Activity.RESULT_OK, resultIntent)
                finish()
            }
        }

        viewModel.notice.observe(this) { message ->
            message?.let {
                binding.btnRegister.isEnabled = binding.cbTerms.isChecked
                toast(it)
                viewModel.clearNotice()
            }
        }
    }
}
