package dev.quickqr.anupam.navigation

object Routes {
    const val HOME = "home"
    const val MY_QR = "my_qr"
    const val TRASH = "trash"
    const val SETTINGS = "settings"
    const val SCANNER = "scanner"
    const val CREATE = "create?type={type}&style={style}"
    const val STUDIO = "studio/{projectId}?tab={tab}"

    fun createRoute(type: String? = null, style: String? = null): String {
        val params = buildList {
            if (!type.isNullOrBlank()) add("type=$type")
            if (!style.isNullOrBlank()) add("style=$style")
        }
        return if (params.isEmpty()) "create" else "create?${params.joinToString("&")}"
    }

    fun studioRoute(projectId: Long, tab: String? = null): String {
        return if (tab.isNullOrBlank()) "studio/$projectId" else "studio/$projectId?tab=$tab"
    }

    fun studioNew() = "studio/-1"
}
