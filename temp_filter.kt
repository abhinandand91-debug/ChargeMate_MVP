@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EVFilterControlPanel(
    showOnlyCompatible: Boolean,
    carryingOwnCharger: Boolean,
    selectedProfile: EVProfile?,
    profiles: List<EVProfile>,
    onToggleCompatible: (Boolean) -> Unit,
    onToggleCarryingOwnCharger: (Boolean) -> Unit,
    onSelectProfile: (EVProfile?) -> Unit,
    onManageProfiles: () -> Unit
) {
    var dropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Vehicle Selection
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Vehicle Profile", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
            Box {
                OutlinedButton(
                    onClick = { dropdownExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF0F2650))
                ) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedProfile != null) "${selectedProfile.brand} ${selectedProfile.model}" else "No EV Selected",
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    if (profiles.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No EV profiles saved") },
                            onClick = {
                                dropdownExpanded = false
                                onManageProfiles()
                            }
                        )
                    } else {
                        profiles.forEach { profile ->
                            DropdownMenuItem(
                                text = { Text("${profile.brand} ${profile.model} (${profile.variant})") },
                                onClick = {
                                    onSelectProfile(profile)
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Settings, contentDescription = "Manage", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Manage EV Profiles")
                            }
                        },
                        onClick = {
                            dropdownExpanded = false
                            onManageProfiles()
                        }
                    )
                }
            }
        }

        // Filters
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Station Requirements", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
            
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().clickable { onToggleCompatible(!showOnlyCompatible) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.size(40.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.EvStation, contentDescription = null, tint = Color(0xFF0F2650))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Show Compatible Only", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                            Text("Matches your EV's plug type", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                        }
                    }
                    Switch(
                        checked = showOnlyCompatible,
                        onCheckedChange = onToggleCompatible,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1955A5), checkedTrackColor = Color(0xFF1955A5).copy(alpha = 0.5f))
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().clickable { onToggleCarryingOwnCharger(!carryingOwnCharger) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.size(40.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Power, contentDescription = null, tint = Color(0xFF0F2650))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Carrying portable charger", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                            Text("Includes wall sockets (BYOC)", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                        }
                    }
                    Switch(
                        checked = carryingOwnCharger,
                        onCheckedChange = onToggleCarryingOwnCharger,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1955A5), checkedTrackColor = Color(0xFF1955A5).copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}
