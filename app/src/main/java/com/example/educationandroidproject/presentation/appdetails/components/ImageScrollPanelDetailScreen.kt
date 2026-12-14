package com.example.educationandroidproject.presentation.appdetails

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.educationandroidproject.R
import com.example.educationandroidproject.presentation.theme.EducationAndroidProjectTheme

internal val appScreenshotResources = listOf(
    R.drawable.cat1,
    R.drawable.cat2,
    R.drawable.cat3
)

@Composable
fun ImageScrollPanelDetailScreen(
    onScreenshotClick: (Int) -> Unit = {}
) {
    val scrollState = rememberScrollState()

    Column(modifier = Modifier.padding(5.dp)) {
        Text(
            text = stringResource(R.string.screenshot),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 15.sp
        )
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            appScreenshotResources.forEachIndexed { index, screenshotRes ->
                Image(
                    painter = painterResource(screenshotRes),
                    contentDescription = stringResource(
                        R.string.screenshot_counter,
                        index + 1,
                        appScreenshotResources.size
                    ),
                    modifier = Modifier
                        .height(150.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onScreenshotClick(index) }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewImageScrollPanelDetailScreen() {
    EducationAndroidProjectTheme() {
        ImageScrollPanelDetailScreen()
    }
}