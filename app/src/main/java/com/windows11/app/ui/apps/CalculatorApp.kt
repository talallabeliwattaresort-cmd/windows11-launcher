package com.windows11.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.theme.LocalWin11Colors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

@Composable
fun CalculatorApp() {
    val colors = LocalWin11Colors.current
    var scientific by remember { mutableStateOf(false) }
    var display by remember { mutableStateOf("0") }
    var expression by remember { mutableStateOf("") }
    var storedValue by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetNext by remember { mutableStateOf(false) }

    fun formatNum(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "Error"
        val longVal = v.toLong()
        return if (v == longVal.toDouble()) longVal.toString() else String.format("%.8f", v).trimEnd('0').trimEnd('.')
    }

    fun applyPending(curr: Double): Double {
        val prev = storedValue ?: return curr
        return when (pendingOp) {
            "+" -> prev + curr
            "−" -> prev - curr
            "×" -> prev * curr
            "÷" -> if (curr == 0.0) Double.NaN else prev / curr
            else -> curr
        }
    }

    fun onDigit(d: String) {
        if (resetNext || display == "0" || display == "Error") {
            display = if (d == ".") "0." else d
            resetNext = false
        } else {
            if (d == "." && display.contains(".")) return
            display += d
        }
    }

    fun onOperator(op: String) {
        val curr = display.toDoubleOrNull() ?: 0.0
        val res = if (storedValue != null && !resetNext) applyPending(curr) else curr
        storedValue = res
        pendingOp = op
        display = formatNum(res)
        expression = "$display $op"
        resetNext = true
    }

    fun onEquals() {
        val curr = display.toDoubleOrNull() ?: 0.0
        if (pendingOp != null && storedValue != null) {
            val res = applyPending(curr)
            expression = "${formatNum(storedValue!!)} $pendingOp ${formatNum(curr)} ="
            display = formatNum(res)
            storedValue = null
            pendingOp = null
            resetNext = true
        }
    }

    fun onUnary(fn: String) {
        val v = display.toDoubleOrNull() ?: 0.0
        val res = when (fn) {
            "x²" -> v * v
            "√x" -> if (v < 0) Double.NaN else sqrt(v)
            "1/x" -> if (v == 0.0) Double.NaN else 1.0 / v
            "±" -> -v
            "%" -> v / 100.0
            "sin" -> sin(Math.toRadians(v))
            "cos" -> cos(Math.toRadians(v))
            "tan" -> tan(Math.toRadians(v))
            "log" -> log10(v)
            "ln" -> ln(v)
            "π" -> PI
            else -> v
        }
        expression = "$fn($display)"
        display = formatNum(res)
        resetNext = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.windowBg)
            .padding(10.dp)
    ) {
        // Mode switcher (Standard / Scientific)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (scientific) "Scientific" else "Standard",
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (scientific) "Switch to Standard" else "Scientific",
                color = colors.accent,
                fontSize = 11.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .clickable { scientific = !scientific }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        // Display Area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = expression,
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = display,
                color = colors.textPrimary,
                fontSize = 36.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
        }

        Spacer(Modifier.height(6.dp))

        if (scientific) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf("sin", "cos", "tan", "log", "ln", "π").forEach { fn ->
                    CalcKey(label = fn, isAccent = false, modifier = Modifier.weight(1f).height(34.dp)) { onUnary(fn) }
                }
            }
        }

        val rows = listOf(
            listOf("%", "CE", "C", "⌫"),
            listOf("1/x", "x²", "√x", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("±", "0", ".", "=")
        )

        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    row.forEach { key ->
                        val isEq = key == "="
                        CalcKey(
                            label = key,
                            isAccent = isEq,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        ) {
                            when (key) {
                                in "0".."9", "." -> onDigit(key)
                                "+", "−", "×", "÷" -> onOperator(key)
                                "=" -> onEquals()
                                "C" -> {
                                    display = "0"; expression = ""; storedValue = null; pendingOp = null; resetNext = false
                                }
                                "CE" -> display = "0"
                                "⌫" -> display = if (display.length > 1) display.dropLast(1) else "0"
                                else -> onUnary(key)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    isAccent: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isAccent) colors.accent else colors.surfaceCard)
            .border(1.dp, colors.divider, RoundedCornerShape(6.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isAccent) colors.accentText else colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = if (isAccent) FontWeight.Bold else FontWeight.Medium
        )
    }
}
