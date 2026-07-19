package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PlugsPointLogo(modifier: Modifier = Modifier) {
    val logoVector = remember {
        ImageVector.Builder(
            name = "Logo",
            defaultWidth = 108.dp,
            defaultHeight = 108.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Shadow
            addPath(
                pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M12,3C8.13,3 5,6.13 5,10.5c0,5.25 7,13 7,13s7,-7.75 7,-13C19,6.13 15.87,3 12,3z").toNodes(),
                fill = SolidColor(Color(0x20000000))
            )
            // Pin + Bolt Cutout
            val gradient = Brush.linearGradient(
                colors = listOf(Color(0xFF82B1FF), Color(0xFF1955A5), Color(0xFF0F2650)),
                start = androidx.compose.ui.geometry.Offset(5f, 2f),
                end = androidx.compose.ui.geometry.Offset(19f, 22f)
            )
            val pathStr = "M12,2C8.13,2 5,5.13 5,9c0,5.25 7,13 7,13s7,-7.75 7,-13C19,5.13 15.87,2 12,2z M13.5,4.5 L9.5,10 L11.5,10 L10.5,14 L14.5,8.5 L12.5,8.5 Z"
            addPath(
                pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathStr).toNodes(),
                fill = gradient,
                pathFillType = PathFillType.EvenOdd
            )
        }.build()
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(16.dp)
    ) {
        Image(
            imageVector = logoVector,
            contentDescription = "Plugs Point Logo",
            modifier = Modifier.size(120.dp)
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Color(0xFF0F2650))) { append("Plugs") }
                withStyle(SpanStyle(color = Color(0xFF1955A5))) { append("Point") }
            },
            fontSize = 42.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.SansSerif
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.width(36.dp).height(2.dp).background(Color(0xFF1955A5)))
            Spacer(modifier = Modifier.width(8.dp))
            Text("CONNECT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650), letterSpacing = 2.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.size(4.dp).background(Color(0xFF1955A5), CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text("CHARGE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650), letterSpacing = 2.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.size(4.dp).background(Color(0xFF1955A5), CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text("GO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650), letterSpacing = 2.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.width(36.dp).height(2.dp).background(Color(0xFF1955A5)))
        }
    }
}
