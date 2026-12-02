package org.fossify.phone.adapters

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import androidx.core.graphics.ColorUtils
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.activities.SimpleActivity
import org.fossify.phone.databinding.ItemFavouriteTileBinding
import org.fossify.phone.contacts.getAvatarGradient
import org.fossify.phone.helpers.ContactLook

/** Samsung-style coloured tiles for starred contacts at the top of the Contacts tab. */
class FavouriteTilesAdapter(
    private val activity: SimpleActivity,
    private var contacts: List<Contact>,
    private val onClick: (Contact) -> Unit,
    private val onLongClick: (Contact) -> Unit,
) : RecyclerView.Adapter<FavouriteTilesAdapter.ViewHolder>() {

    private val radius = activity.resources.getDimension(R.dimen.favorite_tile_corner_radius)
    private val avatarSize = 256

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
            val hasPhoto = contact.photoUri.isNotEmpty()
            var colors = getAvatarGradient(name)
            if (hasPhoto) {
                // a darker card behind photos, so the white name stays readable (same as the Contacts app fork)
                colors = intArrayOf(ColorUtils.blendARGB(colors[1], Color.BLACK, 0.35f), ColorUtils.blendARGB(colors[1], Color.BLACK, 0.65f))
            }
            favouriteTile.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply { cornerRadius = radius }
            favouriteTile.foreground = activity.getDrawable(org.fossify.commons.R.drawable.selector_clickable)
            favouriteTile.clipToOutline = true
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
