package de.wellenreiter.radio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import de.wellenreiter.radio.ui.RadioScreen
import de.wellenreiter.radio.ui.RadioViewModel
import de.wellenreiter.radio.ui.theme.WellenreiterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WellenreiterTheme {
                val viewModel: RadioViewModel = viewModel()
                RadioScreen(viewModel = viewModel)
            }
        }
    }
}
