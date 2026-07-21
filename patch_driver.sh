sed -i -e '/fun DriverDashboardScreen(/,/^}/!b' \
       -e '/fun DriverDashboardScreen(/,$!b' \
       -e '/^}/!b' \
       app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt
