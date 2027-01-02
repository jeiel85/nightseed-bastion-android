package com.jeiel85.nightseedbastion.ui.screens

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.shop.DailyCount
import com.jeiel85.nightseedbastion.shop.LocalStore
import com.jeiel85.nightseedbastion.shop.Offer
import com.jeiel85.nightseedbastion.shop.Why
import com.jeiel85.nightseedbastion.ui.components.Note
import com.jeiel85.nightseedbastion.ui.components.PlainButton
import com.jeiel85.nightseedbastion.ui.components.SolidButton
import com.jeiel85.nightseedbastion.ui.theme.Night

private const val PRIVACY = "https://jeiel85.github.io/nightseed-bastion-android/privacy.html"

/** An extra the player may ask for. It is not shown at all while it cannot be given. */
@Composable
fun Extra(text: String, tag: String, modifier: Modifier = Modifier, onEarned: () -> Unit) {
    val extras = LocalStore.current?.extras ?: return
    if (!extras.ready) return
    Column(modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PlainButton(text, Modifier.fillMaxWidth().testTag(tag), Night.Moon) { extras.earn(onEarned) }
        Note(stringResource(if (extras.free) R.string.extra_free else R.string.extra_by_ad, extras.left))
    }
}

/** The purchase that removes ads, and the privacy links, in the settings. */
@Composable
fun StoreRows() {
    val store = LocalStore.current ?: return
    val activity = LocalActivity.current; val links = LocalUriHandler.current; val offer = store.shop.offer
    Column(Modifier.fillMaxWidth().padding(vertical = 14.dp).testTag("store"), Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.store_remove_ads), color = Night.Bone, style = MaterialTheme.typography.titleMedium)
        Note(
            when (offer) {
                Offer.Owned -> stringResource(R.string.store_owned, DailyCount.PER_DAY)
                Offer.Waiting -> stringResource(R.string.store_waiting)
                Offer.Asking -> stringResource(R.string.store_asking)
                is Offer.Open -> stringResource(R.string.store_open, DailyCount.PER_DAY)
                is Offer.Closed -> stringResource(when (offer.why) { Why.NoPlay -> R.string.store_no_play; Why.NotOnSale -> R.string.store_not_on_sale; Why.NoAnswer -> R.string.store_no_answer })
            },
        )
        when (offer) {
            is Offer.Open -> SolidButton(offer.price, Modifier.padding(top = 8.dp).testTag("buy")) { activity?.let(store.shop::buy) }
            is Offer.Closed -> PlainButton(stringResource(R.string.store_check_again), Modifier.testTag("restore"), Night.Moon) { store.shop.ask() }
            else -> Unit
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            PlainButton(stringResource(R.string.privacy_policy), color = Night.Mute) { links.openUri(PRIVACY) }
            if (store.extras.consentCanChange) PlainButton(stringResource(R.string.ad_consent_change), color = Night.Mute) { store.extras.changeConsent() }
        }
    }
}
