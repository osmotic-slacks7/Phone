package org.fossify.phone.helpers

import android.app.Activity
import androidx.core.view.isVisible
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getBottomNavigationBackgroundColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.phone.databinding.KeypadBottomBarBinding

enum class KeypadBottomBarItem { KEYPAD, RECENTS, CONTACTS }

private const val SELECTED_ITEM_ALPHA = 0.12f

/**
 * Colours the rounded Keypad / Recents / Contacts bar, marks [selected] with a soft pill
 * and calls [onItemClick] when another item is tapped.
 */
fun Activity.setupKeypadBottomBar(
    bar: KeypadBottomBarBinding,
    selected: KeypadBottomBarItem,
    showRecents: Boolean = true,
    showContacts: Boolean = true,
    onItemClick: (KeypadBottomBarItem) -> Unit
) {
    val textColor = getProperTextColor()
    bar.bottomBar.background.mutate().setTint(getBottomNavigationBackgroundColor())
    bar.bottomBarRecents.isVisible = showRecents
    bar.bottomBarContacts.isVisible = showContacts

    val items = mapOf(
        KeypadBottomBarItem.KEYPAD to bar.bottomBarKeypad,
        KeypadBottomBarItem.RECENTS to bar.bottomBarRecents,
        KeypadBottomBarItem.CONTACTS to bar.bottomBarContacts
    )

    items.forEach { (item, view) ->
        view.setOnClickListener {
            // Compare with the item highlighted right now, not the one selected when the bar was set up,
            // otherwise a tab can ignore taps after switching away from it by swiping.
            if (item != bar.bottomBar.tag) {
                onItemClick(item)
            }
        }
    }

    updateKeypadBottomBarSelection(bar, selected)
    bar.bottomBarKeypadIcon.applyColorFilter(textColor)
    bar.bottomBarRecentsIcon.applyColorFilter(textColor)
    bar.bottomBarContactsIcon.applyColorFilter(textColor)
    bar.bottomBarKeypadLabel.setTextColor(textColor)
    bar.bottomBarRecentsLabel.setTextColor(textColor)
    bar.bottomBarContactsLabel.setTextColor(textColor)
}

/** Moves the pill highlight to [selected] without changing the click handling. */
fun Activity.updateKeypadBottomBarSelection(bar: KeypadBottomBarBinding, selected: KeypadBottomBarItem) {
    bar.bottomBar.tag = selected
    val highlight = getProperTextColor().adjustAlpha(SELECTED_ITEM_ALPHA)
    mapOf(
        KeypadBottomBarItem.KEYPAD to bar.bottomBarKeypad,
        KeypadBottomBarItem.RECENTS to bar.bottomBarRecents,
        KeypadBottomBarItem.CONTACTS to bar.bottomBarContacts
    ).forEach { (item, view) ->
        view.background.mutate().setTint(if (item == selected) highlight else 0)
        val label = when (item) {
            KeypadBottomBarItem.KEYPAD -> bar.bottomBarKeypadLabel
            KeypadBottomBarItem.RECENTS -> bar.bottomBarRecentsLabel
            KeypadBottomBarItem.CONTACTS -> bar.bottomBarContactsLabel
        }
        label.paint.isFakeBoldText = item == selected
        label.invalidate()
    }
}

/** Skips the slide animation after starting or finishing a screen, so the bar feels like tabs. */
@Suppress("DEPRECATION")
fun Activity.skipScreenAnimation() {
    overridePendingTransition(0, 0)
}
