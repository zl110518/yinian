package com.weclean.wechatcleaner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weclean.wechatcleaner.model.FileCategory
import com.weclean.wechatcleaner.ui.theme.Bg
import com.weclean.wechatcleaner.ui.theme.BlueSoft
import com.weclean.wechatcleaner.ui.theme.BlueTint
import com.weclean.wechatcleaner.ui.theme.Brand
import com.weclean.wechatcleaner.ui.theme.BrandSoft
import com.weclean.wechatcleaner.ui.theme.CardWhite
import com.weclean.wechatcleaner.ui.theme.Danger
import com.weclean.wechatcleaner.ui.theme.DangerSoft
import com.weclean.wechatcleaner.ui.theme.Ink
import com.weclean.wechatcleaner.ui.theme.InkFaint
import com.weclean.wechatcleaner.ui.theme.InkSoft
import com.weclean.wechatcleaner.ui.theme.Line
import com.weclean.wechatcleaner.ui.theme.Warning
import com.weclean.wechatcleaner.ui.theme.WarningSoft

fun FileCategory.tint(): Color = when (this) {
    FileCategory.IMAGE -> Color(0xFF22986A)
    FileCategory.VIDEO -> Color(0xFF3B7FC4)
    FileCategory.VOICE -> Color(0xFFD0862B)
    FileCategory.DOCUMENT -> Color(0xFF7558BD)
    FileCategory.ARCHIVE -> Color(0xFFC56A49)
    FileCategory.APK -> Color(0xFF4E7C8A)
    FileCategory.OTHER -> Color(0xFF7F8D87)
}

fun FileCategory.softTint(): Color = tint().copy(alpha = 0.13f)

@Composable
fun CategoryBadge(category: FileCategory, size: Dp = 42.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(category.softTint()),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = category.badge,
            color = category.tint(),
            fontWeight = FontWeight.Bold,
            fontSize = if (size >= 40.dp) 15.sp else 12.sp
        )
    }
}

@Composable
fun InfoPill(
    text: String,
    foreground: Color,
    background: Color,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 11.sp
) {
    Surface(color = background, shape = RoundedCornerShape(50), modifier = modifier) {
        Text(
            text = text,
            color = foreground,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 15.sp,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
        if (trailing != null) {
            Text(text = trailing, color = InkFaint, fontSize = 12.sp)
        }
    }
}

@Composable
fun EmptyHintCard(
    badge: String,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    badgeForeground: Color = Brand,
    badgeBackground: Color = BrandSoft
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, Line)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(badgeBackground),
                contentAlignment = Alignment.Center
            ) {
                Text(text = badge, color = badgeForeground, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            Text(text = title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(text = message, color = InkSoft, fontSize = 12.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SoftNote(
    text: String,
    modifier: Modifier = Modifier,
    icon: String = "盾",
    iconColor: Color = Brand,
    iconBackground: Color = BrandSoft
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFECF6F0)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Text(text = icon, color = iconColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(9.dp))
            Text(text = text, color = InkSoft, fontSize = 12.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
fun StatusPill(statusText: String, foreground: Color, background: Color) {
    InfoPill(text = statusText, foreground = foreground, background = background)
}

val WarmWarningBackground = WarningSoft
val SlateBackground = Bg
val DangerForeground = Danger
val DangerBackground = DangerSoft
val BlueForeground = BlueTint
val BlueBackground = BlueSoft
