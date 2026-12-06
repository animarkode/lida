package com.animarkode.lida

import android.app.Activity
import android.os.Bundle
import android.os.PersistableBundle
import android.view.WindowManager
import androidx.test.runner.AndroidJUnitRunner

/**
 * Keeps the phone awake for the whole instrumented run.
 *
 * Compose tests inject input straight into the window, so the system never sees user activity and the screen
 * times out mid-run (60 s on the test phone). The activity then stops and the next tests fail with "No compose
 * hierarchies found". Every activity a test starts now keeps the screen on and turns it on if it went dark.
 * It does not bypass a secure lock screen: the phone still has to be unlocked.
 */
class LidaTestRunner : AndroidJUnitRunner() {
    override fun onStart() {
        uiAutomation.executeShellCommand("input keyevent KEYCODE_WAKEUP").close()
        super.onStart()
    }

    override fun callActivityOnCreate(activity: Activity, bundle: Bundle?) {
        keepScreenOn(activity)
        super.callActivityOnCreate(activity, bundle)
    }

    override fun callActivityOnCreate(activity: Activity, icicle: Bundle?, persistentState: PersistableBundle?) {
        keepScreenOn(activity)
        super.callActivityOnCreate(activity, icicle, persistentState)
    }

    private fun keepScreenOn(activity: Activity) {
        activity.setTurnScreenOn(true)
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
