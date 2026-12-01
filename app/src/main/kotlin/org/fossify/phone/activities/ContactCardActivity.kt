package org.fossify.phone.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract.CommonDataKinds
import android.view.LayoutInflater
import android.widget.LinearLayout
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getBottomNavigationBackgroundColor
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getPhoneNumberTypeText
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.launchActivityIntent
import org.fossify.commons.extensions.launchSendSMSIntent
import org.fossify.commons.extensions.sendEmailIntent
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.CONTACT_ID
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.FIRST_CONTACT_ID
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.databinding.ActivityContactCardBinding
import org.fossify.phone.databinding.ItemContactCardRowBinding
import org.fossify.phone.dialogs.editContactShortCode
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.openContactInContactsApp
import org.fossify.phone.extensions.startCallWithConfirmationCheck
import org.fossify.phone.helpers.findForNumbers

/**
 * The Phone app's own contact card: numbers, the contact's short code (between the numbers and
 * the emails), and emails. Editing everything else happens in the contacts app.
 */
class ContactCardActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityContactCardBinding::inflate)
    private var contact: Contact? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        binding.apply {
            setupEdgeToEdge(padBottomSystem = listOf(contactCardScrollview))
            setupMaterialScrollListener(contactCardScrollview, contactCardAppbar)
            contactCardToolbar.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.contact_card_edit -> contact?.let { editContact(it) }
                    R.id.contact_card_open_in_contacts -> contact?.let { openContactInContactsApp(it) }
                    else -> return@setOnMenuItemClickListener false
                }
                true
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.contactCardAppbar, NavigationIcon.Arrow)
        loadContact()
    }

    private fun loadContact() {
        val contactId = intent.getIntExtra(CONTACT_ID, 0)
        ContactsHelper(this).getContacts(showOnlyContactsWithNumbers = false) { contacts ->
            val found = contacts.firstOrNull { it.rawId == contactId } ?: run {
                val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = false)
                MyContactsContentProvider.getContacts(this, privateCursor).firstOrNull { it.rawId == contactId }
            }

            if (isDestroyed || isFinishing) {
                return@getContacts
            }
            if (found == null) {
                finish()
            } else {
                contact = found
                showContact(found)
            }
        }
    }

    private fun showContact(contact: Contact) {
        val sectionColor = getBottomNavigationBackgroundColor()
        listOf(binding.contactCardNumbers, binding.contactCardShortCode, binding.contactCardEmails, binding.contactCardAddresses).forEach {
            it.background.mutate().setTint(sectionColor)
            it.removeAllViews()
        }

        val name = contact.getNameToDisplay()
        binding.contactCardName.text = name
        SimpleContactsHelper(this).loadContactImage(contact.photoUri, binding.contactCardPhoto, name)
        updateTextColors(binding.contactCardHolder)

        // Phone numbers: tap to call, message icon to text.
        contact.phoneNumbers.forEach { number ->
            addRow(
                parent = binding.contactCardNumbers,
                icon = R.drawable.ic_phone_vector,
                value = number.value,
                label = getPhoneNumberTypeText(number.type, number.label),
                actionIcon = R.drawable.ic_sms_vector,
                onAction = { launchSendSMSIntent(number.value) }
            ) {
                startCallWithConfirmationCheck(number.value, name)
            }
        }
        binding.contactCardNumbers.beVisibleIf(contact.phoneNumbers.isNotEmpty())

        // Short code: one per contact. "Add short code" until one is set, then the code itself.
        val shortCode = config.getShortCodes().findForNumbers(contact.phoneNumbers.map { it.value })
        if (contact.phoneNumbers.isEmpty()) {
            binding.contactCardShortCode.beGone()
        } else {
            binding.contactCardShortCode.beVisible()
            if (shortCode == null) {
                addRow(
                    parent = binding.contactCardShortCode,
                    icon = R.drawable.ic_plus_vector,
                    value = getString(R.string.add_short_code),
                    valueColor = getProperPrimaryColor()
                ) { editShortCode(contact) }
            } else {
                addRow(
                    parent = binding.contactCardShortCode,
                    icon = R.drawable.ic_dialpad_vector,
                    value = getString(R.string.short_code_value, shortCode.code),
                    label = getString(R.string.short_code_calls_number, shortCode.number) +
                        "  ·  " + getString(R.string.short_code_tap_to_change)
                ) { editShortCode(contact) }
            }
        }

        // Emails: tap to send an email.
        contact.emails.forEach { email ->
            val label = CommonDataKinds.Email.getTypeLabel(resources, email.type, email.label).toString()
            addRow(
                parent = binding.contactCardEmails,
                icon = R.drawable.ic_mail_vector,
                value = email.value,
                label = label
            ) { sendEmailIntent(email.value) }
        }
        binding.contactCardEmails.beVisibleIf(contact.emails.isNotEmpty())

        // Addresses: tap to open in maps.
        contact.addresses.forEach { address ->
            val label = CommonDataKinds.StructuredPostal.getTypeLabel(resources, address.type, address.label).toString()
            addRow(
                parent = binding.contactCardAddresses,
                icon = R.drawable.ic_place_vector,
                value = address.value,
                label = label
            ) {
                val uri = Uri.parse("geo:0,0?q=" + Uri.encode(address.value))
                launchActivityIntent(Intent(Intent.ACTION_VIEW, uri))
            }
        }
        binding.contactCardAddresses.beVisibleIf(contact.addresses.isNotEmpty())
    }

    /** Private (app-only) contacts can't be edited here, so they still go to the contacts app. */
    private fun editContact(contact: Contact) {
        val isPrivate = contact.rawId == contact.contactId && contact.rawId > FIRST_CONTACT_ID
        if (isPrivate) {
            openContactInContactsApp(contact)
        } else {
            Intent(this, ContactEditActivity::class.java).apply {
                putExtra(CONTACT_ID, contact.rawId)
                startActivity(this)
            }
        }
    }

    private fun editShortCode(contact: Contact) {
        editContactShortCode(contact) { showContact(contact) }
    }

    @Suppress("LongParameterList")
    private fun addRow(
        parent: LinearLayout,
        icon: Int,
        value: String,
        label: String = "",
        valueColor: Int = getProperTextColor(),
        actionIcon: Int? = null,
        onAction: (() -> Unit)? = null,
        onClick: () -> Unit
    ) {
        val textColor = getProperTextColor()
        val row = ItemContactCardRowBinding.inflate(LayoutInflater.from(this), parent, false)
        row.contactCardRowIcon.setImageResource(icon)
        row.contactCardRowIcon.applyColorFilter(if (valueColor == textColor) textColor else valueColor)
        row.contactCardRowValue.text = value
        row.contactCardRowValue.setTextColor(valueColor)
        row.contactCardRowLabel.text = label
        row.contactCardRowLabel.setTextColor(textColor)
        row.contactCardRowLabel.beVisibleIf(label.isNotEmpty())
        if (actionIcon != null && onAction != null) {
            row.contactCardRowAction.setImageResource(actionIcon)
            row.contactCardRowAction.applyColorFilter(getProperPrimaryColor())
            row.contactCardRowAction.beVisible()
            row.contactCardRowAction.setOnClickListener { onAction() }
        }
        row.root.setOnClickListener { onClick() }
        parent.addView(row.root)
    }
}
