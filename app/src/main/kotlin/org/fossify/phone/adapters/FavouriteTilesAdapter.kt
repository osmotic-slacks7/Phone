package org.fossify.phone.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.activities.SimpleActivity
import org.fossify.phone.databinding.ItemFavouriteTileBinding
import org.fossify.phone.helpers.ContactLook

/** Samsung-style coloured tiles for starred contacts at the top of the Contacts tab. */
class FavouriteTilesAdapter(
    private val activity: SimpleActivity,
    private var contacts: List<Contact>,
    private val onClick: (Contact) -> Unit,
    private val onLongClick: (Contact) -> Unit,
) : RecyclerView.Adapter<FavouriteTilesAdapter.ViewHolder>() {

    private val radius = activity.resources.getDimension(R.dimen.oneui_tile_radius)
    private val avatarSize = activity.resources.getDimensionPixelSize(R.dimen.oneui_tile_avatar)

    class ViewHolder(val binding: ItemFavouriteTileBinding) : RecyclerView.ViewHolder(binding.root)

    fun update(newContacts: List<Contact>) {
        contacts = newContacts
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(ItemFavouriteTileBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun getItemCount() = contacts.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val contact = contacts[position]
        val name = contact.getNameToDisplay()
        holder.binding.apply {
            favouriteTile.background = ContactLook.tileBackground(name, radius)
            favouriteName.text = name
            favouriteTile.setOnClickListener { onClick(contact) }
            favouriteTile.setOnLongClickListener {
                onLongClick(contact)
                true
            }
            if (!activity.isDestroyed) {
                SimpleContactsHelper(activity).loadContactImage(
                    contact.photoUri,
                    favouriteImage,
                    name,
                    ContactLook.ringAvatar(activity, name, avatarSize)
                )
            }
        }
    }
}
