package org.fossify.phone.dialogs

import androidx.appcompat.app.AlertDialog
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.value
import org.fossify.phone.R
import org.fossify.phone.activities.SimpleActivity
import org.fossify.phone.databinding.DialogShortCodeBinding
import org.fossify.phone.helpers.isProtectedShortCode
import org.fossify.phone.helpers.isValidShortCode
import org.fossify.phone.models.ShortCode

/**
 * Adds or edits a short code. [existingCodes] are the codes already saved (excluding the one being
 * edited), so the same code can't be used twice. [callback] gets null when the code is deleted.
 */
class ShortCodeDialog(
    val activity: SimpleActivity,
    private val shortCode: ShortCode?,
    private val existingCodes: List<String>,
    callback: (ShortCode?) -> Unit
) {
    init {
        val binding = DialogShortCodeBinding.inflate(activity.layoutInflater).apply {
            if (shortCode != null) {
                shortCodeCode.setText(shortCode.code)
                shortCodeNumber.setText(shortCode.number)
                shortCodeName.setText(shortCode.name)
            }
        }

        val title = if (shortCode == null) R.string.add_short_code else R.string.edit_short_code
        activity.getAlertDialogBuilder()
            .setPositiveButton(R.string.ok, null)
            .setNegativeButton(R.string.cancel, null)
            .apply {
                if (shortCode != null) {
                    setNeutralButton(R.string.delete) { _, _ -> callback(null) }
                }
            }
            .apply {
                activity.setupDialogStuff(binding.root, this, title) { alertDialog ->
                    alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val code = binding.shortCodeCode.value.trim()
                        val number = binding.shortCodeNumber.value.trim()
                        val name = binding.shortCodeName.value.trim()
                        when {
                            !isValidShortCode(code) -> activity.toast(R.string.short_code_invalid)
                            activity.isProtectedShortCode(code) -> activity.toast(R.string.short_code_emergency)
                            code in existingCodes -> activity.toast(R.string.short_code_duplicate)
                            number.isEmpty() -> activity.toast(R.string.short_code_number_missing)
                            number == code -> activity.toast(R.string.short_code_number_same)
                            else -> {
                                callback(ShortCode(code, number, name))
                                alertDialog.dismiss()
                            }
                        }
                    }
                }
            }
    }
}
