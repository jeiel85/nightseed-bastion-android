package com.jeiel85.nightseedbastion.shop

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.edit
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardItem
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.TimeZone
import kotlin.concurrent.thread

/**
 * Google's sample ids: they serve test ads only and earn nothing. The real ids replace both of these together,
 * and only after the steps in docs/MONETIZATION.md are done.
 */
private const val ADS_APP = "ca-app-pub-3940256099942544~3347511713"
private const val ADS_REWARDED = "ca-app-pub-3940256099942544/5224354917"
private const val SAMPLE_IDS = "ca-app-pub-3940256099942544~"
private const val RETRY_MILLIS = 60_000L
private const val TAG = "Extras"

/**
 * An extra the player may ask for: by watching one ad, or at once when the ads were bought off.
 * Nothing in the game needs one, and a screen that offers one hides the offer while [ready] is false.
 */
interface Extras {
    val ready: Boolean
    /** Whether an extra is given without an ad. */
    val free: Boolean
    /** Extras left today, the same number with ads and without. */
    val left: Int
    /** Whether the player must be able to change the ad consent (Europe). */
    val consentCanChange: Boolean
    /** Calls [give] on the main thread once the ad was watched to its reward; never if it was closed early. */
    fun earn(give: () -> Unit)
    fun changeConsent()
}

/** What the screens reach the shop through. Null in previews and tests that do not sell anything. */
class Store(val shop: Shop, val extras: Extras)
val LocalStore = staticCompositionLocalOf<Store?> { null }

internal fun localDay(millis: Long): Long = Math.floorDiv(millis + TimeZone.getDefault().getOffset(millis), 86_400_000L)

/** How many extras were taken today. */
class DailyCount(private val kept: SharedPreferences, private val today: () -> Long = { localDay(System.currentTimeMillis()) }) {
    private var used by mutableIntStateOf(0)
    private var day = 0L

    init { refresh() }

    /** Starts over on another day. */
    fun refresh() {
        day = today()
        used = if (kept.getLong("extras_day", -1) == day) kept.getInt("extras_used", 0) else 0
    }
    val left get() = (PER_DAY - used).coerceAtLeast(0)
    fun take() {
        refresh()
        used++
        kept.edit { putLong("extras_day", day); putInt("extras_used", used) }
    }

    companion object { const val PER_DAY = 10 }
}

/** Extras by Google's rewarded ads. While the ads are bought off, no ad code is started at all. */
class AdExtras(private val activity: Activity, private val shop: Shop, private val count: DailyCount) : Extras {
    private val main = Handler(Looper.getMainLooper())
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)
    private var next by mutableStateOf<RewardedAd?>(null)
    private var initialized = false
    private var starting = false
    private var loading = false
    private var closed = false

    override val free get() = shop.free
    override val left get() = count.left
    override val ready get() = left > 0 && (free || next != null)
    override var consentCanChange by mutableStateOf(false); private set

    /** Called each time the game comes to the front. */
    fun resume() {
        count.refresh()
        if (free || closed) return
        if (initialized) { load(); return }
        if (starting) return
        starting = true
        val request = ConsentRequestParameters.Builder().setAdMobAppId(ADS_APP).build()
        consent.requestConsentInfoUpdate(activity, request, {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                if (error != null) Log.i(TAG, "consent form: ${error.message}")
                asked()
            }
        }, { error ->
            Log.i(TAG, "consent: ${error.message}")
            asked()
        })
    }

    private fun asked() {
        consentCanChange = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        // The sample app has no consent message of its own to answer with; its ads are test ads.
        if (!consent.canRequestAds() && !ADS_APP.startsWith(SAMPLE_IDS)) { starting = false; return }
        thread(name = "ads") {
            MobileAds.initialize(activity.applicationContext, InitializationConfig.Builder(ADS_APP).build())
            main.post { initialized = true; starting = false; load() }
        }
    }

    /** The answers of the ad code come on threads of its own, so each is taken to the main one. */
    private fun load() {
        if (closed || free || loading || next != null || !initialized) return
        loading = true
        RewardedAd.load(AdRequest.Builder(ADS_REWARDED).build(), object : AdLoadCallback<RewardedAd> {
            override fun onAdLoaded(ad: RewardedAd) { main.post { loading = false; next = ad; Log.i(TAG, "ad loaded") } }
            override fun onAdFailedToLoad(adError: LoadAdError) {
                main.post { loading = false; Log.i(TAG, "no ad: ${adError.code}"); main.postDelayed({ load() }, RETRY_MILLIS) }
            }
        })
    }

    override fun earn(give: () -> Unit) {
        if (!ready) return
        if (free) { count.take(); give(); return }
        val ad = next ?: return
        next = null
        var earned = false
        var gone = false
        var given = false
        // Given after the ad has closed, so that the player sees it happen. The two may be told in either order.
        fun settle() {
            if (earned && gone && !given) { given = true; count.take(); give() }
            if (gone) load()
        }
        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdDismissedFullScreenContent() { main.post { gone = true; settle() } }
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) { main.post { gone = true; settle() } }
        }
        ad.show(activity, object : OnUserEarnedRewardListener {
            override fun onUserEarnedReward(reward: RewardItem) { main.post { earned = true; settle() } }
        })
    }

    override fun changeConsent() = UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
        if (error != null) Log.i(TAG, "consent options: ${error.message}")
    }

    fun close() { closed = true }

    companion object {
        fun kept(context: Context): SharedPreferences = context.getSharedPreferences("store", Context.MODE_PRIVATE)
    }
}
