package com.example.rentalapp.ui.tenant

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.theme.AppBackground

@Composable
fun TenantDemoNoActiveRental(
    onBackToLandlord: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tenant_demo_title),
                onBackClick = onBackToLandlord
            )
        }
    ) { padding ->
        EmptyState(
            message = stringResource(R.string.tenant_demo_rental_ended),
            modifier = Modifier.padding(padding)
        )
    }
}
