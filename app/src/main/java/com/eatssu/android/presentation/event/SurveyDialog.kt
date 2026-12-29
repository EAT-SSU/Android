package com.eatssu.android.presentation.event

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.eatssu.android.R
import com.eatssu.design_system.theme.Black
import com.eatssu.design_system.theme.EatssuTheme
import com.eatssu.design_system.theme.Gray200
import com.eatssu.design_system.theme.Gray600
import com.eatssu.design_system.theme.Primary
import com.eatssu.design_system.theme.White

@Composable
internal fun SurveyDialog(onDismiss: () -> Unit, onParticipate: () -> Unit) {
    val configuration = LocalConfiguration.current
    val width = (configuration.screenWidthDp - 32).coerceIn(1, 321).dp
    val maxHeight = (configuration.screenHeightDp - 32).coerceAtLeast(1).dp
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0.30f) }
        Surface(
            modifier = Modifier.width(width).heightIn(max = maxHeight),
            shape = RoundedCornerShape(20.dp),
            color = White,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.survey_popup_title),
                        color = Black,
                        style = EatssuTheme.typography.h2.copy(lineHeight = 24.sp),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.survey_popup_description),
                        color = Gray600,
                        style = EatssuTheme.typography.subtitle2.copy(lineHeight = 24.sp),
                        textAlign = TextAlign.Center,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SurveyButton(
                        text = stringResource(R.string.survey_popup_close),
                        background = Gray200,
                        foreground = Black,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    SurveyButton(
                        text = stringResource(R.string.survey_popup_participate),
                        background = Primary,
                        foreground = White,
                        onClick = onParticipate,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SurveyButton(
    text: String,
    background: Color,
    foreground: Color,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = foreground,
            style = EatssuTheme.typography.subtitle2.copy(lineHeight = 24.sp, letterSpacing = 0.16.sp),
            textAlign = TextAlign.Center,
        )
    }
}
