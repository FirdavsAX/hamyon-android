package uz.hamyon.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIcons {
    val all: LinkedHashMap<String, ImageVector> = linkedMapOf(
        "food" to Icons.Rounded.Restaurant,
        "transport" to Icons.Rounded.DirectionsBus,
        "home" to Icons.Rounded.Home,
        "bills" to Icons.Rounded.Bolt,
        "health" to Icons.Rounded.Favorite,
        "shop" to Icons.Rounded.ShoppingBag,
        "fun" to Icons.Rounded.Star,
        "education" to Icons.Rounded.School,
        "other" to Icons.Rounded.MoreHoriz,
        "salary" to Icons.Rounded.Payments,
        "work" to Icons.Rounded.Work,
        "gift" to Icons.Rounded.CardGiftcard,
        "savings" to Icons.Rounded.Savings,
        "cafe" to Icons.Rounded.LocalCafe,
        "fuel" to Icons.Rounded.LocalGasStation,
        "phone" to Icons.Rounded.PhoneAndroid,
        "internet" to Icons.Rounded.Wifi,
        "clothes" to Icons.Rounded.Checkroom,
        "kids" to Icons.Rounded.ChildCare,
        "beauty" to Icons.Rounded.Face,
        "pets" to Icons.Rounded.Pets,
        "travel" to Icons.Rounded.Flight,
        "sport" to Icons.Rounded.SportsSoccer,
        "bank" to Icons.Rounded.AccountBalance,
    )

    fun get(key: String?): ImageVector = all[key] ?: Icons.Rounded.MoreHoriz

    val palette: List<Long> = listOf(
        0xFFF47230, 0xFF257DE0, 0xFF00B894, 0xFFE09A00, 0xFFEC4647, 0xFFE36A9C,
        0xFF6A4CE2, 0xFF0EA5E9, 0xFF7A8494, 0xFF15803D, 0xFF0E7C66, 0xFF8B5CF6,
    )
}
