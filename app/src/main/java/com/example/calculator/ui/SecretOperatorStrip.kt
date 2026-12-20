package com.example.calculator.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CalcHiddenChipBorder
import com.example.ui.theme.CalcHiddenChipContent
import com.example.ui.theme.CalcHiddenChipSurface
import com.example.ui.theme.CalcHiddenStripSurface
import com.example.ui.theme.CalcTextSecondary

@Composable
fun SecretOperatorStrip(
    visible: Boolean,
    showFormulas: Boolean,
    onTeamClick: () -> Unit,
    onUnTeamClick: () -> Unit,
    onToggleFormulas: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("secret_operator_strip"),
            color = CalcHiddenStripSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, CalcHiddenChipBorder.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // ∥ Team button
                    val teamCd = stringResource(R.string.cd_team_op)
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTeamClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("secret_team_button")
                            .semantics { contentDescription = teamCd },
                        shape = RoundedCornerShape(14.dp),
                        color = CalcHiddenChipSurface,
                        border = BorderStroke(1.dp, CalcHiddenChipBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.label_team_btn),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CalcHiddenChipContent
                            )
                        }
                    }

                    // ∖ un-Team button
                    val unteamCd = stringResource(R.string.cd_unteam_op)
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUnTeamClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("secret_unteam_button")
                            .semantics { contentDescription = unteamCd },
                        shape = RoundedCornerShape(14.dp),
                        color = CalcHiddenChipSurface,
                        border = BorderStroke(1.dp, CalcHiddenChipBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.label_unteam_btn),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CalcHiddenChipContent
                            )
                        }
                    }

                    // Tiny tap-to-view formula toggle
                    val formulaCd = stringResource(R.string.cd_formula_hint)
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleFormulas()
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("secret_formula_toggle")
                            .semantics { contentDescription = formulaCd },
                        shape = RoundedCornerShape(14.dp),
                        color = if (showFormulas) CalcHiddenChipBorder else CalcHiddenStripSurface,
                        border = BorderStroke(1.dp, CalcHiddenChipBorder.copy(alpha = 0.8f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.label_formulas_toggle),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CalcTextSecondary
                            )
                        }
                    }
                }

                // Expandable formula hint
                AnimatedVisibility(
                    visible = showFormulas,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("secret_formula_hint"),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.label_formula_team),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = CalcTextSecondary
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelSmall,
                                color = CalcTextSecondary.copy(alpha = 0.6f)
                            )
                            Text(
                                text = stringResource(R.string.label_formula_unteam),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = CalcTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
