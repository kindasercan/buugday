package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.BookViewModel

sealed class Screen {
    object Library : Screen()
    data class Reader(val bookId: Long) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: BookViewModel = viewModel()
                var currentScreen by remember { mutableStateOf<Screen>(Screen.Library) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // AnimatedContent gives a super smooth sliding switch/fade experience
                    AnimatedContent(
                        targetState = currentScreen,
                        label = "screen_navigation",
                        modifier = Modifier.padding(innerPadding),
                        transitionSpec = {
                            fadeIn(animationSpec = tween(300)) togetherWith
                                    fadeOut(animationSpec = tween(300)) using
                                    SizeTransform(clip = false)
                        }
                    ) { target ->
                        when (target) {
                            is Screen.Library -> {
                                LibraryScreen(
                                    viewModel = viewModel,
                                    onNavigateToReader = { bookId ->
                                        currentScreen = Screen.Reader(bookId)
                                    }
                                )
                            }
                            is Screen.Reader -> {
                                ReaderScreen(
                                    viewModel = viewModel,
                                    onNavigateBack = {
                                        viewModel.deselectBook()
                                        currentScreen = Screen.Library
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
