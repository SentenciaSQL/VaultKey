package dev.andresfrias.vaultkey.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.andresfrias.vaultkey.core.designsystem.theme.VaultKeyColors
import dev.andresfrias.vaultkey.core.security.PasswordStrength
import dev.andresfrias.vaultkey.core.security.PasswordStrengthEvaluator
import dev.andresfrias.vaultkey.core.security.StrengthLevel

@Composable
fun PasswordStrengthIndicator(
    password: String,
    modifier: Modifier = Modifier
) {
    val strength = PasswordStrengthEvaluator.evaluate(password)
    PasswordStrengthIndicator(strength = strength, modifier = modifier)
}

@Composable
fun PasswordStrengthIndicator(
    strength: PasswordStrength,
    modifier: Modifier = Modifier
) {
    val progress by animateFloatAsState(
        targetValue = strength.score / 100f,
        animationSpec = tween(400),
        label = "strengthProgress"
    )
    val color by animateColorAsState(
        targetValue = strengthColor(strength.level),
        animationSpec = tween(400),
        label = "strengthColor"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Password strength",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = strength.label,
                style = MaterialTheme.typography.labelMedium,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceAtLeast(0.04f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(99.dp))
                    .background(color)
            )
        }
    }
}

private fun strengthColor(level: StrengthLevel): Color = when (level) {
    StrengthLevel.VERY_WEAK -> VaultKeyColors.StrengthVeryWeak
    StrengthLevel.WEAK -> VaultKeyColors.StrengthWeak
    StrengthLevel.FAIR -> VaultKeyColors.StrengthFair
    StrengthLevel.STRONG -> VaultKeyColors.StrengthStrong
    StrengthLevel.VERY_STRONG -> VaultKeyColors.StrengthVeryStrong
}
