package io.github.realmrlogan.toybox.device

import android.content.Context
import android.content.Intent
import io.github.realmrlogan.toybox.store.Prompt

/** Android's confirm screen for a pending request on [pkg], as PackageInstaller handed it to us. */
class InstallPrompt(
    private val context: Context,
    private val notifier: Notifier,
    private val pkg: String,
    private val confirm: Intent,
) : Prompt {
    override fun show() = context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    override fun notify(name: String) = notifier.confirm(pkg, name, confirm)
}
