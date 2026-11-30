@file:Suppress("DEPRECATION")
package com.epikaigle.lemondashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PayoutScreen(
    snapshot: Snapshot,
    sales: List<Sale>,
    s: UiState,
    vm: DashboardViewModel,
    onOpenGlossary: () -> Unit = {}
) {
    val uri = LocalUriHandler.current
    val today = remember { LocalDate.now() }
    val payoutEst = remember(sales, today, s.verifiedPayoutsEurCents) {
        Analytics.payoutEstimates(sales, today, s.verifiedPayoutsEurCents)
    }
    val calibration = remember(payoutEst, snapshot.eurPerUsd, snapshot.historicalFx) {
        Analytics.payoutCalibration(payoutEst.pastPayouts, snapshot.eurPerUsd, snapshot.historicalFx)
    }
    val payoutRate = remember(s.currency, snapshot.eurPerUsd) {
        if (s.currency.equals("EUR", ignoreCase = true)) Analytics.payoutEurPerUsd(snapshot.eurPerUsd) else null
    }
    val calibratedNextPocketUsd = Analytics.applyCalibration(payoutEst.pocketNextPayoutUsdCents, calibration.factor)
    val calibratedHoldingPocketUsd = Analytics.applyCalibration(payoutEst.pocketHoldingUsdCents, calibration.factor)
    var editingPayout by remember { mutableStateOf<Analytics.PastPayout?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Versements", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Surface(
                color = DarkSurfaceVariant,
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier.clickable { onOpenGlossary() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Lemon, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cycle MoR (13j, 50\u00A0$)", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Medium, softWrap = false)
                }
            }
        }

        StoreChips(snapshot, s.selectedStore, vm::store)

        // Hero Card: Prochain virement estimé
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, DarkBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Color(0xFF1B2F2A), DarkSurface)))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PROCHAIN VIREMENT ESTIMÉ",
                            color = MintSuccessLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Surface(
                            color = MintSuccessContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = daysUntilLabel(payoutEst.daysUntilNextPayout),
                                color = MintSuccessLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = Analytics.moneyRange(calibratedNextPocketUsd, s.currency, payoutRate),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(4.dp))

                    val calibrationSubtitle = if (calibration.sampleCount > 0) {
                        val sign = if (calibration.deltaPercent >= 0) "+" else ""
                        val pct = String.format(Locale.FRANCE, "%s%.1f\u00A0%%", sign, calibration.deltaPercent)
                        "Calibré sur ${pluralFr(calibration.sampleCount, "virement confirmé", "virements confirmés")} ($pct)"
                    } else {
                        "Net en poche après TVA, frais MoR, virement (1\u00A0%) et change"
                    }
                    Text(
                        text = calibrationSubtitle,
                        fontSize = 11.sp,
                        color = if (calibration.sampleCount > 0) MintSuccessLight else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = payoutEst.nextPayoutDate.format(DateTimeFormatter.ofPattern("EEE dd MMM yyyy", Locale.FRANCE))
                                .replaceFirstChar { it.uppercase() },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )

                        Surface(
                            color = if (payoutEst.reachesThreshold) MintSuccessContainer.copy(alpha = 0.4f) else AmberWarningContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.clickable { onOpenGlossary() }
                        ) {
                            Text(
                                text = if (payoutEst.reachesThreshold) "Seuil atteint (≥ 50\u00A0$)" else "En attente seuil 50\u00A0$",
                                color = if (payoutEst.reachesThreshold) MintSuccessLight else AmberWarningLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // Funds Breakdown: Dernier virement reçu vs En réserve
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val lastPayout = payoutEst.pastPayouts.lastOrNull()
            val paidValue = if (lastPayout == null) {
                Analytics.money(0L, s.currency, payoutRate)
            } else {
                Analytics.pastPayoutAmountText(
                    lastPayout, s.currency, snapshot.eurPerUsd, snapshot.historicalFx, calibration.factor
                )
            }
            val paidSubtitle = when {
                lastPayout == null -> "Aucun virement émis"
                lastPayout.verifiedEurCents != null && s.currency.equals("EUR", ignoreCase = true) ->
                    "Confirmé • ${friendlyDate(lastPayout.date.toString())}"
                else -> "Cycle du ${friendlyDate(lastPayout.date.toString())}"
            }
            StatCard(
                title = "Dernier virement reçu",
                value = paidValue,
                icon = Icons.Default.AccountBalance,
                iconTint = MintSuccessLight,
                subtitle = paidSubtitle,
                modifier = Modifier.weight(1f)
            )
            val holdingSubtitle = if (payoutEst.holdingCount == 0) {
                "Aucune vente récente"
            } else {
                "${pluralFr(payoutEst.holdingCount, "vente")} en sécurité"
            }
            StatCard(
                title = "En réserve (13j)",
                value = Analytics.money(calibratedHoldingPocketUsd, s.currency, payoutRate),
                icon = Icons.Default.LockClock,
                iconTint = AmberWarningLight,
                subtitle = holdingSubtitle,
                modifier = Modifier.weight(1f)
            )
        }

        // Past Payouts History (if any)
        if (payoutEst.pastPayouts.isNotEmpty()) {
            DashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Virements bancaires effectués", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                    if (s.currency.equals("EUR", ignoreCase = true)) {
                        Text("Toucher pour ajuster", fontSize = 11.sp, color = TextMuted)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    payoutEst.pastPayouts.sortedByDescending { it.date }.forEach { payout ->
                        val amountText = Analytics.pastPayoutAmountText(
                            payout, s.currency, snapshot.eurPerUsd, snapshot.historicalFx, calibration.factor
                        )
                        val hasHistoricalRate = snapshot.historicalFx.containsKey(payout.date.toString())
                        val subtitleText = when {
                            payout.verifiedEurCents != null && s.currency.equals("EUR", ignoreCase = true) ->
                                "Montant bancaire confirmé ✓"
                            hasHistoricalRate && s.currency.equals("EUR", ignoreCase = true) ->
                                "Estimé (taux BCE du cycle + change)"
                            else -> "Transféré sur compte bancaire"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = s.currency.equals("EUR", ignoreCase = true)) {
                                    editingPayout = payout
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Surface(
                                    color = MintSuccessContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MintSuccessLight, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = payout.date.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.FRANCE)),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subtitleText,
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = amountText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MintSuccessLight,
                                    softWrap = false,
                                    maxLines = 1
                                )
                                if (s.currency.equals("EUR", ignoreCase = true)) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Ajuster le montant reçu",
                                        tint = TextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Official External Link Card
        DashboardCard(backgroundColor = DarkSurfaceVariant) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Lemon, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Relevés officiels Lemon Squeezy", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                }
                Button(
                    onClick = { uri.openUri("https://app.lemonsqueezy.com/settings/payout") },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lemon, contentColor = DarkBackground),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Ouvrir ↗", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }

    editingPayout?.let { payout ->
        val dateIso = payout.date.toString()
        val initialText = remember(payout) {
            payout.verifiedEurCents?.let { cents ->
                BigDecimal.valueOf(cents, 2).toPlainString()
            }.orEmpty()
        }
        var input by remember(payout) { mutableStateOf(initialText) }
        val estimatedText = Analytics.pastPayoutAmountText(
            payout.copy(verifiedEurCents = null), "EUR", snapshot.eurPerUsd, snapshot.historicalFx
        )
        AlertDialog(
            onDismissRequest = { editingPayout = null },
            containerColor = DarkSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    "Virement du ${payout.date.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.FRANCE))}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Saisissez le montant exact reçu sur votre compte bancaire en euros (estimation automatique : $estimatedText).",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = { raw ->
                            val clean = raw.replace(',', '.')
                            if (clean.count { it == '.' } <= 1 && clean.all { it.isDigit() || it == '.' }) {
                                input = clean
                            }
                        },
                        label = { Text("Montant réel reçu (€)", color = TextMuted) },
                        placeholder = { Text("ex. 47.74", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Lemon,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = Lemon
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (payout.verifiedEurCents != null) {
                        TextButton(
                            onClick = {
                                vm.setVerifiedPayoutEurCents(dateIso, null)
                                editingPayout = null
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Revenir à l'estimation automatique", color = CoralDangerLight, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedCents = runCatching {
                            if (input.isBlank()) null
                            else BigDecimal(input).multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toLong()
                        }.getOrNull()
                        if (parsedCents != null && parsedCents >= 0L) {
                            vm.setVerifiedPayoutEurCents(dateIso, parsedCents)
                            editingPayout = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Lemon, contentColor = DarkBackground),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Enregistrer", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPayout = null }) {
                    Text("Annuler", color = TextSecondary)
                }
            }
        )
    }
}
