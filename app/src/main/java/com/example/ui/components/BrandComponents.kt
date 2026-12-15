package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalizedStrings
import com.example.domain.model.CustomerRanking
import com.example.domain.model.VerificationStatus
import com.example.ui.theme.DeepGreen
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueContainer
import com.example.ui.theme.OnDueRedContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnInfoBlueContainer
import com.example.ui.theme.OnWarmGoldContainer
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarmGoldAccent
import com.example.ui.theme.WarmGoldContainer

@Composable
fun HridoyBrandEmblem(
    strings: LocalizedStrings,
    modifier: Modifier = Modifier,
    lightOnDark: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0C4A35),
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.25f)),
            shadowElevation = 6.dp,
            modifier = Modifier.size(56.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_hridoy_logo_src),
                contentDescription = strings.appTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.padding(4.dp).clip(RoundedCornerShape(12.dp))
            )
        }
        Column {
            Text(
                text = strings.appTitle,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = 0.8.sp,
                color = if (lightOnDark) PureWhite else MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = strings.shopTagline,
                style = MaterialTheme.typography.bodySmall,
                color = if (lightOnDark) PureWhite.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LanguageToggleChip(
    currentLanguage: AppLanguage,
    onToggleLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    onDarkSurface: Boolean = false
) {
    val nextLang = if (currentLanguage == AppLanguage.ENGLISH) AppLanguage.BENGALI else AppLanguage.ENGLISH
    val containerColor = if (onDarkSurface) {
        PureWhite.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (onDarkSurface) PureWhite else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (onDarkSurface) PureWhite.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable { onToggleLanguage(nextLang) }
            .testTag("language_toggle_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = currentLanguage.displayLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

@Composable
fun VerificationStatusBadge(
    status: VerificationStatus,
    strings: LocalizedStrings,
    modifier: Modifier = Modifier
) {
    val (label, bgColor, fgColor, icon) = when (status) {
        VerificationStatus.VERIFIED -> Quad(
            strings.statusVerified,
            EmeraldContainer,
            OnEmeraldContainer,
            Icons.Rounded.Verified
        )
        VerificationStatus.PENDING_VERIFICATION -> Quad(
            strings.statusPendingVerification,
            WarmGoldContainer,
            OnWarmGoldContainer,
            Icons.Rounded.HourglassTop
        )
        VerificationStatus.CORRECTION_REQUIRED -> Quad(
            strings.statusCorrectionRequired,
            DueRedContainer,
            OnDueRedContainer,
            Icons.Rounded.ErrorOutline
        )
        VerificationStatus.BLOCKED -> Quad(
            strings.statusBlocked,
            DueRedContainer,
            DueRed,
            Icons.Rounded.Block
        )
    }

    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CustomerRankingBadge(
    ranking: CustomerRanking,
    strings: LocalizedStrings,
    modifier: Modifier = Modifier
) {
    val (label, bgColor, fgColor) = when (ranking) {
        CustomerRanking.VIP_CUSTOMER -> Triple(strings.rankVipCustomer, WarmGoldContainer, OnWarmGoldContainer)
        CustomerRanking.REGULAR_CUSTOMER -> Triple(strings.rankRegularCustomer, EmeraldContainer, OnEmeraldContainer)
        CustomerRanking.HIGH_DUE_CUSTOMER -> Triple(strings.rankHighDueCustomer, DueRedContainer, OnDueRedContainer)
        CustomerRanking.NEW_CUSTOMER -> Triple(strings.rankNewCustomer, InfoBlueContainer, OnInfoBlueContainer)
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (ranking == CustomerRanking.VIP_CUSTOMER) WarmGoldAccent else fgColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fgColor
            )
        }
    }
}

@Composable
fun HridoyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = {
                Text(
                    text = placeholder,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = trailingIcon,
            isError = errorText != null,
            singleLine = singleLine,
            maxLines = maxLines,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                focusedLabelColor = MaterialTheme.colorScheme.primary,
                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
