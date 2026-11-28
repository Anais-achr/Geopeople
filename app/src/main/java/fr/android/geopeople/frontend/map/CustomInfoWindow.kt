package fr.android.geopeople.frontend.map

import android.widget.FrameLayout
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.infowindow.InfoWindow

class CustomInfoWindow(
    private val mapView: MapView,
    private val onViewCard: (String) -> Unit,
    private val state: CardMapState = CardMapState.ACQUIRABLE,
) : InfoWindow(FrameLayout(mapView.context), mapView) {

    override fun onOpen(item: Any?) {
        val marker = item as? Marker ?: return
        val container = mView as? ViewGroup ?: return
        container.removeAllViews()

        val composeView = ComposeView(container.context).apply {
            setViewTreeLifecycleOwner(mapView.findViewTreeLifecycleOwner())
            setViewTreeSavedStateRegistryOwner(mapView.findViewTreeSavedStateRegistryOwner())
            setContent {
                InfoWindowContent(
                    title = marker.title ?: "",
                    subtitle = marker.snippet ?: "",
                    state = state,
                    onClose = { close() },
                    onViewCard = {
                        onViewCard(marker.title ?: "")
                        close()
                    },
                )
            }
        }
        container.addView(composeView)
    }

    override fun onClose() {}
}

@Composable
private fun InfoWindowContent(
    title: String,
    subtitle: String,
    state: CardMapState,
    onClose: () -> Unit,
    onViewCard: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(220.dp)
            .background(Color(0xF0F8F9FA), RoundedCornerShape(12.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = Color(0xFF2C3E50),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Fermer",
                    tint = Color(0xFF95A5A6),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(text = subtitle, color = Color(0xFF7F8C8D), fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))

        if (state == CardMapState.CAPTURED) {
            //carte possedee : fiche biographique complete
            Button(
                onClick = onViewCard,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF80CBC4),
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Voir la fiche", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        } else {
            val hint = if (state == CardMapState.LOCKED) {
                "Réessaie plus tard"
            } else {
                "Approche-toi de ce lieu et réussis le mini-jeu pour capturer cette carte."
            }
            Text(
                text = hint,
                color = Color(0xFF7F8C8D),
                fontSize = 12.sp,
            )
        }
    }
}
