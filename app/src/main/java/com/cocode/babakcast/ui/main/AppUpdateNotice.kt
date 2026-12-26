package com.cocode.babakcast.ui.main

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.cocode.babakcast.R
import com.cocode.babakcast.ui.about.LATEST_RELEASE_PAGE
import com.cocode.babakcast.util.openUrlOrToast

/** One quiet line when a newer BabakCast is out; nothing otherwise. */
@Composable
fun AppUpdateNotice(viewModel: AppUpdateViewModel = hiltViewModel()) {
    val version = viewModel.newVersion.collectAsState().value ?: return
    val context = LocalContext.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.app_update_available, version),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = { context.openUrlOrToast(LATEST_RELEASE_PAGE) }) {
            Text(stringResource(R.string.app_update_view))
        }
        IconButton(onClick = { viewModel.dismiss(version) }) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.app_update_hide),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
