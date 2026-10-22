package app.simplifymy.player.ui.screen.permission

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import app.simplifymy.player.R
import app.simplifymy.player.container
import app.simplifymy.player.ui.component.ButtonKind
import app.simplifymy.player.ui.component.SimplifyButton
import app.simplifymy.player.ui.theme.RoleText
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space

/** READ_MEDIA_AUDIO from 33; below that the legacy read permission still covers audio. */
private val AUDIO_PERMISSION =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

@Composable
fun AudioPermissionGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, AUDIO_PERMISSION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        if (it) context.container.rescan()
    }

    if (granted) {
        content()
        return
    }
    Column(
        Modifier.fillMaxSize().padding(Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.rowGap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RoleText(stringResource(R.string.permission_title), Simplify.type.title)
        RoleText(
            stringResource(R.string.permission_message),
            Simplify.type.body,
            color = Simplify.colors.textMuted,
        )
        SimplifyButton(
            stringResource(R.string.permission_grant),
            { launcher.launch(AUDIO_PERMISSION) },
            kind = ButtonKind.Primary,
        )
    }
}
