package dev.andresfrias.vaultkey.presentation.navigation

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val UNLOCK = "unlock"
    const val MAIN = "main"
    const val HOME = "home"
    const val VAULT = "vault"
    const val GENERATOR = "generator"
    const val SETTINGS = "settings"
    const val CREDENTIAL_DETAIL = "credential/{credentialId}"
    const val CREDENTIAL_EDIT = "credential_edit?credentialId={credentialId}"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"

    fun credentialDetail(id: String) = "credential/$id"

    fun credentialEdit(id: String? = null): String {
        val idPart = id ?: ""
        return "credential_edit?credentialId=$idPart"
    }
}
