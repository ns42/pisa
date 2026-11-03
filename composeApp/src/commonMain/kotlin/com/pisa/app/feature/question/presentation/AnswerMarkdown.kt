package com.pisa.app.feature.question.presentation

import com.mohamedrejeb.richeditor.model.RichTextState

/**
 * Answers are stored as Markdown (bold, italic, bullet and numbered lists) and edited WYSIWYG with
 * [RichTextState]. Loading and re-exporting can change insignificant details (e.g. `_x_` → `*x*`),
 * so saved and edited answers are compared in this normalized form.
 */
fun normalizeAnswerMarkdown(markdown: String): String = RichTextState().setMarkdown(markdown).toMarkdown()
