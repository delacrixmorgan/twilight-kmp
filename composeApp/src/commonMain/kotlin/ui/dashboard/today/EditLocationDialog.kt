package ui.dashboard.today

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** @param label their name or city, whichever Today shows */
@Composable
internal fun EditLocationDialog(
    label: String,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        icon = { Icon(Icons.Rounded.Edit, contentDescription = "Edit") },
        title = { Text(text = "Change Location") },
        text = { Text(text = "What would you like to do to location \"$label\"?") },
        confirmButton = {
            TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = {
            TextButton(onClick = onEdit) { Text("Edit") }
        },
        onDismissRequest = onDismiss,
    )
}
