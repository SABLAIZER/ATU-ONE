package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CampusLocation
import com.example.data.CloudSellerProfile
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.theme.AtuTheme

@Composable
fun OwnerReviewQueueCard(
    sellers: List<CloudSellerProfile>,
    campusLocations: List<CampusLocation>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onSetSellerActive: (CloudSellerProfile, Boolean) -> Unit,
    onRemoveSeller: (CloudSellerProfile) -> Unit,
    onReviewPinOnMap: (String) -> Unit
) {
    val colors = AtuTheme.colors
    var selectedTab by remember { mutableStateOf("Sellers") }

    val sortedSellers = remember(sellers) {
        sellers.sortedBy { it.active } // Pending/inactive sellers appear first
    }
    val pendingSellersCount = remember(sellers) { sellers.count { !it.active } }

    val pinsToReview = remember(campusLocations) {
        campusLocations.filter { loc ->
            loc.hardToFind ||
                loc.roomsAndServices.isBlank() ||
                (loc.landmarkHint.isBlank() && loc.stepsFromGate.isEmpty())
        }
    }

    AtuSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_review_queue_card"),
        borderColor = colors.gold.copy(alpha = 0.7f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AtuIconCircle(
                        icon = Icons.Filled.AdminPanelSettings,
                        tint = colors.gold,
                        backgroundColor = colors.goldContainer,
                        sizeDp = 42
                    )
                    Column {
                        Text(
                            text = "Owner Review Queue",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$pendingSellersCount pending sellers • ${pinsToReview.size} pins to review",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.goldAccent
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("owner_queue_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh review queue",
                        tint = colors.goldAccent
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AtuFilterPill(
                    label = "Sellers (${sellers.size})",
                    selected = selectedTab == "Sellers",
                    onClick = { selectedTab = "Sellers" },
                    modifier = Modifier.testTag("owner_queue_tab_sellers")
                )
                AtuFilterPill(
                    label = "Pins (${pinsToReview.size})",
                    selected = selectedTab == "Pins",
                    onClick = { selectedTab = "Pins" },
                    modifier = Modifier.testTag("owner_queue_tab_pins")
                )
            }

            if (selectedTab == "Sellers") {
                if (sortedSellers.isEmpty()) {
                    Text(
                        text = if (isLoading) "Loading seller records…" else "No seller accounts registered yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sortedSellers.take(6).forEach { seller ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.input,
                                border = BorderStroke(
                                    1.dp,
                                    if (!seller.active) colors.gold.copy(alpha = 0.65f) else colors.border
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Storefront,
                                                contentDescription = null,
                                                tint = if (seller.active) colors.success else colors.goldAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = seller.businessName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${seller.fullName} • ${seller.studentId.ifBlank { seller.phoneNumber }}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        AtuBadge(
                                            text = if (seller.active) "APPROVED" else "PENDING",
                                            backgroundColor = if (seller.active) colors.success.copy(alpha = 0.16f) else colors.goldContainer,
                                            contentColor = if (seller.active) colors.success else colors.goldAccent
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!seller.active) {
                                            Button(
                                                onClick = { onSetSellerActive(seller, true) },
                                                enabled = !isLoading,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.success,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("owner_approve_seller_${seller.sellerUid}")
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Approve", fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { onSetSellerActive(seller, false) },
                                                enabled = !isLoading,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.7f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Icon(Icons.Filled.PauseCircleOutline, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Pause", color = colors.goldAccent, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onRemoveSeller(seller) },
                                            enabled = !isLoading,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.7f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Remove", color = colors.error, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (pinsToReview.isEmpty()) {
                    Text(
                        text = "All ${campusLocations.size} campus pins have complete descriptions and directions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.success
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pinsToReview.take(6).forEach { pin ->
                            val issueLabel = when {
                                pin.roomsAndServices.isBlank() -> "Missing description"
                                pin.landmarkHint.isBlank() && pin.stepsFromGate.isEmpty() -> "Needs landmark hint"
                                else -> "Flagged Hard to Find"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.input,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (pin.hardToFind) Icons.Filled.WarningAmber else Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = if (pin.hardToFind) Color(0xFFFF9800) else colors.blue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pin.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${pin.category} • $issueLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onReviewPinOnMap(pin.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, colors.blue),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("owner_review_pin_${pin.id}")
                                    ) {
                                        Text("Map", color = colors.blue, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
