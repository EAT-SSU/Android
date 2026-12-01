package com.eatssu.android.presentation.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eatssu.android.data.remote.repository.NotificationRepository
import com.eatssu.android.domain.model.notification.MenuNotification
import com.eatssu.android.domain.model.notification.NotificationSource
import com.eatssu.common.analytics.AnalyticsTracker
import com.eatssu.common.analytics.NotificationAnalyticsEvent
import kotlinx.coroutines.flow.MutableStateFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val repository: NotificationRepository,
    private val analyticsTracker: AnalyticsTracker,
) : ViewModel() {
    val notifications = repository.notifications
    val loading = repository.loading
    val error = repository.error
    val actionFailed = MutableStateFlow(false)
    private var markAllReadJob: Job? = null

    init {
        refresh()
    }

    fun refresh() { viewModelScope.launch { repository.refresh() } }

    fun markAllRead() {
        if (markAllReadJob?.isActive == true) return
        analyticsTracker.track(NotificationAnalyticsEvent.ReadAllClicked)
        markAllReadJob = viewModelScope.launch {
            actionFailed.value = !repository.markAllRead()
        }
    }

    suspend fun onNotificationClick(notification: MenuNotification): Boolean {
        // Only the MENU_FAVORITE server mapper populates serverNotificationId for inbox rows.
        val serverId = notification.serverNotificationId
        if (notification.source == NotificationSource.REMOTE && serverId != null && serverId > 0L) {
            analyticsTracker.track(NotificationAnalyticsEvent.FavoriteMenuNotificationClicked(serverId))
        }
        return repository.markRead(notification.id)
    }
}
