import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    new_content = """package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

@Composable
fun PlugsPointLogo(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.padding(16.dp).fillMaxWidth()
    ) {
        Image(
            painter = painterResource(id = com.example.R.drawable.plugs_point_logo),
            contentDescription = "Plugs Point Logo",
            modifier = Modifier.height(140.dp).fillMaxWidth(),
            contentScale = ContentScale.Fit
        )
    }
}"""
    
    with open(filename, 'w') as f:
        f.write(new_content)
    print("Patched logo")

patch_file('app/src/main/java/com/example/ui/components/PlugsPointLogo.kt')
