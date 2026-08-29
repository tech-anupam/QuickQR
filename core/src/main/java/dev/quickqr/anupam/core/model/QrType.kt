package dev.quickqr.anupam.core.model

enum class QrType(val displayName: String) {
    URL("URL"),
    TEXT("Text"),
    PHONE("Phone"),
    SMS("SMS"),
    EMAIL("Email"),
    WIFI("Wi-Fi"),
    CONTACT("Contact"),
    LOCATION("Location"),
    UPI("UPI Payment"),
    WHATSAPP("WhatsApp"),
    INSTAGRAM("Instagram"),
    YOUTUBE("YouTube"),
    TELEGRAM("Telegram"),
    CALENDAR("Calendar Event"),
    APP_LINK("App Link"),
    BITCOIN("Bitcoin"),
    VCARD("vCard"),
    PLAIN_NUMBER("Plain Number"),
    CUSTOM("Custom Data")
}
