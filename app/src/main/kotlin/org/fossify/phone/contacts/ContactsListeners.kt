package org.fossify.phone.contacts

import org.fossify.commons.models.contacts.Contact

// From Fossify Contacts (GPL-3.0).
interface RefreshContactsListener {
    fun refreshContacts(refreshTabsMask: Int)
    fun contactClicked(contact: Contact)
}

interface RemoveFromGroupListener {
    fun removeFromGroup(contacts: ArrayList<Contact>)
}
