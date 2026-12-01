package org.fossify.phone.activities

import android.os.Bundle
import android.provider.ContactsContract.CommonDataKinds
import android.text.InputType
import android.widget.LinearLayout
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getBottomNavigationBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.normalizePhoneNumber
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.value
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.CONTACT_ID
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.PERMISSION_WRITE_CONTACTS
import org.fossify.commons.helpers.PHOTO_UNCHANGED
import org.fossify.commons.helpers.SMT_PRIVATE
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.PhoneNumber
import org.fossify.commons.models.RadioItem
import org.fossify.commons.models.contacts.Address
import org.fossify.commons.models.contacts.Contact
import org.fossify.commons.models.contacts.ContactSource
import org.fossify.commons.models.contacts.Email
import org.fossify.phone.R
import org.fossify.phone.databinding.ActivityContactEditBinding
import org.fossify.phone.databinding.ItemContactEditFieldBinding
import org.fossify.phone.extensions.config
import org.fossify.phone.helpers.EXTRA_NEW_CONTACT_NUMBER

/**
 * Edits a contact's name, phone numbers, emails and addresses, writing straight to the phone's
 * contact list, so the change shows in every contacts app. Everything else on the contact
 * (photo, birthday, notes, groups and so on) is kept as it was.
 */
class ContactEditActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityContactEditBinding::inflate)
    private var contact: Contact? = null
    private var isNewContact = false
    private var saveableSources = ArrayList<ContactSource>()
    private var selectedSource: ContactSource? = null

    private enum class Kind { PHONE, EMAIL, ADDRESS }

    /** One editable row, remembering what it was loaded from so unchanged extras are kept. */
    private class Field(val kind: Kind, var type: Int, var label: String, val original: Any?, val view: ItemContactEditFieldBinding)

    private val fields = mutableListOf<Field>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        binding.apply {
            setupEdgeToEdge(padBottomSystem = listOf(contactEditScrollview))
            setupMaterialScrollListener(contactEditScrollview, contactEditAppbar)
            contactEditToolbar.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.contact_edit_save -> save()
                    else -> return@setOnMenuItemClickListener false
                }
                true
            }

            val sectionColor = getBottomNavigationBackgroundColor()
            listOf(contactEditNameSection, contactEditNumbersSection, contactEditEmailsSection, contactEditAddressesSection).forEach {
                it.background.mutate().setTint(sectionColor)
            }
            updateTextColors(contactEditHolder)
            val primary = getProperPrimaryColor()
            listOf(contactEditAddNumber, contactEditAddEmail, contactEditAddAddress).forEach { it.setTextColor(primary) }
            contactEditAddNumber.text = "+  ${getString(R.string.add_phone_number)}"
            contactEditAddEmail.text = "+  ${getString(R.string.add_email)}"
            contactEditAddAddress.text = "+  ${getString(R.string.add_address)}"
            contactEditAddNumber.setOnClickListener { addField(Kind.PHONE, CommonDataKinds.Phone.TYPE_MOBILE, "", "", null, true) }
            contactEditAddEmail.setOnClickListener { addField(Kind.EMAIL, CommonDataKinds.Email.TYPE_HOME, "", "", null, true) }
            contactEditAddAddress.setOnClickListener { addField(Kind.ADDRESS, CommonDataKinds.StructuredPostal.TYPE_HOME, "", "", null, true) }
        }

        loadContact()
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.contactEditAppbar, NavigationIcon.Arrow)
    }

    private fun loadContact() {
        val contactId = intent.getIntExtra(CONTACT_ID, 0)
        if (contactId == 0) {
            setupNewContact()
            return
        }

        ensureBackgroundThread {
            val loaded = ContactsHelper(this).getContactWithId(contactId, false)
            runOnUiThread {
                if (isDestroyed || isFinishing) {
                    return@runOnUiThread
                }
                if (loaded == null) {
                    toast(org.fossify.commons.R.string.unknown_error_occurred)
                    finish()
                    return@runOnUiThread
                }
                contact = loaded
                binding.contactEditFirstName.setText(loaded.firstName)
                binding.contactEditSurname.setText(loaded.surname)
                loaded.phoneNumbers.forEach { addField(Kind.PHONE, it.type, it.label, it.value, it, false) }
                loaded.emails.forEach { addField(Kind.EMAIL, it.type, it.label, it.value, it, false) }
                loaded.addresses.forEach { addField(Kind.ADDRESS, it.type, it.label, it.value, it, false) }
            }
        }
    }

    /** A blank contact, saved to the account picked under "Save to" (the last one used by default). */
    private fun setupNewContact() {
        isNewContact = true
        binding.contactEditToolbar.title = getString(R.string.create_new_contact)
        contact = Contact(id = 0, contactId = 0)
        val number = intent.getStringExtra(EXTRA_NEW_CONTACT_NUMBER).orEmpty()
        addField(Kind.PHONE, CommonDataKinds.Phone.TYPE_MOBILE, "", number, null, number.isEmpty())

        ContactsHelper(this).getSaveableContactSources { sources ->
            val usable = sources.filter { it.type != SMT_PRIVATE }
            runOnUiThread {
                if (isDestroyed || isFinishing) {
                    return@runOnUiThread
                }
                saveableSources = ArrayList(usable)
                selectedSource = usable.firstOrNull { it.name == config.lastUsedContactSource } ?: usable.firstOrNull()
                showSelectedSource()
            }
        }

        binding.contactEditSource.setOnClickListener {
            val items = saveableSources.mapIndexed { index, source -> RadioItem(index, source.publicName, source) }
            RadioGroupDialog(this, ArrayList(items), checkedItemId = saveableSources.indexOf(selectedSource)) {
                selectedSource = it as ContactSource
                showSelectedSource()
            }
        }
    }

    private fun showSelectedSource() {
        val source = selectedSource
        binding.contactEditSourceHolder.beVisibleIf(source != null && saveableSources.size > 1)
        binding.contactEditSource.text = "${source?.publicName.orEmpty()}  \u25BE"
        binding.contactEditSource.setTextColor(getProperPrimaryColor())
    }

    private fun containerFor(kind: Kind): LinearLayout = when (kind) {
        Kind.PHONE -> binding.contactEditNumbers
        Kind.EMAIL -> binding.contactEditEmails
        Kind.ADDRESS -> binding.contactEditAddresses
    }

    private fun typeLabel(kind: Kind, type: Int, label: String): String = when (kind) {
        Kind.PHONE -> CommonDataKinds.Phone.getTypeLabel(resources, type, label)
        Kind.EMAIL -> CommonDataKinds.Email.getTypeLabel(resources, type, label)
        Kind.ADDRESS -> CommonDataKinds.StructuredPostal.getTypeLabel(resources, type, label)
    }.toString()

    private fun typeChoices(kind: Kind): List<Int> = when (kind) {
        Kind.PHONE -> listOf(
            CommonDataKinds.Phone.TYPE_MOBILE,
            CommonDataKinds.Phone.TYPE_HOME,
            CommonDataKinds.Phone.TYPE_WORK,
            CommonDataKinds.Phone.TYPE_MAIN,
            CommonDataKinds.Phone.TYPE_OTHER
        )
        Kind.EMAIL -> listOf(CommonDataKinds.Email.TYPE_HOME, CommonDataKinds.Email.TYPE_WORK, CommonDataKinds.Email.TYPE_OTHER)
        Kind.ADDRESS -> listOf(
            CommonDataKinds.StructuredPostal.TYPE_HOME,
            CommonDataKinds.StructuredPostal.TYPE_WORK,
            CommonDataKinds.StructuredPostal.TYPE_OTHER
        )
    }

    @Suppress("LongParameterList")
    private fun addField(kind: Kind, type: Int, label: String, value: String, original: Any?, focus: Boolean) {
        val container = containerFor(kind)
        val view = ItemContactEditFieldBinding.inflate(layoutInflater, container, false)
        val field = Field(kind, type, label, original, view)
        val primary = getProperPrimaryColor()

        view.contactEditFieldValue.inputType = when (kind) {
            Kind.PHONE -> InputType.TYPE_CLASS_PHONE
            Kind.EMAIL -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            Kind.ADDRESS -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        view.contactEditFieldHint.hint = getString(
            when (kind) {
                Kind.PHONE -> R.string.phone_number_hint
                Kind.EMAIL -> R.string.email_hint
                Kind.ADDRESS -> R.string.address_hint
            }
        )
        view.contactEditFieldValue.setText(value)
        view.contactEditFieldType.setTextColor(primary)
        view.contactEditFieldType.text = "${typeLabel(kind, type, label)}  ▾"
        view.contactEditFieldType.setOnClickListener {
            val choices = typeChoices(kind)
            val items = choices.mapIndexed { index, choice -> RadioItem(index, typeLabel(kind, choice, ""), choice) }
            RadioGroupDialog(this, ArrayList(items), checkedItemId = choices.indexOf(field.type)) { selected ->
                field.type = selected as Int
                field.label = ""
                view.contactEditFieldType.text = "${typeLabel(kind, field.type, "")}  ▾"
            }
        }
        view.contactEditFieldRemove.applyColorFilter(getProperTextColor())
        view.contactEditFieldRemove.setOnClickListener {
            container.removeView(view.root)
            fields.remove(field)
        }

        container.addView(view.root)
        updateTextColors(view.root)
        view.contactEditFieldType.setTextColor(primary)
        fields.add(field)
        if (focus) {
            view.contactEditFieldValue.requestFocus()
        }
    }

    private fun save() {
        val current = contact ?: return
        current.firstName = binding.contactEditFirstName.value.trim()
        current.surname = binding.contactEditSurname.value.trim()

        val filled = fields.filter { it.view.contactEditFieldValue.value.isNotBlank() }
        current.phoneNumbers = ArrayList(filled.filter { it.kind == Kind.PHONE }.map { field ->
            val value = field.view.contactEditFieldValue.value.trim()
            val old = field.original as? PhoneNumber
            PhoneNumber(value, field.type, field.label, value.normalizePhoneNumber(), old?.isPrimary == true && old.value == value)
        })
        current.emails = ArrayList(filled.filter { it.kind == Kind.EMAIL }.map { field ->
            Email(field.view.contactEditFieldValue.value.trim(), field.type, field.label)
        })
        current.addresses = ArrayList(filled.filter { it.kind == Kind.ADDRESS }.map { field ->
            val value = field.view.contactEditFieldValue.value.trim()
            val old = field.original as? Address
            if (old != null && old.value == value) {
                // Unchanged text: keep the street, city and postcode parts as they were.
                old.copy(type = field.type, label = field.label)
            } else {
                Address(value, field.type, field.label)
            }
        })

        if (current.firstName.isEmpty() && current.surname.isEmpty() && current.phoneNumbers.isEmpty()) {
            toast(R.string.contact_needs_name_or_number)
            return
        }

        handlePermission(PERMISSION_WRITE_CONTACTS) { granted ->
            if (!granted) {
                toast(org.fossify.commons.R.string.no_contacts_permission)
                return@handlePermission
            }
            ensureBackgroundThread {
                val helper = ContactsHelper(this)
                val saved = if (isNewContact) {
                    val source = selectedSource
                    if (source != null) {
                        current.source = source.name
                        config.lastUsedContactSource = source.name
                    }
                    helper.insertContact(current)
                } else {
                    helper.updateContact(current, PHOTO_UNCHANGED)
                }
                runOnUiThread {
                    if (saved) {
                        toast(R.string.contact_saved)
                        finish()
                    } else {
                        toast(org.fossify.commons.R.string.unknown_error_occurred)
                    }
                }
            }
        }
    }
}
