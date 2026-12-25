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
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.AtuCatalog
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.theme.AtuGold
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import com.google.android.gms.maps.model.LatLng
import java.util.Locale

data class CampusPinDraft(
    val editingId: String? = null,
    val name: String = "",
    val shortLabel: String = "",
    val category: String = "Block",
    val isCibt: Boolean = false,
    val latitude: Double = 5.5540,
    val longitude: Double = -0.2055,
    val openHours: String = "Mon–Fri • 7:30 AM – 6:00 PM",
    val roomsAndServices: String = "",
    val directionsText: String = "",
    val hardToFind: Boolean = false,
    val floorLevel: String = "",
    val landmarkHint: String = "",
    val photoUrl: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusPinEditorCard(
    draft: CampusPinDraft,
    userLatLng: LatLng?,
    onDraftChange: (CampusPinDraft) -> Unit,
    onUseMyGps: () -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onCancel: () -> Unit
) {
    val colors = AtuTheme.colors
    var categoryExpanded by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.input,
        unfocusedContainerColor = colors.input,
        focusedBorderColor = colors.gold,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary
    )

    AtuSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_pin_editor_card"),
        borderColor = Color(0xFFFF9800).copy(alpha = 0.75f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AddLocationAlt,
                    contentDescription = null,
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (draft.editingId == null) "Add Campus Place" else "Edit Campus Place",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap the map, drag any pin, or stand there and tap Use My Current Location",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.input,
                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column {
                        Text(
                            text = "Pinned GPS Coordinates",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Text(
                            text = String.format(Locale.US, "%.6f, %.6f", draft.latitude, draft.longitude),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onUseMyGps,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (userLatLng != null) colors.success else colors.gold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pin_editor_use_gps")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = null,
                            tint = if (userLatLng != null) colors.success else colors.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Use My Current Location",
                            color = if (userLatLng != null) colors.success else colors.goldAccent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            OutlinedTextField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it)) },
                label = { Text("Place Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_editor_name")
            )

            // Category Dropdown: Block, Canteen, Auditorium, Bank, Clinic, CIBT, Other
            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draft.category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("pin_editor_category_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    AtuCatalog.campusMapCategories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                onDraftChange(draft.copy(category = cat, isCibt = cat == "CIBT"))
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = draft.roomsAndServices,
                onValueChange = { onDraftChange(draft.copy(roomsAndServices = it)) },
                label = { Text("Description (e.g. Library and Labs inside)") },
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_editor_description")
            )

            OutlinedTextField(
                value = draft.photoUrl,
                onValueChange = { onDraftChange(draft.copy(photoUrl = it)) },
                label = { Text("Photo URL (optional, https://...)") },
                leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null, tint = colors.blue) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_editor_photo_url")
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFF9800).copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFFFF9800),
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Hard to Find for Newbies",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Highlights pin in orange on everyone's map",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = draft.hardToFind,
                        onCheckedChange = { onDraftChange(draft.copy(hardToFind = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AtuNavyDeep,
                            checkedTrackColor = Color(0xFFFF9800)
                        ),
                        modifier = Modifier.testTag("pin_editor_hard_to_find")
                    )
                }
            }

            OutlinedTextField(
                value = draft.floorLevel,
                onValueChange = { onDraftChange(draft.copy(floorLevel = it)) },
                label = { Text("Floor / Wing (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_editor_floor")
            )

            OutlinedTextField(
                value = draft.landmarkHint,
                onValueChange = { onDraftChange(draft.copy(landmarkHint = it)) },
                label = { Text("Landmark Hint (optional)") },
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                minLines = 1,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_editor_landmark")
            )

            OutlinedTextField(
                value = draft.directionsText,
                onValueChange = { onDraftChange(draft.copy(directionsText = it)) },
                label = { Text("Step-by-step directions (optional, 1 per line)") },
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_editor_directions")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pin_editor_cancel"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text("Cancel", color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("pin_editor_save"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AtuGold,
                        contentColor = AtuNavyDeep
                    )
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (draft.editingId == null) "Save Place" else "Save Changes",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (onDelete != null && draft.editingId != null) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pin_editor_delete"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete This Place", color = colors.error, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
