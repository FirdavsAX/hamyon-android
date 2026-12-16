package uz.hamyon.app.data

import android.content.Context
import uz.hamyon.app.R
import uz.hamyon.app.data.db.CategoryEntity

object CategoryNames {
    private val builtIn = mapOf(
        "food" to R.string.cat_food,
        "transport" to R.string.cat_transport,
        "home" to R.string.cat_home,
        "bills" to R.string.cat_bills,
        "health" to R.string.cat_health,
        "shop" to R.string.cat_shop,
        "fun" to R.string.cat_fun,
        "education" to R.string.cat_education,
        "other" to R.string.cat_other,
        "salary" to R.string.cat_salary,
        "gift" to R.string.cat_gift,
        "side" to R.string.cat_side,
        "other_income" to R.string.cat_other_income,
    )

    fun resolve(context: Context, category: CategoryEntity?): String {
        if (category == null) return "—"
        if (category.name.isNotBlank()) return category.name
        val res = category.key?.let { builtIn[it] } ?: return "—"
        return context.getString(res)
    }
}
