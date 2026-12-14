package com.dumpphone.launcher.ui.about

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dumpphone.launcher.R
import com.dumpphone.launcher.ui.components.RetroButton
import com.dumpphone.launcher.ui.components.RetroText
import com.dumpphone.launcher.ui.theme.LocalRetroColors
import com.dumpphone.launcher.ui.theme.PixelFont
import com.dumpphone.launcher.ui.theme.Vt323
import com.dumpphone.launcher.ui.theme.retroPanel
import java.util.Locale

private const val GITHUB_URL = "https://github.com/shamilsaleem"
private const val INSTAGRAM_URL = "https://www.instagram.com/shamil.saleem/"

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRetroColors.current
    val context = LocalContext.current
    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0"
    }
    val appName = stringResource(R.string.app_name).uppercase(Locale.getDefault())

    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RetroButton(
                onClick = onBack,
                modifier = Modifier
                    .width(92.dp)
                    .height(42.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                RetroText(
                    text = "BACK",
                    style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                )
            }
            RetroText(
                text = "ABOUT",
                style = TextStyle(fontFamily = PixelFont, fontSize = 11.sp),
                color = colors.ink
            )
        }

        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .retroPanel(colors.ink, colors.bg)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RetroText(
                text = appName,
                style = TextStyle(fontFamily = PixelFont, fontSize = 16.sp),
                color = colors.ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            RetroText(
                text = "VERSION $version",
                style = TextStyle(fontFamily = Vt323, fontSize = 22.sp),
                color = colors.ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            RetroText(
                text = "A quiet retro launcher. Eight essentials sit up front, everything else waits behind a random PIN.",
                style = TextStyle(fontFamily = Vt323, fontSize = 24.sp, lineHeight = 28.sp),
                color = colors.ink,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(24.dp))
        RetroText(
            text = "DEVELOPER",
            style = TextStyle(fontFamily = PixelFont, fontSize = 10.sp),
            color = colors.ink
        )
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .retroPanel(colors.ink, colors.bg)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RetroText(
                text = "SHAMIL SALEEM",
                style = TextStyle(fontFamily = Vt323, fontSize = 28.sp),
                color = colors.ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            RetroButton(
                onClick = { onOpenUrl(GITHUB_URL) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                RetroText(
                    text = "GITHUB  @shamilsaleem",
                    style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                )
            }
            Spacer(Modifier.height(10.dp))
            RetroButton(
                onClick = { onOpenUrl(INSTAGRAM_URL) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                RetroText(
                    text = "INSTAGRAM  @shamil.saleem",
                    style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                )
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}
