package com.tindermirror.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tindermirror.ui.theme.TinderOrange
import com.tindermirror.ui.theme.TinderPink
import com.tindermirror.ui.theme.TinderRed

@Composable
fun MessageBubble(
    message: String,
    isFromMe: Boolean,
    timestamp: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isFromMe) Arrangement.End else Arrangement.Start
    ) {
        val shape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (isFromMe) 20.dp else 4.dp,
            bottomEnd = if (isFromMe) 4.dp else 20.dp
        )

        val backgroundModifier = if (isFromMe) {
            Modifier
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(TinderPink, TinderRed)))
        } else {
            Modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        }

        Box(
            modifier = backgroundModifier
                .widthIn(max = 280.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isFromMe) Color.White
                        else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timestamp.takeLast(8),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFromMe) Color.White.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}
