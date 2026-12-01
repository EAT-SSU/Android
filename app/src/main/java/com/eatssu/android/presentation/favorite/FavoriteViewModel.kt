package com.eatssu.android.presentation.favorite

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eatssu.android.R
import com.eatssu.android.data.local.FavoritePartnershipDataStore
import com.eatssu.android.data.model.ApiResult
import com.eatssu.android.domain.model.FavoriteMenu
import com.eatssu.android.domain.model.MenuFavoriteSearchResult
import com.eatssu.android.domain.model.Partnership
import com.eatssu.android.domain.model.PartnershipRestaurant
import com.eatssu.android.domain.repository.MenuFavoriteRepository
import com.eatssu.android.domain.repository.PartnershipRepository
import com.eatssu.common.UiState
import com.eatssu.common.analytics.AnalyticsTracker
import com.eatssu.common.analytics.FavoriteAnalyticsEvent
import com.eatssu.common.enums.Restaurant
import com.eatssu.common.enums.StoreType
import com.eatssu.common.enums.Time
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

private const val MENU_SEARCH_MIN_LENGTH = 2

data class FavoritePartnershipItem(
    val partnershipId: Int,
    val storeName: String,
    val storeType: StoreType,
    val description: String,
    val detail: PartnershipRestaurant? = null,
)

enum class MenuFavoriteLoadState {
    Idle,
    Loading,
    Success,
    Error,
}

data class FavoriteState(
    val partnerships: List<FavoritePartnershipItem> = emptyList(),
    val selectedStoreType: StoreType? = null,
    val favoriteMenus: List<FavoriteMenu> = emptyList(),
    val unfavoritedMenuIds: Set<Long> = emptySet(),
    val menuSearchResults: List<MenuFavoriteSearchResult> = emptyList(),
    val menuSearchQuery: String = "",
    val isMenuSearchMode: Boolean = false,
    val submittedMenuSearchQuery: String? = null,
    val favoriteMenuLoadState: MenuFavoriteLoadState = MenuFavoriteLoadState.Idle,
    val menuSearchLoadState: MenuFavoriteLoadState = MenuFavoriteLoadState.Idle,
) {
    val filteredPartnerships: List<FavoritePartnershipItem>
        get() = selectedStoreType?.let { type ->
            partnerships.filter { it.storeType == type }
        } ?: partnerships

    val normalizedMenuSearchQuery: String
        get() = menuSearchQuery.trim()

    val hasSubmittedMenuSearch: Boolean
        get() = submittedMenuSearchQuery == normalizedMenuSearchQuery &&
                normalizedMenuSearchQuery.length >= MENU_SEARCH_MIN_LENGTH
}

data class FavoriteMenuSnackbarEvent(
    @StringRes val messageRes: Int,
    val isError: Boolean,
    val removedMenu: FavoriteMenu? = null,
    val removedPartnerships: List<FavoritePartnershipItem> = emptyList(),
)

@HiltViewModel
class FavoriteViewModel @Inject constructor(
    private val partnershipRepository: PartnershipRepository,
    private val favoritePartnershipDataStore: FavoritePartnershipDataStore,
    private val menuFavoriteRepository: MenuFavoriteRepository,
    private val analyticsTracker: AnalyticsTracker,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<FavoriteState>>(UiState.Init)
    val uiState: StateFlow<UiState<FavoriteState>> = _uiState.asStateFlow()

    private val _menuSnackbarEvents = MutableSharedFlow<FavoriteMenuSnackbarEvent>(
        extraBufferCapacity = 1,
    )
    val menuSnackbarEvents: SharedFlow<FavoriteMenuSnackbarEvent> =
        _menuSnackbarEvents.asSharedFlow()

    private val _todayMenuState = MutableStateFlow(TodayMenuFavoriteState())
    val todayMenuState: StateFlow<TodayMenuFavoriteState> = _todayMenuState.asStateFlow()
    private var todayMenuLoadJob: Job? = null
    private var todayMenuLoadVersion = 0
    private var hasConfiguredTodayMenus = false

    fun configureTodayMenus(restaurant: Restaurant?, time: Time?, expanded: Boolean) {
        if (hasConfiguredTodayMenus) return
        hasConfiguredTodayMenus = true
        val initialRestaurant =
            restaurant?.takeIf { it in todayMenuRestaurants } ?: Restaurant.HAKSIK
        val initialTime = time?.takeIf { isTodayMealAvailable(initialRestaurant, it) } ?: Time.LUNCH
        _todayMenuState.value = TodayMenuFavoriteState(
            restaurant = initialRestaurant, time = initialTime, expanded = expanded,
        )
        if (expanded) loadTodayMenus()
    }

    fun toggleTodayMenus() {
        _todayMenuState.update { it.copy(expanded = !it.expanded) }
        if (_todayMenuState.value.expanded) {
            refreshTodayMenusIfDateChanged()
            if (_todayMenuState.value.loadState == MenuFavoriteLoadState.Idle) loadTodayMenus()
        }
    }

    fun refreshTodayMenusIfDateChanged() {
        if (_todayMenuState.value.date == LocalDate.now()) return
        todayMenuLoadJob?.cancel()
        _todayMenuState.update {
            it.copy(
                date = LocalDate.now(),
                menus = emptyList(),
                selectedMenuIds = emptySet(),
                loadState = MenuFavoriteLoadState.Idle
            )
        }
        if (_todayMenuState.value.expanded) loadTodayMenus()
    }

    fun changeTodayMeal(restaurant: Restaurant, time: Time) {
        if (!isTodayMealAvailable(restaurant, time) || _todayMenuState.value.isSaving) return
        analyticsTracker.track(FavoriteAnalyticsEvent.MenuFilterApplied(restaurant, time))
        if (_todayMenuState.value.restaurant == restaurant && _todayMenuState.value.time == time) return
        _todayMenuState.update {
            it.copy(
                restaurant = restaurant,
                time = time,
                menus = emptyList(),
                selectedMenuIds = emptySet()
            )
        }
        loadTodayMenus()
    }

    fun loadTodayMenus() {
        todayMenuLoadJob?.cancel()
        val requestVersion = ++todayMenuLoadVersion
        _todayMenuState.update {
            it.copy(
                date = LocalDate.now(),
                loadState = MenuFavoriteLoadState.Loading,
                selectedMenuIds = emptySet()
            )
        }
        val request = _todayMenuState.value
        todayMenuLoadJob = viewModelScope.launch {
            val result =
                menuFavoriteRepository.getTodayMenus(request.date, request.restaurant, request.time)
            _todayMenuState.update { current ->
                if (requestVersion != todayMenuLoadVersion || current.restaurant != request.restaurant || current.time != request.time || current.date != request.date) current
                else when (result) {
                    is ApiResult.Success -> current.copy(
                        menus = result.data,
                        loadState = MenuFavoriteLoadState.Success
                    )

                    else -> current.copy(
                        menus = emptyList(),
                        loadState = MenuFavoriteLoadState.Error
                    )
                }
            }
            if (result !is ApiResult.Success && requestVersion == todayMenuLoadVersion &&
                _todayMenuState.value.date == request.date &&
                _todayMenuState.value.restaurant == request.restaurant &&
                _todayMenuState.value.time == request.time
            ) {
                showMenuSnackbar(R.string.favorite_menu_load_error, isError = true)
            }
        }
    }

    fun toggleTodayMenu(menuId: Long) {
        val state = _todayMenuState.value
        if (state.isSaving || state.menus.none { it.menuId == menuId } || menuId in favoriteMenuIds()) return
        _todayMenuState.update {
            it.copy(selectedMenuIds = if (menuId in it.selectedMenuIds) it.selectedMenuIds - menuId else it.selectedMenuIds + menuId)
        }
    }

    fun saveTodayMenus() {
        val state = _todayMenuState.value
        if (state.isSaving || _uiState.value !is UiState.Success) return
        if (state.date != LocalDate.now()) {
            refreshTodayMenusIfDateChanged(); return
        }
        val menus =
            state.menus.filter { it.menuId in state.selectedMenuIds && it.menuId !in favoriteMenuIds() }
        if (menus.isEmpty() || menus.any { it.menuId in pendingMenuActions }) return
        pendingMenuActions.addAll(menus.map { it.menuId })
        _todayMenuState.update { it.copy(isSaving = true) }
        analyticsTracker.track(FavoriteAnalyticsEvent.MenusAddedClicked(menus.size))
        viewModelScope.launch {
            try {
                val results = menus.map { menu ->
                    async { menu to menuFavoriteRepository.addFavoriteMenu(menu.menuId) }
                }.awaitAll()
                val added = results.filter { it.second is ApiResult.Success }.map { it.first }
                val ids = added.map { it.menuId }.toSet()
                updateState { current ->
                    current.copy(
                        favoriteMenus = added.map {
                            FavoriteMenu(
                                it.menuId,
                                it.menuName,
                                it.restaurant,
                                false
                            )
                        } +
                                current.favoriteMenus.filterNot { it.menuId in ids },
                        unfavoritedMenuIds = current.unfavoritedMenuIds - ids,
                        menuSearchResults = current.menuSearchResults.map {
                            if (it.menuId in ids) it.copy(
                                isFavorite = true
                            ) else it
                        },
                    )
                }
                _todayMenuState.update { it.copy(selectedMenuIds = it.selectedMenuIds - ids) }
                showMenuSnackbar(
                    if (added.size == menus.size) R.string.favorite_menu_added_snackbar else R.string.favorite_menu_action_error,
                    isError = added.size != menus.size,
                )
            } finally {
                pendingMenuActions.removeAll(menus.map { it.menuId }.toSet())
                _todayMenuState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun favoriteMenuIds(): Set<Long> {
        val state = (_uiState.value as? UiState.Success)?.data ?: return emptySet()
        return state.favoriteMenus.map { it.menuId }.toSet() - state.unfavoritedMenuIds
    }

    private var menuSearchJob: Job? = null
    private var menuSearchVersion = 0
    private val pendingMenuActions = mutableSetOf<Long>()

    fun loadFavorites() {
        viewModelScope.launch {
            val previous = (_uiState.value as? UiState.Success)?.data ?: FavoriteState()
            _uiState.value = UiState.Loading

            val partnershipJob = async {
                val items = partnershipRepository.getUserFavoritePartnerships()
                    .mapNotNull(Partnership::toFavoriteItemOrNull)
                    .distinctBy { it.partnershipId }
                val order = favoritePartnershipDataStore
                    .reconcile(items.map { it.partnershipId })
                    .distinct()
                val itemById = items.associateBy { it.partnershipId }
                order.mapNotNull(itemById::get)
            }
            val menuJob = async { menuFavoriteRepository.getFavoriteMenus() }

            val partnerships = partnershipJob.await()
            when (val menuResult = menuJob.await()) {
                is ApiResult.Success -> {
                    _uiState.value = UiState.Success(
                        previous.copy(
                            partnerships = partnerships,
                            favoriteMenus = menuResult.data,
                            unfavoritedMenuIds = emptySet(),
                            favoriteMenuLoadState = MenuFavoriteLoadState.Success,
                        ),
                    )
                }

                else -> {
                    _uiState.value = UiState.Success(
                        previous.copy(
                            partnerships = partnerships,
                            favoriteMenus = if (previous.favoriteMenuLoadState == MenuFavoriteLoadState.Success) {
                                previous.favoriteMenus
                            } else {
                                emptyList()
                            },
                            unfavoritedMenuIds = emptySet(),
                            favoriteMenuLoadState = MenuFavoriteLoadState.Error,
                        ),
                    )
                    showMenuSnackbar(R.string.favorite_menu_load_error, isError = true)
                }
            }
        }
    }

    fun onMenuSearchFocusChanged(isFocused: Boolean) {
        if (isFocused) updateState { it.copy(isMenuSearchMode = true) }
    }

    fun exitMenuSearch() {
        menuSearchJob?.cancel()
        menuSearchVersion++
        updateState {
            it.copy(
                menuSearchQuery = "",
                isMenuSearchMode = false,
                submittedMenuSearchQuery = null,
                menuSearchResults = emptyList(),
                menuSearchLoadState = MenuFavoriteLoadState.Idle,
            )
        }
        _todayMenuState.update { it.copy(expanded = false) }
    }

    fun onMenuSearchQueryChanged(query: String) {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        if (current.menuSearchQuery == query) return
        menuSearchJob?.cancel()
        menuSearchVersion++
        updateState {
            it.copy(
                menuSearchQuery = query,
                isMenuSearchMode = true,
                submittedMenuSearchQuery = null,
                menuSearchResults = emptyList(),
                menuSearchLoadState = MenuFavoriteLoadState.Idle,
            )
        }
    }

    fun submitMenuSearch() {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        val keyword = current.normalizedMenuSearchQuery
        if (keyword.length < MENU_SEARCH_MIN_LENGTH) {
            if (keyword.isNotEmpty()) {
                showMenuSnackbar(R.string.favorite_menu_search_too_short, isError = true)
            }
            return
        }
        if (current.menuSearchLoadState == MenuFavoriteLoadState.Loading &&
            current.submittedMenuSearchQuery == keyword
        ) return
        menuSearchJob?.cancel()
        val requestVersion = ++menuSearchVersion
        updateState {
            it.copy(
                isMenuSearchMode = true,
                submittedMenuSearchQuery = keyword,
                menuSearchResults = emptyList(),
                menuSearchLoadState = MenuFavoriteLoadState.Loading,
            )
        }
        menuSearchJob = viewModelScope.launch {
            val result = menuFavoriteRepository.searchMenus(keyword)
            if (requestVersion != menuSearchVersion) return@launch
            val state = (_uiState.value as? UiState.Success)?.data ?: return@launch
            if (!state.isMenuSearchMode || state.normalizedMenuSearchQuery != keyword) return@launch
            when (result) {
                is ApiResult.Success -> updateState {
                    it.copy(
                        menuSearchResults = sortMenuFavoriteSearchResults(result.data, keyword),
                        menuSearchLoadState = MenuFavoriteLoadState.Success,
                    )
                }
                else -> {
                    updateState {
                        it.copy(
                            menuSearchResults = emptyList(),
                            menuSearchLoadState = MenuFavoriteLoadState.Error
                        )
                    }
                    showMenuSnackbar(R.string.favorite_menu_load_error, isError = true)
                }
            }
        }
    }

    fun toggleMenuFavorite(item: MenuFavoriteSearchResult) {
        if (!pendingMenuActions.add(item.menuId)) return
        trackMenuToggle(item.menuId, favorited = !item.isFavorite)
        viewModelScope.launch {
            try {
                val result = if (item.isFavorite) {
                    menuFavoriteRepository.removeFavoriteMenu(item.menuId)
                } else {
                    menuFavoriteRepository.addFavoriteMenu(item.menuId)
                }

                if (result is ApiResult.Success) {
                    updateState { state ->
                        val updatedResults = state.menuSearchResults.map { resultItem ->
                            if (resultItem.menuId == item.menuId) {
                                resultItem.copy(isFavorite = !item.isFavorite)
                            } else {
                                resultItem
                            }
                        }
                        val updatedFavorites = if (item.isFavorite) {
                            state.favoriteMenus.filterNot { it.menuId == item.menuId }
                        } else if (state.favoriteMenus.any { it.menuId == item.menuId }) {
                            state.favoriteMenus
                        } else {
                            listOf(
                                FavoriteMenu(
                                    menuId = item.menuId,
                                    menuName = item.menuName,
                                    restaurant = item.restaurant,
                                    isDiscontinued = false,
                                ),
                            ) + state.favoriteMenus
                        }
                        state.copy(
                            menuSearchResults = updatedResults,
                            favoriteMenus = updatedFavorites,
                            unfavoritedMenuIds = state.unfavoritedMenuIds - item.menuId,
                        )
                    }
                    showMenuSnackbar(
                        messageRes = if (item.isFavorite) {
                            R.string.favorite_menu_deleted_snackbar
                        } else {
                            R.string.favorite_menu_added_snackbar
                        },
                        isError = false,
                        removedMenu = if (item.isFavorite) {
                            FavoriteMenu(item.menuId, item.menuName, item.restaurant, false)
                        } else null,
                    )
                } else {
                    showMenuSnackbar(R.string.favorite_menu_action_error, isError = true)
                }
            } finally {
                pendingMenuActions.remove(item.menuId)
            }
        }
    }

    fun toggleFavoriteMenu(item: FavoriteMenu) {
        if (!pendingMenuActions.add(item.menuId)) return
        viewModelScope.launch {
            try {
                val state = (_uiState.value as? UiState.Success)?.data ?: return@launch
                val isFavorite = item.menuId !in state.unfavoritedMenuIds
                trackMenuToggle(item.menuId, favorited = !isFavorite)
                val result = if (isFavorite) {
                    menuFavoriteRepository.removeFavoriteMenu(item.menuId)
                } else {
                    menuFavoriteRepository.addFavoriteMenu(item.menuId)
                }

                when (result) {
                    is ApiResult.Success -> {
                        updateState { current ->
                            current.copy(
                                favoriteMenus = if (isFavorite) {
                                    current.favoriteMenus.filterNot { it.menuId == item.menuId }
                                } else {
                                    current.favoriteMenus
                                },
                                unfavoritedMenuIds = current.unfavoritedMenuIds - item.menuId,
                                menuSearchResults = current.menuSearchResults.map { searchResult ->
                                    if (searchResult.menuId == item.menuId) {
                                        searchResult.copy(isFavorite = !isFavorite)
                                    } else {
                                        searchResult
                                    }
                                },
                            )
                        }
                        showMenuSnackbar(
                            if (isFavorite) R.string.favorite_menu_deleted_snackbar
                            else R.string.favorite_menu_added_snackbar,
                            isError = false,
                            removedMenu = item.takeIf { isFavorite },
                        )
                    }

                    else -> showMenuSnackbar(R.string.favorite_menu_action_error, isError = true)
                }
            } finally {
                pendingMenuActions.remove(item.menuId)
            }
        }
    }

    private fun trackMenuToggle(menuId: Long, favorited: Boolean) {
        analyticsTracker.track(
            FavoriteAnalyticsEvent.Toggled(favorited, FavoriteAnalyticsEvent.PickType.MENU, menuId),
        )
    }

    fun selectStoreType(storeType: StoreType?) {
        analyticsTracker.track(FavoriteAnalyticsEvent.PartnerCategoryClicked(storeType))
        updateState { it.copy(selectedStoreType = storeType) }
    }

    fun removeFavorite(partnershipId: Int) {
        removeFavorites(setOf(partnershipId))
    }

    fun removeFavorites(partnershipIds: Set<Int>) {
        if (partnershipIds.isEmpty()) return
        val items = (_uiState.value as? UiState.Success)?.data?.partnerships
            ?.filter { it.partnershipId in partnershipIds }.orEmpty()
        val targets = items.filter { pendingPartnershipActions.add(it.partnershipId) }
        if (targets.isEmpty()) return
        targets.forEach {
            analyticsTracker.track(FavoriteAnalyticsEvent.PartnerRemoveClicked(it.partnershipId))
        }
        viewModelScope.launch {
            try {
                val successfulItems = targets.map { item ->
                    async {
                        val result = partnershipRepository.likePartnership(item.partnershipId, wasLiked = true)
                        if (result is ApiResult.Success) item else null
                    }
                }.awaitAll().filterNotNull()
                val successfulIds = successfulItems.map { it.partnershipId }.toSet()
                if (successfulItems.isNotEmpty()) {
                    updateState { state ->
                        state.copy(partnerships = state.partnerships.filterNot { it.partnershipId in successfulIds })
                    }
                    showMenuSnackbar(
                        R.string.favorite_deleted_snackbar, isError = false,
                        removedPartnerships = successfulItems,
                    )
                } else {
                    showMenuSnackbar(R.string.favorite_menu_action_error, true)
                }
            } finally {
                targets.forEach { pendingPartnershipActions.remove(it.partnershipId) }
            }
        }
    }

    fun restoreFavorites(items: List<FavoritePartnershipItem>) {
        val targets = items.filter { pendingPartnershipActions.add(it.partnershipId) }
        if (targets.isEmpty()) return

        viewModelScope.launch {
            try {
                val restoredItems = targets.map { item ->
                    async {
                        val result = partnershipRepository.likePartnership(item.partnershipId, wasLiked = false)
                        if (result is ApiResult.Success) item else null
                    }
                }.awaitAll().filterNotNull()
                if (restoredItems.isNotEmpty()) {
                    updateState { state ->
                        val existingIds = state.partnerships.map { it.partnershipId }.toSet()
                        val newlyAdded = restoredItems.filterNot { it.partnershipId in existingIds }
                        state.copy(partnerships = newlyAdded + state.partnerships)
                    }
                }
                if (restoredItems.size != targets.size) showMenuSnackbar(R.string.favorite_menu_action_error, true)
            } finally {
                targets.forEach { pendingPartnershipActions.remove(it.partnershipId) }
            }
        }
    }

    private val pendingPartnershipActions = mutableSetOf<Int>()

    fun restoreMenu(item: FavoriteMenu) {
        if (!pendingMenuActions.add(item.menuId)) return
        viewModelScope.launch {
            try {
                if (menuFavoriteRepository.addFavoriteMenu(item.menuId) is ApiResult.Success) {
                    updateState { state ->
                        state.copy(
                            favoriteMenus = if (state.favoriteMenus.any { it.menuId == item.menuId }) {
                                state.favoriteMenus
                            } else listOf(item) + state.favoriteMenus,
                            menuSearchResults = state.menuSearchResults.map {
                                if (it.menuId == item.menuId) it.copy(isFavorite = true) else it
                            },
                            unfavoritedMenuIds = state.unfavoritedMenuIds - item.menuId,
                        )
                    }
                } else showMenuSnackbar(R.string.favorite_menu_action_error, true)
            } finally {
                pendingMenuActions.remove(item.menuId)
            }
        }
    }

    private fun updateState(transform: (FavoriteState) -> FavoriteState) {
        _uiState.update { current ->
            if (current is UiState.Success) {
                UiState.Success(transform(current.data))
            } else {
                current
            }
        }
    }

    private fun showMenuSnackbar(
        @StringRes messageRes: Int,
        isError: Boolean,
        removedMenu: FavoriteMenu? = null,
        removedPartnerships: List<FavoritePartnershipItem> = emptyList(),
    ) {
        _menuSnackbarEvents.tryEmit(
            FavoriteMenuSnackbarEvent(
                messageRes = messageRes,
                isError = isError,
                removedMenu = removedMenu,
                removedPartnerships = removedPartnerships,
            ),
        )
    }
}

private fun Partnership.toFavoriteItemOrNull(): FavoritePartnershipItem? {
    val representative = partnershipInfos.firstOrNull { it.isLiked }
        ?: partnershipInfos.firstOrNull()
        ?: return null

    return FavoritePartnershipItem(
        partnershipId = representative.id,
        storeName = storeName,
        storeType = restaurantType,
        description = representative.description,
        detail = PartnershipRestaurant(
            id = representative.id,
            partnershipType = representative.partnershipType,
            storeName = storeName,
            description = representative.description,
            startDate = representative.startDate,
            endDate = representative.endDate,
            storeType = restaurantType,
            longitude = longitude,
            latitude = latitude,
            collegeName = representative.collegeName,
            departmentName = representative.departmentName,
            partnershipLikeCount = representative.likeCount,
            likedByUser = representative.isLiked,
            naverMapUrl = naverMapUrl,
            kakaoMapUrl = kakaoMapUrl,
        ),
    )
}
