package app.materialclock.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/*
 * How a selected card is marked. The card keeps its own colour (a selected card used to be filled
 * with another colour, which made it hard to tell apart from the dock and the selection bar), and
 * instead gets a ring around it and a small tick on its corner.
 */

/** The ring around a selected card; nothing around one that is not selected. */
@Composable
fun selectionRing(selected: Boolean): BorderStroke? =
    if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary) else null

/** The tick on a selected card's corner. Place it at the top start of the card with an offset. */
@Composable
fun SelectionTick(visible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)) + scaleIn(
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            initialScale = 0.3f
        ),
        exit = fadeOut(tween(100)) + scaleOut(tween(100), targetScale = 0.3f),
        modifier = modifier,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            // A thin ring in the page's colour, so the tick stands clear of the card behind it.
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
            modifier = Modifier.size(28.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}