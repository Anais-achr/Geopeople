package fr.android.geopeople.frontend.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.android.geopeople.frontend.map.cards.Collections
import fr.android.geopeople.frontend.map.cards.PersonalityCard
import fr.android.geopeople.frontend.map.cards.PersonalityInfo

@Composable
fun CollectionsView(
    cards: List<PersonalityCard>,
    onCardClick: (PersonalityCard) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(16.dp),
) {
    val collectionsWithCards = Collections.groupCardsByCollection(cards)
    val sortedNames = Collections.sortedCollectionNames(collectionsWithCards.keys)

    if (sortedNames.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Capture des cartes pour remplir tes collections.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        items(sortedNames, key = { it }) { name ->
            CollectionSection(
                title = name,
                cards = collectionsWithCards[name].orEmpty(),
                onCardClick = onCardClick,
            )
        }
    }
}

@Composable
fun CollectionSection(
    title: String,
    cards: List<PersonalityCard>,
    onCardClick: (PersonalityCard) -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "$title (${cards.size})",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            ),
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            items(cards, key = { it.id }) { card ->
                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .clickable { onCardClick(card) },
                ) {
                    card.Card(radius = 12.dp)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CollectionsPreview() {
    val mockCards = listOf(
        PersonalityCard(1, PersonalityInfo(1, "Albert Einstein", "Physicien"), 1.5, "Légende", 0.0, 0.0, "Ulm"),
        PersonalityCard(4, PersonalityInfo(4, "Bill Gates", "Entrepreneur"), 2.5, "Business", 0.0, 0.0, "Seattle"),
        PersonalityCard(
            2,
            PersonalityInfo(2, "Victor Hugo", "Écrivain", "Victor", "Hugo"),
            4.0,
            "Naissance",
            0.0,
            0.0,
            "Besançon",
            dateNaissance = "1802-02-26",
        ),
    )
    CollectionsView(cards = mockCards)
}
