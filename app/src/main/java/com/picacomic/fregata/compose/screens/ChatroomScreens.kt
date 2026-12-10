package com.picacomic.fregata.compose.screens

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.picacomic.fregata.compose.components.PicaImageUrl
import com.picacomic.fregata.compose.components.PicaTag

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.picacomic.fregata.compose.components.PicaChoiceRow
import com.picacomic.fregata.compose.viewmodels.SYSTEM_NOTICE
import android.Manifest
import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertEmoticon
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.picacomic.fregata.R
import com.picacomic.fregata.compose.PicaComposeTheme
import com.picacomic.fregata.compose.components.PicaEmptyState
import com.picacomic.fregata.compose.components.PicaLoadingIndicator
import com.picacomic.fregata.compose.components.PicaSwitchListItem
import com.picacomic.fregata.compose.components.picaSegmentShape
import com.picacomic.fregata.compose.components.PicaTabRow
import com.picacomic.fregata.compose.viewmodels.ChatroomListViewModel
import com.picacomic.fregata.compose.viewmodels.ChatroomViewModel
import com.picacomic.fregata.objects.ChatMessageObject
import com.picacomic.fregata.objects.ChatroomListObject
import com.picacomic.fregata.objects.responses.ChatroomBlacklistObject
import com.picacomic.fregata.utils.e
import com.picacomic.fregata.utils.g
import com.picacomic.fregata.utils.views.AlertDialogCenter
import java.io.IOException
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatroomListScreen(
    onBack: () -> Unit,
    onRoomClick: (ChatroomListObject) -> Unit,
    onAllRoomsClick: (List<ChatroomListObject>) -> Unit,
    onCustomPicaAppClick: () -> Unit = {},
    viewModel: ChatroomListViewModel? = null,
) {
    PicaComposeTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.title_chatroom),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = MaterialTheme.colorScheme.surface,
        ) { padding ->
            ChatroomListContent(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                onRoomClick = onRoomClick,
                onAllRoomsClick = onAllRoomsClick,
                onCustomPicaAppClick = onCustomPicaAppClick,
                viewModel = viewModel,
            )
        }
    }
}

@Composable
fun ChatroomListContent(
    modifier: Modifier = Modifier,
    onRoomClick: (ChatroomListObject) -> Unit,
    onAllRoomsClick: (List<ChatroomListObject>) -> Unit,
    onCustomPicaAppClick: () -> Unit = {},
    viewModel: ChatroomListViewModel? = null,
) {
    val context = LocalContext.current
    val inPreview = LocalInspectionMode.current
    val vm: ChatroomListViewModel? = if (inPreview) null else viewModel ?: viewModel()
    val previewRooms = rememberChatroomPreviewRooms()

    LaunchedEffect(vm) {
        if (!inPreview) {
            vm?.loadRooms(force = true)
        }
    }

    LaunchedEffect(vm?.errorEvent) {
        val model = vm ?: return@LaunchedEffect
        if (model.errorEvent <= 0) return@LaunchedEffect
        val code = model.errorCode
        if (code != null) {
            com.picacomic.fregata.b.c(context, code, model.errorBody.orEmpty()).dN()
        } else {
            com.picacomic.fregata.b.c(context).dN()
        }
    }

    val rooms = if (inPreview) previewRooms else vm?.rooms.orEmpty()
    when {
        !inPreview && vm?.isLoading == true && rooms.isEmpty() -> PicaLoadingIndicator()
        rooms.isEmpty() -> PicaEmptyState(message = "暂无聊天室")
        else -> LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(
                rooms,
                key = { index, item -> stableLazyKey("chatroom", index, item.url, item.title) },
            ) { _, room ->
                ChatroomListItem(room = room) {
                    if (room.url.equals("allchatroom", ignoreCase = true)) {
                        onAllRoomsClick(
                            rooms.filterNot {
                                it.url.equals("allchatroom", ignoreCase = true) ||
                                    it.url.equals("custompicaapp", ignoreCase = true)
                            },
                        )
                    } else if (room.url.equals("custompicaapp", ignoreCase = true)) {
                        onCustomPicaAppClick()
                    } else {
                        onRoomClick(room)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatroomContainerScreen(
    rooms: List<ChatroomListObject>,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable(rooms.size) { mutableIntStateOf(0) }
    val safeRooms = rooms.ifEmpty { rememberChatroomPreviewRooms() }
    val currentRoom = safeRooms[selectedTab.coerceIn(safeRooms.indices)]

    val chat: ChatroomViewModel = viewModel(key = "chatroom_${currentRoom.url.orEmpty()}")

    LaunchedEffect(Unit) {
        AlertDialogCenter.chatroomRules(context)
    }

    PicaComposeTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            ChatTitle(stringResource(R.string.title_chatroom), chat)
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        scrollBehavior = scrollBehavior,
                    )
                    PicaTabRow(
                        selectedTabIndex = selectedTab,
                        tabs = safeRooms.mapIndexed { index, room ->
                            room.title.orEmpty().ifBlank { "Room ${index + 1}" }
                        },
                        onTabSelected = { selectedTab = it },
                        topAppBarState = scrollBehavior.state,
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        ) { padding ->
            androidx.compose.runtime.key(currentRoom.url) {
                ChatroomContent(
                    roomUrl = currentRoom.url,
                    viewModel = chat,
                    modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatroomScreen(
    roomTitle: String,
    roomUrl: String?,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val chat: ChatroomViewModel = viewModel(key = "chatroom_${roomUrl.orEmpty()}")
    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) {
        AlertDialogCenter.chatroomRules(context)
    }
    PicaComposeTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    title = {
                        ChatTitle(roomTitle.ifBlank { stringResource(R.string.title_chatroom) }, chat)
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = MaterialTheme.colorScheme.surface,
        ) { padding ->
            ChatroomContent(
                roomUrl = roomUrl,
                viewModel = chat,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding(),
            )
        }
    }
}

@Composable
private fun ChatroomContent(
    roomUrl: String?,
    modifier: Modifier = Modifier,
    viewModel: ChatroomViewModel,
) {
    val context = LocalContext.current
    val inPreview = LocalInspectionMode.current
    val messages = if (inPreview) rememberChatroomPreviewMessages() else viewModel.messages
    var choosingMention by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var previewImage by remember { mutableStateOf<String?>(null) }
    val audioController = remember(context, inPreview, viewModel) {
        ChatroomAudioController(
            context = context,
            onRecorded = { base64 -> if (!inPreview) viewModel.sendAudio(base64) },
            onToast = { text -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show() },
        )
    }
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null || inPreview) return@rememberLauncherForActivityResult
        val encoded = g.f(g.b(context, uri))
        if (encoded.isNotBlank()) {
            viewModel.sendImage(encoded)
        } else {
            Toast.makeText(context, R.string.chatroom_send_image, Toast.LENGTH_SHORT).show()
        }
    }
    val recordPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) audioController.startRecording() else Toast.makeText(context, "No Permission", Toast.LENGTH_SHORT).show()
    }

    ChatSessionLifecycleEffect(
        session = if (inPreview) null else viewModel,
        onStart = { viewModel.start(roomUrl) },
        onLeave = viewModel::leavePage,
    )

    DisposableEffect(audioController) {
        onDispose { audioController.release() }
    }

    ChatroomSpeechEffect(
        latestMessage = messages.firstOrNull(),
        enabled = !inPreview && viewModel.speechEnabled,
        withName = viewModel.speechWithName,
        language = viewModel.speechLanguage,
        myUserId = viewModel.userProfile?.userId,
    )

    LaunchedEffect(viewModel.errorEvent) {
        if (inPreview || viewModel.errorEvent <= 0) return@LaunchedEffect
        val code = viewModel.errorCode
        if (code != null) {
            com.picacomic.fregata.b.c(context, code, viewModel.errorBody.orEmpty()).dN()
        } else {
            com.picacomic.fregata.b.c(context).dN()
        }
    }

    LaunchedEffect(viewModel.messageEvent) {
        if (inPreview || viewModel.messageEvent <= 0) return@LaunchedEffect
        Toast.makeText(context, viewModel.messageText.orEmpty(), Toast.LENGTH_SHORT).show()
    }

    Column(modifier = modifier) {
        if (!inPreview && !viewModel.isConnected) {
            TextButton(onClick = viewModel::reconnect, enabled = !viewModel.isLoading) {
                Text(if (viewModel.isLoading) "正在加载聊天室资料" else "重新连接聊天室")
            }
        }
        if (viewModel.nightMode) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.18f),
            ) {
                Text(
                    text = stringResource(R.string.chatroom_setting_night_mode),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        ChatroomContextBar(
            replyName = viewModel.replyName,
            atText = viewModel.atText,
            privateTo = viewModel.privateTo?.name.orEmpty(),
            selectedName = viewModel.selectedTarget?.name.orEmpty(),
            onClear = viewModel::clearReplyAndAt,
        )
        if (showAdminPanel) {
            ChatroomAdminPanel(
                selectedName = viewModel.selectedTarget?.name.orEmpty(),
                onMute = viewModel::muteSelected,
                onSetAvatar = viewModel::setAvatarSelected,
                onSetAvatarExtra = viewModel::setAvatarExtraSelected,
                onChangeTitle = viewModel::changeTitleSelected,
                onToggleTime = { enabled ->
                    viewModel.toggleTime(viewModel.userProfile?.email.orEmpty(), enabled)
                },
                onToggleImage = { enabled ->
                    viewModel.toggleImage(viewModel.userProfile?.email.orEmpty(), enabled)
                },
                onAiTalk = viewModel::startAiTalk,
                onStopAi = viewModel::stopAiTalk,
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                reverseLayout = true,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(
                    messages,
                    key = { index, item -> stableLazyKey("chat_message", index, item.uniqueId, item.userId, item.message, item.name) },
                ) { _, item ->
                    ChatroomMessageBubble(
                        item = item,
                        isMine = !item.userId.isNullOrBlank() && item.userId == viewModel.userProfile?.userId,
                        onReply = { if (viewModel.isPublicChannel) viewModel.setReplyTarget(item) else viewModel.setPrivateTarget(item) },
                        onImageClick = {
                            if (item.type == 11 && !item.at.isNullOrBlank()) {
                                g.A(context, item.at)
                            } else {
                                previewImage = item.image
                            }
                        },
                        onAudioClick = { audioController.playBase64(item.audio.orEmpty()) },
                    )
                }
            }
            var visible by remember(viewModel) { mutableStateOf(false) }
            LaunchedEffect(viewModel, viewModel.connectionEvent) {
                val stamp = viewModel.connectionEvent
                val remaining = stamp + 2500L - android.os.SystemClock.elapsedRealtime()
                visible = stamp > 0 && remaining > 0 && viewModel.connectionNotice != null
                if (visible) {
                    kotlinx.coroutines.delay(remaining)
                    visible = false
                }
            }
            androidx.compose.animation.AnimatedVisibility(visible && viewModel.connectionNotice != null, Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                enter = androidx.compose.animation.fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    androidx.compose.animation.slideInVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { -it / 2 },
                exit = androidx.compose.animation.fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(viewModel.connectionNotice.orEmpty(), Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        ChatroomInputBar(
            value = if (inPreview) "" else viewModel.input,
            onValueChange = viewModel::updateInput,
            onSend = viewModel::cr,
            enabled = inPreview || (viewModel.userProfile != null && viewModel.isConnected),
            isPublicChannel = viewModel.isPublicChannel,
            onChannelChange = viewModel::updatePublicChannel,
            onEmojiClick = viewModel::appendEmoji,
            onMentionClick = { choosingMention = true },
            onCommandClick = {
                viewModel.updateInput("@指令")
                viewModel.cr()
            },
            onImageClick = {
                imagePickerLauncher.launch("image/*")
            },
            onAudioClick = {
                if (audioController.isRecording) {
                    audioController.stopRecording()
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                    context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                } else {
                    audioController.startRecording()
                }
            },
            isRecording = audioController.isRecording,
            onSettingsClick = { showSettingsDialog = true },
            adminMode = viewModel.adminMode,
            showAdminPanel = showAdminPanel,
            onAdminToggle = { showAdminPanel = !showAdminPanel },
        )
    }

    if (choosingMention) {
        val participants = messages.filter { !it.userId.isNullOrBlank() && !it.name.isNullOrBlank() }.distinctBy { it.userId }
        AlertDialog(onDismissRequest = { choosingMention = false }, title = { Text("提及聊天成员") },
            text = {
                if (participants.isEmpty()) Text("暂无发言成员")
                else LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(participants.size) { index ->
                        val member = participants[index]
                        TextButton(onClick = {
                            if (viewModel.isPublicChannel) viewModel.setReplyTarget(member) else viewModel.setPrivateTarget(member)
                            choosingMention = false
                        }, modifier = Modifier.fillMaxWidth()) { Text(member.name.orEmpty()) }
                    }
                }
            }, confirmButton = { TextButton({ choosingMention = false }) { Text(stringResource(R.string.cancel)) } })
    }
    if (showSettingsDialog) {
        ChatroomSettingsDialog(
            viewModel = viewModel,
            onDismiss = { showSettingsDialog = false },
            onRefreshProfile = { viewModel.cd() },
        )
    }

    previewImage?.let { image ->
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            onDismissRequest = { previewImage = null },
            confirmButton = {
                TextButton(onClick = { previewImage = null }) { Text(stringResource(R.string.ok)) }
            },
            text = {
                PicaImageUrl(
                    imageUrl = image,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 520.dp),
                )
            },
        )
    }
}

@Composable
private fun ChatTitle(title: String, chat: ChatroomViewModel) {
    Column {
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(if (chat.onlineCount.isNotBlank()) "${chat.onlineCount} 人在线" else stringResource(if (chat.isConnected) R.string.chatroom_setting_running else R.string.loading_chat),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ChatroomMessageBubble(
    item: ChatMessageObject,
    isMine: Boolean,
    onReply: () -> Unit,
    onImageClick: () -> Unit,
    onAudioClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    if (item.type == SYSTEM_NOTICE || (item.userId.isNullOrBlank() && !item.message.isNullOrBlank() &&
            (item.name == "聊天室提示" || item.message.startsWith("聊天室提示")))) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(shape = RoundedCornerShape(16.dp), color = colors.surfaceContainerLowest) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = colors.tertiary, modifier = Modifier.size(18.dp))
                    Text(item.message.orEmpty(), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        return
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start) {
        Card(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(if (isMine) 20.dp else 4.dp, if (isMine) 4.dp else 20.dp, 20.dp, 20.dp),
            colors = CardDefaults.cardColors(containerColor = if (isMine) colors.primaryContainer else colors.surfaceContainer,
                contentColor = if (isMine) colors.onPrimaryContainer else colors.onSurface),
        ) {
            Column(Modifier.clickable(onClick = onReply).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.name.orEmpty().ifBlank { "Pica" }, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    if (!item.title.isNullOrBlank()) {
                        Surface(shape = RoundedCornerShape(6.dp),
                            color = if (item.isVerified) colors.tertiaryContainer else colors.secondaryContainer) {
                            Text(item.title, Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (!item.replyName.isNullOrBlank() || !item.reply.isNullOrBlank()) {
                    Row(Modifier.clip(RoundedCornerShape(10.dp)).background(colors.surfaceContainerHigh).height(IntrinsicSize.Min)) {
                        Spacer(Modifier.width(3.dp).fillMaxHeight().background(colors.primary))
                        Text(listOf(item.replyName, item.reply).filterNot { it.isNullOrBlank() }.joinToString(" · "),
                            Modifier.padding(horizontal = 8.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                when {
                    !item.message.isNullOrBlank() -> Text(
                        text = item.message,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    !item.image.isNullOrBlank() -> PicaImageUrl(
                        imageUrl = item.image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 260.dp)
                            .clickable(onClick = onImageClick),
                    )
                    !item.audio.isNullOrBlank() -> AssistChip(
                        onClick = onAudioClick,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text(stringResource(R.string.chatroom_send_audio)) },
                    )
                    else -> Text(
                        text = stringResource(R.string.chatroom_send_ads),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatroomInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    enabled: Boolean,
    isPublicChannel: Boolean,
    onChannelChange: (Boolean) -> Unit,
    onEmojiClick: (Int) -> Unit,
    onMentionClick: () -> Unit,
    onCommandClick: () -> Unit,
    onImageClick: () -> Unit,
    onAudioClick: () -> Unit,
    isRecording: Boolean,
    onSettingsClick: () -> Unit,
    adminMode: Boolean,
    showAdminPanel: Boolean,
    onAdminToggle: () -> Unit,
) {
    var showEmoji by remember { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PicaChoiceRow(listOf("公聊", "私聊"), if (isPublicChannel) 0 else 1, { onChannelChange(it == 0) })
                IconButton(onClick = onCommandClick, enabled = enabled) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "聊天室指令")
                }
                IconButton(onClick = onImageClick, enabled = enabled && isPublicChannel) {
                    Icon(Icons.Filled.Image, contentDescription = stringResource(R.string.chatroom_control_image_title))
                }
                IconButton(onClick = onAudioClick, enabled = enabled && (isPublicChannel || isRecording)) {
                    Icon(
                        Icons.Filled.Mic,
                        contentDescription = stringResource(
                            if (isRecording) R.string.chatroom_stop_recording else R.string.chatroom_start_recording,
                        ),
                        tint = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.chatroom_setting_title))
                }
                if (adminMode) {
                    PicaTag(
                        selected = showAdminPanel,
                        onClick = onAdminToggle,
                        text = stringResource(R.string.chatroom_setting_control_panel),
                    )
                }
            }
            if (showEmoji) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    chatroomEmojiCodes.take(12).forEach { code ->
                        AssistChip(
                            onClick = { onEmojiClick(code) },
                            label = { Text(String(Character.toChars(code))) },
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextField(
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, disabledIndicatorColor = Color.Transparent),
                    leadingIcon = { IconButton(onMentionClick, enabled = enabled) { Icon(Icons.Filled.AlternateEmail, "提及") } },
                    trailingIcon = { IconButton({ showEmoji = !showEmoji }) { Icon(Icons.Filled.InsertEmoticon, stringResource(if (showEmoji) R.string.chatroom_hide_emoji else R.string.chatroom_show_emoji)) } },
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.chatroom_message_placeholder)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (enabled && value.isNotBlank()) {
                                onSend()
                            }
                        },
                    ),
                )
                val canSend = enabled && value.isNotBlank()
                val sendColor by animateColorAsState(if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    MaterialTheme.motionScheme.fastEffectsSpec())
                IconButton(
                    onClick = onSend,
                    enabled = canSend,
                    modifier = Modifier.background(sendColor, CircleShape),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary, disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "发送",
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatroomContextBar(
    replyName: String,
    atText: String,
    privateTo: String,
    selectedName: String,
    onClear: () -> Unit,
) {
    if (replyName.isBlank() && atText.isBlank() && privateTo.isBlank() && selectedName.isBlank()) return
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = listOfNotNull(
                    privateTo.takeIf { it.isNotBlank() }?.let { "私聊 · $it" },
                    selectedName.takeIf { it.isNotBlank() }?.let { "对象 · $it" },
                    replyName.takeIf { it.isNotBlank() }?.let { "回复 · $it" },
                    atText.takeIf { it.isNotBlank() },
                ).joinToString("  "),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onClear) {
                Icon(Icons.Filled.Close, contentDescription = null)
            }
        }
    }
}

@Composable
private fun ChatroomAdminPanel(
    selectedName: String,
    onMute: (Int) -> Unit,
    onSetAvatar: (Int) -> Unit,
    onSetAvatarExtra: (Int) -> Unit,
    onChangeTitle: (String) -> Unit,
    onToggleTime: (Boolean) -> Unit,
    onToggleImage: (Boolean) -> Unit,
    onAiTalk: (intervalSeconds: Int, text: String) -> Unit,
    onStopAi: () -> Unit,
) {
    val blockLabels = stringArrayResource(R.array.block_time)
    val blockMinutes = intArrayOf(0, 1, 5, 15, 30, 60, 180, 1440, 4320, 10080)
    val avatarLabels = stringArrayResource(R.array.avatar)
    var titleDialog by remember { mutableStateOf(false) }
    var avatarExtraDialog by remember { mutableStateOf(false) }
    var aiDialog by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var intervalInput by remember { mutableStateOf("") }

    Surface(color = MaterialTheme.colorScheme.tertiaryContainer) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (selectedName.isBlank()) "Control Panel" else "Target: $selectedName",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                blockLabels.take(blockMinutes.size).forEachIndexed { index, label ->
                    AssistChip(onClick = { onMute(blockMinutes[index]) }, label = { Text(label) })
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                avatarLabels.forEachIndexed { index, label ->
                    AssistChip(
                        onClick = {
                            if (index < 7) onSetAvatar(index + 1) else avatarExtraDialog = true
                        },
                        label = { Text(label) },
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(shapes = ButtonDefaults.shapes(), onClick = { titleDialog = true }) { Text(stringResource(R.string.alert_action_change_title)) }
                FilledTonalButton(shapes = ButtonDefaults.shapes(), onClick = { onToggleTime(true) }) { Text("Time ON") }
                FilledTonalButton(shapes = ButtonDefaults.shapes(), onClick = { onToggleTime(false) }) { Text("Time OFF") }
                FilledTonalButton(shapes = ButtonDefaults.shapes(), onClick = { onToggleImage(true) }) { Text("Image ON") }
                FilledTonalButton(shapes = ButtonDefaults.shapes(), onClick = { onToggleImage(false) }) { Text("Image OFF") }
                FilledTonalButton(shapes = ButtonDefaults.shapes(), onClick = { aiDialog = true }) { Text(stringResource(R.string.alert_action_ai_script_title)) }
                TextButton(onClick = onStopAi) { Text("Stop AI") }
            }
        }
    }

    if (titleDialog) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            onDismissRequest = { titleDialog = false },
            title = { Text(stringResource(R.string.alert_action_change_title)) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onChangeTitle(input)
                    input = ""
                    titleDialog = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { titleDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (avatarExtraDialog) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            onDismissRequest = { avatarExtraDialog = false },
            title = { Text(stringResource(R.string.profile_edit_avatar)) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter(Char::isDigit) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetAvatarExtra(input.toIntOrNull() ?: -1)
                    input = ""
                    avatarExtraDialog = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { avatarExtraDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (aiDialog) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            onDismissRequest = { aiDialog = false },
            title = { Text(stringResource(R.string.alert_action_ai_script_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = intervalInput,
                        onValueChange = { intervalInput = it.filter(Char::isDigit) },
                        label = { Text("Seconds") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("Message") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAiTalk(intervalInput.toIntOrNull() ?: 0, input)
                    input = ""
                    intervalInput = ""
                    aiDialog = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { aiDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun ChatroomSettingsDialog(
    viewModel: ChatroomViewModel,
    onDismiss: () -> Unit,
    onRefreshProfile: () -> Unit,
) {
    val context = LocalContext.current
    var nightMode by rememberSaveable { mutableStateOf(viewModel.nightMode) }
    var showTimestamp by rememberSaveable { mutableStateOf(viewModel.showTimestamp) }
    var fixImageSize by rememberSaveable { mutableStateOf(viewModel.fixImageSize) }
    var hideAvatar by rememberSaveable { mutableStateOf(viewModel.hideAvatar) }
    var speechEnabled by rememberSaveable { mutableStateOf(viewModel.speechEnabled) }
    var speechWithName by rememberSaveable { mutableStateOf(viewModel.speechWithName) }
    var speechLanguage by rememberSaveable { mutableStateOf(viewModel.speechLanguage) }
    var maxMessages by rememberSaveable { mutableStateOf(e.W(context).toString()) }
    var adsInterval by rememberSaveable { mutableStateOf(viewModel.adsIntervalSeconds.toString()) }
    var messageColorReverse by rememberSaveable { mutableStateOf(viewModel.messageColorReverse.toString()) }
    var customProfile by rememberSaveable { mutableStateOf("") }
    var showBlacklist by remember { mutableStateOf(false) }
    val languages = listOf(
        "chinese" to stringResource(R.string.chatroom_setting_speech_language_chinese),
        "cantonese" to stringResource(R.string.chatroom_setting_speech_language_cantonese),
        "japanese" to stringResource(R.string.chatroom_setting_speech_language_japanese),
        "english" to stringResource(R.string.chatroom_setting_speech_language_english),
    )

    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chatroom_setting_title)) },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 560.dp),
            ) {
                item {
                    Text(
                        text = viewModel.userProfile?.let {
                            "${it.name.orEmpty()}\n${stringResource(R.string.level)}${it.level} (${it.exp}/${g.Z(it.level + 1)})"
                        }.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                item {
                    TextButton(onClick = onRefreshProfile) {
                        Text(stringResource(R.string.profile_edit_update))
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PicaSwitchListItem(
                            label = stringResource(R.string.chatroom_setting_night_mode),
                            checked = nightMode,
                            onCheckedChange = { nightMode = it },
                            segmentShape = picaSegmentShape(0, 5),
                        )
                        PicaSwitchListItem(
                            label = stringResource(R.string.chatroom_setting_timestamp),
                            checked = showTimestamp,
                            onCheckedChange = { showTimestamp = it },
                            segmentShape = picaSegmentShape(1, 5),
                        )
                        PicaSwitchListItem(
                            label = stringResource(R.string.chatroom_setting_fix_image_size),
                            checked = fixImageSize,
                            onCheckedChange = { fixImageSize = it },
                            segmentShape = picaSegmentShape(2, 5),
                        )
                        PicaSwitchListItem(
                            label = stringResource(R.string.chatroom_setting_hide_all_avatar),
                            checked = hideAvatar,
                            onCheckedChange = { hideAvatar = it },
                            segmentShape = picaSegmentShape(3, 5),
                        )
                        PicaSwitchListItem(
                            label = stringResource(R.string.chatroom_setting_speech),
                            checked = speechEnabled,
                            onCheckedChange = { speechEnabled = it },
                            segmentShape = picaSegmentShape(4, 5),
                        )
                        PicaSwitchListItem(
                            label = stringResource(R.string.chatroom_setting_speech_with_name),
                            checked = speechWithName,
                            onCheckedChange = { speechWithName = it },
                            segmentShape = picaSegmentShape(5, 5),
                        )
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(languages) { _, item ->
                            PicaTag(
                                selected = speechLanguage == item.first,
                                onClick = { speechLanguage = item.first },
                                text = item.second,
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = maxMessages,
                        onValueChange = { maxMessages = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.chatroom_setting_max_message_size)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
                item {
                    OutlinedTextField(
                        value = messageColorReverse,
                        onValueChange = { messageColorReverse = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.chatroom_setting_message_color_reverse)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
                if (viewModel.adminMode) {
                    item {
                        OutlinedTextField(
                            value = adsInterval,
                            onValueChange = { adsInterval = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.chatroom_setting_ads_interval)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = customProfile,
                            onValueChange = { customProfile = it },
                            label = { Text(stringResource(R.string.chatroom_setting_control_panel)) },
                            singleLine = true,
                        )
                    }
                }
                item {
                    TextButton(onClick = { showBlacklist = true }) {
                        Text("${stringResource(R.string.chatroom_setting_blacklist)} (${viewModel.blacklist.size})")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    viewModel.updateChatroomSettings(
                        nightMode = nightMode,
                        showTimestamp = showTimestamp,
                        fixImageSize = fixImageSize,
                        hideAvatar = hideAvatar,
                        maxMessages = maxMessages.toIntOrNull() ?: 100,
                        speechEnabled = speechEnabled,
                        speechWithName = speechWithName,
                        speechLanguage = speechLanguage,
                        messageColorReverse = messageColorReverse.toIntOrNull() ?: 70,
                        adsIntervalSeconds = adsInterval.toIntOrNull() ?: 30,
                        customProfileText = customProfile,
                    )
                    onDismiss()
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )

    if (showBlacklist) {
        ChatroomBlacklistDialog(
            blacklist = viewModel.blacklist,
            onRemove = viewModel::removeBlacklistAt,
            onClear = viewModel::clearBlacklist,
            onDismiss = { showBlacklist = false },
        )
    }
}

@Composable
private fun ChatroomBlacklistDialog(
    blacklist: List<ChatroomBlacklistObject>,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val selected = remember(blacklist.size) { mutableStateListOf<Int>() }
    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chatroom_setting_blacklist_clear)) },
        text = {
            if (blacklist.isEmpty()) {
                Text(stringResource(R.string.chatroom_setting_blacklist_empty))
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(blacklist) { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(picaSegmentShape(index, blacklist.lastIndex))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .toggleable(
                                    value = index in selected,
                                    role = Role.Checkbox,
                                    onValueChange = { checked ->
                                        if (checked) selected.add(index) else selected.remove(index)
                                    },
                                )
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(
                                checked = selected.contains(index),
                                onCheckedChange = null,
                            )
                            Text(
                                text = item.username.orEmpty(),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    selected.sortedDescending().forEach(onRemove)
                    onDismiss()
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        onClear()
                        onDismiss()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.chatroom_setting_blacklist_clear_all),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

@Composable
private fun ChatroomSpeechEffect(
    latestMessage: ChatMessageObject?,
    enabled: Boolean,
    withName: Boolean,
    language: String,
    myUserId: String?,
) {
    val context = LocalContext.current
    val tts = remember { TextToSpeech(context) {} }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }
    LaunchedEffect(language) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                tts.language = com.picacomic.fregata.c.b.aD(language)
            } catch (_: Exception) {
            }
        }
    }
    LaunchedEffect(latestMessage, enabled, withName, myUserId) {
        val message = latestMessage ?: return@LaunchedEffect
        if (!enabled || message.userId == myUserId || Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return@LaunchedEffect
        val content = when {
            !message.message.isNullOrBlank() -> message.message.orEmpty()
            !message.image.isNullOrBlank() -> "發了一張圖片"
            !message.audio.isNullOrBlank() -> "發了一段語音"
            else -> return@LaunchedEffect
        }
        val speech = if (withName) "：${message.name.orEmpty()}$content" else content
        try {
            tts.speak(speech, TextToSpeech.QUEUE_FLUSH, null, "chatroom_${message.uniqueId}_${message.message}")
        } catch (_: Exception) {
        }
    }
}

private class ChatroomAudioController(
    private val context: Context,
    private val onRecorded: (String) -> Unit,
    private val onToast: (String) -> Unit,
) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var recordingFile: File? = null
    private var playbackFile: File? = null
    private var startedAt = 0L
    var isRecording by mutableStateOf(false)
        private set

    fun startRecording() {
        if (isRecording) return
        releaseRecorder()
        deleteRecordingFile()
        releasePlayer()
        try {
            val output = File.createTempFile("chat_record_", ".3gp", context.cacheDir)
            recordingFile = output
            val next = MediaRecorder()
            recorder = next
            next.setAudioSource(MediaRecorder.AudioSource.MIC)
            next.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            next.setOutputFile(output.absolutePath)
            next.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
            next.prepare()
            next.start()
            startedAt = System.currentTimeMillis()
            isRecording = true
            onToast(context.getString(R.string.chatroom_recording))
        } catch (_: IOException) {
            recordingFailed()
        } catch (_: RuntimeException) {
            recordingFailed()
        }
    }

    fun stopRecording() {
        if (!isRecording) return
        val elapsed = System.currentTimeMillis() - startedAt
        val output = recordingFile
        var stopped = false
        try {
            recorder?.stop()
            stopped = true
        } catch (_: RuntimeException) {
            onToast("录音失败，请重试")
        } finally {
            releaseRecorder()
        }
        try {
            if (stopped && elapsed >= 1000L && output != null) {
                val bytes = output.readBytes()
                if (bytes.isNotEmpty()) onRecorded(Base64.encodeToString(bytes, Base64.DEFAULT))
            }
        } catch (_: IOException) {
            onToast("读取录音失败，请重试")
        } finally {
            deleteRecordingFile()
        }
    }

    fun playBase64(audio: String) {
        if (audio.isBlank()) return
        releasePlayer()
        try {
            val bytes = Base64.decode(audio, Base64.DEFAULT)
            require(bytes.isNotEmpty()) { "Empty audio" }
            val output = File.createTempFile("chat_play_", ".3gp", context.cacheDir)
            playbackFile = output
            output.writeBytes(bytes)
            val next = MediaPlayer()
            player = next
            next.setDataSource(output.absolutePath)
            next.prepare()
            next.setOnCompletionListener {
                if (player === it) releasePlayer()
            }
            next.setOnErrorListener { failedPlayer, _, _ ->
                if (player === failedPlayer) {
                    releasePlayer()
                    onToast("语音损坏或无法播放")
                }
                true
            }
            next.start()
        } catch (_: IOException) {
            playbackFailed()
        } catch (_: RuntimeException) {
            playbackFailed()
        }
    }

    fun release() {
        releaseRecorder()
        deleteRecordingFile()
        releasePlayer()
    }

    private fun recordingFailed() {
        releaseRecorder()
        deleteRecordingFile()
        onToast("录音失败，请重试")
    }

    private fun playbackFailed() {
        releasePlayer()
        onToast("语音损坏或无法播放")
    }

    private fun deleteRecordingFile() {
        recordingFile?.delete()
        recordingFile = null
    }

    private fun releaseRecorder() {
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        isRecording = false
    }

    private fun releasePlayer() {
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
        playbackFile?.delete()
        playbackFile = null
    }
}

@Composable
private fun ChatroomListItem(
    room: ChatroomListObject,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PicaImageUrl(
                imageUrl = room.avatar,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = room.description.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
    }
}

private fun rememberChatroomPreviewRooms(): List<ChatroomListObject> {
    return listOf(
        ChatroomListObject(null, "全部聊天室", "进入所有聊天室", "allchatroom"),
        ChatroomListObject(null, "哔咔大厅", "随便聊聊天吧", "https://chat.picacomic.com"),
    )
}

private fun rememberChatroomPreviewMessages(): List<ChatMessageObject> {
    return listOf(
        ChatMessageObject("1", "1", 12, "", "", "Miracle", "萌新", "f", "android", "", "", "", "", "新的 Compose 聊天室上线", "", "", "", 3, false, null, null, null, null),
        ChatMessageObject("2", "2", 8, "", "", "Pica", "绅士", "m", "android", "", "", "", "", "先把文字收发跑起来", "", "", "", 3, false, null, null, null, null),
    )
}

private val chatroomEmojiCodes = intArrayOf(
    128512, 128513, 128514, 128515, 128516, 128517,
    128518, 128519, 128520, 128521, 128522, 128523,
    128525, 128526, 128527, 128536, 128540, 128557,
    9994, 9995, 9996, 127828, 127867, 127861,
)

@Preview(showBackground = true)
@Composable
private fun ChatroomListScreenPreview() {
    ChatroomListScreen(
        onBack = {},
        onRoomClick = {},
        onAllRoomsClick = {},
    )
}
