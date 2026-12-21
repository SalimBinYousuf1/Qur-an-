package com.example.feature.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CardSection
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import java.text.NumberFormat

@Composable
fun ZakatCalculatorScreen(onBack: () -> Unit) {
    val colors = LocalQuranColors.current

    var cash by remember { mutableStateOf("") }
    var goldValue by remember { mutableStateOf("") }
    var silverValue by remember { mutableStateOf("") }
    var investments by remember { mutableStateOf("") }
    var businessStock by remember { mutableStateOf("") }
    var receivables by remember { mutableStateOf("") }
    var debts by remember { mutableStateOf("") }
    var useSilverNisab by remember { mutableStateOf(true) }
    var customNisab by remember { mutableStateOf("650") }

    val fmt = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2; minimumFractionDigits = 2 } }
    val numVal: (String) -> Double = { it.replace(",", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }

    val nisab = numVal(customNisab)
    val result = ZakatCalculator.calculate(
        cash = numVal(cash),
        goldValue = numVal(goldValue),
        silverValue = numVal(silverValue),
        investments = numVal(investments),
        businessStock = numVal(businessStock),
        receivables = numVal(receivables),
        debts = numVal(debts),
        nisabThreshold = nisab
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StandardTopBar(title = "Zakat Calculator", onBack = onBack)
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("zakat_calculator_screen")
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Instant Result Card
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.primaryDark,
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(listOf(colors.primaryDark, colors.primary))
                                )
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "ESTIMATED ZAKAT DUE (2.5%)",
                                style = QuranTypographyTokens.Caption.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = fmt.format(result.zakatDue),
                                style = QuranTypographyTokens.ScreenTitle.copy(
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (result.isEligible) {
                                    "Net wealth ${fmt.format(result.netZakatableWealth)} meets Nisab (${fmt.format(result.nisabThreshold)})"
                                } else {
                                    "Below Nisab threshold (${fmt.format(result.nisabThreshold)}) — no Zakat due"
                                },
                                style = QuranTypographyTokens.Caption,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }

                    // Nisab Standard Selector
                    CardSection {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Nisab Threshold (Your Local Currency)",
                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { useSilverNisab = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (useSilverNisab) colors.primarySoft else colors.background,
                                    border = BorderStroke(1.dp, if (useSilverNisab) colors.primary else colors.divider),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Silver (${ZakatCalculator.SILVER_NISAB_GRAMS}g)",
                                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (useSilverNisab) colors.primary else colors.textPrimary
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { useSilverNisab = false },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (!useSilverNisab) colors.primarySoft else colors.background,
                                    border = BorderStroke(1.dp, if (!useSilverNisab) colors.primary else colors.divider),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Gold (${ZakatCalculator.GOLD_NISAB_GRAMS}g)",
                                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (!useSilverNisab) colors.primary else colors.textPrimary
                                        )
                                    }
                                }
                            }
                            ZakatField(
                                label = if (useSilverNisab) "Current value of 612.36g silver" else "Current value of 87.48g gold",
                                value = customNisab,
                                onValueChange = { customNisab = it }
                            )
                        }
                    }

                    // Assets Card
                    CardSection {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Zakatable Assets",
                                style = QuranTypographyTokens.SectionTitle,
                                color = colors.textPrimary
                            )
                            ZakatField("Cash on hand & bank balances", cash) { cash = it }
                            ZakatField("Gold value owned", goldValue) { goldValue = it }
                            ZakatField("Silver value owned", silverValue) { silverValue = it }
                            ZakatField("Investments & shares", investments) { investments = it }
                            ZakatField("Business inventory / stock", businessStock) { businessStock = it }
                            ZakatField("Money owed to you (receivables)", receivables) { receivables = it }
                        }
                    }

                    // Liabilities Card
                    CardSection {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Deductible Liabilities",
                                style = QuranTypographyTokens.SectionTitle,
                                color = colors.textPrimary
                            )
                            ZakatField("Immediate debts & bills due", debts) { debts = it }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ZakatField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    val colors = LocalQuranColors.current
    OutlinedTextField(
        value = value,
        onValueChange = { next ->
            if (next.all { it.isDigit() || it == '.' || it == ',' }) {
                onValueChange(next)
            }
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.divider,
            focusedLabelColor = colors.primary,
            unfocusedLabelColor = colors.textSecondary,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
