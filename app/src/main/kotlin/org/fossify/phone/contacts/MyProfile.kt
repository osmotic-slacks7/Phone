package org.fossify.phone.contacts

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.Profile
import android.provider.ContactsContract.RawContacts

/**
 * The device owner's own card ("Me"), stored in Android's profile table, the same place
 * Samsung Contacts keeps "My profile". Only the main name, number and email are edited here,
 * any other details on the profile are left untouched.
 */
data class MyProfile(
    val rawContactId: Long,
    val name: String,
    val nameDataId: Long?,
    val phone: String,
    val phoneDataId: Long?,
    val email: String,
    val emailDataId: Long?,
    val photoUri: String,
)

private val profileDataUri: Uri = Uri.withAppendedPath(Profile.CONTENT_URI, ContactsContract.Contacts.Data.CONTENT_DIRECTORY)

fun Context.getMyProfile(): MyProfile? {
    return try {
        var rawContactId = -1L
        var name = ""
        var nameDataId: Long? = null
        var phone = ""
        var phoneDataId: Long? = null
        var email = ""
        var emailDataId: Long? = null

        val projection = arrayOf(Data._ID, Data.RAW_CONTACT_ID, Data.MIMETYPE, Data.DATA1, Data.IS_PRIMARY)
        contentResolver.query(profileDataUri, projection, null, null, "${Data.IS_PRIMARY} DESC")?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val rawId = cursor.getLong(1)
                val mimetype = cursor.getString(2) ?: continue
                val value = cursor.getString(3) ?: ""
                if (rawContactId == -1L) {
                    rawContactId = rawId
                }

                when (mimetype) {
                    StructuredName.CONTENT_ITEM_TYPE -> if (nameDataId == null) {
                        name = value
                        nameDataId = id
                        rawContactId = rawId
                    }

                    Phone.CONTENT_ITEM_TYPE -> if (phoneDataId == null) {
                        phone = value
                        phoneDataId = id
                    }

                    Email.CONTENT_ITEM_TYPE -> if (emailDataId == null) {
                        email = value
                        emailDataId = id
                    }
                }
            }
        }

        var photoUri = ""
        contentResolver.query(Profile.CONTENT_URI, arrayOf(Profile.PHOTO_URI, Profile.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                photoUri = cursor.getString(0) ?: ""
                if (name.isEmpty()) {
                    name = cursor.getString(1) ?: ""
                }
            }
        }

        if (rawContactId == -1L) {
            null
        } else {
            MyProfile(rawContactId, name, nameDataId, phone, phoneDataId, email, emailDataId, photoUri)
        }
    } catch (e: Exception) {
        null
    }
}

/** Returns true when the profile was saved. Runs on a background thread. */
fun Context.saveMyProfile(existing: MyProfile?, name: String, phone: String, email: String): Boolean {
    return try {
        val rawContactId = existing?.rawContactId ?: run {
            val values = ContentValues().apply {
                putNull(RawContacts.ACCOUNT_NAME)
                putNull(RawContacts.ACCOUNT_TYPE)
            }
            val uri = contentResolver.insert(Profile.CONTENT_RAW_CONTACTS_URI, values) ?: return false
            ContentUris.parseId(uri)
        }

        replaceProfileValue(rawContactId, existing?.name, existing?.nameDataId, name, StructuredName.CONTENT_ITEM_TYPE) {
            put(StructuredName.DISPLAY_NAME, it)
        }

        replaceProfileValue(rawContactId, existing?.phone, existing?.phoneDataId, phone, Phone.CONTENT_ITEM_TYPE) {
            put(Phone.NUMBER, it)
            put(Phone.TYPE, Phone.TYPE_MOBILE)
        }

        replaceProfileValue(rawContactId, existing?.email, existing?.emailDataId, email, Email.CONTENT_ITEM_TYPE) {
            put(Email.ADDRESS, it)
            put(Email.TYPE, Email.TYPE_HOME)
        }
        true
    } catch (e: Exception) {
        false
    }
}

private fun Context.replaceProfileValue(
    rawContactId: Long,
    oldValue: String?,
    dataId: Long?,
    newValue: String,
    mimetype: String,
    fill: ContentValues.(String) -> Unit
) {
    if (oldValue == newValue && dataId != null) {
        return
    }

    if (dataId != null) {
        contentResolver.delete(ContentUris.withAppendedId(Data.CONTENT_URI, dataId), null, null)
    }

    if (newValue.isNotEmpty()) {
        val values = ContentValues().apply {
            put(Data.RAW_CONTACT_ID, rawContactId)
            put(Data.MIMETYPE, mimetype)
            put(Data.IS_PRIMARY, 1)
            fill(newValue)
        }
        contentResolver.insert(Data.CONTENT_URI, values)
    }
}
