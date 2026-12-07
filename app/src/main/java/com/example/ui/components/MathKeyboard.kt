package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import com.example.R
import com.example.math.FormulaTokenType
import com.example.math.MathParser
import com.example.model.AppMode
import com.example.model.FunctionBlocks
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import kotlin.math.abs
import kotlin.math.max

/**
 * Interactive formula workbench:
 * - Basic function building blocks row with uniform vector glyphs
 * - Syntax-highlighted formula bar with clickable glowing numeric capsules
 * - Instant numeric micro-tuning slider with exact V3.1 prompt copy + PRO 0.1x precision
 * - Collapsible 5-tab mathematical keyboard
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MathFormulaWorkbench(
    formula: String,
    appMode: AppMode,
    accentColor: Color,
    onFormulaChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    val tokens = remember(formula) { MathParser.tokenizeFormula(formula) }
    val numericSpans = remember(formula) { MathParser.extractNumericSpans(formula) }
    val compiled = remember(formula) { MathParser.compile(formula) }

    var selectedNumIdx by remember(formula.length) {
        mutableStateOf<Int?>(null)
    }
    var finePrecision by remember { mutableStateOf(false) }
    var keyboardExpanded by remember(appMode) { mutableStateOf(appMode == AppMode.PRO) }
    var activeKeyTab by remember { mutableIntStateOf(0) }
    var directEditMode by remember { mutableStateOf(false) }

    val activeSpan = selectedNumIdx?.let { idx -> numericSpans.getOrNull(idx) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, ext.border, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Basic Function Building Blocks (always prominent in SIMPLE, compact accessible in both)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FunctionBlocks.basicBlocks.forEach { block ->
                val isCurrent = formula.trim() == block.formula
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isCurrent) accentColor.copy(alpha = 0.15f)
                            else ext.subtleSurface
                        )
                        .border(
                            1.dp,
                            if (isCurrent) accentColor else ext.border,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable {
                            selectedNumIdx = null
                            onFormulaChange(block.formula)
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                        .testTag("function_block_${block.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    FunctionBlockGlyph(
                        blockId = block.id,
                        tint = if (isCurrent) accentColor else MaterialTheme.colorScheme.onSurface,
                        size = 15.dp
                    )
                    Text(
                        text = block.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Formula Bar: Interactive Capsule View OR Direct Text Edit
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(
                    1.dp,
                    if (compiled.isValid) ext.border else ext.signalCoral,
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "y = ",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (directEditMode) {
                        BasicTextField(
                            value = formula,
                            onValueChange = {
                                selectedNumIdx = null
                                onFormulaChange(it)
                            },
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(accentColor),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("formula_text_input")
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            var numCounter = 0
                            tokens.forEach { token ->
                                when (token.type) {
                                    FormulaTokenType.WHITESPACE -> {
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    FormulaTokenType.NUMBER -> {
                                        val thisIdx = numCounter++
                                        val isSelected = selectedNumIdx == thisIdx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(
                                                    if (isSelected) accentColor
                                                    else ext.syntaxNumber.copy(alpha = 0.14f)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSelected) accentColor else ext.syntaxNumber.copy(alpha = 0.55f),
                                                    RoundedCornerShape(5.dp)
                                                )
                                                .clickable {
                                                    selectedNumIdx = if (isSelected) null else thisIdx
                                                }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                .testTag("formula_number_capsule_$thisIdx")
                                        ) {
                                            Text(
                                                text = token.text,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                color = if (isSelected) Color(0xFF061613) else ext.syntaxNumber
                                            )
                                        }
                                    }
                                    FormulaTokenType.FUNCTION -> {
                                        Text(
                                            text = token.text,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = ext.syntaxFunction,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                    FormulaTokenType.VARIABLE -> {
                                        Text(
                                            text = token.text,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = ext.syntaxVariable,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                    else -> {
                                        Text(
                                            text = token.text,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 14.sp,
                                            color = ext.syntaxOperator,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (directEditMode) accentColor.copy(alpha = 0.18f) else ext.subtleSurface)
                        .border(1.dp, ext.border, RoundedCornerShape(5.dp))
                        .clickable { directEditMode = !directEditMode }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                        .testTag("toggle_direct_edit_button")
                ) {
                    Text(
                        text = if (directEditMode) "完成" else "文本",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (!compiled.isValid && compiled.errorMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = compiled.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.signalCoral
                )
            }
        }

        // Numeric Capsule Micro-Tuning Slider
        AnimatedVisibility(visible = activeSpan != null) {
            activeSpan?.let { span ->
                val baseMag = max(2.0, abs(span.value) * 2.0)
                val halfRange = if (finePrecision) max(0.5, baseMag * 0.15) else max(4.0, baseMag)
                val minVal = (span.value - halfRange).coerceAtLeast(-20.0).toFloat()
                val maxVal = (span.value + halfRange).coerceAtMost(20.0).toFloat()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ext.subtleSurface)
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.formula_slider_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (appMode == AppMode.PRO) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (finePrecision) accentColor else MaterialTheme.colorScheme.surface)
                                        .border(1.dp, ext.border, RoundedCornerShape(4.dp))
                                        .clickable { finePrecision = !finePrecision }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                        .testTag("formula_precision_toggle")
                                ) {
                                    Text(
                                        text = "0.1x",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = if (finePrecision) Color(0xFF061613) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Text(
                                text = span.rawText,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = accentColor
                            )
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "关闭微调条",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { selectedNumIdx = null }
                            )
                        }
                    }

                    Slider(
                        value = span.value.toFloat().coerceIn(minVal, maxVal),
                        onValueChange = { newVal ->
                            val updated = MathParser.replaceNumericSpan(formula, span, newVal.toDouble())
                            onFormulaChange(updated)
                        },
                        valueRange = minVal..maxVal,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = ext.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .testTag("formula_number_slider")
                    )
                }
            }
        }

        // Collapsible 5-Tab Math Keyboard Toggle Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .clickable { keyboardExpanded = !keyboardExpanded }
                .padding(vertical = 4.dp)
                .testTag("toggle_math_keyboard"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Keyboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(
                        if (keyboardExpanded) R.string.collapse_math_keyboard else R.string.expand_math_keyboard
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (keyboardExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }

        AnimatedVisibility(visible = keyboardExpanded) {
            MathKeyboardGrid(
                activeTab = activeKeyTab,
                onTabChange = { activeKeyTab = it },
                accentColor = accentColor,
                onInsert = { snippet ->
                    selectedNumIdx = null
                    onFormulaChange(formula + snippet)
                },
                onBackspace = {
                    selectedNumIdx = null
                    if (formula.isNotEmpty()) onFormulaChange(formula.dropLast(1))
                },
                onClear = {
                    selectedNumIdx = null
                    onFormulaChange("")
                }
            )
        }
    }
}

@Composable
private fun MathKeyboardGrid(
    activeTab: Int,
    onTabChange: (Int) -> Unit,
    accentColor: Color,
    onInsert: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    val ext = LocalSonifyColors.current
    val tabs = listOf("基础", "三角", "波形", "常数", "运算")
    val keySets = listOf(
        listOf("x", "(", ")", "0.5", "1", "2", "+", "-", "*", "/"),
        listOf("sin(", "cos(", "tan(", "tanh(", "asin(", "atan(", "pi", "2 * pi * x"),
        listOf("saw(", "tri(", "sqr(", "step(", "noise(", "floor(", "abs(", "exp("),
        listOf("0", "1", "2", "3", "4", "5", "pi", "e", ".", "^"),
        listOf(" + ", " - ", " * ", " / ", "^2", "sqrt(", "ln(", "mod(", "min(", "max(")
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { idx, title ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (activeTab == idx) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
                        .border(1.dp, if (activeTab == idx) accentColor else ext.border, RoundedCornerShape(5.dp))
                        .clickable { onTabChange(idx) }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        val keys = keySets.getOrElse(activeTab) { keySets.first() }
        val rows = keys.chunked(5)
        rows.forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowKeys.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .border(1.dp, ext.border, RoundedCornerShape(5.dp))
                            .clickable { onInsert(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = key.trim(),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(ext.subtleSurface)
                    .border(1.dp, ext.border, RoundedCornerShape(5.dp))
                    .clickable(onClick = onClear),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "清空",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(ext.subtleSurface)
                    .border(1.dp, ext.border, RoundedCornerShape(5.dp))
                    .clickable(onClick = onBackspace),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "退格",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "退格",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
