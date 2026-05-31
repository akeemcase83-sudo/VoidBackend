package com.akeem.voidapp

import android.app.Application
import com.google.android.gms.ads.MobileAds

class VoidApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // TODO(AdMob): If you add a consent flow for EEA/UK users, collect consent before initializing ads.
        MobileAds.initialize(this)
    }
}
