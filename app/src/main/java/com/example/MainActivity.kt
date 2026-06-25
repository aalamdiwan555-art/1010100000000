package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// Data Models
data class RideOffer(
    val id: String = UUID.randomUUID().toString(),
    val passengerName: String,
    val passengerRating: Double,
    val pickupLocation: String,
    val destinationLocation: String,
    val pickupDistanceKm: Double,
    val rideDistanceKm: Double,
    val fareAmount: Double,
    val timestamp: String,
    var status: RideStatus = RideStatus.PENDING,
    var actionReason: String = ""
)

enum class RideStatus {
    PENDING, ACCEPTED, REJECTED
}

enum class DashboardTab {
    DASHBOARD, FILTERS, HISTORY
}

// Driver Preferences / Filters State
class DriverFilters {
    var minFare by mutableStateOf(12.0)
    var maxPickupDistance by mutableStateOf(5.0) // km
    var minRatePerKm by mutableStateOf(1.8) // $ / km
    var minPassengerRating by mutableStateOf(4.5)
    var excludeHighways by mutableStateOf(false)
    var autoRejectNoTipPotential by mutableStateOf(false)
}

// Interactive Ride Accepter ViewModel
class RideAccepterViewModel : ViewModel() {
    var currentTab by mutableStateOf(DashboardTab.DASHBOARD)
    
    // Master Switch
    var isAutoAcceptActive by mutableStateOf(true)
    
    // Filters instance
    val filters = DriverFilters()
    
    // Stats counters
    var totalEarnings by mutableStateOf(142.50)
    var ridesAcceptedCount by mutableStateOf(9)
    var ridesRejectedCount by mutableStateOf(14)
    var hoursOnline by mutableStateOf(4.2)
    
    // Active / Live ride offer
    var activeOffer by mutableStateOf<RideOffer?>(null)
    
    // Historical logs
    val rideHistory = mutableStateListOf<RideOffer>(
        RideOffer(
            passengerName = "Sarah Connor",
            passengerRating = 4.9,
            pickupLocation = "Industrial Tech Park",
            destinationLocation = "Westside Safehouse",
            pickupDistanceKm = 1.8,
            rideDistanceKm = 14.2,
            fareAmount = 28.50,
            timestamp = "10:32 AM",
            status = RideStatus.ACCEPTED,
            actionReason = "Auto-Accepted: Matches all filters"
        ),
        RideOffer(
            passengerName = "John Doe",
            passengerRating = 4.2,
            pickupLocation = "Downtown Club",
            destinationLocation = "Airport Terminal 2",
            pickupDistanceKm = 8.5,
            rideDistanceKm = 22.0,
            fareAmount = 18.00,
            timestamp = "10:15 AM",
            status = RideStatus.REJECTED,
            actionReason = "Auto-Rejected: Pickup distance (8.5 km) exceeds maximum (5.0 km)"
        ),
        RideOffer(
            passengerName = "Amanda Miller",
            passengerRating = 4.7,
            pickupLocation = "Central Library",
            destinationLocation = "Greenwood Suburbs",
            pickupDistanceKm = 3.2,
            rideDistanceKm = 8.5,
            fareAmount = 19.20,
            timestamp = "09:44 AM",
            status = RideStatus.ACCEPTED,
            actionReason = "Auto-Accepted: Rate ($2.26/km) matches filter"
        )
    )

    private val passengerNames = listOf("Michael", "Jessica", "David", "Emily", "Robert", "Ashley", "William", "Taylor", "Brian", "Megan")
    private val locations = listOf(
        "Grand Central Station", "City Hospital Center", "Airport Terminal 1", "Suburban Plaza",
        "Downtown Financial District", "University Library", "Bayside Promenade", "Northside Mall",
        "Central Park West", "Eastside Tech Park", "Metro Stadium Gate A", "West End Arts Center"
    )

    // Simulator engine loop
    fun startSimulation(scope: kotlinx.coroutines.CoroutineScope) {
        scope.launch {
            while (true) {
                delay(7000) // check for new simulated ride offer every 7 seconds
                if (activeOffer == null) {
                    val offer = generateRandomRideOffer()
                    activeOffer = offer
                    
                    // Let the user view the pending state briefly
                    delay(2500)
                    
                    if (isAutoAcceptActive) {
                        evaluateAndProcessOffer(offer)
                    }
                }
            }
        }
    }

    private fun generateRandomRideOffer(): RideOffer {
        val name = passengerNames.random()
        val rating = (38..50).random() / 10.0 // 3.8 to 5.0
        val pickup = locations.random()
        var dest = locations.random()
        while (dest == pickup) {
            dest = locations.random()
        }
        val pickupDist = (5..120).random() / 10.0 // 0.5 to 12.0 km
        val rideDist = (20..350).random() / 10.0 // 2.0 to 35.0 km
        
        // Base rate $3.50 + $1.80/km + random variation
        val rateMultiplier = (14..28).random() / 10.0 // $1.4 to $2.8 per km
        val fare = 3.50 + (rideDist * rateMultiplier)
        
        val timeNow = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

        return RideOffer(
            passengerName = name,
            passengerRating = rating,
            pickupLocation = pickup,
            destinationLocation = dest,
            pickupDistanceKm = pickupDist,
            rideDistanceKm = rideDist,
            fareAmount = Math.round(fare * 100.0) / 100.0,
            timestamp = timeNow
        )
    }

    fun evaluateAndProcessOffer(offer: RideOffer) {
        // Evaluate criteria
        val ratePerKm = offer.fareAmount / offer.rideDistanceKm
        
        val rejectedReasons = mutableListOf<String>()
        
        if (offer.fareAmount < filters.minFare) {
            rejectedReasons.add("Fare ($%.2f) is below minimum ($%.2f)".format(offer.fareAmount, filters.minFare))
        }
        if (offer.pickupDistanceKm > filters.maxPickupDistance) {
            rejectedReasons.add("Pickup distance (%.1f km) exceeds limit (%.1f km)".format(offer.pickupDistanceKm, filters.maxPickupDistance))
        }
        if (ratePerKm < filters.minRatePerKm) {
            rejectedReasons.add("Rate per km ($%.2f) is below minimum ($%.2f)".format(ratePerKm, filters.minRatePerKm))
        }
        if (offer.passengerRating < filters.minPassengerRating) {
            rejectedReasons.add("Passenger rating (%.1f★) is below minimum (%.1f★)".format(offer.passengerRating, filters.minPassengerRating))
        }

        if (rejectedReasons.isEmpty()) {
            acceptOffer(offer, "Auto-Accepted: Matches all configured filter preferences.")
        } else {
            rejectOffer(offer, "Auto-Rejected: " + rejectedReasons.joinToString(", "))
        }
    }

    fun acceptOffer(offer: RideOffer, reason: String) {
        offer.status = RideStatus.ACCEPTED
        offer.actionReason = reason
        totalEarnings += offer.fareAmount
        ridesAcceptedCount += 1
        rideHistory.add(0, offer)
        activeOffer = null
    }

    fun rejectOffer(offer: RideOffer, reason: String) {
        offer.status = RideStatus.REJECTED
        offer.actionReason = reason
        ridesRejectedCount += 1
        rideHistory.add(0, offer)
        activeOffer = null
    }

    fun clearHistory() {
        rideHistory.clear()
        ridesAcceptedCount = 0
        ridesRejectedCount = 0
        totalEarnings = 0.0
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    AutoAccepterAppScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun AutoAccepterAppScreen(
    modifier: Modifier = Modifier,
    viewModel: RideAccepterViewModel = viewModel()
) {
    val coroutineScope = rememberCoroutineScope()
    
    // Start simulation loop on launch
    LaunchedEffect(Unit) {
        viewModel.startSimulation(coroutineScope)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HighDensityBg)
    ) {
        // App Header Status Row
        HeaderBar(viewModel = viewModel)

        // Main responsive layout area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (viewModel.currentTab) {
                DashboardTab.DASHBOARD -> {
                    DashboardTabContent(viewModel = viewModel)
                }
                DashboardTab.FILTERS -> {
                    FiltersTabContent(viewModel = viewModel)
                }
                DashboardTab.HISTORY -> {
                    HistoryTabContent(viewModel = viewModel)
                }
            }
        }

        // Standard Navigation Rail/BottomBar
        BottomNavigationBar(
            currentTab = viewModel.currentTab,
            onTabSelected = { viewModel.currentTab = it }
        )
    }
}

@Composable
fun HeaderBar(viewModel: RideAccepterViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(HighDensityPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = "Car",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = "AUTO ACCEPT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = HighDensityPrimary,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "RidePilot v2.5",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HighDensityText
                )
            }
        }

        // Active State Indicator Pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(
                    if (viewModel.isAutoAcceptActive) HighDensityPrimary.copy(alpha = 0.15f)
                    else HighDensitySecondaryText.copy(alpha = 0.12f)
                )
                .clickable { viewModel.isAutoAcceptActive = !viewModel.isAutoAcceptActive }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        if (viewModel.isAutoAcceptActive) Color(0xFF00C853) else Color.Red,
                        CircleShape
                    )
            )
            Text(
                text = if (viewModel.isAutoAcceptActive) "ON SCAN" else "MUTED",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (viewModel.isAutoAcceptActive) HighDensityAccentText else HighDensitySecondaryText
            )
        }
    }
}

@Composable
fun DashboardTabContent(viewModel: RideAccepterViewModel) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Earnings Stats Banner
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensityCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TODAY'S DRIVER EARNINGS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = HighDensityAccentText.copy(alpha = 0.8f),
                            letterSpacing = 1.2.sp
                        )
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = "Money",
                            tint = HighDensityAccentText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "$%.2f".format(viewModel.totalEarnings),
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold,
                            color = HighDensityAccentText
                        )
                        Text(
                            text = "local session",
                            fontSize = 13.sp,
                            color = HighDensityAccentText.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Divider(color = HighDensityAccentText.copy(alpha = 0.15f))

                    // Secondary metrics grid row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("ACCEPTED", fontSize = 10.sp, color = HighDensityAccentText.copy(alpha = 0.6f), fontWeight = FontWeight.Bold)
                            Text("${viewModel.ridesAcceptedCount} Rides", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = HighDensityAccentText)
                        }
                        Column {
                            Text("FILTER REJECTS", fontSize = 10.sp, color = HighDensityAccentText.copy(alpha = 0.6f), fontWeight = FontWeight.Bold)
                            Text("${viewModel.ridesRejectedCount} Rides", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = HighDensityAccentText)
                        }
                        Column {
                            Text("TIME ONLINE", fontSize = 10.sp, color = HighDensityAccentText.copy(alpha = 0.6f), fontWeight = FontWeight.Bold)
                            Text("%.1f Hrs".format(viewModel.hoursOnline), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = HighDensityAccentText)
                        }
                    }
                }
            }
        }

        // Live Simulated Scan Radar & Incoming Ride Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HighDensitySurfaceContainer, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val activeOffer = viewModel.activeOffer

                    if (activeOffer == null) {
                        // Scanner Radar View
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        // Simple animated pulse simulation using infinite transition
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                        val scale by infiniteTransition.animateFloat(
                            initialValue = 0.85f,
                            targetValue = 1.15f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ), label = "pulse"
                        )

                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .scale(scale)
                                .background(HighDensityPrimary.copy(alpha = 0.12f), CircleShape)
                                .border(1.5.dp, HighDensityPrimary.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Radar,
                                contentDescription = "Scanning",
                                tint = HighDensityPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Text(
                            text = if (viewModel.isAutoAcceptActive) "Automated Ride Scanner is Active..." else "Auto-Accept Paused. Toggle ON to Scan.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = HighDensitySecondaryText,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Listening for nearby incoming rides matching filters.",
                            fontSize = 11.sp,
                            color = HighDensitySecondaryText.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    } else {
                        // Displaying Active / Pending Incoming Ride Offer
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White, RoundedCornerShape(16.dp))
                                .border(1.5.dp, HighDensityPrimary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(HighDensityCard, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            activeOffer.passengerName.first().toString(),
                                            fontWeight = FontWeight.Bold,
                                            color = HighDensityAccentText
                                        )
                                    }
                                    Column {
                                        Text(activeOffer.passengerName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Star, contentDescription = "Star", tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("%.1f Rating".format(activeOffer.passengerRating), fontSize = 12.sp, color = HighDensitySecondaryText)
                                        }
                                    }
                                }
                                Text(
                                    text = "$%.2f".format(activeOffer.fareAmount),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HighDensityPrimary
                                )
                            }

                            Divider(color = HighDensityBg)

                            // Pickup & Dest Route Info
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.TripOrigin, contentDescription = "From", tint = Color(0xFF00C853), modifier = Modifier.size(16.dp))
                                    Text(activeOffer.pickupLocation, fontSize = 13.sp, color = HighDensityText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "To", tint = Color.Red, modifier = Modifier.size(16.dp))
                                    Text(activeOffer.destinationLocation, fontSize = 13.sp, color = HighDensityText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Pickup Dist:", fontSize = 11.sp, color = HighDensitySecondaryText)
                                    Text("%.1f km".format(activeOffer.pickupDistanceKm), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Ride Dist:", fontSize = 11.sp, color = HighDensitySecondaryText)
                                    Text("%.1f km".format(activeOffer.rideDistanceKm), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Est. Rate:", fontSize = 11.sp, color = HighDensitySecondaryText)
                                    Text("$%.2f/km".format(activeOffer.fareAmount / activeOffer.rideDistanceKm), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                                }
                            }

                            // Interactive Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.rejectOffer(activeOffer, "Manual Decline") },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("DECLINE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { viewModel.acceptOffer(activeOffer, "Manual Accept") },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = HighDensityPrimary),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("ACCEPT OFFER", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Preference Quick Summary
        item {
            Text(
                text = "ACTIVE FILTERS QUICK LOOK",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = HighDensitySecondaryText,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Min Fare Offer:", fontSize = 13.sp, color = HighDensitySecondaryText)
                        Text("$%.2f".format(viewModel.filters.minFare), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Max Pickup Radius:", fontSize = 13.sp, color = HighDensitySecondaryText)
                        Text("%.1f km".format(viewModel.filters.maxPickupDistance), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Min Price / Km:", fontSize = 13.sp, color = HighDensitySecondaryText)
                        Text("$%.2f/km".format(viewModel.filters.minRatePerKm), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Passenger Rating Limit:", fontSize = 13.sp, color = HighDensitySecondaryText)
                        Text("%.1f★ or above".format(viewModel.filters.minPassengerRating), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltersTabContent(viewModel: RideAccepterViewModel) {
    val filters = viewModel.filters
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Accepter Preference Settings",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = HighDensityText,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Min Fare Filter Slider
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Minimum Fare ($)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                        Text("$%.1f".format(filters.minFare), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                    }
                    Slider(
                        value = filters.minFare.toFloat(),
                        onValueChange = { filters.minFare = it.toDouble() },
                        valueRange = 5.0f..50.0f,
                        colors = SliderDefaults.colors(thumbColor = HighDensityPrimary, activeTrackColor = HighDensityPrimary)
                    )
                    Text("Auto-rejects any rides offering lower than this basic fare threshold.", fontSize = 11.sp, color = HighDensitySecondaryText)
                }
            }
        }

        // Max Pickup Distance Slider
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Maximum Pickup Distance", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                        Text("%.1f km".format(filters.maxPickupDistance), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                    }
                    Slider(
                        value = filters.maxPickupDistance.toFloat(),
                        onValueChange = { filters.maxPickupDistance = it.toDouble() },
                        valueRange = 1.0f..15.0f,
                        colors = SliderDefaults.colors(thumbColor = HighDensityPrimary, activeTrackColor = HighDensityPrimary)
                    )
                    Text("Auto-rejects rides if the passenger is located further than this limit.", fontSize = 11.sp, color = HighDensitySecondaryText)
                }
            }
        }

        // Rate per Km Slider
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Minimum Fare Rate per Km", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                        Text("$%.2f/km".format(filters.minRatePerKm), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                    }
                    Slider(
                        value = filters.minRatePerKm.toFloat(),
                        onValueChange = { filters.minRatePerKm = it.toDouble() },
                        valueRange = 1.0f..4.0f,
                        colors = SliderDefaults.colors(thumbColor = HighDensityPrimary, activeTrackColor = HighDensityPrimary)
                    )
                    Text("Ensures high fuel/time efficiency by rejecting low paying long-distance rides.", fontSize = 11.sp, color = HighDensitySecondaryText)
                }
            }
        }

        // Rating Limit Slider
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Passenger Rating Limit", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                        Text("%.1f★".format(filters.minPassengerRating), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HighDensityPrimary)
                    }
                    Slider(
                        value = filters.minPassengerRating.toFloat(),
                        onValueChange = { filters.minPassengerRating = it.toDouble() },
                        valueRange = 3.5f..4.9f,
                        colors = SliderDefaults.colors(thumbColor = HighDensityPrimary, activeTrackColor = HighDensityPrimary)
                    )
                    Text("Avoids passenger accounts with histories of low ratings for safety.", fontSize = 11.sp, color = HighDensitySecondaryText)
                }
            }
        }

        // Additional Toggles
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { filters.excludeHighways = !filters.excludeHighways }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Exclude Heavy Tolls / Highways", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = HighDensityText)
                            Text("Prefers inner city routes to conserve tolls", fontSize = 11.sp, color = HighDensitySecondaryText)
                        }
                        Switch(
                            checked = filters.excludeHighways,
                            onCheckedChange = { filters.excludeHighways = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = HighDensityPrimary)
                        )
                    }
                    Divider(color = HighDensityBg)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { filters.autoRejectNoTipPotential = !filters.autoRejectNoTipPotential }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart Tip Potential Predictor", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = HighDensityText)
                            Text("Prioritize accounts likely to add cash tips", fontSize = 11.sp, color = HighDensitySecondaryText)
                        }
                        Switch(
                            checked = filters.autoRejectNoTipPotential,
                            onCheckedChange = { filters.autoRejectNoTipPotential = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = HighDensityPrimary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryTabContent(viewModel: RideAccepterViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Processed Rides Log (${viewModel.rideHistory.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = HighDensityText
            )
            TextButton(
                onClick = { viewModel.clearHistory() },
                colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Clear Log", fontSize = 12.sp)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (viewModel.rideHistory.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No logged ride events yet.\nListening to scanner on Dashboard...",
                            color = HighDensitySecondaryText,
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(viewModel.rideHistory) { offer ->
                    HistoryItemRow(offer = offer)
                }
            }
        }
    }
}

@Composable
fun HistoryItemRow(offer: RideOffer) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = HighDensitySurfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(offer.passengerName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HighDensityText)
                    Text(offer.timestamp, fontSize = 11.sp, color = HighDensitySecondaryText)
                }
                
                // Status Badge
                val isAccepted = offer.status == RideStatus.ACCEPTED
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isAccepted) Color(0xFFE8F5E9) else Color(0xFFFFEBEE))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isAccepted) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = if (isAccepted) "Accepted" else "Rejected",
                        tint = if (isAccepted) Color(0xFF2E7D32) else Color(0xFFC62828),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isAccepted) "ACCEPTED" else "DECLINED",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isAccepted) Color(0xFF2E7D32) else Color(0xFFC62828)
                    )
                }
            }

            // Pickup / Dest line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).background(Color(0xFF00C853), CircleShape))
                        Text(offer.pickupLocation, fontSize = 12.sp, color = HighDensityText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).background(Color.Red, CircleShape))
                        Text(offer.destinationLocation, fontSize = 12.sp, color = HighDensityText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(
                    text = "$%.2f".format(offer.fareAmount),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = HighDensityPrimary,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }

            Divider(color = HighDensityBg)

            // Reason/Action explanation
            Text(
                text = offer.actionReason,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = HighDensitySecondaryText
            )
        }
    }
}

@Composable
fun BottomNavigationBar(
    currentTab: DashboardTab,
    onTabSelected: (DashboardTab) -> Unit
) {
    NavigationBar(
        containerColor = HighDensitySurfaceContainer,
        modifier = Modifier.height(72.dp)
    ) {
        NavigationBarItem(
            selected = currentTab == DashboardTab.DASHBOARD,
            onClick = { onTabSelected(DashboardTab.DASHBOARD) },
            icon = { Icon(Icons.Default.Radar, contentDescription = "Dashboard") },
            label = { Text("Scanner", fontSize = 11.sp, fontWeight = if (currentTab == DashboardTab.DASHBOARD) FontWeight.Bold else FontWeight.Medium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = HighDensityAccentText,
                selectedTextColor = HighDensityText,
                indicatorColor = HighDensityCard,
                unselectedIconColor = HighDensitySecondaryText,
                unselectedTextColor = HighDensitySecondaryText
            )
        )
        NavigationBarItem(
            selected = currentTab == DashboardTab.FILTERS,
            onClick = { onTabSelected(DashboardTab.FILTERS) },
            icon = { Icon(Icons.Default.Tune, contentDescription = "Filters") },
            label = { Text("Filters", fontSize = 11.sp, fontWeight = if (currentTab == DashboardTab.FILTERS) FontWeight.Bold else FontWeight.Medium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = HighDensityAccentText,
                selectedTextColor = HighDensityText,
                indicatorColor = HighDensityCard,
                unselectedIconColor = HighDensitySecondaryText,
                unselectedTextColor = HighDensitySecondaryText
            )
        )
        NavigationBarItem(
            selected = currentTab == DashboardTab.HISTORY,
            onClick = { onTabSelected(DashboardTab.HISTORY) },
            icon = { Icon(Icons.Default.History, contentDescription = "History") },
            label = { Text("History", fontSize = 11.sp, fontWeight = if (currentTab == DashboardTab.HISTORY) FontWeight.Bold else FontWeight.Medium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = HighDensityAccentText,
                selectedTextColor = HighDensityText,
                indicatorColor = HighDensityCard,
                unselectedIconColor = HighDensitySecondaryText,
                unselectedTextColor = HighDensitySecondaryText
            )
        )
    }
}
