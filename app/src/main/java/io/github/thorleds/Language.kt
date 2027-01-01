package io.github.thorleds

import android.app.LocaleManager
import android.os.LocaleList
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Les mêmes que dans res/xml/locales_config.xml, chacune dans sa propre langue. */
internal val LANGUAGES = listOf(
    "en" to "English", "fr" to "Français", "es" to "Español", "de" to "Deutsch", "it" to "Italiano", "pt" to "Português",
)

/**
 * Langue affichée, et menu pour en changer. Android retient le choix pour cette application seulement ;
 * il apparaît aussi dans les réglages de la console.
 */
@Composable
internal fun LanguageButton() {
    val manager = LocalContext.current.getSystemService(LocaleManager::class.java)
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier
                .size(40.dp)
                .focusRing(CircleShape)
                .clip(CircleShape)
                .border(1.dp, Muted, CircleShape)
                .clickable { open = true }
                .described(R.string.language),
            Alignment.Center,
        ) { Text(stringResource(R.string.language_code), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
        DropdownMenu(open, { open = false }) {
            val chosen = manager.applicationLocales.get(0)?.language
            (listOf(null to stringResource(R.string.language_system)) + LANGUAGES).forEach { (tag, name) ->
                DropdownMenuItem(
                    { Text(name, color = if (tag == chosen) Accent else MaterialTheme.colorScheme.onSurface) },
                    {
                        open = false
                        manager.applicationLocales = if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
                    },
                )
            }
        }
    }
}
