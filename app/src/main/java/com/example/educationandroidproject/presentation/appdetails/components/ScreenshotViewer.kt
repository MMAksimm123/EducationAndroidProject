package com.example.educationandroidproject.presentation.appdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.educationandroidproject.R
import com.example.educationandroidproject.presentation.theme.EducationAndroidProjectTheme
import com.example.educationandroidproject.presentation.theme.ScreenshotViewerBackground
import com.example.educationandroidproject.presentation.theme.ScreenshotViewerContent

@Composable
fun ScreenshotViewer(
    screenshots: List<Int>,
    currentIndex: Int,
    onIndexChange: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (currentIndex in screenshots.indices) {
        Dialog(
            onDismissRequest = onClose,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            ScreenshotViewerContent(
                screenshotRes = screenshots[currentIndex],
                currentIndex = currentIndex,
                totalCount = screenshots.size,
                onPrevious = { onIndexChange(currentIndex - 1) },
                onNext = { onIndexChange(currentIndex + 1) },
                onClose = onClose,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun ScreenshotViewerContent(
    screenshotRes: Int,
    currentIndex: Int,
    totalCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var hasError by remember(screenshotRes) { mutableStateOf(false) }
    val counter = stringResource(R.string.screenshot_counter, currentIndex + 1, totalCount)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenshotViewerBackground)
            .safeDrawingPadding()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                onClick = onClose,
                colors = ButtonDefaults.textButtonColors(contentColor = ScreenshotViewerContent),
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Text(text = stringResource(R.string.screenshot_close))
            }
            Text(
                text = counter,
                color = ScreenshotViewerContent,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (hasError) {
                Text(
                    text = stringResource(R.string.screenshot_load_error),
                    color = ScreenshotViewerContent,
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                AsyncImage(
                    model = screenshotRes,
                    contentDescription = counter,
                    contentScale = ContentScale.Fit,
                    onError = { hasError = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = onPrevious,
                enabled = currentIndex > 0,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = stringResource(R.string.screenshot_previous))
            }
            Button(
                onClick = onNext,
                enabled = currentIndex < totalCount - 1,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = stringResource(R.string.screenshot_next))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewScreenshotViewerContent() {
    EducationAndroidProjectTheme {
        ScreenshotViewerContent(
            screenshotRes = R.drawable.cat1,
            currentIndex = 0,
            totalCount = appScreenshotResources.size,
            onPrevious = {},
            onNext = {},
            onClose = {}
        )
    }
}
