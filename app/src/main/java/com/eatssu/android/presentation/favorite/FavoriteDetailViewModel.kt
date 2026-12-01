package com.eatssu.android.presentation.favorite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eatssu.android.data.model.ApiResult
import com.eatssu.android.domain.model.PartnershipRestaurant
import com.eatssu.android.domain.repository.PartnershipRepository
import com.eatssu.android.presentation.map.PartnershipFavoriteFeedback
import com.eatssu.common.UiState
import com.eatssu.common.analytics.AnalyticsTracker
import com.eatssu.common.analytics.FavoriteAnalyticsEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoriteDetailViewModel @Inject constructor(
    private val partnershipRepository: PartnershipRepository,
    private val analyticsTracker: AnalyticsTracker,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<PartnershipRestaurant>>(UiState.Init)
    val uiState: StateFlow<UiState<PartnershipRestaurant>> = _uiState.asStateFlow()
    private val _favoriteFeedback = MutableStateFlow<PartnershipFavoriteFeedback?>(null)
    val favoriteFeedback: StateFlow<PartnershipFavoriteFeedback?> = _favoriteFeedback.asStateFlow()
    private var isChangingFavorite = false

    fun dismissFavoriteFeedback(eventId: Long) {
        if (_favoriteFeedback.value?.eventId == eventId) _favoriteFeedback.value = null
    }

    fun undoFavorite() {
        val feedback = _favoriteFeedback.value ?: return
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        if (feedback.undoPartnershipId != current.id || current.likedByUser) return
        _favoriteFeedback.value = null
        changeLike(trackClick = false)
    }

    fun showPartnership(partnership: PartnershipRestaurant) {
        // 찜 목록에서 받은 데이터를 재사용해 상세 진입 시 서버를 다시 조회하지 않는다.
        _uiState.value = UiState.Success(partnership)
        _favoriteFeedback.value = null
    }

    fun loadPartnership(partnershipId: Int) {
        if ((_uiState.value as? UiState.Success)?.data?.id == partnershipId) return

        viewModelScope.launch {
            _uiState.value = UiState.Loading
            _uiState.value = partnershipRepository.getPartnershipById(partnershipId)
                ?.let { UiState.Success(it) }
                ?: UiState.Error
        }
    }

    fun toggleLike() {
        changeLike(trackClick = true)
    }

    private fun changeLike(trackClick: Boolean) {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        if (isChangingFavorite) return
        isChangingFavorite = true
        if (trackClick) {
            analyticsTracker.track(
                FavoriteAnalyticsEvent.Toggled(
                    favorited = !current.likedByUser,
                    pickType = FavoriteAnalyticsEvent.PickType.RESTAURANT,
                    pickId = current.id.toLong(),
                ),
            )
        }
        viewModelScope.launch {
            try {
                val result = partnershipRepository.likePartnership(current.id, current.likedByUser)
                if ((_uiState.value as? UiState.Success)?.data?.id != current.id) return@launch
                if (result is ApiResult.Success) {
                    _uiState.value = UiState.Success(
                        current.copy(
                            likedByUser = !current.likedByUser,
                            partnershipLikeCount = (
                                current.partnershipLikeCount + if (current.likedByUser) -1 else 1
                                ).coerceAtLeast(0),
                        ),
                    )
                    _favoriteFeedback.value = PartnershipFavoriteFeedback.success(current.id, current.likedByUser)
                } else {
                    _favoriteFeedback.value = PartnershipFavoriteFeedback.failure()
                }
            } finally {
                isChangingFavorite = false
            }
        }
    }
}
