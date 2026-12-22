package com.eszter.skiskiski.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.eszter.skiskiski.R
import com.eszter.skiskiski.logic.SkiForm
import com.eszter.skiskiski.logic.skiForm

/** A skiing photo that gets better with more [visits]. */
@Composable
fun Skier(visits: Int, goal: Int, modifier: Modifier = Modifier) {
    val (photo, description) = when (skiForm(visits, goal)) {
        SkiForm.GREAT -> R.drawable.ski_great to "Ski jumper in flight"
        SkiForm.STEADY -> R.drawable.ski_steady to "Freshly groomed piste"
        SkiForm.WOBBLY -> R.drawable.ski_wobbly to "Ski lesson group giving thumbs up"
        SkiForm.SHAKY -> R.drawable.ski_shaky to "Skier crouching to stay upright"
        SkiForm.FALLEN -> R.drawable.ski_fallen to "Skier head first in the snow"
    }
    Image(
        painterResource(photo),
        contentDescription = "$description: $visits ${if (visits == 1) "visit" else "visits"} in the last 7 days",
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
}
