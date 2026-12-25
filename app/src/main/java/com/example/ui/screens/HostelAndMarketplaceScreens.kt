package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AtuCatalog
import com.example.data.AtuRepository
import com.example.data.HostelListing
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.components.AtuTopBar
import com.example.ui.theme.AtuGold
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme

@Composable
fun HostelFinderScreen(
    uiState: AtuUiState,
    listState: LazyListState = rememberLazyListState(),
    scrollResetTick: Int = 0,
    onToggleBookmark: (String, String, String) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf("Default") }
    var selectedHostel by remember { mutableStateOf<HostelListing?>(null) }

    LaunchedEffect(scrollResetTick) {
        if (scrollResetTick > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val filters = listOf("All", "Under GHS 2,500", "Near Tudu Gate", "Saved")
    val sortOptions = listOf("Default", "Lowest Price", "Highest Price")
    val filtered = remember(selectedFilter, searchQuery, sortMode, uiState.bookmarkIds, uiState.hostels) {
        val sourceHostels = if (uiState.hostels.isNotEmpty()) uiState.hostels else AtuCatalog.hostels
        val q = searchQuery.trim().lowercase()
        val matched = sourceHostels.filter { h ->
            val matchesFilter = when (selectedFilter) {
                "Under GHS 2,500" -> h.pricePerSemesterGhs < 2500
                "Near Tudu Gate" -> h.nearTudu
                "Saved" -> uiState.bookmarkIds.contains(h.id)
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                h.name.lowercase().contains(q) ||
                h.address.lowercase().contains(q) ||
                h.description.lowercase().contains(q) ||
                h.distanceLabel.lowercase().contains(q) ||
                h.amenities.any { it.lowercase().contains(q) }
            matchesFilter && matchesQuery
        }
        when (sortMode) {
            "Lowest Price" -> matched.sortedBy { it.pricePerSemesterGhs }
            "Highest Price" -> matched.sortedByDescending { it.pricePerSemesterGhs }
            else -> matched
        }
    }

    val openWhatsApp: (String, String) -> Unit = { digits, hostelName ->
        val msg = Uri.encode("Hello, I am an ATU student inquiring about a room at $hostelName.")
        val uri = Uri.parse("https://wa.me/$digits?text=$msg")
        val ok = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.isSuccess
        if (!ok) onStatusMessage("Opening WhatsApp for $hostelName ($digits)")
    }

    val dialPhone: (String) -> Unit = { phone ->
        val uri = Uri.parse("tel:${phone.replace(" ", "")}")
        val ok = runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, uri)) }.isSuccess
        if (!ok) onStatusMessage("Call $phone")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column {
                    Text(
                        text = "Hostel Finder",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Verified student hostels near ATU Tudu Campus",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.goldAccent
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search hostel name, area, or amenity…",
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.blue)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("hostel_search_clear")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = colors.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.input,
                        unfocusedContainerColor = colors.input,
                        focusedBorderColor = colors.blue,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hostel_search_input")
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { f ->
                    AtuFilterPill(
                        label = f,
                        selected = selectedFilter == f,
                        onClick = { selectedFilter = f }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Text(
                        text = "Sort:",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                }
                items(sortOptions) { option ->
                    val tag = when (option) {
                        "Lowest Price" -> "hostel_sort_low_high"
                        "Highest Price" -> "hostel_sort_high_low"
                        else -> "hostel_sort_default"
                    }
                    AtuFilterPill(
                        label = option,
                        selected = sortMode == option,
                        onClick = { sortMode = option },
                        modifier = Modifier.testTag(tag)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${filtered.size} ${if (filtered.size == 1) "hostel" else "hostels"}" +
                    if (sortMode != "Default") " • Sorted: $sortMode" else "",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        AtuSurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hostel_empty_state")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = "No matching hostels",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Try a different search term or reset your active filters.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedFilter = "All"
                                        sortMode = "Default"
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.gold),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Reset Filters", color = colors.goldAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                items(filtered, key = { it.id }) { hostel ->
                    val saved = uiState.bookmarkIds.contains(hostel.id)
                    AtuSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { selectedHostel = hostel }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hostel_campus),
                                contentDescription = hostel.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hostel.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onToggleBookmark(hostel.id, "hostel", hostel.name) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                            contentDescription = "Save hostel",
                                            tint = if (saved) colors.gold else colors.textSecondary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                AtuBadge(
                                    text = "${hostel.badge} ★ ${hostel.rating}",
                                    backgroundColor = colors.goldContainer,
                                    contentColor = colors.goldAccent
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "GHS ${hostel.pricePerSemesterGhs} / semester",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.goldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = colors.blue, modifier = Modifier.size(16.dp))
                            Text(
                                text = hostel.distanceLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Phone, contentDescription = null, tint = colors.gold, modifier = Modifier.size(16.dp))
                            Text(
                                text = hostel.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = hostel.amenities.joinToString(" • "),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { dialPhone(hostel.phone) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.blue)
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, tint = colors.blue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { openWhatsApp(hostel.whatsappDigits, hostel.name) },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(44.dp)
                                    .testTag("hostel_whatsapp_${hostel.id}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.whatsAppGreen,
                                    contentColor = Color(0xFF052010)
                                )
                            ) {
                                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("WhatsApp", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedHostel?.let { hostel ->
        AlertDialog(
            onDismissRequest = { selectedHostel = null },
            containerColor = colors.card,
            title = { Text(hostel.name, color = colors.goldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "GHS ${hostel.pricePerSemesterGhs} / semester • ★ ${hostel.rating}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(hostel.address, style = MaterialTheme.typography.bodySmall, color = colors.goldAccent)
                    Text(hostel.description, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Text("Contact: ${hostel.phone}", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        openWhatsApp(hostel.whatsappDigits, hostel.name)
                        selectedHostel = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.whatsAppGreen,
                        contentColor = Color(0xFF052010)
                    )
                ) {
                    Text("WhatsApp Manager", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedHostel = null }) {
                    Text("Close", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
fun MarketplaceScreen(
    uiState: AtuUiState,
    onAddItem: (title: String, category: String, priceGhs: Int, whatsapp: String, description: String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf("All") }
    var showSellDialog by remember { mutableStateOf(false) }

    val categories = listOf("All", "Food", "Kente", "Laptops", "Services", "Books & Tech")
    val filtered = remember(selectedCategory, uiState.marketplaceItems) {
        if (selectedCategory == "All") uiState.marketplaceItems
        else uiState.marketplaceItems.filter { it.category == selectedCategory }
    }

    val openWhatsApp: (String, String) -> Unit = { rawPhone, itemTitle ->
        val digits = AtuRepository.normalizeGhanaWhatsApp(rawPhone)
        val msg = Uri.encode("Hello! I saw \"$itemTitle\" on the ATU ONE Marketplace. Is it still available?")
        val uri = Uri.parse("https://wa.me/$digits?text=$msg")
        val ok = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.isSuccess
        if (!ok) onStatusMessage("WhatsApp contact: +$digits")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            AtuTopBar(
                title = "Marketplace & Services",
                onBack = onBack,
                trailingAction = {
                    Button(
                        onClick = { showSellDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AtuGold,
                            contentColor = AtuNavyDeep
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("marketplace_sell_button")
                    ) {
                        Icon(Icons.Filled.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sell", fontWeight = FontWeight.Bold)
                    }
                }
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    AtuFilterPill(
                        label = cat,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AtuBadge(
                                    text = item.category,
                                    backgroundColor = colors.goldContainer,
                                    contentColor = colors.goldAccent
                                )
                                Text(
                                    text = "GHS ${item.priceGhs}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.goldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Seller: ${item.sellerName} (${item.sellerLevel})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.blue,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { openWhatsApp(item.whatsappNumber, item.title) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.whatsAppGreen,
                                        contentColor = Color(0xFF052010)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("marketplace_wa_${item.id}")
                                ) {
                                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("WhatsApp", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }

        FloatingActionButton(
            onClick = { showSellDialog = true },
            containerColor = colors.blue,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("marketplace_fab_sell")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Sell item on ATU Marketplace")
        }
    }

    if (showSellDialog) {
        SellMarketplaceItemDialog(
            defaultPhone = uiState.session.phoneNumber,
            onConfirm = { title, category, price, phone, desc ->
                onAddItem(title, category, price, phone, desc)
                showSellDialog = false
            },
            onDismiss = { showSellDialog = false }
        )
    }
}

@Composable
private fun SellMarketplaceItemDialog(
    defaultPhone: String,
    onConfirm: (title: String, category: String, priceGhs: Int, whatsapp: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AtuTheme.colors
    val sellCategories = listOf("Food", "Kente", "Laptops", "Services", "Books & Tech")
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Food") }
    var priceText by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf(defaultPhone) }
    var description by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.input,
        unfocusedContainerColor = colors.input,
        focusedBorderColor = colors.blue,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.goldAccent,
        unfocusedLabelColor = colors.textSecondary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Sell Item / Service", color = colors.goldAccent) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(sellCategories) { cat ->
                        AtuFilterPill(
                            label = cat,
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Item or Service Name") },
                    placeholder = { Text("e.g. Waakye Special Pack", color = colors.textMuted) },
                    singleLine = true,
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price (GHS)") },
                    placeholder = { Text("e.g. 35", color = colors.textMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("WhatsApp Number") },
                    placeholder = { Text("024 123 4567", color = colors.textMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Details") },
                    placeholder = { Text("Pickup / delivery info on campus", color = colors.textMuted) },
                    colors = fieldColors
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toIntOrNull() ?: 0
                    onConfirm(title, category, price, whatsapp, description)
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
            ) {
                Text("Post Listing")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}
