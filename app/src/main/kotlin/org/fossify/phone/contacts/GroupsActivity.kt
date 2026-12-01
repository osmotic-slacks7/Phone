package org.fossify.phone.contacts

import android.content.Intent
import android.os.Bundle
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.extensions.underlineText
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.contacts.Contact
import org.fossify.commons.models.contacts.Group
import org.fossify.phone.R
import org.fossify.phone.activities.SimpleActivity
import org.fossify.phone.databinding.ActivityGroupContactsBinding
import org.fossify.phone.extensions.handleGenericContactClick
import java.util.Locale

/**
 * The Groups list from Fossify Contacts' Groups tab, as its own screen in the Phone app.
 * Reuses the group contacts layout: a list, a "create group" button and empty placeholders.
 */
class GroupsActivity : SimpleActivity(), RefreshContactsListener {
    private val binding by viewBinding(ActivityGroupContactsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        binding.apply {
            groupContactsToolbar.menu.clear()
            groupContactsToolbar.title = getString(R.string.groups_label)
            setupEdgeToEdge(padBottomImeAndSystem = listOf(groupContactsList))
            setupMaterialScrollListener(groupContactsList, groupContactsAppbar)
            updateTextColors(groupContactsCoordinator)

            groupContactsPlaceholder.text = getString(R.string.no_group_created)
            groupContactsPlaceholder2.text = getString(R.string.create_group)
            groupContactsPlaceholder2.underlineText()
            groupContactsPlaceholder2.setTextColor(getProperPrimaryColor())
            groupContactsFab.contentDescription = getString(R.string.create_group)
            groupContactsFab.setOnClickListener { createGroup() }
            groupContactsPlaceholder2.setOnClickListener { createGroup() }
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.groupContactsAppbar, NavigationIcon.Arrow)
        refreshGroups()
    }

    private fun createGroup() {
        CreateNewGroupDialog(this) { refreshGroups() }
    }

    private fun refreshGroups() {
        ContactsHelper(this).getContacts { contacts ->
            ContactsHelper(this).getStoredGroups { stored ->
                contacts.forEach { contact ->
                    contact.groups.forEach { group ->
                        stored.firstOrNull { it.id == group.id }?.addContact()
                    }
                }
                val groups = stored.sortedWith(compareBy { it.title.lowercase(Locale.getDefault()).normalizeString() })
                    .toMutableList() as ArrayList<Group>
                runOnUiThread { showGroups(groups) }
            }
        }
    }

    private fun showGroups(groups: ArrayList<Group>) {
        if (isDestroyed || isFinishing) {
            return
        }
        binding.groupContactsPlaceholder.beVisibleIf(groups.isEmpty())
        binding.groupContactsPlaceholder2.beVisibleIf(groups.isEmpty())
        binding.groupContactsFastscroller.beVisibleIf(groups.isNotEmpty())

        val current = binding.groupContactsList.adapter as? GroupsAdapter
        if (current == null) {
            binding.groupContactsList.adapter = GroupsAdapter(this, groups, this, binding.groupContactsList) {
                Intent(this, GroupContactsActivity::class.java).apply {
                    putExtra(GROUP, it as Group)
                    startActivity(this)
                }
            }
        } else {
            current.updateItems(groups)
        }
    }

    override fun refreshContacts(refreshTabsMask: Int) {
        refreshGroups()
    }

    override fun contactClicked(contact: Contact) {
        handleGenericContactClick(contact)
    }
}
