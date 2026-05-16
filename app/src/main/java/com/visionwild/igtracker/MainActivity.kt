package com.visionwild.igtracker

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.visionwild.igtracker.ui.navigation.AppNavigation
import com.visionwild.igtracker.ui.theme.IgTrackerTheme
import com.visionwild.igtracker.util.SettingsManager
import com.visionwild.igtracker.util.ThemeMode
import com.visionwild.igtracker.util.withAppLanguage
import com.visionwild.igtracker.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val language = SettingsManager(newBase).appLanguage
        super.attachBaseContext(newBase.withAppLanguage(language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            val settings = remember { SettingsManager(this) }
            var showDisclaimer by remember { mutableStateOf(!settings.hasShownDisclaimer) }

            IgTrackerTheme(darkTheme = darkTheme) {
                AppNavigation(viewModel = viewModel)

                if (showDisclaimer) {
                    AlertDialog(
                        onDismissRequest = {},
                        title = { Text(stringResource(R.string.disclaimer_title)) },
                        text = { Text(stringResource(R.string.disclaimer_content)) },
                        confirmButton = {
                            TextButton(onClick = {
                                settings.hasShownDisclaimer = true
                                showDisclaimer = false
                            }) {
                                Text(stringResource(R.string.disclaimer_accept))
                            }
                        }
                    )
                }
            }
        }
    }
}
