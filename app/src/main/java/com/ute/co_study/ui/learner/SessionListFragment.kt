package com.ute.co_study.ui.learner

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.ute.co_study.R
import com.ute.co_study.databinding.FragmentSessionListBinding
import com.ute.co_study.model.Account
import com.ute.co_study.model.Review
import com.ute.co_study.model.SessionStatus
import com.ute.co_study.model.StudySession
import com.ute.co_study.ui.adapter.SessionCardItem
import com.ute.co_study.ui.adapter.SessionListAdapter
import com.ute.co_study.utils.formatDateTime
import com.ute.co_study.utils.showConfirmDialog
import com.ute.co_study.utils.toStatusLabel
import com.ute.co_study.utils.visibleIf
import com.ute.co_study.viewmodel.CoStudyViewModel

class SessionListFragment : Fragment() {

    private var _binding: FragmentSessionListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CoStudyViewModel by activityViewModels()
    private lateinit var sessionAdapter: SessionListAdapter

    private var cachedAccounts: List<Account> = emptyList()
    private var cachedSessions: List<StudySession> = emptyList()
    private var cachedReviews: List<Review> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSessionListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        sessionAdapter = SessionListAdapter(
            onAccept = { sessionId ->
                viewModel.updateSessionStatus(sessionId, "accept")
            },
            onCancel = { sessionId ->
                requireContext().showConfirmDialog(
                    title = getString(R.string.btn_cancel_session),
                    message = getString(R.string.confirm_cancel_session)
                ) {
                    viewModel.updateSessionStatus(sessionId, "cancel")
                }
            },
            onComplete = { sessionId ->
                viewModel.updateSessionStatus(sessionId, "complete")
            },
            onReview = { sessionId ->
                ReviewSessionDialogFragment.newInstance(sessionId)
                    .show(childFragmentManager, "REVIEW_SESSION")
            }
        )
        binding.rvSessions.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = sessionAdapter
        }
    }

    private fun observeViewModel() {
        viewModel.allAccounts.observe(viewLifecycleOwner) { accounts ->
            cachedAccounts = accounts
            renderSessions()
        }
        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            cachedSessions = sessions
            renderSessions()
        }
        viewModel.allReviews.observe(viewLifecycleOwner) { reviews ->
            cachedReviews = reviews
            renderSessions()
        }
    }

    private fun renderSessions() {
        val myId = viewModel.currentUserId.value ?: return
        val mySessions = cachedSessions.filter { it.ownerId == myId || it.partnerId == myId }

        val items = mySessions.map { session ->
            val peerId = if (session.ownerId == myId) session.partnerId else session.ownerId
            val peerName = cachedAccounts.find { it.id == peerId }?.fullName ?: "Bạn học"
            val sessionReviews = cachedReviews.filter { it.sessionId == session.id }
            val alreadyReviewed = sessionReviews.any { it.authorId == myId }

            val reviewsText = sessionReviews.joinToString("\n") { review ->
                val author = cachedAccounts.find { it.id == review.authorId }?.fullName ?: "Học viên"
                "$author (${review.stars}/5★): ${review.comment}"
            }

            SessionCardItem(
                sessionId = session.id,
                subject = session.subject,
                meta = "${formatDateTime(session.startAt)} · ${session.minutes} phút\n" +
                    "Địa điểm: ${session.place} · Bạn học: $peerName",
                statusLabel = "Trạng thái: ${session.status.toStatusLabel()}",
                reviewsSummary = reviewsText,
                canAccept = session.status == SessionStatus.PENDING && session.partnerId == myId,
                canCancel = session.status == SessionStatus.PENDING || session.status == SessionStatus.CONFIRMED,
                canComplete = session.status == SessionStatus.CONFIRMED,
                canReview = session.status == SessionStatus.COMPLETED && !alreadyReviewed
            )
        }

        sessionAdapter.submitList(items)
        binding.layoutEmpty.visibleIf(items.isEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvSessions.adapter = null
        _binding = null
    }
}
