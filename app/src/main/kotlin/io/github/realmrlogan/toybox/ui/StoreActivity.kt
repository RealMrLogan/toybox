package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class StoreActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = "Toybox" })
    }
}
