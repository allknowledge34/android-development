package com.example.arrow.monetization

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.util.concurrent.atomic.AtomicBoolean

interface InterstitialAdController {
    val isInterstitialReady: Boolean
    fun loadInterstitial()
    fun showInterstitial(activity: Activity, onComplete: () -> Unit)
}

interface RewardedAdController {
    val isRewardedReady: Boolean
    fun loadRewarded()
    fun showRewarded(
        activity: Activity,
        onRewardEarned: (amount: Int, type: String) -> Unit,
        onDismissed: () -> Unit
    )
}

class AdManager(
    context: Context,
    private val consentManager: ConsentManager
) : InterstitialAdController, RewardedAdController {

    private val appContext = context.applicationContext
    private val sdkInitialized = AtomicBoolean(false)

    private var interstitialAd: InterstitialAd? = null
    private var isInterstitialLoading = false

    private var rewardedAd: RewardedAd? = null
    private var isRewardedLoading = false

    override val isInterstitialReady: Boolean
        get() = interstitialAd != null

    override val isRewardedReady: Boolean
        get() = rewardedAd != null

    fun initializeIfPermitted() {
        if (!consentManager.canRequestAds.value) return
        if (sdkInitialized.compareAndSet(false, true)) {
            MobileAds.initialize(appContext) {
                loadInterstitial()
                loadRewarded()
            }
        } else {
            loadInterstitial()
            loadRewarded()
        }
    }

    override fun loadInterstitial() {
        if (!consentManager.canRequestAds.value || !sdkInitialized.get()) return
        if (isInterstitialLoading || interstitialAd != null) return

        isInterstitialLoading = true
        val request = AdRequest.Builder().build()
        InterstitialAd.load(
            appContext,
            TestAdUnitIds.INTERSTITIAL,
            request,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isInterstitialLoading = false
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isInterstitialLoading = false
                    interstitialAd = null
                }
            }
        )
    }

    override fun showInterstitial(activity: Activity, onComplete: () -> Unit) {
        val ad = interstitialAd
        if (ad == null || !consentManager.canRequestAds.value) {
            onComplete()
            loadInterstitial()
            return
        }

        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loadInterstitial()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loadInterstitial()
                onComplete()
            }
        }
        ad.show(activity)
    }

    override fun loadRewarded() {
        if (!consentManager.canRequestAds.value || !sdkInitialized.get()) return
        if (isRewardedLoading || rewardedAd != null) return

        isRewardedLoading = true
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            appContext,
            TestAdUnitIds.REWARDED,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    isRewardedLoading = false
                    rewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isRewardedLoading = false
                    rewardedAd = null
                }
            }
        )
    }

    override fun showRewarded(
        activity: Activity,
        onRewardEarned: (amount: Int, type: String) -> Unit,
        onDismissed: () -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null || !consentManager.canRequestAds.value) {
            onDismissed()
            loadRewarded()
            return
        }

        rewardedAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loadRewarded()
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loadRewarded()
                onDismissed()
            }
        }
        ad.show(activity) { rewardItem ->
            onRewardEarned(rewardItem.amount, rewardItem.type)
        }
    }
}
