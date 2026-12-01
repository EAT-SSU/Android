package com.eatssu.android.analytics

import com.eatssu.common.analytics.AnalyticsEvent
import com.eatssu.common.analytics.FavoriteAnalyticsEvent
import com.eatssu.common.analytics.NotificationAnalyticsEvent
import com.eatssu.common.enums.Restaurant
import com.eatssu.common.enums.StoreType
import com.eatssu.common.enums.Time
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe

class FavoriteAnalyticsEventsBehaviorSpec : BehaviorSpec({
    given("찜과 알림함 분석 이벤트") {
        then("이벤트 11개의 이름과 파라미터가 명세와 일치한다") {
            val cases: List<Triple<AnalyticsEvent, String, Map<String, Any>>> = listOf(
                Triple(
                    FavoriteAnalyticsEvent.NavigationClicked(1L, 2L), "click_favorite",
                    mapOf("college" to 1L, "major" to 2L),
                ),
                Triple(FavoriteAnalyticsEvent.MenuTabClicked, "click_favorite_menu", emptyMap()),
                Triple(FavoriteAnalyticsEvent.PartnerTabClicked, "click_favorite_partner_restaurant", emptyMap()),
                Triple(
                    FavoriteAnalyticsEvent.MenuFilterApplied(Restaurant.DODAM, Time.DINNER),
                    "click_favorite_menu_filter", mapOf("restaurants" to "dodam", "mealtime" to "dinner"),
                ),
                Triple(
                    FavoriteAnalyticsEvent.PartnerCategoryClicked(StoreType.PUB),
                    "click_favorite_partner_category", mapOf("category" to "drink"),
                ),
                Triple(
                    FavoriteAnalyticsEvent.Toggled(false, FavoriteAnalyticsEvent.PickType.MENU, 3L),
                    "click_favorite_toggle", mapOf("favorited" to false, "pick_type" to "menu", "pick_id" to 3L),
                ),
                Triple(
                    FavoriteAnalyticsEvent.MenusAddedClicked(2),
                    "click_add_favorite_n_menus", mapOf("n_menus" to 2L),
                ),
                Triple(
                    FavoriteAnalyticsEvent.PartnerRemoveClicked(4),
                    "click_remove_favorite_partner_restaurant", mapOf("partner_restaurant_id" to 4L),
                ),
                Triple(
                    FavoriteAnalyticsEvent.PartnerDetailClicked(4),
                    "click_favorite_partner_restaurant_detail", mapOf("partner_restaurant_id" to 4L),
                ),
                Triple(
                    NotificationAnalyticsEvent.FavoriteMenuNotificationClicked(5L),
                    "click_notification_in_app", mapOf("notification_id" to 5L),
                ),
                Triple(NotificationAnalyticsEvent.ReadAllClicked, "click_read_all_notifications", emptyMap()),
            )
            cases.map { it.first.eventName }.toSet().size shouldBe 11
            cases.forEach { (event, name, properties) ->
                event.eventName shouldBe name
                (name.length <= 40) shouldBe true
                event.properties shouldBe properties
            }
        }

        then("제휴찜 필터는 한국어 라벨이 아니라 정해진 카테고리 코드로 기록한다") {
            mapOf(null to "all", StoreType.RESTAURANT to "restaurant", StoreType.CAFE to "cafe", StoreType.PUB to "drink")
                .forEach { (category, code) ->
                    FavoriteAnalyticsEvent.PartnerCategoryClicked(category).properties shouldBe mapOf("category" to code)
                }
        }
    }
})
