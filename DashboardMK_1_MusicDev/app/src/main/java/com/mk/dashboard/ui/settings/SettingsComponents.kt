package com.mk.dashboard.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent
import java.util.Locale

@Composable
fun SectionHeader(text: String) {
    Text(
        text.uppercase(Locale.US),
        style = MaterialTheme.typography.titleMedium,
        color = LocalAccent.current.glow,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(DashColors.Panel, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) { content() }
}

@Composable
fun RowDivider() = HorizontalDivider(color = DashColors.Outline)

@Composable
private fun TitleBlock(title: String, subtitle: String?, modifier: Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = DashColors.TextPrimary)
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DashColors.TextSecondary)
        }
    }
}

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TitleBlock(title, subtitle, Modifier.weight(1f))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = LocalAccent.current.base)
        )
    }
}

@Composable
fun InfoRow(title: String, value: String, subtitle: String?) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TitleBlock(title, subtitle, Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleMedium, color = DashColors.TextPrimary)
    }
}

/**
 * Text field that commits only on Done / focus loss, and only when valid.
 * Invalid input is flagged and reverts to the saved value instead of being stored.
 */
@Composable
fun CommitTextRow(
    title: String,
    subtitle: String?,
    current: String,
    suffix: String?,
    keyboardType: KeyboardType,
    validate: (String) -> Boolean,
    onCommit: (String) -> Unit,
    fieldWidth: Dp = 120.dp,
) {
    var text by remember(current) { mutableStateOf(current) }
    val valid = validate(text)
    val focus = LocalFocusManager.current
    fun commit() {
        if (valid) {
            if (text != current) onCommit(text)
        } else {
            text = current
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TitleBlock(title, subtitle, Modifier.weight(1f))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            isError = !valid,
            suffix = suffix?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commit(); focus.clearFocus() }),
            modifier = Modifier.width(fieldWidth).onFocusChanged { if (!it.isFocused) commit() },
        )
    }
}

@Composable
fun NumberRow(
    title: String,
    subtitle: String?,
    value: Double,
    unit: String?,
    range: ClosedFloatingPointRange<Double>,
    decimals: Int = 0,
    onCommit: (Double) -> Unit,
) {
    CommitTextRow(
        title = title, subtitle = subtitle,
        current = String.format(Locale.US, "%.${decimals}f", value),
        suffix = unit, keyboardType = KeyboardType.Decimal,
        validate = { t -> t.toDoubleOrNull()?.let { it in range } == true },
        onCommit = { t -> t.toDoubleOrNull()?.let(onCommit) },
    )
}

@Composable
fun ChipRow(options: List<Pair<String, Boolean>>, onSelect: (Int) -> Unit) {
    val accent = LocalAccent.current
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, (label, selected) ->
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) DashColors.Background else DashColors.TextPrimary,
                modifier = Modifier
                    .background(if (selected) accent.glow else DashColors.PanelHighlight, RoundedCornerShape(20.dp))
                    .clickable { onSelect(i) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun ActionRow(title: String, subtitle: String?, buttonLabel: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TitleBlock(title, subtitle, Modifier.weight(1f))
        TextButton(onClick = onClick) {
            Text(buttonLabel, style = MaterialTheme.typography.titleMedium, color = LocalAccent.current.glow)
        }
    }
}
