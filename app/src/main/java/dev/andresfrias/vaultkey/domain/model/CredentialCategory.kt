package dev.andresfrias.vaultkey.domain.model

data class CredentialCategory(
    val id: String,
    val name: String,
    val isPredefined: Boolean = false,
    val isCustom: Boolean = false
) {
    companion object {
        const val ALL_ID = "all"
        const val SOCIAL_ID = "social"
        const val WORK_ID = "work"
        const val FINANCE_ID = "finance"
        const val SHOPPING_ID = "shopping"
        const val ENTERTAINMENT_ID = "entertainment"
        const val OTHER_ID = "other"

        val PREDEFINED: List<CredentialCategory> = listOf(
            CredentialCategory(ALL_ID, "All", isPredefined = true),
            CredentialCategory(SOCIAL_ID, "Social Media", isPredefined = true),
            CredentialCategory(WORK_ID, "Work", isPredefined = true),
            CredentialCategory(FINANCE_ID, "Finance", isPredefined = true),
            CredentialCategory(SHOPPING_ID, "Shopping", isPredefined = true),
            CredentialCategory(ENTERTAINMENT_ID, "Entertainment", isPredefined = true),
            CredentialCategory(OTHER_ID, "Other", isPredefined = true)
        )

        val ASSIGNABLE: List<CredentialCategory> =
            PREDEFINED.filter { it.id != ALL_ID }
    }
}
