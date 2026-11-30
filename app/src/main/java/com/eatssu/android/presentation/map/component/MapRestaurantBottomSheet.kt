package com.eatssu.android.presentation.map.component

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eatssu.android.presentation.map.iconRes
import com.eatssu.android.presentation.map.PartnershipFavoriteFeedback
import com.eatssu.android.presentation.map.model.RestaurantInfo
import com.eatssu.android.presentation.util.TrackScreenViewEvent
import com.eatssu.android.R
import com.eatssu.common.enums.ScreenId
import com.eatssu.common.enums.StoreType
import com.eatssu.design_system.theme.EatssuTheme
import com.eatssu.design_system.theme.Gray200
import com.eatssu.design_system.theme.Gray400
import com.eatssu.design_system.theme.Gray500
import com.eatssu.design_system.theme.Gray600
import com.eatssu.design_system.theme.Primary
import com.eatssu.design_system.theme.pretendardBold
import com.eatssu.design_system.theme.pretendardMedium
import com.eatssu.design_system.theme.pretendardSemiBold
import androidx.compose.ui.unit.sp
import com.eatssu.design_system.component.EatSsuSnackbar
import com.eatssu.design_system.component.EatSsuSnackbarType
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MapRestaurantBottomSheet(
    storeName: String,
    storeType: StoreType,
    mapRestaurantList: List<RestaurantInfo>,
    isLiked: Boolean = false,
    onFavoriteClick: () -> Unit = {},
    onNaverMapClick: () -> Unit = {},
    onKakaoMapClick: () -> Unit = {},
    onDismiss: () -> Unit = {},
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    favoriteFeedback: PartnershipFavoriteFeedback? = null,
    onUndoFavorite: () -> Unit = {},
    onDismissFeedback: (Long) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        sheetState.show()
    }

    LaunchedEffect(favoriteFeedback?.eventId) {
        favoriteFeedback?.let {
            delay(3500)
            onDismissFeedback(it.eventId)
        }
    }

    TrackScreenViewEvent(ScreenId.MAP_DETAIL)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = White,
        sheetState = sheetState,
        dragHandle = null,
        scrimColor = scrimColor,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White)
                    .padding(bottom = 20.dp)
            ) {
            // 상단 회색 바
            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(30.dp)
                    .height(4.dp)
                    .background(
                        color = Gray400,
                        shape = RoundedCornerShape(10.dp)
                    )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 상단 타이틀 라인
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = storeName,
                        style = EatssuTheme.typography.subtitle1.copy(
                            fontFamily = pretendardBold,
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                        ),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = storeType.iconRes),
                                contentDescription = storeName,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = stringResource(id = storeType.displayNameResId),
                            style = EatssuTheme.typography.body2,
                            color = Gray500,
                        )
                    }
                }

                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier.align(Alignment.Top).size(24.dp),
                ) {
                    Icon(
                        painter = painterResource(
                            if (isLiked) R.drawable.ic_like_filled else R.drawable.ic_like_line,
                        ),
                        contentDescription = stringResource(
                            if (isLiked) R.string.favorite_remove_partnership else R.string.favorite_add_partnership,
                        ),
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 제휴 리스트
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            ) {
                itemsIndexed(mapRestaurantList) { index, item ->
                    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                        if (index > 0) Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                        Text(
                            text = buildAnnotatedString {
                                when {
                                    item.collegeName != null && item.departmentName == null -> {
                                        append(item.collegeName)
                                    }
                                    item.collegeName == null && item.departmentName != null -> {
                                        append(item.departmentName)
                                    }
                                    item.collegeName != null && item.departmentName != null -> {
                                        append("${item.collegeName}${item.departmentName}")
                                    }
                                    else -> {
                                        append(stringResource(R.string.map_unknown_college_department))
                                    }
                                }

                            },
                            style = EatssuTheme.typography.body2,
                        )
                        Text(
                            text = item.period,
                            modifier = Modifier.padding(top = 1.dp),
                            style = EatssuTheme.typography.caption2.copy(fontFamily = pretendardMedium),
                            color = Gray500,
                        )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = item.benefit,
                            style = EatssuTheme.typography.body3,
                            color = Gray600
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (index < mapRestaurantList.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Gray200)
                            )
                        }
                    }
                }
            }

                // The feedback occupies its own footer space so the benefits remain scrollable and visible.
                favoriteFeedback?.let { feedback ->
                    EatSsuSnackbar(
                        message = stringResource(feedback.messageRes),
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .fillMaxWidth(),
                        actionLabel = if (feedback.undoPartnershipId != null) {
                            stringResource(R.string.favorite_undo)
                        } else null,
                        onActionClick = onUndoFavorite,
                        type = if (feedback.isError) EatSsuSnackbarType.Danger else EatSsuSnackbarType.Success,
                        messageStyle = EatssuTheme.typography.body2,
                        actionStyle = EatssuTheme.typography.button2.copy(fontFamily = pretendardSemiBold),
                        compact = true,
                    )
                    Spacer(Modifier.height(12.dp))
                }

                MapLinkButtons(
                    onKakaoMapClick = onKakaoMapClick,
                    onNaverMapClick = onNaverMapClick,
                    rowHeight = 48.dp,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MapRestaurantBottomSheetPreview() {
    val dummyList = listOf(
        RestaurantInfo("경영대", null, "09.03~12.18","학생증 인증하면 음료수 1개 증정"),
        RestaurantInfo("IT대", null,"09.01~12.31", "학생증 인증하고 카카오페이 결제 시 10% 할인, 긴내용긴내용긴내용긴내용"),
        RestaurantInfo(null, "글로벌미디어학부", "09.03~12.18", "학생증 인증하면 음료수 1개 증정"),
        RestaurantInfo("공과대", null,"09.01~12.31", "학생증 인증하고 카카오페이 결제 시 10% 할인, 긴내용긴내용")
    )

    EatssuTheme {
        Surface {
            MapRestaurantBottomSheet(
                storeName = "현선이네",
                mapRestaurantList = dummyList,
                storeType = StoreType.RESTAURANT,
            )
        }
    }
}
