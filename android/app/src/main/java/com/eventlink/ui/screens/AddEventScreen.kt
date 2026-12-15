package com.eventlink.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eventlink.model.Event
import com.eventlink.network.LocationSearchService
import com.eventlink.repository.EventLinkRepository
import com.eventlink.util.LocationFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AddEventScreen(
    onBackClick: () -> Unit,
    onEventAdded: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    // Focus & BringIntoView Requesters for Auto-Scroll
    val titleRequester = remember { BringIntoViewRequester() }
    val cityRequester = remember { BringIntoViewRequester() }
    val venueRequester = remember { BringIntoViewRequester() }
    val descRequester = remember { BringIntoViewRequester() }

    val cityFocusRequester = remember { FocusRequester() }
    val venueFocusRequester = remember { FocusRequester() }
    val descFocusRequester = remember { FocusRequester() }

    // DatePicker State
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    // City Places Search State
    var citySuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var isSearchingCity by remember { mutableStateOf(false) }
    var showCityDropdown by remember { mutableStateOf(false) }
    var citySearchJob by remember { mutableStateOf<Job?>(null) }

    // Venue Places Search State
    var venueSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var isSearchingVenue by remember { mutableStateOf(false) }
    var showVenueDropdown by remember { mutableStateOf(false) }
    var venueSearchJob by remember { mutableStateOf<Job?>(null) }

    // Popular Quick City Chips
    val quickCities = listOf(
        "Chennai, Tamil Nadu",
        "Bengaluru, Karnataka",
        "Hyderabad, Telangana",
        "Mumbai, Maharashtra",
        "Coimbatore, Tamil Nadu",
        "New Delhi, Delhi NCR"
    )

    // Material 3 Native Calendar Date Picker Dialog
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selectedMillis = datePickerState.selectedDateMillis
                    if (selectedMillis != null) {
                        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                        sdf.timeZone = TimeZone.getTimeZone("UTC")
                        date = sdf.format(Date(selectedMillis))
                    }
                    showDatePicker = false
                    // Auto-focus and scroll to City field
                    scope.launch {
                        delay(200)
                        cityFocusRequester.requestFocus()
                        cityRequester.bringIntoView()
                    }
                }) {
                    Text("OK", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Create Event Section", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- 1. EVENT TITLE ---
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Event Name * (e.g. Global Tech Summit 2026)") },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.Words
                ),
                keyboardActions = KeyboardActions(
                    onNext = { showDatePicker = true }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(titleRequester)
                    .onFocusChanged {
                        if (it.isFocused) {
                            scope.launch {
                                delay(150)
                                titleRequester.bringIntoView()
                            }
                        }
                    },
                singleLine = true
            )

            // --- 2. DATE FIELD WITH CALENDAR DIALOG TRIGGER ---
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Event Date *") },
                    placeholder = { Text("Tap calendar icon to select date") },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Select Date", tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    readOnly = true
                )
                // Clickable overlay over date field
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { showDatePicker = true }
                )
            }

            // --- 3. QUICK 1-TAP CITY CHIPS ---
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Quick Select City",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(quickCities) { cityItem ->
                        val cityName = cityItem.substringBefore(",")
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (location.startsWith(cityName)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                                .clickable {
                                    location = cityItem
                                    showCityDropdown = false
                                    scope.launch {
                                        delay(150)
                                        venueFocusRequester.requestFocus()
                                        venueRequester.bringIntoView()
                                    }
                                }
                        ) {
                            Text(
                                text = "📍 $cityName",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (location.startsWith(cityName)) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // --- 4. LIVE CITY / REGION AUTOCOMPLETE ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(cityRequester)
            ) {
                OutlinedTextField(
                    value = location,
                    onValueChange = { query ->
                        location = query
                        showCityDropdown = true
                        citySearchJob?.cancel()
                        if (query.trim().isNotEmpty()) {
                            citySuggestions = LocationSearchService.searchLocalPlaces(query)
                            if (citySuggestions.size < 4) {
                                citySearchJob = scope.launch {
                                    delay(200)
                                    isSearchingCity = true
                                    val results = LocationSearchService.searchPlaces(query)
                                    if (results.isNotEmpty()) {
                                        citySuggestions = results
                                    }
                                    isSearchingCity = false
                                }
                            } else {
                                isSearchingCity = false
                            }
                        } else {
                            citySuggestions = emptyList()
                            isSearchingCity = false
                        }
                    },
                    label = { Text("City / Region (e.g. Chennai, Tamil Nadu)") },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSearchingCity) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            if (location.isNotEmpty()) {
                                IconButton(onClick = { location = ""; citySuggestions = emptyList(); showCityDropdown = false }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Next,
                        capitalization = KeyboardCapitalization.Words
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            venueFocusRequester.requestFocus()
                            scope.launch {
                                delay(150)
                                venueRequester.bringIntoView()
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(cityFocusRequester)
                        .onFocusChanged {
                            if (it.isFocused) {
                                if (location.trim().isNotEmpty()) {
                                    citySuggestions = LocationSearchService.searchLocalPlaces(location)
                                    showCityDropdown = citySuggestions.isNotEmpty()
                                }
                                scope.launch {
                                    delay(150)
                                    cityRequester.bringIntoView()
                                }
                            } else {
                                showCityDropdown = false
                            }
                        },
                    singleLine = true
                )

                if (showCityDropdown && citySuggestions.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())
                        ) {
                            citySuggestions.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            location = item
                                            showCityDropdown = false
                                            scope.launch {
                                                delay(150)
                                                venueFocusRequester.requestFocus()
                                                venueRequester.bringIntoView()
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = item, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }

            // --- 5. LIVE VENUE / LANDMARK / COLLEGE AUTOCOMPLETE ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(venueRequester)
            ) {
                OutlinedTextField(
                    value = venue,
                    onValueChange = { query ->
                        venue = query
                        showVenueDropdown = true
                        venueSearchJob?.cancel()
                        if (query.trim().isNotEmpty()) {
                            venueSuggestions = LocationSearchService.searchLocalPlaces(query)
                            if (venueSuggestions.size < 4) {
                                venueSearchJob = scope.launch {
                                    delay(200)
                                    isSearchingVenue = true
                                    val results = LocationSearchService.searchPlaces(query)
                                    if (results.isNotEmpty()) {
                                        venueSuggestions = results
                                    }
                                    isSearchingVenue = false
                                }
                            } else {
                                isSearchingVenue = false
                            }
                        } else {
                            venueSuggestions = emptyList()
                            isSearchingVenue = false
                        }
                    },
                    label = { Text("Venue / Landmark (e.g. Kishkinta, Anna Univ, IIT)") },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    leadingIcon = { Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSearchingVenue) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            if (venue.isNotEmpty()) {
                                IconButton(onClick = { venue = ""; venueSuggestions = emptyList(); showVenueDropdown = false }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Next,
                        capitalization = KeyboardCapitalization.Words
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            descFocusRequester.requestFocus()
                            scope.launch {
                                delay(150)
                                descRequester.bringIntoView()
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(venueFocusRequester)
                        .onFocusChanged {
                            if (it.isFocused) {
                                if (venue.trim().isNotEmpty()) {
                                    venueSuggestions = LocationSearchService.searchLocalPlaces(venue)
                                    showVenueDropdown = venueSuggestions.isNotEmpty()
                                }
                                scope.launch {
                                    delay(150)
                                    venueRequester.bringIntoView()
                                }
                            } else {
                                showVenueDropdown = false
                            }
                        },
                    singleLine = true
                )

                if (showVenueDropdown && venueSuggestions.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())
                        ) {
                            venueSuggestions.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            venue = item
                                            showVenueDropdown = false
                                            // If city was empty, populate from venue's city
                                            if (location.isBlank()) {
                                                val parts = item.split(",")
                                                if (parts.size >= 2) {
                                                    location = parts.takeLast(2).joinToString(",").trim()
                                                }
                                            }
                                            scope.launch {
                                                delay(150)
                                                descFocusRequester.requestFocus()
                                                descRequester.bringIntoView()
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = item, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }

            // --- 6. EVENT OVERVIEW / NOTES ---
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Event Overview / Notes") },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    capitalization = KeyboardCapitalization.Sentences
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(descRequester)
                    .focusRequester(descFocusRequester)
                    .onFocusChanged {
                        if (it.isFocused) {
                            scope.launch {
                                delay(150)
                                descRequester.bringIntoView()
                            }
                        }
                    },
                minLines = 3
            )

            Spacer(modifier = Modifier.height(10.dp))

            // --- 7. SAVE BUTTON ---
            Button(
                onClick = {
                    if (title.isBlank()) {
                        Toast.makeText(context, "Please enter an event title.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val fullLocation = LocationFormatter.combineAndCleanLocation(venue, location)
                    val event = Event(
                        title = title.trim(),
                        date = date.trim().ifEmpty { "Today" },
                        location = fullLocation,
                        description = description.trim()
                    )
                    EventLinkRepository.addEvent(context, event)
                    Toast.makeText(context, "Event section created!", Toast.LENGTH_SHORT).show()
                    onEventAdded()
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
            ) {
                Text("Create Event Section", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            // Generous bottom spacer so keyboard never obscures fields while typing
            Spacer(modifier = Modifier.height(260.dp))
        }
    }
}
