package fr.android.geopeople.frontend.card

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.android.geopeople.backend.network.WikidataApi
import fr.android.geopeople.backend.network.WikidataPerson
import fr.android.geopeople.backend.network.Wikipedia

@Composable
fun CardDetailScreen(personName: String, onBack: () -> Unit = {}) {
    val context = LocalContext.current
    var summary by remember { mutableStateOf<Wikipedia?>(null) }
    var wikidata by remember { mutableStateOf<WikidataPerson?>(null) }
    var wikidataId by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(personName) {
        isLoading = true
        bitmap = null
        wikidata = null
        wikidataId = null
        val profile = PersonWikiLoader.loadProfile(personName)
        summary = profile?.summary
        wikidata = profile?.wikidata
        wikidataId = profile?.wikidataId
        bitmap = PersonWikiLoader.loadBitmap(personName)
        isLoading = false
    }

    fun openUrl(url: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    when {
        isLoading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF80CBC4))
            }
        }

        summary != null -> {
            val wiki = summary!!
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFAFAFA))
                    .verticalScroll(rememberScrollState())
            ) {
                // Hero image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = wiki.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFECEFF1))
                        )
                    }

                    // Dégradé
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.2f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )

                    // Bouton retour
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(50))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Color.White)
                    }

                    // Titre
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp)
                    ) {
                        Text(
                            text = wiki.title,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (wiki.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = wiki.description,
                                fontSize = 14.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Infos biographiques
                    wikidata?.let { wd ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Biographie",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF80CBC4),
                                letterSpacing = 1.sp
                            )
                            HorizontalDivider(color = Color(0xFFEEEEEE))
                            wd.birthDate?.let { InfoRow("Naissance", it) }
                            wd.birthPlace?.let { InfoRow("Lieu", it) }
                            wd.deathDate?.let { InfoRow("Décès", it) }
                            wd.occupation?.let { InfoRow("Profession", it) }
                        }
                    }

                    // Résumé
                    if (wiki.extract.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Résumé",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF80CBC4),
                                letterSpacing = 1.sp
                            )
                            HorizontalDivider(color = Color(0xFFEEEEEE))
                            Text(
                                text = wiki.extract,
                                fontSize = 15.sp,
                                lineHeight = 24.sp,
                                color = Color(0xFF424242)
                            )
                        }
                    }

                    // Boutons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        wiki.pageUrl?.let { url ->
                            OutlinedButton(
                                onClick = { openUrl(url) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFF80CBC4)
                                )
                            ) {
                                Text("Wikipédia", fontSize = 13.sp)
                            }
                        }
                        wikidataId?.let { id ->
                            OutlinedButton(
                                onClick = { openUrl(WikidataApi.wikidataPageUrl(id)) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFF80CBC4)
                                )
                            ) {
                                Text("Wikidata", fontSize = 13.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        else -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Impossible de charger les informations.", color = Color(0xFF757575))
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onBack) { Text("Retour", color = Color(0xFF80CBC4)) }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = Color(0xFF9E9E9E),
            modifier = Modifier.width(90.dp)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = Color(0xFF212121),
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}