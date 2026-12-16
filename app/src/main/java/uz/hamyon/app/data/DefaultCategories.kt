package uz.hamyon.app.data

import uz.hamyon.app.data.db.CategoryEntity

object DefaultCategories {
    fun all(): List<CategoryEntity> {
        var order = 0
        fun c(key: String, icon: String, color: Long, income: Boolean) =
            CategoryEntity(name = "", key = key, icon = icon, color = color, isIncome = income, sortOrder = order++)
        return listOf(
            c("food", "food", 0xFFF47230, false),
            c("transport", "transport", 0xFF257DE0, false),
            c("home", "home", 0xFF00B894, false),
            c("bills", "bills", 0xFFE09A00, false),
            c("health", "health", 0xFFEC4647, false),
            c("shop", "shop", 0xFFE36A9C, false),
            c("fun", "fun", 0xFF6A4CE2, false),
            c("education", "education", 0xFF0EA5E9, false),
            c("other", "other", 0xFF7A8494, false),
            c("salary", "salary", 0xFF15803D, true),
            c("side", "work", 0xFF0E7C66, true),
            c("gift", "gift", 0xFF0AAC23, true),
            c("other_income", "savings", 0xFF4F7A28, true),
        )
    }
}
