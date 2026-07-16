package com.example.eugene.ui.screen

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.di.viewmodel.*
import com.example.domain.model.Comment
import com.example.domain.model.DiscourseEntry
import com.example.domain.model.PredictionOption
import com.example.domain.model.PredictionStatus
import com.example.domain.model.PredictionCategory
import com.example.domain.model.Prediction
import com.example.eugene.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PredictionDetailScreen(
    viewModel: PredictionDetailViewModel,
    onBack: () -> Unit,
    onProfileClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val isCasting by viewModel.isCasting.collectAsState()
    val castError by viewModel.castError.collectAsState()

    var selectedOptionId by remember { mutableStateOf<String?>(null) }
    var reasoningText by remember { mutableStateOf("") }
    var hasCasted by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.testTag("prediction_detail_screen"),
        topBar = {}
    ) { innerPadding ->
        when (val state = uiState) {
            PredictionDetailUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is PredictionDetailUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    EmptyState(
                        title = "Prediction Not Found",
                        description = "The requested prediction could not be loaded. It may have been deleted or archived.",
                        icon = Icons.Default.Warning
                    )
                }
            }
            is PredictionDetailUiState.Success -> {
                val prediction = state.prediction

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    // Modern Hero Banner Box at the top
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        if (prediction.heroImageUrl != null) {
                            AsyncImage(
                                model = prediction.heroImageUrl,
                                contentDescription = "Detail Banner",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alpha = 0.45f
                            )
                        }

                        // Gradient overlay for visual polish & text readability
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.7f)
                                        )
                                    )
                                )
                        )

                        // Floating Navigation Back Icon
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .statusBarsPadding()
                                .padding(12.dp)
                                .align(Alignment.TopStart)
                                .background(Color.Black.copy(alpha = 0.4f), shape = CircleShape)
                                .testTag("back_button")
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }

                        // Floating Category and Title on top of Hero Image
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryTag(category = prediction.category)
                                StatusBadge(status = prediction.status)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = prediction.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                        }
                    }

                    // Description & Details in a content card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = EugeneShapes.card,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = prediction.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // If Resolved, show correct outcome banner
                            if (prediction.status == PredictionStatus.RESOLVED && prediction.resolvedOutcomeId != null) {
                                val resolvedOpt = prediction.options.firstOrNull { it.id == prediction.resolvedOutcomeId }
                                if (resolvedOpt != null) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                        shape = EugeneShapes.card,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Verified, contentDescription = "Resolved", tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "RESOLVED OUTCOME: ${resolvedOpt.text}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5 Tab Rows
                    ScrollableTabRow(
                        selectedTabIndex = currentTab.ordinal,
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground
                    ) {
                        DetailTab.entries.forEach { tab ->
                            Tab(
                                selected = currentTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                text = {
                                    Text(
                                        text = tab.name.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            )
                        }
                    }

                    // Tab Content view container
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            DetailTab.OVERVIEW -> TabPrediction(
                                options = prediction.options,
                                selectedOptionId = selectedOptionId,
                                hasCasted = hasCasted,
                                isCasting = isCasting,
                                isLive = prediction.status == PredictionStatus.LIVE,
                                reasoningText = reasoningText,
                                messageState = castError,
                                onOptionSelect = { selectedOptionId = it },
                                onReasoningChange = { reasoningText = it },
                                onCastSecond = {
                                    if (selectedOptionId != null) {
                                        viewModel.submitSecond(selectedOptionId!!, reasoningText) {
                                            hasCasted = true
                                        }
                                    }
                                }
                            )
                            DetailTab.TIMELINE -> TabCharts(predictionId = prediction.id)
                            DetailTab.REASONING -> TabReasoning(comments = state.comments, onProfileClick = onProfileClick)
                            DetailTab.DISCOURSE -> TabDiscourse(
                                discourse = state.discourse,
                                onProfileClick = onProfileClick,
                                onPostDiscourse = { viewModel.postDiscourseMessage(it) }
                            )
                            DetailTab.RESOLUTION -> TabRules(prediction = prediction)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabPrediction(
    options: List<PredictionOption>,
    selectedOptionId: String?,
    hasCasted: Boolean,
    isCasting: Boolean,
    isLive: Boolean,
    reasoningText: String,
    messageState: String?,
    onOptionSelect: (String) -> Unit,
    onReasoningChange: (String) -> Unit,
    onCastSecond: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Select Outcome to Second", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            OutcomeBarsList(
                options = options,
                selectedOptionId = selectedOptionId,
                onOptionSelect = { if (isLive && !hasCasted) onOptionSelect(it) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Second Composer Section
        if (isLive && !hasCasted) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = EugeneShapes.card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Add your Reasoning (Required)", fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reasoningText,
                        onValueChange = onReasoningChange,
                        placeholder = { Text("Explain why you are seconding this outcome...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .testTag("second_composer_input"),
                        maxLines = 4
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onCastSecond,
                        enabled = selectedOptionId != null && reasoningText.isNotBlank() && !isCasting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_second_button"),
                        shape = CircleShape
                    ) {
                        if (isCasting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text("Confirm Second")
                        }
                    }
                }
            }
        } else if (hasCasted) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = EugeneShapes.card,
                modifier = Modifier.fillMaxWidth().testTag("cast_success_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Lock, contentDescription = "Locked", tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Prediction Cast Permanently. Immutable by design.", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TabCharts(predictionId: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.ShowChart, contentDescription = "Chart", modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Historical Distributions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Sparkline history is computed securely. No local rollup exists yet for this prediction.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun TabReasoning(comments: List<Comment>, onProfileClick: (String) -> Unit) {
    if (comments.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No reasons have been posted yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(comments) { comment ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = EugeneShapes.card,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable { onProfileClick(comment.authorUid) }
                            ) {
                                AsyncImage(
                                    model = comment.authorAvatarUrl,
                                    contentDescription = comment.authorName,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(comment.authorName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(comment.authorHandle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun TabDiscourse(
    discourse: List<DiscourseEntry>,
    onProfileClick: (String) -> Unit,
    onPostDiscourse: (String) -> Unit
) {
    var replyText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(discourse) { entry ->
                // Apply visual indentation based on nesting representation (Discourse entries support parenting)
                val indentation = if (entry.parentId != null) 24.dp else 0.dp
                Row(modifier = Modifier.fillMaxWidth().padding(start = indentation)) {
                    if (entry.parentId != null) {
                        Icon(
                            imageVector = Icons.Default.SubdirectoryArrowRight,
                            contentDescription = "Reply",
                            modifier = Modifier.size(16.dp).padding(top = 4.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = EugeneShapes.card,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = entry.authorAvatarUrl,
                                    contentDescription = entry.authorName,
                                    modifier = Modifier.size(24.dp).clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(entry.authorName, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(entry.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom discourse composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                placeholder = { Text("Add to Discourse...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("discourse_composer_input"),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (replyText.isNotBlank()) {
                        onPostDiscourse(replyText)
                        replyText = ""
                    }
                },
                modifier = Modifier.testTag("post_discourse_button")
            ) {
                Icon(Icons.Default.Send, contentDescription = "Post")
            }
        }
    }
}

@Composable
fun TabRules(prediction: com.example.domain.model.Prediction) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = EugeneShapes.card,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Resolution Rules & Conditions", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text(prediction.rulesDescription, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Link, contentDescription = "Source", tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text("Resolution Source Expected:", fontWeight = FontWeight.SemiBold)
                Text(prediction.resolutionSource, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
