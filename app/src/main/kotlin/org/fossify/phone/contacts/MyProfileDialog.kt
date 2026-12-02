package org.fossify.phone.contacts

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.ContactsContract.Profile
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.launchActivityIntent
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.value
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.phone.R
import org.fossify.phone.databinding.DialogMyProfileBinding
import org.fossify.phone.helpers.ContactLook

class MyProfileDialog(
    val activity: BaseSimpleActivity,
    val profile: MyProfile?,
    private val pickPhoto: (((Uri) -> Unit) -> Unit)? = null,
    val callback: () -> Unit
) {
    private var newPhoto: Uri? = null

    init {
        val binding = DialogMyProfileBinding.inflate(activity.layoutInflater).apply {
            myProfileNameValue.setText(profile?.name ?: "")
            myProfilePhoneValue.setText(profile?.phone ?: "")
            myProfileEmailValue.setText(profile?.email ?: "")
        }

        val avatarSize = activity.resources.getDimensionPixelSize(R.dimen.oneui_tile_avatar)
        val name = profile?.name ?: ""
        val textColor = activity.getProperTextColor()
        binding.myProfilePhotoBadge.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(activity.getProperBackgroundColor())
        }
        binding.myProfilePhotoBadge.setColorFilter(textColor)
        SimpleContactsHelper(activity).loadContactImage(
            profile?.photoUri ?: "",
            binding.myProfilePhoto,
            name,
            ContactLook.initialsAvatar(activity, name, avatarSize)
        )
        binding.myProfilePhotoHolder.beVisibleIf(pickPhoto != null)
        binding.myProfilePhotoHolder.setOnClickListener {
            pickPhoto?.invoke { uri ->
                newPhoto = uri
                SimpleContactsHelper(activity).loadContactImage(
                    uri.toString(),
                    binding.myProfilePhoto,
                    name,
                    ContactLook.initialsAvatar(activity, name, avatarSize)
                )
            }
        }

        val builder = activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.save, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)

        if (profile != null) {
            builder.setNeutralButton(org.fossify.commons.R.string.share) { _, _ -> shareProfile() }
        }

        activity.setupDialogStuff(binding.root, builder, R.string.my_profile) { alertDialog ->
            if (profile == null) {
                alertDialog.showKeyboard(binding.myProfileNameValue)
            }

            alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = binding.myProfileNameValue.value
                val phone = binding.myProfilePhoneValue.value
                val email = binding.myProfileEmailValue.value
                if (name.isEmpty()) {
                    activity.toast(org.fossify.commons.R.string.empty_name)
                    return@setOnClickListener
                }

                ensureBackgroundThread {
                    val saved = activity.saveMyProfile(profile, name, phone, email, newPhoto)
                    activity.runOnUiThread {
                        if (saved) {
                            activity.toast(R.string.my_profile_saved)
                            alertDialog.dismiss()
                            callback()
                        } else {
                            activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
                        }
                    }
                }
            }
        }
    }

    private fun shareProfile() {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/x-vcard"
            putExtra(Intent.EXTRA_STREAM, Profile.CONTENT_VCARD_URI)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            activity.launchActivityIntent(Intent.createChooser(this, activity.getString(org.fossify.commons.R.string.share)))
        }
    }
}
