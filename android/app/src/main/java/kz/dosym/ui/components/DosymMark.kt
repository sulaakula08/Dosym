package kz.dosym.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kz.dosym.ui.theme.DosymBlue
import kz.dosym.ui.theme.DosymBlueDark

/**
 * The Досым mark: the blue "Д" chat bubble from the logo.
 *
 * The app previously carried no brand anywhere — every screen was grey boxes,
 * which is a large part of why it read as a prototype rather than a product.
 * One component keeps the mark identical wherever it appears.
 */
@Composable
fun DosymMark(size: Dp = 32.dp, modifier: Modifier = Modifier) {
    // The corner radius tracks the size so the mark keeps its proportions from
    // a 22dp avatar up to the 84dp splash logo.
    val radius = size * 0.29f
    Box(
        modifier
            .size(size)
            .background(
                Brush.linearGradient(listOf(DosymBlue, DosymBlueDark)),
                RoundedCornerShape(radius),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Д",
            color = Color.White,
            fontSize = (size.value * 0.52f).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
