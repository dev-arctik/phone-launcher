// app/src/main/java/com/klutz/phonelauncher/ui/Dialogs.kt
// The two pop-ups: "Hide this app?" (after a long-press) and the "Hidden apps" list used to bring apps back.
// Both use big text and full-size buttons instead of small menus, which are hard to hit for older hands.

package com.klutz.phonelauncher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.klutz.phonelauncher.R
import com.klutz.phonelauncher.data.AppEntry

@Composable
fun HideAppDialog(app: AppEntry, onHide: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(64.dp)) },
        title = { Text(stringResource(R.string.hide_dialog_title, app.label), fontSize = LauncherDimens.TitleTextSize) },
        text = { Text(stringResource(R.string.hide_dialog_body), fontSize = LauncherDimens.BodyTextSize) },
        confirmButton = { BigButton(text = stringResource(R.string.hide), onClick = onHide) },
        dismissButton = { BigButton(text = stringResource(R.string.cancel), onClick = onDismiss, outlined = true) },
    )
}

@Composable
fun HiddenAppsDialog(hiddenApps: List<AppEntry>, onShow: (AppEntry) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.8f),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.hidden_apps_title),
                    fontSize = LauncherDimens.TitleTextSize,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(hiddenApps, key = { it.key }) { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(56.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = app.label,
                                fontSize = LauncherDimens.BodyTextSize,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            BigButton(text = stringResource(R.string.show), onClick = { onShow(app) })
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                BigButton(
                    text = stringResource(R.string.close),
                    onClick = onDismiss,
                    outlined = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** A tall, easy-to-hit button with large text, shared by every dialog and the "Hidden apps" entry. */
@Composable
fun BigButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, outlined: Boolean = false) {
    val content: @Composable () -> Unit = {
        Text(text, fontSize = LauncherDimens.BodyTextSize, fontWeight = FontWeight.SemiBold)
    }
    val sized = modifier.heightIn(min = LauncherDimens.ButtonHeight)
    if (outlined) {
        // Material's default outline + text is grey-on-grey; force white text and a visible border for older eyes.
        OutlinedButton(
            onClick = onClick,
            modifier = sized,
            border = BorderStroke(2.dp, LauncherColors.SubtleText),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = LauncherColors.Text),
        ) { content() }
    } else {
        Button(onClick = onClick, modifier = sized) { content() }
    }
}
