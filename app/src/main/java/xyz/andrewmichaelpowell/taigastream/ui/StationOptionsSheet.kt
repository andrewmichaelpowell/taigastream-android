//  Taiga Stream (Android)
//  github.com/andrewmichaelpowell

package xyz.andrewmichaelpowell.taigastream.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import xyz.andrewmichaelpowell.taigastream.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationOptionsSheet(
    index: Int,
    stationName: String,
    hasStation: Boolean,
    onDismiss: () -> Unit,
    onSearch: () -> Unit,
    onEnterUrl: () -> Unit,
    onClear: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    var confirmingClear by remember { mutableStateOf(false) }
    val displayName = stationName.trim().ifEmpty { stringResource(R.string.stream_title, index + 1) }

    TaigaSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.stream_title, index + 1),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            )
            OptionButton(stringResource(R.string.search)) { onSearch() }
            OptionButton(stringResource(R.string.enter_url)) { onEnterUrl() }
            if (hasStation) {
                OptionButton(stringResource(R.string.clear), destructive = true) { confirmingClear = true }
            }
            OptionButton(stringResource(R.string.cancel)) { onDismiss() }
        }
    }

    if (confirmingClear) {
        ConfirmClearDialog(
            name = displayName,
            onDismiss = { confirmingClear = false },
            onConfirm = {
                confirmingClear = false
                onClear()
            },
        )
    }
}
