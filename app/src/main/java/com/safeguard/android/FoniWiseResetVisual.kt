package com.safeguard.android

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val resetGreen = Color(0xFF087C26)
private val resetNavy = Color(0xFF064D2B)
private val resetPale = Color(0xFFE7F8DB)
private fun resetTr(en: Boolean, ro: String, english: String) = if (en) english else ro

@Composable
internal fun FoniWiseResetVisual(en: Boolean) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    val modes = if (en) listOf("Restart", "Reset settings", "Factory reset")
        else listOf("Repornire", "Resetare setări", "Resetare completă")
    val names = if (en) listOf("Android", "Downloaded apps", "Local photos and files", "Accounts on phone", "Personal settings", "Cloud copies")
        else listOf("Android", "Aplicații instalate", "Fotografii și fișiere locale", "Conturi pe telefon", "Setări personale", "Copii online")
    val icons = listOf(Icons.Filled.Settings, Icons.Filled.Apps, Icons.Filled.Photo, Icons.Filled.Person, Icons.Filled.Settings, Icons.Filled.Cloud)
    fun retained(index: Int): Boolean = when (mode) {
        0 -> true
        1 -> index != 4
        else -> index == 0 || index == 5
    }
    val explanations = if (en) listOf(
        "Android and installed system updates generally remain. Factory reset does not reinstall the operating system.",
        "Downloaded apps and their local data are removed by a factory reset. Preinstalled apps normally remain or return to their initial state.",
        "Photos, downloads and other personal files in internal storage are erased. Files on removable cards and eSIM handling depend on device and options.",
        "Local account sessions are removed. Online accounts themselves are not deleted. Device protection may require an account previously synced to the phone.",
        "A settings reset changes only the settings covered by that option. A factory reset removes personal settings and starts initial setup.",
        "Copies already held in an online account usually remain. Not everything is backed up, and restoring an unsafe app can reintroduce a problem."
    ) else listOf(
        "Android și actualizările instalate ale sistemului rămân, în general. Resetarea completă nu reinstalează sistemul de operare.",
        "Aplicațiile descărcate și datele lor locale sunt eliminate prin resetare completă. Aplicațiile preinstalate rămân de obicei sau revin la starea inițială.",
        "Fotografiile, descărcările și alte fișiere personale din memoria internă sunt șterse. Cardul detașabil și eSIM-ul depind de model și de opțiunile alese.",
        "Sesiunile conturilor de pe telefon sunt eliminate. Conturile online nu sunt șterse. Protecția dispozitivului poate solicita un cont sincronizat anterior.",
        "Resetarea setărilor schimbă doar setările vizate de opțiunea respectivă. Resetarea completă elimină setările personale și pornește configurarea inițială.",
        "Copiile deja existente în conturile online rămân de obicei. Nu toate datele sunt salvate, iar restaurarea unei aplicații nesigure poate readuce o problemă."
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(resetTr(en, "Exemplu informativ", "Illustrative example"), fontWeight = FontWeight.Bold, color = resetNavy)
        Text(resetTr(en, "Alege o operațiune și atinge fiecare categorie de date pentru explicații. Simularea nu modifică telefonul.",
            "Choose an operation and tap each data category for an explanation. This simulation does not change your phone."), color = resetNavy)
        modes.forEachIndexed { index, label ->
            FoniWiseNeonFilterChip(selected = mode == index, onClick = { mode = index; selected = -1 },
                label = { Text(label) }, modifier = Modifier.fillMaxWidth(),
                colors = FilterChipDefaults.filterChipColors(containerColor = resetPale, labelColor = resetNavy,
                    selectedContainerColor = resetGreen, selectedLabelColor = Color.White),
                focusBackground = resetPale, selectedFocusBackground = resetGreen)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 300.dp && LocalConfiguration.current.fontScale <= 1.15f
            if (sideBySide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResetPhone(en, false, names, icons, { true }, -1, { selected = it }, Modifier.weight(1f))
                    ResetPhone(en, true, names, icons, ::retained, selected, { selected = it }, Modifier.weight(1f))
                }
            } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResetPhone(en, false, names, icons, { true }, -1, { selected = it }, Modifier.fillMaxWidth())
                ResetPhone(en, true, names, icons, ::retained, selected, { selected = it }, Modifier.fillMaxWidth())
            }
        }
        if (selected in names.indices) {
            Surface(color = resetPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(names[selected], color = resetNavy, fontWeight = FontWeight.Bold)
                    Text(explanations[selected], color = resetNavy)
                }
            }
        }
        Text(resetTr(en, "Copiile online sunt prezentate separat: nu se află în memoria telefonului. Resetarea completă șterge datele locale; simularea nu execută nicio resetare.",
            "Cloud copies are shown separately: they are not stored in the phone's memory. Factory reset erases local data; this simulation does not execute any reset."),
            style = MaterialTheme.typography.bodySmall, color = resetNavy)
        FoniWiseNeonOutlinedButton(onClick = { mode = 0; selected = -1 }, modifier = Modifier.fillMaxWidth()) {
            Text(resetTr(en, "Resetează simularea", "Reset simulation"))
        }
    }
}

@Composable
private fun ResetPhone(en: Boolean, after: Boolean, names: List<String>, icons: List<ImageVector>,
    retained: (Int) -> Boolean, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (after) resetTr(en, "După operațiune", "After operation") else resetTr(en, "Înainte", "Before"),
            fontWeight = FontWeight.Bold, color = resetNavy)
        Surface(shape = RoundedCornerShape(18.dp), border = BorderStroke(2.dp, resetNavy), color = Color.White,
            modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(28.dp).height(4.dp).background(resetNavy, RoundedCornerShape(4.dp)))
                for (i in 0..4) ResetDataTile(en, names[i], icons[i], retained(i), selected == i, after) { onSelect(i) }
            }
        }
        ResetDataTile(en, names[5], icons[5], true, selected == 5, after) { onSelect(5) }
    }
}

@Composable
private fun ResetDataTile(en: Boolean, name: String, icon: ImageVector, retained: Boolean,
    selected: Boolean, after: Boolean, onClick: () -> Unit) {
    FoniWiseNeonSurface(active = selected, onClick = onClick, color = if (retained) resetPale else Color(0xFFF9E8D0),
        shape = RoundedCornerShape(8.dp), border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) resetGreen else Color(0xFFD4DED3)),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(icon, contentDescription = null, tint = resetNavy, modifier = Modifier.size(20.dp))
            Text(name, style = MaterialTheme.typography.bodySmall, color = resetNavy)
            if (after) Text(if (retained) resetTr(en, "Rămâne", "Remains") else resetTr(en, "Șters / resetat", "Erased / reset"),
                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = if (retained) resetGreen else Color(0xFF795000))
        }
    }
}
