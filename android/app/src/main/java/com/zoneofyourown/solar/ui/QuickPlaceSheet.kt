package com.zoneofyourown.solar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.zoneofyourown.solar.SolarViewModel
import com.zoneofyourown.solar.core.LocationMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickPlaceSheet(model: SolarViewModel, requestLocation: () -> Unit, dismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest=dismiss, sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().heightIn(max=560.dp).verticalScroll(rememberScrollState()).padding(horizontal=24.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("Switch place",Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
                TextButton(onClick=dismiss,modifier=Modifier.testTag("close-place-switcher")) { Text("Done") }
            }
            if(model.preferences.places.isNotEmpty()) {
                SectionLabel("Saved places")
                for(place in model.preferences.places) {
                    val selected=model.position?.savedPlaceId==place.id
                    OutlinedCard(onClick={dismiss();model.selectPlace(place)},modifier=Modifier.fillMaxWidth().testTag("quick-place-${place.name}")) {
                        Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                Text(place.name,style=MaterialTheme.typography.bodyLarge)
                                Text(if(selected) "Current place" else place.zoneId?.replace('_',' ') ?: "Manual coordinates",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if(selected) Icon(Icons.Default.Check,"Selected")
                        }
                    }
                }
            } else Text("Save a place to switch back to it here.",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider()
            ChoiceRow("Use device location",if(model.position?.mode==LocationMode.DEVICE) "Current source" else "Refresh from your phone",Modifier.testTag("quick-device")) { dismiss();model.openLocation();requestLocation() }
            ChoiceRow("Chapel Hill example","35.91320, −79.05580",Modifier.testTag("quick-example")) {dismiss();model.selectExample()}
            TextButton(onClick={dismiss();model.showPlaces()},modifier=Modifier.fillMaxWidth().testTag("quick-manage-places")) {Text("Find or manage places")}
            Spacer(Modifier.height(16.dp))
        }
    }
}
