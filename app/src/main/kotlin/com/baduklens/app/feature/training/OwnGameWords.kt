package com.baduklens.app.feature.training

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.baduklens.app.R
import com.baduklens.app.feature.lesson.StepUi
import com.baduklens.app.ui.text.Formats

/**
 * The words of an exercise from the learner's own game. Its question and the sentence about the
 * answer are not in the course's files: they are made here, in the app's language, from what is
 * known about the mistake ([own]). Any other exercise ([own] is `null`) has its words already.
 */
@Composable
internal fun ownGameWords(exercise: StepUi, own: OwnGameNote?): StepUi {
    if (own == null) return exercise
    val points = Formats.points(own.lost)
    val question = stringResource(if (own.passed) R.string.training_own_ask_pass else R.string.training_own_ask, own.moveNumber, points)
    val right = stringResource(R.string.training_own_right)
    val wrong = stringResource(R.string.training_own_wrong)
    return exercise.copy(
        text = question,
        feedback = exercise.feedback?.let { it.copy(text = if (it.isRight) right else wrong) },
    )
}
