package org.fossify.phone.activities

import android.os.Bundle
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.phone.R
import org.fossify.phone.databinding.ActivityManageShortCodesBinding
import org.fossify.phone.databinding.ItemSpeedDialBinding
import org.fossify.phone.dialogs.ShortCodeDialog
import org.fossify.phone.extensions.config
import org.fossify.phone.models.ShortCode

class ManageShortCodesActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityManageShortCodesBinding::inflate)
    private var shortCodes = ArrayList<ShortCode>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        binding.apply {
            setupEdgeToEdge(padBottomSystem = listOf(manageShortCodesScrollview))
            setupMaterialScrollListener(manageShortCodesScrollview, manageShortCodesAppbar)
            manageShortCodesAdd.text = "+  ${getString(R.string.add_short_code)}"
            manageShortCodesAdd.setOnClickListener { editShortCode(null) }
        }

        shortCodes = config.getShortCodes()
        updateTextColors(binding.manageShortCodesScrollview)
        binding.manageShortCodesAdd.setTextColor(getProperPrimaryColor())
        refreshList()
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.manageShortCodesAppbar, NavigationIcon.Arrow)
    }

    private fun editShortCode(shortCode: ShortCode?) {
        val otherCodes = shortCodes.filter { it !== shortCode }.map { it.code }
        ShortCodeDialog(this, shortCode, otherCodes) { result ->
            if (shortCode != null) {
                shortCodes.remove(shortCode)
            }
            if (result != null) {
                shortCodes.add(result)
            }
            shortCodes.sortBy { it.code }
            config.saveShortCodes(shortCodes)
            refreshList()
        }
    }

    private fun refreshList() {
        val list = binding.manageShortCodesList
        list.removeAllViews()
        val textColor = getProperTextColor()
        shortCodes.forEach { shortCode ->
            val row = ItemSpeedDialBinding.inflate(layoutInflater, list, false).root
            val target = if (shortCode.name.isNotBlank()) {
                "${shortCode.name} (${shortCode.number})"
            } else {
                shortCode.number
            }
            row.text = "${shortCode.code}   →   $target"
            row.setTextColor(textColor)
            row.setOnClickListener { editShortCode(shortCode) }
            list.addView(row)
        }
        binding.manageShortCodesPlaceholder.beVisibleIf(shortCodes.isEmpty())
    }
}
