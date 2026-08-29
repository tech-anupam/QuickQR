package dev.quickqr.anupam.core.qr

import dev.quickqr.anupam.core.model.QrType

object QrTypeEncoder {

    fun encode(type: QrType, fields: Map<String, String>): String {
        return when (type) {
            QrType.URL -> fields["url"] ?: ""
            QrType.TEXT -> fields["text"] ?: ""
            QrType.PHONE -> "tel:${fields["phone"] ?: ""}"
            QrType.SMS -> "smsto:${fields["phone"] ?: ""}:${fields["message"] ?: ""}"
            QrType.EMAIL -> {
                val to = fields["to"] ?: ""
                val subject = fields["subject"] ?: ""
                val body = fields["body"] ?: ""
                "mailto:$to?subject=${encode(subject)}&body=${encode(body)}"
            }
            QrType.WIFI -> {
                val ssid = fields["ssid"] ?: ""
                val password = fields["password"] ?: ""
                val security = fields["security"] ?: "WPA"
                val hidden = fields["hidden"] ?: "false"
                "WIFI:T:$security;S:$ssid;P:$password;H:$hidden;;"
            }
            QrType.CONTACT -> {
                val name = fields["name"] ?: ""
                val phone = fields["phone"] ?: ""
                val email = fields["email"] ?: ""
                val org = fields["org"] ?: ""
                val url = fields["url"] ?: ""
                buildString {
                    append("BEGIN:VCARD\nVERSION:3.0\n")
                    if (name.isNotBlank()) append("FN:$name\n")
                    if (phone.isNotBlank()) append("TEL:$phone\n")
                    if (email.isNotBlank()) append("EMAIL:$email\n")
                    if (org.isNotBlank()) append("ORG:$org\n")
                    if (url.isNotBlank()) append("URL:$url\n")
                    append("END:VCARD")
                }
            }
            QrType.LOCATION -> {
                val lat = fields["lat"] ?: "0"
                val lng = fields["lng"] ?: "0"
                "geo:$lat,$lng"
            }
            QrType.UPI -> {
                val upiId = fields["upiId"] ?: ""
                val name = fields["name"] ?: ""
                val amount = fields["amount"] ?: ""
                val note = fields["note"] ?: ""
                buildString {
                    append("upi://pay?pa=$upiId")
                    if (name.isNotBlank()) append("&pn=${encode(name)}")
                    if (amount.isNotBlank()) append("&am=$amount")
                    if (note.isNotBlank()) append("&tn=${encode(note)}")
                }
            }
            QrType.WHATSAPP -> {
                val phone = (fields["phone"] ?: "").replace("+", "").replace(" ", "")
                val message = fields["message"] ?: ""
                "https://wa.me/$phone?text=${encode(message)}"
            }
            QrType.INSTAGRAM -> "https://instagram.com/${fields["username"] ?: ""}"
            QrType.YOUTUBE -> fields["url"] ?: ""
            QrType.TELEGRAM -> {
                val username = fields["username"] ?: ""
                if (username.startsWith("+")) "https://t.me/$username"
                else "https://t.me/$username"
            }
            QrType.CALENDAR -> {
                val title = fields["title"] ?: ""
                val start = fields["start"] ?: ""
                val end = fields["end"] ?: ""
                val location = fields["location"] ?: ""
                val desc = fields["description"] ?: ""
                buildString {
                    append("BEGIN:VEVENT\n")
                    append("SUMMARY:$title\n")
                    if (start.isNotBlank()) append("DTSTART:$start\n")
                    if (end.isNotBlank()) append("DTEND:$end\n")
                    if (location.isNotBlank()) append("LOCATION:$location\n")
                    if (desc.isNotBlank()) append("DESCRIPTION:$desc\n")
                    append("END:VEVENT")
                }
            }
            QrType.APP_LINK -> fields["url"] ?: ""
            QrType.BITCOIN -> {
                val address = fields["address"] ?: ""
                val amount = fields["amount"] ?: ""
                val label = fields["label"] ?: ""
                buildString {
                    append("bitcoin:$address")
                    val params = mutableListOf<String>()
                    if (amount.isNotBlank()) params.add("amount=$amount")
                    if (label.isNotBlank()) params.add("label=${encode(label)}")
                    if (params.isNotEmpty()) append("?${params.joinToString("&")}")
                }
            }
            QrType.VCARD -> {
                val name = fields["name"] ?: ""
                val phone = fields["phone"] ?: ""
                val email = fields["email"] ?: ""
                val org = fields["org"] ?: ""
                val title = fields["title"] ?: ""
                val url = fields["url"] ?: ""
                buildString {
                    append("BEGIN:VCARD\nVERSION:3.0\n")
                    if (name.isNotBlank()) append("FN:$name\n")
                    if (title.isNotBlank()) append("TITLE:$title\n")
                    if (org.isNotBlank()) append("ORG:$org\n")
                    if (phone.isNotBlank()) append("TEL:$phone\n")
                    if (email.isNotBlank()) append("EMAIL:$email\n")
                    if (url.isNotBlank()) append("URL:$url\n")
                    append("END:VCARD")
                }
            }
            QrType.PLAIN_NUMBER -> fields["number"] ?: ""
            QrType.CUSTOM -> fields["data"] ?: ""
        }
    }

    fun defaultProjectName(type: QrType): String {
        return when (type) {
            QrType.URL -> "URL QR"
            QrType.TEXT -> "Text QR"
            QrType.PHONE -> "Phone QR"
            QrType.SMS -> "SMS QR"
            QrType.EMAIL -> "Email QR"
            QrType.WIFI -> "Wi-Fi QR"
            QrType.CONTACT -> "Contact QR"
            QrType.LOCATION -> "Location QR"
            QrType.UPI -> "UPI Payment"
            QrType.WHATSAPP -> "WhatsApp QR"
            QrType.INSTAGRAM -> "Instagram Profile"
            QrType.YOUTUBE -> "YouTube QR"
            QrType.TELEGRAM -> "Telegram QR"
            QrType.CALENDAR -> "Event QR"
            QrType.APP_LINK -> "App Link QR"
            QrType.BITCOIN -> "Bitcoin QR"
            QrType.VCARD -> "vCard QR"
            QrType.PLAIN_NUMBER -> "Number QR"
            QrType.CUSTOM -> "Custom QR"
        }
    }

    private fun encode(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8")
}
