package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangeGlow
import com.example.ui.theme.KaplanOrangePrimary

@Composable
fun KaplanNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unitSuffix: String? = null,
    testTag: String,
    helperText: String? = null,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    Column(modifier = modifier.padding(vertical = 4.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = {
                Text(
                    text = label,
                    fontSize = if (layoutInfo.isUltraNarrowPhone) 11.5.sp else 12.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 3
                )
            },
            trailingIcon = unitSuffix?.let {
                {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0xFF181A20),
                        border = BorderStroke(0.8.dp, Color(0xFF3E434F)),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = it,
                            softWrap = false,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = KaplanOrangeGlow,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (layoutInfo.isUltraNarrowPhone) 10.sp else 11.5.sp
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            isError = isError,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF0E1014),
                unfocusedContainerColor = Color(0xFF0A0B0E),
                focusedBorderColor = KaplanOrangePrimary,
                unfocusedBorderColor = Color(0xFF3A3F4A),
                focusedLabelColor = KaplanOrangeGlow,
                unfocusedLabelColor = KaplanMetallicGray,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = KaplanOrangePrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        if (helperText != null) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    color = if (isError) MaterialTheme.colorScheme.error else KaplanMetallicSilver
                ),
                modifier = Modifier.padding(start = 6.dp, top = 2.dp)
            )
        }
    }
}
