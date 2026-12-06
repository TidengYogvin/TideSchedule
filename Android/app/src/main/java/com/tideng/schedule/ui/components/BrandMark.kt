package com.tideng.schedule.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tideng.schedule.R

/** 真正的应用图标；登录页、加载态、关于页共用，替代旧的矢量波浪 */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    glow: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(size * 0.24f)
    Box(
        modifier = modifier.size(size + if (glow) 28.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        if (glow) {
            Box(
                modifier = Modifier
                    .size(size + 28.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = 0.26f),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
        }
        Image(
            painter = painterResource(R.drawable.app_icon_ui),
            contentDescription = "潮汐",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = 12.dp,
                    shape = shape,
                    ambientColor = colors.primary.copy(alpha = 0.24f),
                    spotColor = colors.primary.copy(alpha = 0.30f)
                )
                .clip(shape)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.55f),
                    shape = shape
                )
        )
    }
}
