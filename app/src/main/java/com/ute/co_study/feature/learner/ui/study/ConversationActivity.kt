package com.ute.co_study.feature.learner.ui.study

import android.graphics.Rect
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.doOnLayout
import com.ute.co_study.R

class ConversationActivity : StudyActivity(R.layout.activity_conversation) {
    override val refreshOnReturn = true

    override fun render() {
        val conversation = conversation()
        findViewById<TextView>(R.id.workflow_title).text = conversation.title
        status(conversation.subtitle)
        findViewById<ImageButton>(R.id.conversation_call).setOnClickListener {
            showCall(R.string.conversation_call, conversation.title)
        }
        findViewById<ImageButton>(R.id.conversation_video_call).setOnClickListener {
            showCall(R.string.conversation_video_call, conversation.title)
        }

        val history = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(history)
        label(getString(R.string.conversation_demo), history)
        study.messages(conversation).forEach { bubble(it.text, it.sentByLearner, history) }
        study.sessions().filter { it.partner == conversation.title }.asReversed().forEach { item ->
            row(item.subject, "${item.status.label} · ${item.slot.display}") { openDetails(item) }
        }
        if (!conversation.isGroup) {
            button("Đề xuất lịch học", parent = body) {
                open(ProposeStudyActivity::class.java, conversation.arguments())
            }
        }
        val composer = layoutInflater.inflate(R.layout.view_conversation_composer, actions, false)
        actions.addView(composer)
        val editor = input(
            label = getString(R.string.conversation_message),
            hint = getString(R.string.conversation_message_hint),
            multiline = true,
            parent = composer.findViewById(R.id.conversation_message_field)
        )

        fun appendMessage(text: String) {
            study.send(conversation, text)
            val sentBubble = bubble(text, outgoing = true, parent = history)
            sentBubble.doOnLayout { bubble ->
                bubble.post {
                    bubble.requestRectangleOnScreen(Rect(0, 0, bubble.width, bubble.height))
                }
            }
        }

        composer.findViewById<ImageButton>(R.id.conversation_send).setOnClickListener {
            val text = required(editor) ?: return@setOnClickListener
            appendMessage(text)
            editor.text.clear()
        }
        composer.findViewById<ImageButton>(R.id.conversation_attach).setOnClickListener {
            val sample = getString(R.string.conversation_sample_file)
            AlertDialog.Builder(this)
                .setTitle(R.string.conversation_attach)
                .setMessage(getString(R.string.conversation_attach_demo, sample))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.conversation_send_file) { _, _ ->
                    appendMessage(getString(R.string.conversation_file_message, sample))
                }
                .show()
        }
    }

    private fun showCall(@StringRes title: Int, recipient: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(getString(R.string.conversation_call_demo, recipient))
            .setPositiveButton(R.string.conversation_end_call, null)
            .show()
    }
}
