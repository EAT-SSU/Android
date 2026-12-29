package com.eatssu.android.presentation.event

import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.LifecycleCoroutineScope
import com.eatssu.android.R
import com.eatssu.android.data.local.AppFeatureDataStore
import com.eatssu.android.domain.model.SurveyCampaign
import com.eatssu.android.presentation.util.openInBrowser
import com.eatssu.design_system.theme.EatssuTheme
import dagger.hilt.android.qualifiers.ActivityContext
import dagger.hilt.android.scopes.ActivityScoped
import java.io.IOException
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber

@ActivityScoped
class SurveyPopupController @Inject constructor(
    @ActivityContext private val context: Context,
    private val appFeatures: AppFeatureDataStore,
) {
    private val visible = mutableStateOf(false)
    private var request: Job? = null
    private var expiry: Job? = null

    fun bind(view: ComposeView) {
        view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        view.setContent {
            EatssuTheme {
                if (visible.value) SurveyDialog(onDismiss = ::dismiss, onParticipate = ::openSurvey)
            }
        }
    }

    fun showIfEligible(scope: LifecycleCoroutineScope, canShow: () -> Boolean) {
        val day = SurveyCampaign.displayDay(Instant.now())
        if (day == null) {
            dismiss()
            return
        }
        if (visible.value || request?.isActive == true || !canShow()) return

        request = scope.launch {
            val marked = try {
                appFeatures.markSurveyShownIfNewDay(day)
            } catch (error: IOException) {
                Timber.w(error, "Could not record survey popup impression")
                false
            }
            if (marked && canShow() && SurveyCampaign.displayDay(Instant.now()) == day) {
                visible.value = true
                expiry = scope.launch {
                    delay(Duration.between(Instant.now(), SurveyCampaign.endsAt).toMillis().coerceAtLeast(0))
                    dismiss()
                }
            }
        }
    }

    fun dismiss() {
        visible.value = false
        expiry?.cancel()
        expiry = null
    }

    private fun openSurvey() {
        if (SurveyCampaign.displayDay(Instant.now()) == null) {
            dismiss()
            return
        }
        try {
            context.openInBrowser(context.getString(R.string.survey_form_url))
            dismiss()
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.survey_open_error, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, R.string.survey_open_error, Toast.LENGTH_SHORT).show()
        }
    }
}
