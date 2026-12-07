package com.zabanyar.app.ui.classroom

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun ClassScreen(onBack: ()->Unit, onOpenStudent: (Long)->Unit, onOpenTerms: (Long)->Unit, onOpenSessionReport: (Long)->Unit, onOpenTermReport: (Long)->Unit, onOpenTimers: ()->Unit) { Text("ClassScreen") }
