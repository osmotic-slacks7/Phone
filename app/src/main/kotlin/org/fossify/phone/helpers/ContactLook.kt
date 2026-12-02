package org.fossify.phone.helpers

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.phone.contacts.ToneRole
import org.fossify.phone.contacts.createCardSegmentBackground
import org.fossify.phone.contacts.createInitialsAvatar
import org.fossify.phone.contacts.createOutlinedInitialAvatar
import org.fossify.phone.contacts.createTileBackground
import org.fossify.phone.contacts.getAvatarGradient
import org.fossify.phone.contacts.getToneColor

/**
 * One UI style avatars and rounded cards for the Contacts tab.
 * Uses the same drawing code as the Contacts app fork (GoogleStyle.kt), so both apps look the same.
 */
object ContactLook {
    fun colorFor(name: String): Int = getAvatarGradient(name)[1]

    fun initialsAvatar(context: Context, name: String, sizePx: Int): Drawable =
        BitmapDrawable(context.resources, createInitialsAvatar(name, sizePx.coerceAtLeast(1)))

    fun ringAvatar(context: Context, name: String, sizePx: Int): Drawable =
        BitmapDrawable(context.resources, createOutlinedInitialAvatar(name, sizePx.coerceAtLeast(1)))

    fun pageColor(context: Context): Int = context.getToneColor(ToneRole.PAGE)

    fun cardColor(context: Context): Int = context.getToneColor(ToneRole.CARD)

    fun dividerColor(context: Context): Int = ColorUtils.setAlphaComponent(context.getProperTextColor(), 28)

    fun cardBackground(color: Int, radiusPx: Float, roundTop: Boolean = true, roundBottom: Boolean = true): Drawable =
        createCardSegmentBackground(color, radiusPx, roundTop, roundBottom)

    fun tileBackground(name: String, radiusPx: Float): Drawable = createTileBackground(name, radiusPx)
}
