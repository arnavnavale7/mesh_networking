package com.meshaid.app.ui.screens.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.meshaid.app.ui.theme.SosRed
import com.meshaid.app.ui.theme.WarningAmber

data class AssistantMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmergencyAiScreen() {
    var inputText by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<AssistantMessage>() }

    // Fallback guides for offline use when model weights are not loaded
    val emergencyGuides = remember {
        mapOf(
            "first aid" to "Ensure the scene is safe. Check responsiveness. Call for help. Start CPR if the person is not breathing (30 chest compressions, 2 rescue breaths).",
            "bleeding" to "Apply direct pressure with a clean cloth or bandage. Elevate the wound above the heart. Do not remove the cloth if soaked; add more layers over it.",
            "burn" to "Cool the burn under cool running water for 10-20 minutes. Do not apply ice, butter, or ointments. Cover loosely with a sterile, non-fluffy dressing.",
            "unconscious person" to "Check for breathing. If breathing, place in the recovery position on their side to keep the airway clear. If not breathing, begin CPR immediately.",
            "earthquake" to "Drop, Cover, and Hold On. Stay indoors under heavy furniture until shaking stops. Keep away from windows, bookcases, and power lines.",
            "flood" to "Move to higher ground immediately. Avoid walking, swimming, or driving through floodwaters. Turn off utilities if safe to do so.",
            "fire" to "Stay low to the ground to avoid smoke inhalation. Feel doors with the back of your hand before opening. Stop, Drop, and Roll if clothing catches fire.",
            "evacuation" to "Follow designated evacuation routes. Grab your emergency kit (water, food, first aid, radio). Check the offline map for active hazard points."
        )
    }

    val quickPrompts = listOf(
        "First Aid", "Bleeding", "Burn", "Unconscious Person",
        "Earthquake", "Flood", "Fire", "Evacuation"
    )

    fun handleSend(text: String) {
        if (text.isBlank()) return
        messages.add(AssistantMessage(text, isUser = true))
        inputText = ""

        val query = text.trim().lowercase()
        // Check for matches in our local emergency guide
        val matchedResponse = emergencyGuides.entries.firstOrNull { query.contains(it.key) }?.value

        if (matchedResponse != null) {
            messages.add(AssistantMessage(matchedResponse, isUser = false))
        } else {
            messages.add(
                AssistantMessage(
                    "Local AI model weights not loaded. Fallback instructions: Please use the quick-action guidance buttons above for offline instructions on common emergencies.",
                    isUser = false
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Safety Disclaimer Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = WarningAmber.copy(alpha = 0.15f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = WarningAmber
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Offline Assistant Guide",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Local LLM weights are currently not loaded. Running fallback guidelines. Avoid relying on AI for guaranteed medical truth. Verify safety rules manually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Quick Action Prompt Suggestions Grid
        Text(
            text = "Tap for Instant Guidelines:",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                SuggestionChip(
                    onClick = { handleSend(prompt) },
                    label = { Text(prompt) }
                )
            }
        }

        Divider(color = MaterialTheme.colorScheme.outlineVariant)

        // 3. Conversation Thread
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            if (messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillParentMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Emergency Assistant Offline",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Ask questions or click suggestions to view immediate first-aid instructions.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(messages) { message ->
                    AiChatBubble(message)
                }
            }
        }

        // 4. Chat Input Box
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask offline assistant...") },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            handleSend(inputText)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun AiChatBubble(message: AssistantMessage) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    val containerColor = if (message.isUser) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.secondaryContainer
    val contentColor = if (message.isUser) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSecondaryContainer

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (message.isUser) 16.dp else 4.dp,
                        bottomEnd = if (message.isUser) 4.dp else 16.dp
                    )
                )
                .background(containerColor)
                .padding(12.dp)
                .widthIn(max = 280.dp)
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor
            )
        }
    }
}
