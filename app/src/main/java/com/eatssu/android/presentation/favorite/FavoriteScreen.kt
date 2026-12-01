package com.eatssu.android.presentation.favorite

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eatssu.android.analytics.LocalAnalyticsTracker
import com.eatssu.android.domain.model.FavoriteMenu
import com.eatssu.android.domain.model.MenuFavoriteSearchResult
import com.eatssu.android.domain.model.PartnershipRestaurant
import com.eatssu.android.presentation.map.component.MapStyleTabs
import com.eatssu.android.presentation.map.component.PartnershipCategory
import com.eatssu.android.presentation.map.component.PartnershipCategoryChip
import com.eatssu.android.presentation.map.iconRes
import com.eatssu.android.presentation.util.TrackScreenViewEvent
import com.eatssu.android.R
import com.eatssu.common.UiState
import com.eatssu.common.analytics.FavoriteAnalyticsEvent
import com.eatssu.common.enums.Restaurant
import com.eatssu.common.enums.ScreenId
import com.eatssu.common.enums.StoreType
import com.eatssu.common.enums.Time
import com.eatssu.design_system.component.DelayedLoadingIndicator
import com.eatssu.design_system.component.EatSsuSnackbar
import com.eatssu.design_system.component.EatSsuSnackbarType
import com.eatssu.design_system.theme.Danger
import com.eatssu.design_system.theme.EatssuTheme
import com.eatssu.design_system.theme.Error
import com.eatssu.design_system.theme.Gray200
import com.eatssu.design_system.theme.Gray300
import com.eatssu.design_system.theme.Gray400
import com.eatssu.design_system.theme.Gray500
import com.eatssu.design_system.theme.Gray600
import com.eatssu.design_system.theme.Gray700
import com.eatssu.design_system.theme.pretendardMedium
import com.eatssu.design_system.theme.pretendardSemiBold
import com.eatssu.design_system.theme.Primary
import com.eatssu.design_system.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.math.roundToInt

private const val MENU_PAGE = 0
private const val PARTNERSHIP_PAGE = 1

@Composable
fun FavoriteRoute(
    viewModel: FavoriteViewModel,
    showPartnership: Boolean = false,
    onPartnershipClick: (PartnershipRestaurant) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val todayState by viewModel.todayMenuState.collectAsStateWithLifecycle()
    val analyticsTracker = LocalAnalyticsTracker.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshTodayMenusIfDateChanged() }
    LaunchedEffect(viewModel) {
        while (true) {
            val now = ZonedDateTime.now()
            delay(
                Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.zone))
                    .toMillis().coerceAtLeast(1)
            )
            viewModel.refreshTodayMenusIfDateChanged()
        }
    }
    var menuSnackbarEvent by remember { mutableStateOf<FavoriteMenuSnackbarEvent?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.menuSnackbarEvents.collectLatest { event ->
            menuSnackbarEvent = event
            delay(3500)
            menuSnackbarEvent = null
        }
    }
    FavoriteScreen(
        uiState = uiState,
        showPartnership = showPartnership,
        onStoreTypeSelected = viewModel::selectStoreType,
        onPartnershipClick = { partnership ->
            analyticsTracker.track(FavoriteAnalyticsEvent.PartnerDetailClicked(partnership.id))
            onPartnershipClick(partnership)
        },
        onRemoveFavorite = viewModel::removeFavorite,
        onRemoveFavorites = viewModel::removeFavorites,
        onMenuSearchQueryChanged = viewModel::onMenuSearchQueryChanged,
        onMenuSearchFocusChanged = viewModel::onMenuSearchFocusChanged,
        onMenuSearchSubmit = viewModel::submitMenuSearch,
        onMenuSearchExit = viewModel::exitMenuSearch,
        onSearchFavoriteClick = viewModel::toggleMenuFavorite,
        onFavoriteMenuClick = viewModel::toggleFavoriteMenu,
        menuSnackbarEvent = menuSnackbarEvent,
        onUndoSnackbar = {
            val event = menuSnackbarEvent
            menuSnackbarEvent = null
            event?.removedMenu?.let(viewModel::restoreMenu)
            event?.removedPartnerships?.let(viewModel::restoreFavorites)
        },
        todayMenuState = todayState,
        onTodayToggleExpanded = viewModel::toggleTodayMenus,
        onTodayChangeMeal = viewModel::changeTodayMeal,
        onTodayToggleMenu = viewModel::toggleTodayMenu,
        onTodaySave = viewModel::saveTodayMenus,
        onTodayRetry = viewModel::loadTodayMenus,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FavoriteScreen(
    uiState: UiState<FavoriteState>,
    showPartnership: Boolean = false,
    onStoreTypeSelected: (StoreType?) -> Unit,
    onPartnershipClick: (PartnershipRestaurant) -> Unit,
    onRemoveFavorite: (Int) -> Unit = {},
    onRemoveFavorites: (Set<Int>) -> Unit = {},
    onMenuSearchQueryChanged: (String) -> Unit = {},
    onMenuSearchFocusChanged: (Boolean) -> Unit = {},
    onMenuSearchSubmit: () -> Unit = {},
    onMenuSearchExit: () -> Unit = {},
    onSearchFavoriteClick: (MenuFavoriteSearchResult) -> Unit = {},
    onFavoriteMenuClick: (FavoriteMenu) -> Unit = {},
    menuSnackbarEvent: FavoriteMenuSnackbarEvent? = null,
    onUndoSnackbar: () -> Unit = {},
    todayMenuState: TodayMenuFavoriteState = TodayMenuFavoriteState(),
    onTodayToggleExpanded: () -> Unit = {},
    onTodayChangeMeal: (Restaurant, Time) -> Unit = { _, _ -> },
    onTodayToggleMenu: (Long) -> Unit = {},
    onTodaySave: () -> Unit = {},
    onTodayRetry: () -> Unit = {},
) {
    val analyticsTracker = LocalAnalyticsTracker.current
    var selectedPage by rememberSaveable { mutableStateOf(if (showPartnership) PARTNERSHIP_PAGE else MENU_PAGE) }
    var isEditMode by remember { mutableStateOf(false) }
    var selectedPartnershipIds by remember { mutableStateOf(setOf<Int>()) }
    var bodyTopInRoot by remember { mutableFloatStateOf(0f) }
    var searchBottomInRoot by remember { mutableFloatStateOf(0f) }
    val isKeyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val isShortSearchFeedback = menuSnackbarEvent?.messageRes == R.string.favorite_menu_search_too_short
    val showFeedback = menuSnackbarEvent != null &&
        (!isShortSearchFeedback || selectedPage == MENU_PAGE &&
            (uiState as? UiState.Success)?.data?.isMenuSearchMode == true)
    val searchAnchorProgress = animateFloatAsState(
        targetValue = if (isShortSearchFeedback && isKeyboardVisible) 1f else 0f,
        label = "shortSearchFeedbackAnchor",
    )
    val feedbackBottomGap = with(LocalDensity.current) { 20.dp.roundToPx() }
    val feedbackAlignment = Alignment { size, space, _ ->
        val bottomAnchor = (space.height - size.height - feedbackBottomGap).coerceAtLeast(0)
        val searchAnchor = (searchBottomInRoot - bodyTopInRoot).coerceIn(0f, bottomAnchor.toFloat())
        val top = bottomAnchor + (searchAnchor - bottomAnchor) * searchAnchorProgress.value
        IntOffset((space.width - size.width) / 2, top.roundToInt())
    }

    BackHandler(enabled = isEditMode) {
        isEditMode = false
        selectedPartnershipIds = emptySet()
    }

    TrackScreenViewEvent(ScreenId.MAP_FAVORITE)

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 17.dp)
                        .height(56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.favorite_title),
                        style = EatssuTheme.typography.subtitle1,
                        color = Gray700,
                        textAlign = TextAlign.Center,
                    )

                    if (isEditMode) IconButton(
                        onClick = {
                            isEditMode = false
                            selectedPartnershipIds = emptySet()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 12.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_left),
                            contentDescription = stringResource(R.string.nav_back),
                            tint = Gray500,
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(bottom = dimensionResource(R.dimen.bottom_nav_height))
                .onGloballyPositioned { bodyTopInRoot = it.positionInRoot().y },
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (isEditMode) {
                    FavoriteEditContent(
                        uiState = uiState,
                        selectedPartnershipIds = selectedPartnershipIds,
                        onToggleSelect = { id ->
                            selectedPartnershipIds = if (id in selectedPartnershipIds) {
                                selectedPartnershipIds - id
                            } else {
                                selectedPartnershipIds + id
                            }
                        },
                        onToggleSelectAll = { allIds, isAllSelected ->
                            selectedPartnershipIds = if (isAllSelected) emptySet() else allIds
                        },
                        onDelete = {
                            onRemoveFavorites(selectedPartnershipIds)
                            selectedPartnershipIds = emptySet()
                            isEditMode = false
                        },
                    )
                } else {
                    MapStyleTabs(
                        favoritesDesign = true,
                        labels = listOf(
                            stringResource(R.string.favorite_menu_tab),
                            stringResource(R.string.favorite_partnership_tab),
                        ),
                        selectedPage = selectedPage,
                        onPageSelected = { page ->
                            analyticsTracker.track(
                                if (page == MENU_PAGE) FavoriteAnalyticsEvent.MenuTabClicked
                                else FavoriteAnalyticsEvent.PartnerTabClicked,
                            )
                            selectedPage = page
                        },
                    )

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (selectedPage == PARTNERSHIP_PAGE) {
                            FavoritePartnershipContent(
                                uiState = uiState,
                                onStoreTypeSelected = onStoreTypeSelected,
                                onPartnershipClick = onPartnershipClick,
                                onRemoveFavorite = onRemoveFavorite,
                                onEditClick = {
                                    isEditMode = true
                                    selectedPartnershipIds = emptySet()
                                },
                            )
                        } else {
                            FavoriteMenuContent(
                                uiState = uiState,
                                onSearchQueryChanged = onMenuSearchQueryChanged,
                                onSearchFocusChanged = onMenuSearchFocusChanged,
                                onSearchSubmit = onMenuSearchSubmit,
                                onSearchExit = onMenuSearchExit,
                                onSearchFieldBottomChanged = { searchBottomInRoot = it },
                                onSearchFavoriteClick = onSearchFavoriteClick,
                                onFavoriteMenuClick = onFavoriteMenuClick,
                                todayMenuState = todayMenuState,
                                onTodayToggleExpanded = onTodayToggleExpanded,
                                onTodayChangeMeal = onTodayChangeMeal,
                                onTodayToggleMenu = onTodayToggleMenu,
                                onTodaySave = onTodaySave,
                                onTodayRetry = onTodayRetry,
                            )
                        }
                    }
                }
            }

            Box(Modifier.matchParentSize().imePadding()) {
                AnimatedVisibility(
                    visible = showFeedback,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(feedbackAlignment)
                        .padding(horizontal = 24.dp),
                ) {
                    menuSnackbarEvent?.let { event ->
                        EatSsuSnackbar(
                            message = stringResource(event.messageRes),
                            modifier = Modifier.fillMaxWidth(),
                            messageStyle = EatssuTheme.typography.body2,
                            maxLines = 1,
                            compact = true,
                            actionLabel = if (event.removedMenu != null || event.removedPartnerships.isNotEmpty()) {
                                stringResource(R.string.favorite_undo)
                            } else null,
                            onActionClick = onUndoSnackbar,
                            actionStyle = EatssuTheme.typography.button2.copy(
                                fontFamily = pretendardSemiBold,
                                fontSize = if (event.removedMenu != null) 12.sp else 14.sp,
                                lineHeight = if (event.removedMenu != null) 18.sp else 20.sp,
                            ),
                            type = if (event.isError) {
                                EatSsuSnackbarType.Danger
                            } else {
                                EatSsuSnackbarType.Success
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteEditContent(
    uiState: UiState<FavoriteState>,
    selectedPartnershipIds: Set<Int>,
    onToggleSelect: (Int) -> Unit,
    onToggleSelectAll: (Set<Int>, Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    when (uiState) {
        UiState.Init, UiState.Loading -> DelayedLoadingIndicator(modifier = Modifier.fillMaxSize())
        UiState.Error -> FavoriteEmptyContent()
        is UiState.Success -> {
            val partnerships = uiState.data.filteredPartnerships
            if (partnerships.isEmpty()) {
                FavoriteEmptyContent()
            } else {
                val allIds = partnerships.map { it.partnershipId }.toSet()
                val isAllSelected =
                    allIds.isNotEmpty() && selectedPartnershipIds.size == allIds.size

                Column(modifier = Modifier.fillMaxSize()) {
                    FavoriteSelectAllRow(
                        isAllSelected = isAllSelected,
                        onToggleSelectAll = { onToggleSelectAll(allIds, isAllSelected) },
                    )
                    HorizontalDivider(color = Gray200, thickness = 2.dp)

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        itemsIndexed(
                            items = partnerships,
                            key = { index, item -> "${item.partnershipId}_$index" },
                        ) { index, item ->
                            val isSelected = item.partnershipId in selectedPartnershipIds
                            FavoriteEditRow(
                                item = item,
                                isSelected = isSelected,
                                onToggle = { onToggleSelect(item.partnershipId) },
                            )
                            if (index < partnerships.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    color = Gray200,
                                )
                            }
                        }
                    }

                    val count = selectedPartnershipIds.size
                    val isEnabled = count > 0
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .height(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isEnabled) Error else Gray200)
                            .clickable(enabled = isEnabled, onClick = onDelete),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (count > 0) {
                                stringResource(R.string.favorite_delete_count, count)
                            } else {
                                stringResource(R.string.favorite_delete)
                            },
                            style = EatssuTheme.typography.button1.copy(fontFamily = pretendardSemiBold),
                            color = if (isEnabled) White else Gray400,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteSelectAllRow(
    isAllSelected: Boolean,
    onToggleSelectAll: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleSelectAll)
            .padding(start = 32.dp, end = 24.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularCheckbox(
            checked = isAllSelected,
            onCheckedChange = onToggleSelectAll,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.favorite_select_all),
            style = EatssuTheme.typography.subtitle2.copy(lineHeight = 24.sp),
            color = Color.Black,
        )
    }
}

@Composable
private fun FavoriteEditRow(
    item: FavoritePartnershipItem,
    isSelected: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularCheckbox(
            checked = isSelected,
            onCheckedChange = onToggle,
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.storeName,
                    style = EatssuTheme.typography.subtitle1,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.storeType.value,
                    style = EatssuTheme.typography.caption2.copy(fontFamily = pretendardMedium),
                    color = Gray600,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.description,
                style = EatssuTheme.typography.body3,
                color = Gray600,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            painter = painterResource(R.drawable.ic_arrow_right),
            tint = Gray300,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun CircularCheckbox(
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (() -> Unit)? = null,
) {
    val clickableModifier = if (onCheckedChange != null) {
        modifier.clickable(onClick = onCheckedChange)
    } else {
        modifier
    }

    Canvas(
        modifier = clickableModifier.size(24.dp),
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f - 1.dp.toPx()

        if (checked) {
            drawCircle(
                color = Primary,
                radius = radius,
                center = center,
            )
            val path = Path().apply {
                moveTo(size.width * 0.28f, size.height * 0.50f)
                lineTo(size.width * 0.44f, size.height * 0.66f)
                lineTo(size.width * 0.72f, size.height * 0.36f)
            }
            drawPath(
                path = path,
                color = White,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        } else {
            drawCircle(
                color = White,
                radius = radius,
                center = center,
            )
            drawCircle(
                color = Gray300,
                radius = radius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            val path = Path().apply {
                moveTo(size.width * 0.28f, size.height * 0.50f)
                lineTo(size.width * 0.44f, size.height * 0.66f)
                lineTo(size.width * 0.72f, size.height * 0.36f)
            }
            drawPath(
                path = path,
                color = Gray300,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

@Composable
private fun FavoritePartnershipContent(
    uiState: UiState<FavoriteState>,
    onStoreTypeSelected: (StoreType?) -> Unit,
    onPartnershipClick: (PartnershipRestaurant) -> Unit,
    onRemoveFavorite: (Int) -> Unit,
    onEditClick: () -> Unit,
) {
    when (uiState) {
        UiState.Init, UiState.Loading -> DelayedLoadingIndicator(modifier = Modifier.fillMaxSize())
        UiState.Error -> FavoriteEmptyContent()
        is UiState.Success -> Column(modifier = Modifier.fillMaxSize()) {
            FavoriteFilters(
                selectedStoreType = uiState.data.selectedStoreType,
                onStoreTypeSelected = onStoreTypeSelected,
                onEditClick = onEditClick,
            )

            if (uiState.data.filteredPartnerships.isEmpty()) {
                FavoriteEmptyContent()
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(
                        items = uiState.data.filteredPartnerships,
                        key = { index, item -> "${item.partnershipId}_$index" },
                    ) { index, item ->
                        FavoriteSwipeToDismissItem(
                            item = item,
                            onClick = { item.detail?.let(onPartnershipClick) },
                            onRemoveFavorite = onRemoveFavorite,
                        )
                        if (index < uiState.data.filteredPartnerships.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 24.dp),
                                color = Gray200,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteFilters(
    selectedStoreType: StoreType?,
    onStoreTypeSelected: (StoreType?) -> Unit,
    onEditClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PartnershipCategory.entries.forEach { category ->
                PartnershipCategoryChip(
                    category = category,
                    isSelected = selectedStoreType == category.storeType,
                    onClick = { onStoreTypeSelected(category.storeType) },
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.favorite_edit),
            style = EatssuTheme.typography.button2.copy(fontFamily = pretendardSemiBold),
            color = Gray500,
            modifier = Modifier.clickable(onClick = onEditClick),
        )
    }
}

@Composable
private fun FavoriteSwipeToDismissItem(
    item: FavoritePartnershipItem,
    onClick: () -> Unit,
    onRemoveFavorite: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val maxOffsetPx = with(LocalDensity.current) { -72.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(Color.White),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(
            modifier = Modifier
                .width(72.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Danger)
                    .clickable {
                        scope.launch { offsetX.animateTo(0f) }
                        onRemoveFavorite(item.partnershipId)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_favorite_swipe_delete),
                    contentDescription = stringResource(R.string.button_delete),
                    tint = Color.Unspecified,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .fillMaxWidth()
                .background(Color.White)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (offsetX.value < maxOffsetPx / 2) {
                                    offsetX.animateTo(maxOffsetPx)
                                } else {
                                    offsetX.animateTo(0f)
                                }
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                val newOffset =
                                    (offsetX.value + dragAmount).coerceIn(maxOffsetPx, 0f)
                                offsetX.snapTo(newOffset)
                            }
                        },
                    )
                },
        ) {
            FavoritePartnershipRow(
                item = item,
                onClick = {
                    if (offsetX.value < 0f) {
                        scope.launch { offsetX.animateTo(0f) }
                    } else {
                        onClick()
                    }
                },
            )
        }
    }
}

@Composable
private fun FavoritePartnershipRow(
    item: FavoritePartnershipItem,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(Primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(item.storeType.iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.storeName,
                    style = EatssuTheme.typography.subtitle1,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.storeType.value,
                    style = EatssuTheme.typography.caption2.copy(fontFamily = pretendardMedium),
                    color = Gray600,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.description,
                style = EatssuTheme.typography.body3,
                color = Gray600,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            painter = painterResource(R.drawable.ic_arrow_right),
            tint = Gray300,
            contentDescription = stringResource(R.string.favorite_open_detail),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun FavoriteEmptyContent(
    title: String = stringResource(R.string.favorite_empty_title),
    description: String = stringResource(R.string.favorite_empty_description),
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            style = EatssuTheme.typography.subtitle2.copy(lineHeight = 24.sp),
            textAlign = TextAlign.Center,
            color = Gray600,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = description,
            style = EatssuTheme.typography.caption2.copy(fontFamily = pretendardMedium),
            textAlign = TextAlign.Center,
            color = Gray600,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FavoriteScreenPreview() {
    EatssuTheme {
        FavoriteScreen(
            uiState = UiState.Success(
                FavoriteState(
                    partnerships = listOf(
                        FavoritePartnershipItem(
                            1,
                            "식당 이름",
                            StoreType.RESTAURANT,
                            "학생증 인증하면 음료수 1개 증정"
                        ),
                        FavoritePartnershipItem(2, "카페 이름", StoreType.CAFE, "학생증 인증하면 음료수 1개 증정"),
                    ),
                ),
            ),
            showPartnership = true,
            onStoreTypeSelected = {},
            onPartnershipClick = {},
        )
    }
}
