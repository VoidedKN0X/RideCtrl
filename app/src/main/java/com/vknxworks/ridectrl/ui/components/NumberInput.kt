package com.vknxworks.ridectrl.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vknxworks.ridectrl.R
import com.vknxworks.ridectrl.ui.theme.CtrlColors
import com.vknxworks.ridectrl.ui.theme.CtrlShapes
import com.vknxworks.ridectrl.ui.theme.CtrlType

/** What is wrong with the text in a number field. An empty field is fine: whether it may be empty is up to the form. */
enum class NumberProblem { NONE, NOT_WHOLE, NOT_A_NUMBER }

/**
 * Looks at a number as it was typed. Nothing is left out of it: with the point left out, 1.5 became 15.
 * [reads] is the app's own way to read a number, so a field is marked exactly when the app couldn't read it.
 */
fun numberProblem(text: String, decimals: Boolean, reads: (String) -> Boolean): NumberProblem {
    val t = text.trim()
    return when {
        t.isEmpty() -> NumberProblem.NONE
        // Also words the reading itself would take, such as "1e5" or "NaN".
        t.none { it.isDigit() } || !t.all { it.isDigit() || it == ',' || it == '.' || it == '-' } -> NumberProblem.NOT_A_NUMBER
        !decimals && '-' in t -> NumberProblem.NOT_A_NUMBER
        !decimals && !t.all { it.isDigit() } -> NumberProblem.NOT_WHOLE
        !reads(t) -> NumberProblem.NOT_A_NUMBER
        else -> NumberProblem.NONE
    }
}

/** The number fields of one form. While one of them is marked, [ok] is false and Save waits. */
class NumberCheck {
    private val marked = mutableStateMapOf<Any, Boolean>()
    val ok: Boolean get() = marked.isEmpty()

    fun mark(field: Any, wrong: Boolean) {
        if (wrong) marked[field] = true else marked.remove(field)
    }
}

val LocalNumberCheck = staticCompositionLocalOf<NumberCheck?> { null }

/** Every [NumberInput] in [content] reports to [check]. The form's Save needs [NumberCheck.ok] as well. */
@Composable
fun NumberChecked(check: NumberCheck, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNumberCheck provides check, content = content)
}

/** A number field. It keeps what is typed; what isn't a number, or not a whole one with [decimals] off, is marked. */
@Composable
fun NumberInput(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    decimals: Boolean = true,
    placeholder: String? = null,
) {
    val problem = numberProblem(value, decimals, ::readsNumber)
    val check = LocalNumberCheck.current
    val field = remember { Any() }
    DisposableEffect(check, problem) {
        check?.mark(field, problem != NumberProblem.NONE)
        // A field that leaves the form doesn't keep Save waiting.
        onDispose { check?.mark(field, false) }
    }
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 14) onChange(it) },
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        trailingIcon = suffix?.let { { Text(it, style = CtrlType.Data, color = CtrlColors.Muted, modifier = Modifier.padding(end = 12.dp)) } },
        isError = problem != NumberProblem.NONE,
        supportingText = when (problem) {
            NumberProblem.NONE -> null
            NumberProblem.NOT_WHOLE -> ({ Text(stringResource(R.string.number_not_whole)) })
            NumberProblem.NOT_A_NUMBER -> ({ Text(stringResource(R.string.number_not_a_number)) })
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number),
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = CtrlShapes.Field,
        colors = ctrlFieldColors(),
        modifier = modifier.fillMaxWidth(),
    )
}
