package com.jeiel85.nightseedbastion.ui.screens

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.shop.DailyCount
import com.jeiel85.nightseedbastion.shop.LocalStore
import com.jeiel85.nightseedbastion.shop.Offer
import com.jeiel85.nightseedbastion.shop.Why
import com.jeiel85.nightseedbastion.ui.components.ButtonTone
import com.jeiel85.nightseedbastion.ui.components.NightButton
import com.jeiel85.nightseedbastion.ui.theme.Night

private const val PRIVACY = "https://jeiel85.github.io/nightseed-bastion-android/privacy.html"

/** An extra the player may ask for. It is not shown at all while it cannot be given. */
@Composable
fun ExtraButton(text: String, tag: String, onEarned: () -> Unit) {
    val extras = LocalStore.current?.extras ?: return
    if (!extras.ready) return
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        NightButton(text, { extras.earn(onEarned) }, Modifier.fillMaxWidth().testTag(tag), ButtonTone.QUIET)
        Text(
            stringResource(if (extras.free) R.string.extra_free else R.string.extra_by_ad, extras.left),
            color = Night.Text, style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** The purchase that removes ads, and the privacy links, in the settings. */
@Composable
fun StoreRows() {
    val store = LocalStore.current ?: return
    val activity = LocalActivity.current
    val links = LocalUriHandler.current
    val offer = store.shop.offer
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("store"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.store_remove_ads), color = Night.Text, style = MaterialTheme.typography.titleMedium)
        Text(
            when (offer) {
                Offer.Owned -> stringResource(R.string.store_owned, DailyCount.PER_DAY)
                Offer.Waiting -> stringResource(R.string.store_waiting)
                Offer.Asking -> stringResource(R.string.store_asking)
                is Offer.Open -> stringResource(R.string.store_open, DailyCount.PER_DAY)
                is Offer.Closed -> stringResource(
                    when (offer.why) {
                        Why.NoPlay -> R.string.store_no_play
                        Why.NotOnSale -> R.string.store_not_on_sale
                        Why.NoAnswer -> R.string.store_no_answer
                    }
                )
            },
            color = Night.Mute, style = MaterialTheme.typography.bodyMedium,
        )
        when (offer) {
            is Offer.Open -> NightButton(offer.price, { activity?.let(store.shop::buy) }, Modifier.fillMaxWidth().testTag("buy"))
            is Offer.Closed -> NightButton(stringResource(R.string.store_check_again), { store.shop.ask() }, Modifier.fillMaxWidth().testTag("restore"), ButtonTone.QUIET)
            else -> Unit
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LinkText(stringResource(R.string.privacy_policy)) { links.openUri(PRIVACY) }
            if (store.extras.consentCanChange) LinkText(stringResource(R.string.ad_consent_change)) { store.extras.changeConsent() }
        }
    }
}

@Composable
private fun LinkText(text: String, onClick: () -> Unit) =
    Text(text, Modifier.clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp), color = Night.Moon, style = MaterialTheme.typography.labelLarge)
