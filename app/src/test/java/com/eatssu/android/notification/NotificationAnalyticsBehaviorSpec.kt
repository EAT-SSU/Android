package com.eatssu.android.notification

import com.eatssu.android.data.remote.repository.NotificationRepository
import com.eatssu.android.data.remote.repository.toNotification
import com.eatssu.android.data.remote.service.ServerNotificationResponse
import com.eatssu.android.domain.model.notification.MenuNotification
import com.eatssu.android.domain.model.notification.NotificationSource
import com.eatssu.android.presentation.notification.NotificationViewModel
import com.eatssu.android.test.AppBehaviorSpec
import com.eatssu.common.analytics.AnalyticsTracker
import com.eatssu.common.analytics.NotificationAnalyticsEvent
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow

class NotificationAnalyticsBehaviorSpec : AppBehaviorSpec({
    given("알림함 이벤트") {
        then("알림함에서 서버 찜 메뉴 알림을 눌렀을 때만 서버 ID를 기록한다") {
            val repository = notificationRepository()
            val analytics = mockk<AnalyticsTracker>(relaxed = true)
            val response = ServerNotificationResponse(
                notificationId = 42L, type = "MENU_FAVORITE", title = "찜 메뉴", body = "오늘의 메뉴",
                date = "20261119", timePart = "LUNCH", isRead = false, createdAt = "2026-11-19T11:00:00",
            )
            val server = requireNotNull(response.toNotification())
            val local = MenuNotification(
                id = "local_1", title = "학식", body = "메뉴", receivedAt = 0L,
                source = NotificationSource.LOCAL,
            )
            val genericRemote = local.copy(id = "remote_1", source = NotificationSource.REMOTE)
            coEvery { repository.markRead(any()) } returns false
            val viewModel = NotificationViewModel(repository, analytics)
            response.copy(type = "GENERAL").toNotification() shouldBe null
            viewModel.onNotificationClick(local)
            viewModel.onNotificationClick(genericRemote)
            verify(exactly = 0) { analytics.track(any()) }
            viewModel.onNotificationClick(server) shouldBe false
            verify(exactly = 1) { analytics.track(NotificationAnalyticsEvent.FavoriteMenuNotificationClicked(42L)) }
        }

        then("모두 읽음은 개별 알림 이벤트와 별도로 기록한다") {
            val repository = notificationRepository()
            val analytics = mockk<AnalyticsTracker>(relaxed = true)
            coEvery { repository.markAllRead() } returns true
            val viewModel = NotificationViewModel(repository, analytics)
            viewModel.markAllRead()
            verify(exactly = 1) { analytics.track(NotificationAnalyticsEvent.ReadAllClicked) }
            verify(exactly = 1) { analytics.track(any()) }
        }
    }
})

private fun notificationRepository() = mockk<NotificationRepository>().also { repository ->
    every { repository.notifications } returns MutableStateFlow(emptyList())
    every { repository.loading } returns MutableStateFlow(false)
    every { repository.error } returns MutableStateFlow(false)
    coEvery { repository.refresh() } returns Unit
}
