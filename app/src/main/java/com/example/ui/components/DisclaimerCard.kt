package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KaplanDashboardSubtitle

@Composable
fun DisclaimerCard(
    modifier: Modifier = Modifier
) {
    KaplanMetallicCard(
        accentColor = Color(0xFFF59E0B).copy(alpha = 0.65f),
        cornerRadius = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Bilgilendirme",
                tint = Color(0xFFF59E0B),
                modifier = Modifier
                    .size(18.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "KAPLAN MEKANİK PRO mühendislik hesaplamaları ön tasarım, kontrol ve referans amaçlıdır. Nihai imalat ve emniyet onayının yerini almaz.",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = KaplanDashboardSubtitle,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            )
        }
    }
}
