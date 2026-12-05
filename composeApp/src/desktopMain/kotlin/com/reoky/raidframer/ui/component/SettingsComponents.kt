package com.reoky.raidframer.ui.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reoky.raidframer.core.helpers.RFColors

/*
 * Building blocks shared by the Settings overlay (and any future settings screen).
 *
 * They deliberately re-use the app's existing vocabulary — dark card surfaces with a
 * hairline border, crimson accents, 14sp primary labels over 11-12sp muted detail —
 * so composing them can never drift off-theme.
 */

/** A titled card that groups related settings. */
@Composable
fun SettingsSection(
  title: String,
  description: String? = null,
  modifier: Modifier = Modifier,
  borderColor: Color = RFColors.CardBorder,
  action: @Composable (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp),
    shape = RoundedCornerShape(10.dp),
    color = RFColors.CardBackground,
    elevation = 2.dp
  ) {
    Column(
      modifier = Modifier
        .border(1.dp, borderColor, RoundedCornerShape(10.dp))
        .padding(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = title,
          color = RFColors.AccentRed,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.5.sp
        )
        action?.invoke()
      }
      if (description != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = description,
          color = RFColors.TextSecondary,
          fontSize = 13.sp
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      content()
    }
  }
}

/** Crimson sub-heading used to break a long card into labelled groups. */
@Composable
fun SettingsGroupLabel(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    color = RFColors.AccentRed,
    fontSize = 14.sp,
    fontWeight = FontWeight.Bold,
    modifier = modifier
  )
}

/** Muted helper line for notes, hints and live estimates. */
@Composable
fun SettingsHint(text: String, modifier: Modifier = Modifier, fontSize: TextUnit = 11.sp) {
  Text(
    text = text,
    color = RFColors.TextTertiary,
    fontSize = fontSize,
    modifier = modifier
  )
}

/**
 * A single on/off row. Pass [description] to render a muted second line under the label,
 * which keeps long option text from turning into a wall of words.
 */
@Composable
fun SettingsCheckbox(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  description: String? = null,
  enabled: Boolean = true,
  accent: Boolean = true,
  labelSize: TextUnit = 14.sp
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 3.dp),
    verticalAlignment = if (description == null) Alignment.CenterVertically else Alignment.Top
  ) {
    Checkbox(
      checked = checked,
      onCheckedChange = if (enabled) onCheckedChange else null,
      colors = CheckboxDefaults.colors(
        checkmarkColor = Color.White,
        checkedColor = when {
          !enabled -> RFColors.TextTertiary
          accent -> RFColors.AccentRed
          else -> RFColors.TextSecondary
        },
        uncheckedColor = RFColors.TextTertiary
      ),
      modifier = Modifier.size(32.dp)
    )
    Spacer(modifier = Modifier.width(4.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        color = if (enabled) RFColors.TextPrimary else RFColors.TextTertiary,
        fontSize = labelSize
      )
      if (description != null) {
        Text(
          text = description,
          color = if (enabled) RFColors.TextSecondary else RFColors.TextTertiary,
          fontSize = 11.sp,
          lineHeight = 14.sp
        )
      }
    }
  }
}

/** Label + optional right-aligned value, with an optional muted line and caption. */
@Composable
private fun SettingsSliderFrame(
  label: String,
  modifier: Modifier = Modifier,
  valueText: String? = null,
  valueColor: Color = RFColors.TextPrimary,
  description: String? = null,
  caption: String? = null,
  content: @Composable ColumnScope.() -> Unit
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = label,
        color = RFColors.TextPrimary,
        fontSize = 14.sp,
        modifier = Modifier.weight(1f, fill = false)
      )
      if (valueText != null) {
        Text(
          text = valueText,
          color = valueColor,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold
        )
      }
    }
    if (description != null) {
      Text(
        text = description,
        color = RFColors.TextSecondary,
        fontSize = 12.sp
      )
      Spacer(modifier = Modifier.height(4.dp))
    } else {
      Spacer(modifier = Modifier.height(4.dp))
    }
    content()
    if (caption != null) {
      SettingsHint(
        text = caption,
        fontSize = 10.sp,
        modifier = Modifier.padding(top = 2.dp)
      )
    }
  }
}

/** A labelled slider for continuous values (opacity, dimness, thresholds). */
@Composable
fun SettingsSlider(
  label: String,
  value: Float,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
  valueText: String? = null,
  valueColor: Color = RFColors.TextPrimary,
  description: String? = null,
  caption: String? = null
) {
  SettingsSliderFrame(
    label = label,
    modifier = modifier,
    valueText = valueText,
    valueColor = valueColor,
    description = description,
    caption = caption
  ) {
    DragLockedSlider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      modifier = Modifier.fillMaxWidth()
    )
  }
}

/**
 * A labelled slider over an integer range. The float fraction is kept locally while
 * dragging so integer truncation cannot make the thumb jitter.
 */
@Composable
fun SettingsIntSlider(
  label: String,
  value: Int,
  range: IntRange,
  onValueChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
  valueText: String? = value.toString(),
  valueColor: Color = RFColors.TextPrimary,
  description: String? = null,
  caption: String? = null
) {
  val span = (range.last - range.first).toFloat()
  var fraction by remember { mutableStateOf((value - range.first) / span) }
  LaunchedEffect(value) { fraction = (value - range.first) / span }

  SettingsSliderFrame(
    label = label,
    modifier = modifier,
    valueText = valueText,
    valueColor = valueColor,
    description = description,
    caption = caption
  ) {
    DragLockedSlider(
      value = fraction,
      onValueChange = { next ->
        fraction = next
        onValueChange((range.first + (next * span).toInt()).coerceIn(range))
      },
      modifier = Modifier.fillMaxWidth()
    )
  }
}

/** A read-only select styled like every other field in the app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SettingsDropdown(
  selected: T,
  options: List<T>,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  label: String? = null,
  optionLabel: @Composable (T) -> String = { it.toString() }
) {
  var expanded by remember { mutableStateOf(false) }
  var focused by remember { mutableStateOf(false) }
  // The label is drawn by our own Text, so it needs an explicit color — otherwise it
  // falls back to the default content color, which is black on these dark cards.
  val fieldLabel: (@Composable () -> Unit)? = if (label != null) {
    {
      Text(
        text = label,
        color = if (focused) RFColors.AccentRed else RFColors.TextSecondary
      )
    }
  } else null

  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { expanded = it },
    modifier = modifier
  ) {
    OutlinedTextField(
      value = optionLabel(selected),
      onValueChange = {},
      readOnly = true,
      label = fieldLabel,
      modifier = Modifier
        .fillMaxWidth()
        .onFocusChanged { focused = it.isFocused }
        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RFColors.AccentRed,
        unfocusedBorderColor = RFColors.CardBorder,
        focusedTextColor = RFColors.TextPrimary,
        unfocusedTextColor = RFColors.TextPrimary,
        cursorColor = RFColors.AccentRed,
        focusedLabelColor = RFColors.AccentRed,
        unfocusedLabelColor = RFColors.TextSecondary,
        focusedTrailingIconColor = RFColors.TextSecondary,
        unfocusedTrailingIconColor = RFColors.TextSecondary
      ),
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
    )
    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      modifier = Modifier.fillMaxWidth(),
      containerColor = RFColors.CardBackground,
      tonalElevation = 4.dp
    ) {
      options.forEach { option ->
        DropdownMenuItem(
          text = { Text(text = optionLabel(option), color = RFColors.TextPrimary) },
          onClick = {
            onSelect(option)
            expanded = false
          },
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
        )
      }
    }
  }
}

/** A muted explanation on the left and a single action button on the right. */
@Composable
fun SettingsActionRow(
  description: String,
  buttonLabel: String,
  buttonColor: Color,
  buttonTextColor: Color,
  onAction: () -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = description,
      color = RFColors.TextSecondary,
      fontSize = 12.sp,
      lineHeight = 16.sp,
      modifier = Modifier.weight(1f)
    )
    Button(
      onClick = onAction,
      colors = ButtonDefaults.buttonColors(buttonColor)
    ) {
      Text(
        text = buttonLabel,
        color = buttonTextColor,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp
      )
    }
  }
}
