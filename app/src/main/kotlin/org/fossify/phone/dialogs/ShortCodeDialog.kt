package org.fossify.phone.dialogs

import androidx.appcompat.app.AlertDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getPhoneNumberTypeText
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.value
import org.fossify.phone.R
import org.fossify.phone.activities.SimpleActivity
import org.fossify.phone.databinding.DialogShortCodeBinding
import org.fossify.phone.extensions.config
import org.fossify.phone.helpers.findForNumbers
import org.fossify.phone.helpers.isProtectedShortCode
import org.fossify.phone.helpers.isValidShortCode
import org.fossify.commons.models.RadioItem
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.models.ShortCode

/**
 * Adds or edits a short code. [existingCodes] are the codes already saved (excluding the one being
 * edited), so the same code can't be used twice. [callback] gets null when the code is deleted.
 */
class ShortCodeDialog(
    val activity: SimpleActivity,
    private val shortCode: ShortCode?,
    private val existingCodes: List<String>,
    private val pickContact: (((name: String, number: String) -> Unit) -> Unit)? = null,
    private val isEditing: Boolean = shortCode != null,
    callback: (ShortCode?) -> Unit
) {
    init {
        val binding = DialogShortCodeBinding.inflate(activity.layoutInflater).apply {
            if (shortCode != null) {
                shortCodeCode.setText(shortCode.code)
                shortCodeNumber.setText(shortCode.number)
                shortCodeName.setText(shortCode.name)
            }

            shortCodePickContact.beVisibleIf(pickContact != null)
            shortCodePickContact.setTextColor(activity.getProperPrimaryColor())
            shortCodePickContact.setOnClickListener {
                pickContact?.invoke { name, number ->
                    shortCodeNumber.setText(number)
                    if (shortCodeName.value.isBlank()) {
                        shortCodeName.setText(name)
                    }
                }
            }
        }

        val title = if (isEditing) R.string.edit_short_code else R.string.add_short_code
        activity.getAlertDialogBuilder()
            .setPositiveButton(R.string.ok, null)
            .setNegativeButton(R.string.cancel, null)
            .apply {
                if (isEditing) {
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

/** Lets the user pick one of a contact's numbers (asks only when there's more than one). */
fun SimpleActivity.pickContactNumber(contact: Contact, callback: (String) -> Unit) {
    val numbers = contact.phoneNumbers
    when {
        numbers.isEmpty() -> return
        numbers.size == 1 -> callback(numbers.first().value)
        else -> {
            val items = numbers.mapIndexed { index, item ->
                RadioItem(index, "${item.value} (${getPhoneNumberTypeText(item.type, item.label)})", item.value)
            }
            RadioGroupDialog(this, ArrayList(items)) { callback(it as String) }
        }
    }
}

/** Adds, edits or deletes the short code for [contact], saving straight away. */
fun SimpleActivity.editContactShortCode(contact: Contact, onSaved: () -> Unit = {}) {
    val codes = config.getShortCodes()
    val existing = codes.findForNumbers(contact.phoneNumbers.map { it.value })
    val name = contact.getNameToDisplay()
    val save: (ShortCode?) -> Unit = { result ->
        if (existing != null) {
            codes.remove(existing)
        }
        if (result != null) {
            codes.add(result)
        }
        config.saveShortCodes(codes)
        onSaved()
    }

    val start: (String) -> Unit = { number ->
        val prefilled = existing ?: ShortCode("", number, name)
        val otherCodes = codes.filter { it !== existing }.map { it.code }
        ShortCodeDialog(this, prefilled, otherCodes, isEditing = existing != null) { save(it) }
    }

    if (existing != null) {
        start(existing.number)
    } else {
        pickContactNumber(contact, start)
    }
}
