package com.akeem.voidapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import com.akeem.voidapp.ads.RewardedAdManager
import com.akeem.voidapp.data.VoidController
import com.akeem.voidapp.ui.VoidAndroidApp

class MainActivity : ComponentActivity() {
    private lateinit var controller: VoidController
    private lateinit var rewardedAdManager: RewardedAdManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        controller = VoidController(applicationContext)
        rewardedAdManager = RewardedAdManager(applicationContext).also {
            it.loadRewardedAd()
        }

        setContent {
            VoidAndroidApp(
                controller = controller,
                rewardedAdManager = rewardedAdManager,
                onWatchRewardAd = {
                    rewardedAdManager.showRewardedAd(
                        activity = this,
                        onRewardEarned = { controller.grantHighSpeedDownload() },
                        onAdClosed = {},
                        onFailure = { error ->
                            controller.showRewardFailure(
                                error.message ?: "Reward ad is not available right now."
                            )
                        },
                    )
                },
            )
        }
    }

    override fun onDestroy() {
        controller.clear()
        super.onDestroy()
    }
}
