package com.eatssu.android.presentation.favorite

import com.eatssu.android.data.model.ApiResult
import com.eatssu.android.domain.repository.PartnershipRepository
import com.eatssu.android.test.AppBehaviorSpec
import com.eatssu.android.test.samplePartnershipRestaurant
import com.eatssu.common.UiState
import com.eatssu.common.analytics.AnalyticsTracker
import com.eatssu.common.analytics.FavoriteAnalyticsEvent
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred

class FavoriteDetailViewModelBehaviorSpec : AppBehaviorSpec({

    given("제휴 찜 상세 화면") {
        val repository = mockk<PartnershipRepository>()
        val restaurant = samplePartnershipRestaurant(id = 7)
        coEvery { repository.getPartnershipById(7) } returns restaurant
        coEvery { repository.likePartnership(7, true) } returns ApiResult.Success(Unit)
        val viewModel = FavoriteDetailViewModel(repository, mockk(relaxed = true))

        `when`("상세에서 찜을 취소하면") {
            viewModel.loadPartnership(7)
            viewModel.toggleLike()

            then("서버 토글 후 상세 하트를 비운다") {
                val state = (viewModel.uiState.value as UiState.Success).data
                state.likedByUser shouldBe false
                state.partnershipLikeCount shouldBe 2
                coVerify(exactly = 1) { repository.likePartnership(7, true) }
            }
        }
    }

    given("찜 상세의 저장 상태와 삭제 취소") {
        then("찜한 항목으로 진입하고 삭제 후 취소하면 서버에도 복원한다") {
            val repository = mockk<PartnershipRepository>()
            coEvery { repository.likePartnership(7, true) } returns ApiResult.Success(Unit)
            coEvery { repository.likePartnership(7, false) } returns ApiResult.Success(Unit)
            val analytics = mockk<AnalyticsTracker>(relaxed = true)
            val vm = FavoriteDetailViewModel(repository, analytics)
            vm.showPartnership(samplePartnershipRestaurant(id = 7))
            (vm.uiState.value as UiState.Success).data.likedByUser shouldBe true
            vm.toggleLike()
            vm.favoriteFeedback.value?.undoPartnershipId shouldBe 7
            vm.undoFavorite()
            (vm.uiState.value as UiState.Success).data.likedByUser shouldBe true
            coVerify(exactly = 1) { repository.likePartnership(7, false) }
            verify(exactly = 1) {
                analytics.track(FavoriteAnalyticsEvent.Toggled(false, FavoriteAnalyticsEvent.PickType.RESTAURANT, 7L))
            }
            verify(exactly = 1) { analytics.track(any()) }
        }
        then("중복 클릭은 하나만 요청하고 실패하면 하트를 유지한다") {
            val repository = mockk<PartnershipRepository>()
            val pending = CompletableDeferred<ApiResult<Unit>>()
            coEvery { repository.likePartnership(7, true) } coAnswers { pending.await() }
            val analytics = mockk<AnalyticsTracker>(relaxed = true)
            val vm = FavoriteDetailViewModel(repository, analytics)
            vm.showPartnership(samplePartnershipRestaurant(id = 7))
            vm.toggleLike()
            vm.toggleLike()
            coVerify(exactly = 1) { repository.likePartnership(7, true) }
            verify(exactly = 1) {
                analytics.track(FavoriteAnalyticsEvent.Toggled(false, FavoriteAnalyticsEvent.PickType.RESTAURANT, 7L))
            }
            pending.complete(ApiResult.Failure(500, "failed"))
            (vm.uiState.value as UiState.Success).data.likedByUser shouldBe true
            vm.favoriteFeedback.value?.isError shouldBe true
        }
    }
})
