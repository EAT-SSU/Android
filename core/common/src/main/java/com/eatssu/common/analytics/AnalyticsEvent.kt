package com.eatssu.common.analytics

import com.eatssu.common.enums.LaunchPath
import com.eatssu.common.enums.Restaurant
import com.eatssu.common.enums.ScreenId
import com.eatssu.common.enums.StoreType
import com.eatssu.common.enums.Time

sealed interface AnalyticsEvent {
    val eventName: String
    val properties: Map<String, Any>

    fun toPayload(): AnalyticsPayload = AnalyticsPayload(
        eventName = eventName,
        properties = properties,
    )
}

sealed interface AppAnalyticsEvent : AnalyticsEvent {
    data class Launch(
        val launchPath: LaunchPath,
        val localeCode: String,
    ) : AppAnalyticsEvent {
        override val eventName = "app_launch"
        override val properties = buildMap {
            put("launch_path", launchPath.value)
            put("app_locale", localeCode)
        }
    }
}

sealed interface CafeteriaAnalyticsEvent : AnalyticsEvent {
    data class RestaurantInfoClicked(
        val restaurant: Restaurant,
    ) : CafeteriaAnalyticsEvent {
        override val eventName = "click_restaurant_info"
        override val properties = buildMap {
            putRestaurant("restaurants", restaurant)
        }
    }

    data class MealTimeSelected(
        val time: Time,
    ) : CafeteriaAnalyticsEvent {
        override val eventName = "select_mealtime"
        override val properties = buildMap {
            put("mealtime", time.value)
        }
    }

    data class DaySelected(
        val day: String,
    ) : CafeteriaAnalyticsEvent {
        override val eventName = "select_day"
        override val properties = buildMap {
            put("day", day.toWeekdayCode())
        }
    }

    data class MenuClicked(
        val restaurant: Restaurant,
    ) : CafeteriaAnalyticsEvent {
        override val eventName = "click_menu"
        override val properties = buildMap {
            putRestaurant("restaurants", restaurant)
        }
    }
}

sealed interface ReviewAnalyticsEvent : AnalyticsEvent {
    data class WriteClicked(
        val restaurant: Restaurant,
    ) : ReviewAnalyticsEvent {
        override val eventName = "write_review_v2"
        override val properties = buildMap {
            putRestaurant("restaurants", restaurant)
        }
    }

    data class Completed(
        val rating: Long,
        val likes: Long,
        val photoAttached: Boolean,
        val restaurant: Restaurant,
    ) : ReviewAnalyticsEvent {
        override val eventName = "complete_review_v2"
        override val properties = buildMap {
            put("rating", rating)
            put("likes", likes)
            put("photo_attached", if (photoAttached) 1 else 0)
            putRestaurant("restaurants", restaurant)
        }
    }

    data class TranslateClicked(
        val langTo: String,
    ) : ReviewAnalyticsEvent {
        override val eventName = "translate_review"
        override val properties = buildMap {
            put("lang_to", langTo)
        }
    }
}

sealed interface FavoriteAnalyticsEvent : AnalyticsEvent {
    data class NavigationClicked(val college: Long, val major: Long) : FavoriteAnalyticsEvent {
        override val eventName = "click_favorite"
        override val properties = mapOf("college" to college, "major" to major)
    }

    data object MenuTabClicked : FavoriteAnalyticsEvent {
        override val eventName = "click_favorite_menu"
        override val properties = emptyMap<String, Any>()
    }

    data object PartnerTabClicked : FavoriteAnalyticsEvent {
        override val eventName = "click_favorite_partner_restaurant"
        override val properties = emptyMap<String, Any>()
    }

    data class MenuFilterApplied(val restaurant: Restaurant, val time: Time) : FavoriteAnalyticsEvent {
        override val eventName = "click_favorite_menu_filter"
        override val properties = buildMap {
            putRestaurant("restaurants", restaurant)
            put("mealtime", time.value)
        }
    }

    data class PartnerCategoryClicked(val storeType: StoreType?) : FavoriteAnalyticsEvent {
        override val eventName = "click_favorite_partner_category"
        override val properties = mapOf("category" to when (storeType) {
            null -> "all"
            StoreType.RESTAURANT -> "restaurant"
            StoreType.CAFE -> "cafe"
            StoreType.PUB -> "drink"
        })
    }

    enum class PickType(val value: String) { MENU("menu"), RESTAURANT("restaurant") }

    data class Toggled(
        val favorited: Boolean,
        val pickType: PickType,
        val pickId: Long,
    ) : FavoriteAnalyticsEvent {
        override val eventName = "click_favorite_toggle"
        override val properties = mapOf(
            "favorited" to favorited,
            "pick_type" to pickType.value,
            "pick_id" to pickId,
        )
    }

    data class MenusAddedClicked(val menuCount: Int) : FavoriteAnalyticsEvent {
        override val eventName = "click_add_favorite_n_menus"
        override val properties = mapOf("n_menus" to menuCount.toLong())
    }

    data class PartnerRemoveClicked(val partnershipId: Int) : FavoriteAnalyticsEvent {
        override val eventName = "click_remove_favorite_partner_restaurant"
        override val properties = mapOf("partner_restaurant_id" to partnershipId.toLong())
    }

    data class PartnerDetailClicked(val partnershipId: Int) : FavoriteAnalyticsEvent {
        override val eventName = "click_favorite_partner_restaurant_detail"
        override val properties = mapOf("partner_restaurant_id" to partnershipId.toLong())
    }
}

sealed interface NotificationAnalyticsEvent : AnalyticsEvent {
    data class FavoriteMenuNotificationClicked(val notificationId: Long) : NotificationAnalyticsEvent {
        override val eventName = "click_notification_in_app"
        override val properties = mapOf("notification_id" to notificationId)
    }

    data object ReadAllClicked : NotificationAnalyticsEvent {
        override val eventName = "click_read_all_notifications"
        override val properties = emptyMap<String, Any>()
    }
}

sealed interface MapAnalyticsEvent : AnalyticsEvent {

    data class MapClicked(
        val college: Long,
        val major: Long,
        val isFestival: Boolean,
    ) : MapAnalyticsEvent {
        override val eventName = "click_map"
        override val properties = buildMap {
            put("college", college)
            put("major", major)
            put("default_type", if (isFestival) "festival" else "general")
        }
    }

    data class AllClicked(
        val college: Long,
        val major: Long,
    ) : MapAnalyticsEvent {
        override val eventName = "click_map_all"
        override val properties = buildMap {
            put("college", college)
            put("major", major)
        }
    }

    data class MineClicked(
        val college: Long,
        val major: Long,
    ) : MapAnalyticsEvent {
        override val eventName = "click_map_mine"
        override val properties = buildMap {
            put("college", college)
            put("major", major)
        }
    }

    data class FestivalClicked(
        val college: Long,
        val major: Long,
    ) : MapAnalyticsEvent {
        override val eventName = "click_map_festival"
        override val properties = buildMap {
            put("college", college)
            put("major", major)
        }
    }

    data class PartnerRestaurantClicked(
        val college: Long,
        val major: Long,
        val partnerRestaurantId: Long,
    ) : MapAnalyticsEvent {
        override val eventName = "click_partner_restaurant"
        override val properties = buildMap {
            put("college", college)
            put("major", major)
            put("partner_restaurant_id", partnerRestaurantId)
        }
    }

    data class JehuClicked(
        val college: Long,
        val major: Long,
        val defaultType: String,
    ) : MapAnalyticsEvent {
        override val eventName = "click_map_jehu"
        override val properties = buildMap {
            put("college", college)
            put("major", major)
            put("default_type", defaultType)
        }
    }

    data class HankkiClicked(
        val college: Long,
        val major: Long,
    ) : MapAnalyticsEvent {
        override val eventName = "click_map_hankki"
        override val properties = buildMap {
            put("college", college)
            put("major", major)
        }
    }

    data class RestaurantDeeplinkClicked(
        val college: Long,
        val major: Long,
        val deeplink: String,
    ) : MapAnalyticsEvent {
        override val eventName = "click_map_restaurant_deeplink"
        override val properties = buildMap {
            put("college", college)
            put("major", major)
            put("deeplink", deeplink)
        }
    }
}

sealed interface GoodPriceAnalyticsEvent : AnalyticsEvent {
    data object HankkiClicked : GoodPriceAnalyticsEvent {
        override val eventName = "click_hankki"
        override val properties: Map<String, Any> = emptyMap()
    }
}

sealed interface WidgetAnalyticsEvent : AnalyticsEvent {
    data class Added(
        val restaurant: Restaurant,
    ) : WidgetAnalyticsEvent {
        override val eventName = "add_widget"
        override val properties = buildMap {
            putRestaurant("restaurants", restaurant)
        }
    }

    data class Removed(
        val restaurant: Restaurant? = null,
    ) : WidgetAnalyticsEvent {
        override val eventName = "remove_widget"
        override val properties = buildMap {
            restaurant?.let { putRestaurant("restaurants", it) }
        }
    }

    data class Changed(
        val restaurantBefore: Restaurant,
        val restaurantAfter: Restaurant,
    ) : WidgetAnalyticsEvent {
        override val eventName = "change_widget"
        override val properties = buildMap {
            putRestaurant("restaurant_before", restaurantBefore)
            putRestaurant("restaurant_after", restaurantAfter)
        }
    }
}

data class ScreenViewEvent(
    val screenId: ScreenId,
    val screenClass: String? = null,
) : AnalyticsEvent {
    override val eventName = "screen_view"
    override val properties = buildMap {
        put("screen_name", screenId.value)
        screenClass?.let { put("screen_class", it) }
    }
}

sealed interface CredentialsEvent : AnalyticsEvent {
    data class ClickLoginEvent(
        val loginMethod: String
    ) : CredentialsEvent {
        override val eventName = "click_login"
        override val properties = buildMap {
            put("method", loginMethod)
        }
    }

    data class CompleteLoginEvent(
        val loginMethod: String
    ) : CredentialsEvent {
        override val eventName = "complete_login"
        override val properties = buildMap {
            put("method", loginMethod)
        }
    }
}

data class ClickPlzNotMeEvent(
    val college: Long,
    val major: Long,
) : AppAnalyticsEvent {
    override val eventName = "click_plz_not_me"
    override val properties = buildMap {
        put("college", college)
        put("major", major)
    }
}

data class ClickMyPageMenuEvent(
    val college: Long,
    val major: Long,
    val menu: String,
) : AppAnalyticsEvent {
    override val eventName = "click_mypage_menu"
    override val properties = buildMap {
        put("college", college)
        put("major", major)
        put("menu", menu)
    }
}

data class PopupEvent(
    val popupName: String,
    val popupAction: String,
) : AppAnalyticsEvent {
    override val eventName = "popup_event"
    override val properties = buildMap {
        put("popup_name", popupName)
        put("popup_action", popupAction)
    }
}

data class ChangeLanguageEvent(
    val lang_from: String,
    val lang_to: String,
) : AppAnalyticsEvent {
    override val eventName = "change_language"
    override val properties = buildMap {
        put("lang_from", lang_from)
        put("lang_to", lang_to)
    }
}

private fun String.toWeekdayCode() = when (this) {
    "SUNDAY" -> "sun"
    "MONDAY" -> "mon"
    "TUESDAY" -> "tue"
    "WEDNESDAY" -> "wed"
    "THURSDAY" -> "thu"
    "FRIDAY" -> "fri"
    "SATURDAY" -> "sat"
    else -> ""
}

private fun MutableMap<String, Any>.putRestaurant(key: String, restaurant: Restaurant) {
    if (restaurant in analyticsExcludedRestaurants) return
    put(key, restaurant.value)
}

private val analyticsExcludedRestaurants = setOf(
    Restaurant.THE_KITCHEN,
)
