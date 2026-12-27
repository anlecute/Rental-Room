package com.example.rentalapp

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.example.rentalapp.data.local.database.DatabaseInitializer
import com.example.rentalapp.data.repository.RentalRepository
import com.example.rentalapp.navigation.Page
import com.example.rentalapp.notification.NotificationDestination
import com.example.rentalapp.ui.auth.LoginScreen
import com.example.rentalapp.ui.landlord.rooms.RentalWorkspace
import com.example.rentalapp.ui.theme.RentalAppTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var rentalRepository: RentalRepository

    @Inject lateinit var databaseInitializer: DatabaseInitializer

    @Suppress("InjectDispatcher")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            rentalRepository.load()
            withContext(Dispatchers.IO) { databaseInitializer.initialize() }
            val route = notificationRoute(intent)
            setContent {
                var session by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf<AppSession?>(null)
                }
                RentalAppTheme {
                    val current = session
                    if (current == null) {
                        LoginScreen(
                            onLandlordLogin = { username, password ->
                                (username == LANDLORD_USERNAME && password == LANDLORD_PASSWORD)
                                    .also { valid ->
                                        if (valid) session = AppSession(route, isTenant = false)
                                    }
                            },
                            onTenantLogin = { username, password ->
                                rentalRepository.authenticateTenant(username, password)?.let {
                                    val roomId = it.roomId
                                    val rentalId = it.rentalId
                                    session = AppSession(
                                        Page.TENANT_HOME.path { key ->
                                            Uri.encode(
                                                if (key == "roomId") roomId else rentalId
                                            )
                                        },
                                        isTenant = true
                                    )
                                    true
                                } ?: false
                            }
                        )
                    } else {
                        RentalWorkspace(
                            initialDestination = current.destination,
                            tenantSession = current.isTenant,
                            onLogout = { session = null }
                        )
                    }
                }
            }
        }
    }

    private data class AppSession(val destination: String, val isTenant: Boolean)

    private companion object {
        const val LANDLORD_USERNAME = "admin"
        const val LANDLORD_PASSWORD = "admin"
    }

    private fun ComponentActivity.notificationRoute(intent: android.content.Intent): String {
        val page =
            intent.getStringExtra(NotificationDestination.EXTRA_PAGE) ?: return Page.DASHBOARD.route
        val roomId = intent.getStringExtra(NotificationDestination.EXTRA_ROOM_ID).orEmpty()
        val rentalId = intent.getStringExtra(NotificationDestination.EXTRA_RENTAL_ID).orEmpty()
        val requestId = intent.getStringExtra(NotificationDestination.EXTRA_REQUEST_ID).orEmpty()
        val billId = intent.getStringExtra(NotificationDestination.EXTRA_BILL_ID).orEmpty()
        val encoded = { value: String -> Uri.encode(value) }
        return when (page) {
            "UPDATE" -> Page.UPDATE.path {
                encoded(requestId)
            }

            "BILL_DETAILS" -> Page.BILL_DETAILS.path {
                encoded(billId)
            }

            "READING" -> Page.READING.path {
                when (it) {
                    "roomId" -> encoded(roomId)
                    "rentalId" -> encoded(rentalId)
                    else -> ""
                }
            }

            else -> Page.DASHBOARD.route
        }
    }
}
