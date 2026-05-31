package com.akeem.voidapp.ui

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akeem.voidapp.ads.RewardedAdManager
import com.akeem.voidapp.data.BannerKind
import com.akeem.voidapp.data.BannerMessage
import com.akeem.voidapp.data.DownloadHistoryItem
import com.akeem.voidapp.data.DownloadPhase
import com.akeem.voidapp.data.VoidController
import com.akeem.voidapp.data.VoidTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun VoidAndroidApp(
    controller: VoidController,
    rewardedAdManager: RewardedAdManager,
    onWatchRewardAd: () -> Unit,
) {
    val uiState by controller.uiState.collectAsState()
    val adState by rewardedAdManager.state.collectAsState()

    VoidTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(deepBackground())
        ) {
            when (uiState.selectedTab) {
                VoidTab.Home -> HomeScreen(
                    phase = uiState.phase,
                    progress = uiState.progress,
                    hint = uiState.hint,
                    isHighSpeedEnabled = uiState.isHighSpeedEnabled,
                    banner = uiState.banner,
                    onDownload = controller::startDownload,
                    onShowReward = controller::showRewardSheet,
                    onDismissBanner = controller::dismissBanner,
                )
                VoidTab.History -> HistoryScreen(
                    items = uiState.history,
                    onPlay = { controller.playVideo(it.first, it.second) },
                    onShare = { controller.shareVideo(it.first, it.second) },
                    onDelete = controller::deleteHistoryItem,
                )
            }

            VoidBottomBar(
                selectedTab = uiState.selectedTab,
                onSelected = controller::setTab,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 16.dp),
            )

            if (uiState.isRewardSheetVisible) {
                RewardedAdPopup(
                    isLoading = adState.isLoading,
                    isReady = adState.isAdReady,
                    isShowing = adState.isShowing,
                    errorMessage = adState.lastErrorMessage,
                    onPrepare = { rewardedAdManager.loadRewardedAd(force = true) },
                    onWatch = onWatchRewardAd,
                    onClose = controller::hideRewardSheet,
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    phase: DownloadPhase,
    progress: Float?,
    hint: String,
    isHighSpeedEnabled: Boolean,
    banner: BannerMessage?,
    onDownload: () -> Unit,
    onShowReward: () -> Unit,
    onDismissBanner: () -> Unit,
) {
    val isWorking = phase in setOf(
        DownloadPhase.ValidatingClipboard,
        DownloadPhase.Resolving,
        DownloadPhase.Downloading,
        DownloadPhase.SavingToGallery,
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 720.dp
        val compactWidth = maxWidth < 380.dp
        val horizontalPadding = if (compactWidth) 18.dp else 22.dp
        val buttonSize = minOf(maxWidth * 0.58f, maxHeight * if (compactHeight) 0.25f else 0.27f)
            .coerceIn(164.dp, 226.dp)
        val buttonLift = if (compactHeight) 18.dp else 0.dp
        val hintTop = (maxHeight / 2f) - buttonLift + (buttonSize / 2f) + if (compactHeight) 22.dp else 34.dp
        val bottomPanelOffset = if (compactHeight) 84.dp else 96.dp

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = if (compactHeight) 18.dp else 28.dp)
                .padding(horizontal = horizontalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Void", color = VoidColors.Text, fontSize = if (compactHeight) 28.sp else 32.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "One tap from clipboard to gallery",
                color = VoidColors.SecondaryText,
                fontSize = if (compactWidth) 14.sp else 16.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        PulsingDownloadButton(
            phase = phase,
            onClick = onDownload,
            buttonSize = buttonSize,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -buttonLift),
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = hintTop)
                .padding(horizontal = horizontalPadding)
                .widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                hint,
                color = VoidColors.SecondaryText,
                fontSize = if (compactWidth) 14.sp else 16.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (progress != null) {
                Spacer(Modifier.height(12.dp))
                Text("${(progress * 100).toInt()}%", color = VoidColors.Accent, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }

            AnimatedVisibility(visible = !isWorking || isHighSpeedEnabled) {
                RewardedBoostPill(
                    isHighSpeedEnabled = isHighSpeedEnabled,
                    onClick = onShowReward,
                    modifier = Modifier.padding(top = if (compactHeight) 14.dp else 20.dp),
                )
            }
        }

        if (banner != null) {
            StatusCard(
                banner = banner,
                progress = progress,
                onRetry = onDownload,
                onClose = onDismissBanner,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = horizontalPadding)
                    .padding(bottom = bottomPanelOffset),
            )
        }
    }
}

@Composable
private fun PulsingDownloadButton(
    phase: DownloadPhase,
    onClick: () -> Unit,
    buttonSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val pulse by rememberInfiniteTransition(label = "download pulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "download pulse scale",
    )
    val isWorking = phase in setOf(
        DownloadPhase.ValidatingClipboard,
        DownloadPhase.Resolving,
        DownloadPhase.Downloading,
        DownloadPhase.SavingToGallery,
    )

    Button(
        onClick = onClick,
        enabled = !isWorking,
        modifier = modifier
            .size(buttonSize)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
                shadowElevation = 24f
            }
            .shadow(36.dp, CircleShape, ambientColor = VoidColors.Accent, spotColor = VoidColors.Accent),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF65F5FF), VoidColors.AccentBlue),
                    ),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isWorking) {
                    CircularProgressIndicator(
                        color = Color.Black,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(if (buttonSize < 184.dp) 28.dp else 34.dp),
                    )
                } else {
                    Text(
                        "↓",
                        color = Color.Black,
                        fontSize = if (buttonSize < 184.dp) 48.sp else 58.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = if (buttonSize < 184.dp) 40.sp else 48.sp,
                    )
                }
                Spacer(Modifier.height(if (buttonSize < 184.dp) 6.dp else 8.dp))
                Text(
                    phase.buttonLabel(),
                    color = Color.Black,
                    fontSize = if (buttonSize < 184.dp) 21.sp else 25.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RewardedBoostPill(
    isHighSpeedEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(VoidColors.Panel)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (isHighSpeedEnabled) "⚡" else "◌", color = VoidColors.Accent, fontSize = 21.sp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                if (isHighSpeedEnabled) "High-speed mode ready" else "Unlock high-speed mode",
                color = VoidColors.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (isHighSpeedEnabled) "Applies to your next download" else "Optional rewarded ad",
                color = VoidColors.SecondaryText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text("›", color = VoidColors.SecondaryText, fontSize = 24.sp)
    }
}

@Composable
private fun StatusCard(
    banner: BannerMessage,
    progress: Float?,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val icon = when (banner.kind) {
        BannerKind.Info -> "!"
        BannerKind.Success -> "✓"
        BannerKind.Error -> "×"
    }
    val iconColor = when (banner.kind) {
        BannerKind.Info, BannerKind.Success -> VoidColors.Accent
        BannerKind.Error -> VoidColors.Error
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(VoidColors.PanelStrong)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(icon, color = iconColor, fontSize = 31.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(banner.title, color = VoidColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2)
            if (banner.subtitle != null) {
                Text(banner.subtitle, color = VoidColors.SecondaryText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (progress != null) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(progress = { progress }, color = VoidColors.Accent, trackColor = Color.White.copy(alpha = 0.12f))
            }
        }
        if (banner.kind == BannerKind.Error) {
            Spacer(Modifier.width(12.dp))
            Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = VoidColors.Accent, contentColor = Color.Black)) {
                Text("Retry", fontWeight = FontWeight.Bold)
            }
        } else {
            TextButton(onClick = onClose) { Text("Close", color = VoidColors.SecondaryText) }
        }
    }
}

@Composable
private fun HistoryScreen(
    items: List<DownloadHistoryItem>,
    onPlay: (Pair<android.content.Context, DownloadHistoryItem>) -> Unit,
    onShare: (Pair<android.content.Context, DownloadHistoryItem>) -> Unit,
    onDelete: (DownloadHistoryItem) -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 22.dp)
            .padding(top = 28.dp, bottom = 92.dp),
    ) {
        Text("History", color = VoidColors.Text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Saved videos will appear here.", color = VoidColors.SecondaryText, fontSize = 16.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items, key = { it.id }) { item ->
                    HistoryRow(
                        item = item,
                        onPlay = { onPlay(context to item) },
                        onShare = { onShare(context to item) },
                        onDelete = { onDelete(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    item: DownloadHistoryItem,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(VoidColors.Panel)
            .clickable(onClick = onPlay)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VideoThumbnail(item = item)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, color = VoidColors.Text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.sourceDomain} • ${formatTimestamp(item.downloadedAtMillis)}", color = VoidColors.SecondaryText, fontSize = 12.sp)
            Spacer(Modifier.height(7.dp))
            Row {
                TextButton(onClick = onPlay) { Text("Play", color = VoidColors.Accent) }
                TextButton(onClick = onShare) { Text("Share", color = VoidColors.Accent) }
                TextButton(onClick = onDelete) { Text("Delete", color = VoidColors.Error) }
            }
        }
    }
}

@Composable
private fun VideoThumbnail(item: DownloadHistoryItem) {
    val context = LocalContext.current
    var bitmap by remember(item.galleryUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.galleryUri) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, Uri.parse(item.galleryUri))
                    retriever.getFrameAtTime(0)
                } finally {
                    retriever.release()
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .size(width = 74.dp, height = 96.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.linearGradient(listOf(VoidColors.Accent.copy(alpha = 0.65f), VoidColors.AccentBlue))),
        contentAlignment = Alignment.Center,
    ) {
        val frame = bitmap
        if (frame != null) {
            Image(
                bitmap = frame.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text("▶", color = Color.Black, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RewardedAdPopup(
    isLoading: Boolean,
    isReady: Boolean,
    isShowing: Boolean,
    errorMessage: String?,
    onPrepare: () -> Unit,
    onWatch: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(VoidColors.BackgroundSoft)
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(VoidColors.Accent),
                contentAlignment = Alignment.Center,
            ) {
                Text("⚡", color = Color.Black, fontSize = 26.sp)
            }
            Spacer(Modifier.height(14.dp))
            Text("High-speed download", color = VoidColors.Text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Watch a short ad to unlock high-speed mode for your next download.",
                color = VoidColors.SecondaryText,
                textAlign = TextAlign.Center,
                fontSize = 15.sp,
            )
            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(errorMessage, color = VoidColors.Error, textAlign = TextAlign.Center, fontSize = 13.sp)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = if (isReady) onWatch else onPrepare,
                enabled = !isLoading && !isShowing,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VoidColors.Accent, contentColor = Color.Black),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    when {
                        isLoading -> "Preparing ad..."
                        isShowing -> "Opening ad..."
                        isReady -> "Watch Ad"
                        else -> "Prepare Ad"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
            TextButton(onClick = onClose) {
                Text("Not now", color = VoidColors.SecondaryText, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun VoidBottomBar(
    selectedTab: VoidTab,
    onSelected: (VoidTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TabButton(
            label = "Home",
            symbol = "↓",
            selected = selectedTab == VoidTab.Home,
            onClick = { onSelected(VoidTab.Home) },
            modifier = Modifier.weight(1f),
        )
        TabButton(
            label = "History",
            symbol = "◷",
            selected = selectedTab == VoidTab.History,
            onClick = { onSelected(VoidTab.History) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TabButton(
    label: String,
    symbol: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(if (selected) VoidColors.Accent else Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(symbol, color = if (selected) Color.Black else VoidColors.SecondaryText, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        Text(label, color = if (selected) Color.Black else VoidColors.SecondaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

private fun deepBackground(): Brush = Brush.verticalGradient(
    colors = listOf(VoidColors.Background, Color(0xFF071015), VoidColors.BackgroundSoft),
)

private fun DownloadPhase.buttonLabel(): String = when (this) {
    DownloadPhase.Idle, DownloadPhase.Failed -> "Download"
    DownloadPhase.ValidatingClipboard -> "Checking"
    DownloadPhase.Resolving -> "Resolving"
    DownloadPhase.Downloading -> "Loading"
    DownloadPhase.SavingToGallery -> "Saving"
    DownloadPhase.Completed -> "Saved"
}

private fun formatTimestamp(timestampMillis: Long): String {
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timestampMillis))
}
