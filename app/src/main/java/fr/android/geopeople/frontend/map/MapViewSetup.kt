package fr.android.geopeople.frontend.map

import android.content.Context
import android.location.Location
import androidx.core.graphics.toColorInt
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.infowindow.InfoWindow
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import fr.android.geopeople.frontend.map.cards.RelationLabels

private const val MAP_DEFAULT_ZOOM = 15.0

fun createConfiguredMapView(context: Context): MapView {
    Configuration.getInstance().load(context, context.getSharedPreferences("osmdroid", 0))
    return MapView(context).apply {
        // MAPNIK = chargement bien plus rapide que les tuiles satellite USGS_SAT
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        controller.setZoom(MAP_DEFAULT_ZOOM)
        minZoomLevel = 4.0
        setScrollableAreaLimitDouble(BoundingBox(85.0, 180.0, -85.0, -180.0))

        val locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(context), this)
        locationOverlay.enableMyLocation()
        locationOverlay.enableFollowLocation()
        overlays.add(locationOverlay)
        overlays.add(
            0,
            MapEventsOverlay(
                object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(geoPoint: GeoPoint?): Boolean {
                        InfoWindow.closeAllInfoWindowsOn(this@apply)
                        return false
                    }

                    override fun longPressHelper(geoPoint: GeoPoint?): Boolean = false
                },
            ),
        )
    }
}

fun MapView.syncCardMarkers(
    markers: List<MapCardMarker>,
    onNavigateToCard: (String) -> Unit,
) {
    overlays.removeAll { it is Marker }
    markers.forEach { marker ->
        val card = marker.card
        val color = when (marker.state) {
            CardMapState.LOCKED -> "#CFD8DC".toColorInt()
            CardMapState.CAPTURED -> "#43A047".toColorInt() // vert : distinct de travail (orange)
            CardMapState.ACQUIRABLE -> markerColorForRelation(card.relationName)
        }
        val relationLabel = RelationLabels.format(card.relationName)
        val subtitle = when (marker.state) {
            CardMapState.LOCKED -> "Marqueur verouillé suite à un échec"
            CardMapState.CAPTURED -> "$relationLabel · acquise"
            CardMapState.ACQUIRABLE -> relationLabel
        }
        overlays.add(
            Marker(this).apply {
                position = GeoPoint(marker.displayLat, marker.displayLng)
                title = card.personName
                snippet = subtitle
                icon = createMarkerDrawable(
                    context,
                    color,
                    showCheck = marker.state == CardMapState.CAPTURED,
                )
                setAnchor(Marker.ANCHOR_CENTER, markerAnchorY())
                infoWindow = CustomInfoWindow(this@syncCardMarkers, onNavigateToCard, marker.state)
            }
        )
    }
    invalidate()
}

fun MapView.readPlayerLocation(): GeoPoint? =
    overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()?.myLocation

/** Centre la carte et affiche tout de suite le bonhomme jaune avec une position deja connue. */
fun MapView.applyKnownPlayerLocation(location: GeoPoint, zoom: Double = MAP_DEFAULT_ZOOM) {
    controller.setZoom(zoom)
    controller.setCenter(location)
    overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()?.let { overlay ->
        overlay.enableMyLocation()
        overlay.enableFollowLocation()
        val androidLocation = Location("cached").apply {
            latitude = location.latitude
            longitude = location.longitude
            accuracy = 10f
            time = System.currentTimeMillis()
        }
        overlay.onLocationChanged(androidLocation, null)
    }
    invalidate()
}
