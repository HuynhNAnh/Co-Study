package com.ute.co_study.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentAdminSkillsBinding
import com.ute.co_study.model.Skill
import com.ute.co_study.ui.adapter.CardItem
import com.ute.co_study.ui.adapter.CardListAdapter
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.trimmedText
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class AdminSkillsFragment : Fragment() {

    private var _binding: FragmentAdminSkillsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var skillAdapter: CardListAdapter
    private var cachedSkills: List<Skill> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminSkillsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        skillAdapter = CardListAdapter(
            onItemClick = { item ->
                val skill = cachedSkills.find { it.id == item.id } ?: return@CardListAdapter
                SkillDialogFragment.newInstance(skill.id, skill.name)
                    .show(childFragmentManager, "EDIT_SKILL")
            },
            onDeleteClick = { item ->
                val skill = cachedSkills.find { it.id == item.id } ?: return@CardListAdapter
                requireContext().showConfirmDialog(
                    title = getString(R.string.action_delete),
                    message = getString(R.string.confirm_delete_skill, skill.name)
                ) {
                    viewModel.deleteSkill(skill)
                }
            }
        )

        binding.rvSkills.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = skillAdapter
        }

        binding.edtSearchSkills.doAfterTextChanged { text ->
            binding.btnClearSearchSkills.visibleIf(!text.isNullOrBlank())
            renderSkills()
        }
        binding.btnClearSearchSkills.setOnClickListener {
            binding.edtSearchSkills.text?.clear()
        }

        binding.fabAddSkill.setOnClickListener {
            SkillDialogFragment.newInstance()
                .show(childFragmentManager, "ADD_SKILL")
        }

        viewModel.allSkills.observe(viewLifecycleOwner) { skills ->
            cachedSkills = skills
            renderSkills()
        }
    }

    private fun renderSkills() {
        val query = binding.edtSearchSkills.trimmedText()
        binding.tvSkillsCount.text = getString(R.string.admin_skills_count, cachedSkills.size)

        val items = cachedSkills.filter { skill ->
            query.isEmpty() || skill.name.contains(query, ignoreCase = true)
        }.map { skill ->
            CardItem(
                id = skill.id,
                title = skill.name,
                subtitle = "Chạm để chỉnh sửa tên kỹ năng",
                badge = "",
                avatarColorRes = R.color.primary_green,
                showDelete = true
            )
        }
        skillAdapter.submitList(items)
        binding.tvEmptySkills.visibleIf(items.isEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvSkills.adapter = null
        _binding = null
    }
}
