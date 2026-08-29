package dev.quickqr.anupam.navigation

object Routes {
    const val HOME = "home"
    const val MY_QR = "my_qr"
    const val TRASH = "trash"
    const val SETTINGS = "settings"
    const val SCANNER = "scanner"
    const val CREATE = "create"
    const val STUDIO = "studio/{projectId}"

    fun studioRoute(projectId: Long) = "studio/$projectId"
    fun studioNew() = "studio/-1"
}
