package org.fossify.phone.models

/** A user-defined short code: typing [code] (1 to 4 digits) on the dialpad calls [number]. */
data class ShortCode(var code: String, var number: String, var name: String = "")
