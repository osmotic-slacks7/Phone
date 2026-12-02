package org.fossify.phone.helpers

import android.content.Intent
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.helpers.LICENSE_AUTOFITTEXTVIEW
import org.fossify.commons.helpers.LICENSE_GLIDE
import org.fossify.commons.helpers.LICENSE_INDICATOR_FAST_SCROLL
import org.fossify.commons.models.FAQItem
import org.fossify.phone.BuildConfig
import org.fossify.phone.R
import org.fossify.phone.activities.ManageShortCodesActivity
import org.fossify.phone.activities.SettingsActivity
import org.fossify.phone.activities.SimpleActivity
import org.fossify.phone.contacts.GroupsActivity

/**
 * The ⋮ menu is the same on Keypad, Recents and Contacts:
 * Settings, Short codes, Groups, Clear call history, About.
 */
fun SimpleActivity.launchSettings() {
    hideKeyboard()
    startActivity(Intent(applicationContext, SettingsActivity::class.java))
}

fun SimpleActivity.launchShortCodes() {
    startActivity(Intent(this, ManageShortCodesActivity::class.java))
}

fun SimpleActivity.launchGroups() {
    startActivity(Intent(this, GroupsActivity::class.java))
}

fun SimpleActivity.confirmClearCallHistory(onCleared: () -> Unit = {}) {
    val confirmationText = "${getString(R.string.clear_history_confirmation)}\n\n${getString(R.string.cannot_be_undone)}"
    ConfirmationDialog(this, confirmationText) {
        RecentsHelper(this).removeAllRecentCalls(this) {
            runOnUiThread { onCleared() }
        }
    }
}

fun SimpleActivity.launchAbout() {
    val licenses = LICENSE_GLIDE or LICENSE_INDICATOR_FAST_SCROLL or LICENSE_AUTOFITTEXTVIEW

    val faqItems = arrayListOf(
        FAQItem(R.string.faq_1_title, R.string.faq_1_text),
        FAQItem(R.string.faq_2_title, R.string.faq_2_text),
        FAQItem(R.string.faq_3_title, R.string.faq_3_text),
        FAQItem(R.string.faq_9_title_commons, R.string.faq_9_text_commons)
    )

    if (resources.getBoolean(R.bool.is_google_play_build)) {
        faqItems.add(FAQItem(R.string.faq_2_title_commons, R.string.faq_2_text_commons))
        faqItems.add(FAQItem(R.string.faq_6_title_commons, R.string.faq_6_text_commons))
    }

    startAboutActivity(R.string.app_name, licenses, BuildConfig.VERSION_NAME, faqItems, true)
}
