package com.valry.app.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.valry.app.core.util.AvatarImageCache
import com.valry.app.core.util.GreetingHelper

@Composable
fun UserProfileAvatar(
    photoUrl: String,
    displayName: String,
    size: Dp,
    modifier: Modifier = Modifier,
    fallbackContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    fallbackContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    val context = LocalContext.current
    val initial = remember(displayName) { GreetingHelper.avatarInitial(displayName) }
    val bitmap by produceState<ImageBitmap?>(
        initialValue = AvatarImageCache.getFromMemory(photoUrl),
        key1 = photoUrl,
    ) {
        value = if (photoUrl.isBlank()) {
            null
        } else {
            AvatarImageCache.loadAvatar(context.applicationContext, photoUrl)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fallbackContainerColor),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (initial != null) {
            Text(
                text = initial,
                style = if (size >= 52.dp) {
                    MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                },
                color = fallbackContentColor,
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = fallbackContentColor,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}
