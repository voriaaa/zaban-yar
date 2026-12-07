package com.zabanyar.app.ui.home

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun HomeScreen(onOpenClass: (Long)->Unit, onOpenSettings: ()->Unit, onOpenAbout: ()->Unit, onOpenTimers: ()->Unit) { Text("HomeScreen") }
