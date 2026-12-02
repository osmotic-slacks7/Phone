package org.fossify.phone.fragments

import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import android.util.AttributeSet
import org.fossify.commons.adapters.MyRecyclerViewAdapter
import org.fossify.commons.extensions.areSystemAnimationsEnabled
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getColorStateList
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.extensions.underlineText
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.SMT_PRIVATE
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.getProperText
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.activities.MainActivity
import org.fossify.phone.activities.SimpleActivity
import org.fossify.phone.adapters.ContactsAdapter
import org.fossify.phone.adapters.FavouriteTilesAdapter
import org.fossify.phone.contacts.GroupsActivity
import org.fossify.phone.databinding.ContactsHeaderBinding
import org.fossify.phone.helpers.ContactLook
import org.fossify.phone.contacts.MyProfile
import org.fossify.phone.contacts.MyProfileDialog
import org.fossify.phone.contacts.getMyProfile
import org.fossify.phone.databinding.FragmentContactsBinding
import org.fossify.phone.databinding.FragmentLettersLayoutBinding
import org.fossify.phone.extensions.handleGenericContactClick
import org.fossify.phone.extensions.launchCreateNewContactIntent
import org.fossify.phone.extensions.setupWithContacts
import org.fossify.phone.extensions.startContactDetailsIntent
import org.fossify.phone.interfaces.RefreshItemsListener

class ContactsFragment(context: Context, attributeSet: AttributeSet) : MyViewPagerFragment<MyViewPagerFragment.LettersInnerBinding>(context, attributeSet),
    RefreshItemsListener {
    private lateinit var binding: FragmentLettersLayoutBinding
    private lateinit var header: ContactsHeaderBinding
    private var allContacts = ArrayList<Contact>()
    private var myProfile: MyProfile? = null
    private var isSearching = false

    override fun onFinishInflate() {
        super.onFinishInflate()
        binding = FragmentLettersLayoutBinding.bind(FragmentContactsBinding.bind(this).contactsFragment)
        innerBinding = LettersInnerBinding(binding)
        header = ContactsHeaderBinding.inflate(LayoutInflater.from(context), binding.fragmentHeader, true)
    }

    override fun setupFragment() {
        val placeholderResId = if (context.hasPermission(PERMISSION_READ_CONTACTS)) {
            R.string.no_contacts_found
        } else {
            R.string.could_not_access_contacts
        }

        binding.fragmentPlaceholder.text = context.getString(placeholderResId)

        val placeholderActionResId = if (context.hasPermission(PERMISSION_READ_CONTACTS)) {
            R.string.create_new_contact
        } else {
            R.string.request_access
        }

        binding.fragmentPlaceholder2.apply {
            text = context.getString(placeholderActionResId)
            underlineText()
            setOnClickListener {
                if (context.hasPermission(PERMISSION_READ_CONTACTS)) {
                    activity?.launchCreateNewContactIntent()
                } else {
                    requestReadContactsPermission()
                }
            }
        }
    }

    override fun setupColors(textColor: Int, primaryColor: Int, properPrimaryColor: Int) {
        binding.apply {
            (fragmentList.adapter as? MyRecyclerViewAdapter)?.updateTextColor(textColor)
            fragmentPlaceholder.setTextColor(textColor)
            fragmentPlaceholder2.setTextColor(properPrimaryColor)

            letterFastscroller.textColor = textColor.getColorStateList()
            letterFastscroller.pressedTextColor = properPrimaryColor
            letterFastscrollerThumb.setupWithFastScroller(letterFastscroller)
            letterFastscrollerThumb.textColor = properPrimaryColor.getContrastColor()
            letterFastscrollerThumb.thumbColor = properPrimaryColor.getColorStateList()
        }
    }

    override fun refreshItems(invalidate: Boolean, callback: (() -> Unit)?) {
        val privateCursor = context?.getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
        ContactsHelper(context).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
            allContacts = contacts

            if (SMT_PRIVATE !in context.baseConfig.ignoredContactSources) {
                val privateContacts = MyContactsContentProvider.getContacts(context, privateCursor)
                if (privateContacts.isNotEmpty()) {
                    allContacts.addAll(privateContacts)
                    allContacts.sort()
                }
            }
            (activity as MainActivity).cacheContacts()
            val profile = if (context.hasPermission(PERMISSION_READ_CONTACTS)) context.getMyProfile() else null

            activity?.runOnUiThread {
                myProfile = profile
                gotContacts(contacts)
                setupHeader()
                callback?.invoke()
            }
        }
    }

    private fun gotContacts(contacts: ArrayList<Contact>) {
        setupLetterFastScroller(contacts)
        if (contacts.isEmpty()) {
            binding.apply {
                fragmentPlaceholder.beVisible()
                fragmentPlaceholder2.beVisible()
                fragmentList.beGone()
            }
        } else {
            binding.apply {
                fragmentPlaceholder.beGone()
                fragmentPlaceholder2.beGone()
                fragmentList.beVisible()
            }

            if (binding.fragmentList.adapter == null) {
                ContactsAdapter(
                    activity = activity as SimpleActivity,
                    contacts = contacts,
                    recyclerView = binding.fragmentList,
                    refreshItemsListener = this,
                    itemClick = {
                        activity?.handleGenericContactClick(it as Contact)
                    },
                    profileIconClick = {
                        activity?.startContactDetailsIntent(it as Contact)
                    },
                    sectioned = !isSearching
                ).apply {
                    binding.fragmentList.adapter = this
                }

                if (context.areSystemAnimationsEnabled) {
                    binding.fragmentList.scheduleLayoutAnimation()
                }
            } else {
                (binding.fragmentList.adapter as ContactsAdapter).updateItems(contacts)
            }
        }
    }

    private fun setupHeader() {
        val hasPermission = context.hasPermission(PERMISSION_READ_CONTACTS)
        binding.fragmentHeader.beVisibleIf(hasPermission && !isSearching && allContacts.isNotEmpty())
        if (!hasPermission) {
            return
        }

        val simpleActivity = activity ?: return
        val textColor = context.getProperTextColor()
        val cardColor = ContactLook.cardColor(context)
        val radius = resources.getDimension(R.dimen.oneui_card_radius)
        val profileAvatarSize = resources.getDimensionPixelSize(R.dimen.one_ui_row_avatar_size)

        setBackgroundColor(ContactLook.pageColor(context))
        header.apply {
            val topInset = ViewCompat.getRootWindowInsets(this@ContactsFragment)
                ?.getInsets(WindowInsetsCompat.Type.systemBars())?.top ?: 0
            contactsTitleRow.setPadding(contactsTitleRow.paddingLeft, topInset, contactsTitleRow.paddingRight, 0)
            contactsTitle.setTextColor(textColor)
            arrayOf(contactsTitleAdd, contactsTitleSearch, contactsTitleMore).forEach { it.setColorFilter(textColor) }
            contactsTitleAdd.setOnClickListener { simpleActivity.launchCreateNewContactIntent() }
            contactsTitleSearch.setOnClickListener { (simpleActivity as? MainActivity)?.openContactsSearch() }
            contactsTitleMore.setOnClickListener { (simpleActivity as? MainActivity)?.showOverflowMenu(it) }

            favouritesLabel.setTextColor(textColor)
            favouritesLabelIcon.setColorFilter(textColor)
            myProfileLabel.setTextColor(textColor)
            myProfileName.setTextColor(textColor)
            myProfileSubtitle.setTextColor(textColor)
            groupsLabel.setTextColor(textColor)

            // Favourites
            val favourites = allContacts.filter { it.starred == 1 }.distinctBy { it.contactId }
            favouritesLabelHolder.beVisibleIf(favourites.isNotEmpty())
            favouritesGrid.beVisibleIf(favourites.isNotEmpty())
            if (favouritesGrid.layoutManager == null) {
                favouritesGrid.layoutManager = GridLayoutManager(context, 3)
            }
            val tilesAdapter = favouritesGrid.adapter as? FavouriteTilesAdapter
            if (tilesAdapter == null) {
                favouritesGrid.adapter = FavouriteTilesAdapter(
                    activity = simpleActivity,
                    contacts = favourites,
                    onClick = { simpleActivity.handleGenericContactClick(it) },
                    onLongClick = { simpleActivity.startContactDetailsIntent(it) }
                )
            } else {
                tilesAdapter.update(favourites)
            }

            // My profile
            val profile = myProfile
            myProfileCard.background = ContactLook.cardBackground(cardColor, radius)
            if (profile == null || profile.name.isEmpty()) {
                myProfileName.text = context.getString(R.string.set_up_my_profile)
                myProfileSubtitle.text = context.getString(R.string.my_profile_hint)
                myProfileSubtitle.beVisible()
            } else {
                myProfileName.text = profile.name
                myProfileSubtitle.beGone()
            }
            val profileName = profile?.name ?: ""
            SimpleContactsHelper(context).loadContactImage(
                profile?.photoUri ?: "",
                myProfileImage,
                profileName,
                ContactLook.initialsAvatar(context, profileName, profileAvatarSize)
            )
            myProfileCard.setOnClickListener {
                val mainActivity = simpleActivity as? MainActivity
                val picker: (((android.net.Uri) -> Unit) -> Unit)? = mainActivity?.let { main -> { onPicked -> main.pickImage(onPicked) } }
                MyProfileDialog(simpleActivity, myProfile, picker) {
                    refreshItems(false)
                }
            }

            // Groups
            groupsCard.background = ContactLook.cardBackground(cardColor, radius)
            groupsImage.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(ColorUtils.blendARGB(cardColor, textColor, 0.28f))
            }
            groupsImage.setColorFilter(cardColor)
            groupsCard.setOnClickListener {
                simpleActivity.startActivity(Intent(simpleActivity, GroupsActivity::class.java))
            }
        }
    }

    private fun setupLetterFastScroller(contacts: ArrayList<Contact>) {
        binding.letterFastscroller.setupWithContacts(binding.fragmentList, contacts)
    }

    override fun onSearchClosed() {
        isSearching = false
        (binding.fragmentList.adapter as? ContactsAdapter)?.sectioned = true
        setupHeader()
        binding.fragmentPlaceholder.beVisibleIf(allContacts.isEmpty())
        (binding.fragmentList.adapter as? ContactsAdapter)?.updateItems(allContacts)
        setupLetterFastScroller(allContacts)
    }

    override fun onSearchQueryChanged(text: String) {
        val searching = text.isNotEmpty()
        if (searching != isSearching) {
            isSearching = searching
            (binding.fragmentList.adapter as? ContactsAdapter)?.sectioned = !searching
            setupHeader()
            if (searching) {
                binding.fragmentAppbar.setExpanded(true, false)
            }
        }
        val fixedText = text.trim().replace("\\s+".toRegex(), " ")
        val shouldNormalize = fixedText.normalizeString() == fixedText
        val filtered = allContacts.filter { contact ->
            getProperText(contact.getNameToDisplay(), shouldNormalize).contains(fixedText, true) ||
                getProperText(contact.nickname, shouldNormalize).contains(fixedText, true) ||
                (fixedText.toLongOrNull() != null && contact.doesContainPhoneNumber(fixedText, true)) ||
                contact.emails.any { it.value.contains(fixedText, true) } ||
                contact.addresses.any { getProperText(it.value, shouldNormalize).contains(fixedText, true) } ||
                contact.IMs.any { it.value.contains(fixedText, true) } ||
                getProperText(contact.notes, shouldNormalize).contains(fixedText, true) ||
                getProperText(contact.organization.company, shouldNormalize).contains(fixedText, true) ||
                getProperText(contact.organization.jobPosition, shouldNormalize).contains(fixedText, true) ||
                contact.websites.any { it.contains(fixedText, true) }
        } as ArrayList

        filtered.sortBy {
            val nameToDisplay = it.getNameToDisplay()
            !getProperText(nameToDisplay, shouldNormalize).startsWith(fixedText, true) && !nameToDisplay.contains(fixedText, true)
        }

        binding.fragmentPlaceholder.beVisibleIf(filtered.isEmpty())
        (binding.fragmentList.adapter as? ContactsAdapter)?.updateItems(filtered, fixedText)
        setupLetterFastScroller(filtered)
    }

    private fun requestReadContactsPermission() {
        activity?.handlePermission(PERMISSION_READ_CONTACTS) {
            if (it) {
                binding.fragmentPlaceholder.text = context.getString(R.string.no_contacts_found)
                binding.fragmentPlaceholder2.text = context.getString(R.string.create_new_contact)
                ContactsHelper(context).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
                    activity?.runOnUiThread {
                        gotContacts(contacts)
                    }
                }
            }
        }
    }
}
