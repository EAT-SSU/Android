package com.eatssu.android.presentation.map

import androidx.annotation.StringRes
import com.eatssu.android.R

data class PartnershipFavoriteFeedback(
    @StringRes val messageRes: Int,
    val isError: Boolean = false,
    val undoPartnershipId: Int? = null,
    val eventId: Long = System.nanoTime(),
) {
    companion object {
        fun success(id: Int, wasLiked: Boolean) = PartnershipFavoriteFeedback(
            messageRes = if (wasLiked) R.string.favorite_deleted_snackbar else R.string.favorite_partnership_added_snackbar,
            undoPartnershipId = id.takeIf { wasLiked },
        )

        fun failure() = PartnershipFavoriteFeedback(R.string.favorite_menu_action_error, isError = true)
    }
}
