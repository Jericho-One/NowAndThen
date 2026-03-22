package com.nowandthen.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nowandthen.ui.navigation.NowAndThenNavHost
import com.nowandthen.ui.theme.NowAndThenTheme

@Composable
fun NowAndThenApp() {
    NowAndThenTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            NowAndThenNavHost()
        }
    }
}
