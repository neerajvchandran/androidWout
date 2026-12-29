package com.example.woutx.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.woutx.data.model.RepFeedback

@Composable
fun RepFeedbackChip(
    feedback: RepFeedback,
    modifier: Modifier = Modifier
) {
    if (feedback == RepFeedback.NO_TARGET) return

    val (bgColor, textColor) = when (feedback) {
        RepFeedback.BELOW_TARGET -> Color(0xFFFFF3E0) to Color(0xFFE65100)
        RepFeedback.WITHIN_TARGET -> Color(0xE8E8F5E9) to Color(0xFF2E7D32)
        RepFeedback.ABOVE_TARGET -> Color(0xFFE3F2FD) to Color(0xFF1565C0)
        RepFeedback.NO_TARGET -> Color.Transparent to Color.Transparent
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        contentColor = textColor
    ) {
        Text(
            text = feedback.label,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
