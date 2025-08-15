package com.example.jijiexpress.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

data class ChatPreview(
    val chatId: String,
    val otherUserId: String,
    val otherUserName: String,
    val otherUserProfileImage: String? = null,
    val lastMessage: String,
    val lastMessageTime: Long,
    val productId: String,
    val productName: String,
    val productImage: String? = null,
    val unreadCount: Int = 0
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    navController: NavController,
    productId: String = "",
    currentUserId: String = "",
    otherUserId: String = "",
    otherUserName: String = "User",
    modifier: Modifier = Modifier
) {
    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    val database = FirebaseDatabase.getInstance()

    var chatPreviews by remember { mutableStateOf<List<ChatPreview>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Load chat previews if no specific chat is selected
    LaunchedEffect(currentUser?.uid, productId) {
        if (productId.isNotEmpty()) {
            // Specific chat view (not implemented here; requires separate UI)
            isLoading = false
            return@LaunchedEffect
        }

        if (currentUser == null) {
            errorMessage = "Please log in to view messages"
            isLoading = false
            return@LaunchedEffect
        }

        val chatsRef = database.reference.child("chats")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val previews = mutableListOf<ChatPreview>()

                for (chatSnapshot in snapshot.children) {
                    val chatId = chatSnapshot.key ?: continue
                    val chatData = chatSnapshot.value as? Map<String, Any> ?: continue

                    val participants = chatData["participants"] as? Map<String, Any> ?: continue
                    if (!participants.containsKey(currentUser.uid)) continue

                    val productId = chatData["productId"] as? String ?: ""
                    val productName = chatData["productName"] as? String ?: "Unknown Product"
                    val productImage = chatData["productImage"] as? String

                    val otherUserId = participants.keys.find { it != currentUser.uid } ?: continue
                    val otherUserData = participants[otherUserId] as? Map<String, Any> ?: continue
                    val otherUserName = otherUserData["name"] as? String ?: "Unknown User"
                    val otherUserProfileImage = otherUserData["profileImage"] as? String

                    val messagesData = chatData["messages"] as? Map<String, Any>
                    var lastMessage = "No messages yet"
                    var lastMessageTime = 0L
                    var unreadCount = 0

                    if (messagesData != null) {
                        val messages = messagesData.values.mapNotNull { it as? Map<String, Any> }
                        val sortedMessages = messages.sortedByDescending {
                            (it["timestamp"] as? Long) ?: 0L
                        }

                        if (sortedMessages.isNotEmpty()) {
                            val lastMsg = sortedMessages.first()
                            lastMessage = lastMsg["message"] as? String ?: "No message"
                            lastMessageTime = lastMsg["timestamp"] as? Long ?: 0L
                            unreadCount = sortedMessages.count { msg ->
                                val senderId = msg["senderId"] as? String
                                val isRead = msg["isRead"] as? Boolean ?: false
                                senderId != currentUser.uid && !isRead
                            }
                        }
                    }

                    previews.add(
                        ChatPreview(
                            chatId = chatId,
                            otherUserId = otherUserId,
                            otherUserName = otherUserName,
                            otherUserProfileImage = otherUserProfileImage,
                            lastMessage = lastMessage,
                            lastMessageTime = lastMessageTime,
                            productId = productId,
                            productName = productName,
                            productImage = productImage,
                            unreadCount = unreadCount
                        )
                    )
                }

                chatPreviews = previews.sortedByDescending { it.lastMessageTime }
                isLoading = false
            }

            override fun onCancelled(databaseError: DatabaseError) {
                errorMessage = "Failed to load messages: ${databaseError.message}"
                isLoading = false
            }
        }

        chatsRef.addValueEventListener(listener)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Messages",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                errorMessage != null -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            text = errorMessage!!,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                chatPreviews.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.Message,
                            contentDescription = null,
                            modifier = Modifier.size(80.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No messages yet",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Start chatting with sellers about products you're interested in",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(chatPreviews) { chatPreview ->
                            MessagePreviewItem(
                                chatPreview = chatPreview,
                                onClick = {
                                    navController.navigate(
                                        "messages/${chatPreview.productId}/${currentUser?.uid}/${chatPreview.otherUserId}/${chatPreview.otherUserName}"
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessagePreviewItem(
    chatPreview: ChatPreview,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                if (chatPreview.otherUserProfileImage != null) {
                    AsyncImage(
                        model = chatPreview.otherUserProfileImage,
                        contentDescription = "Profile picture",
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                if (chatPreview.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                            .align(Alignment.TopEnd),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (chatPreview.unreadCount > 9) "9+" else chatPreview.unreadCount.toString(),
                            color = MaterialTheme.colorScheme.onError,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = chatPreview.otherUserName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (chatPreview.lastMessageTime > 0) {
                        Text(
                            text = formatTime(chatPreview.lastMessageTime),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "About: ${chatPreview.productName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = chatPreview.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (chatPreview.productImage != null) {
                AsyncImage(
                    model = chatPreview.productImage,
                    contentDescription = "Product image",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

private fun formatTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60_000 -> "Now"
        diff < 3600_000 -> "${diff / 60_000}m"
        diff < 86400_000 -> "${diff / 3600_000}h"
        diff < 604800_000 -> "${diff / 86400_000}d"
        else -> {
            val dateFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
            dateFormat.format(Date(timestamp))
        }
    }
}