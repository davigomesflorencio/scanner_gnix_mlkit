package com.davi.dev.scannermlkit.presentation.components.appBar

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import coil3.compose.AsyncImage
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.presentation.navigation.Routes
import com.davi.dev.scannermlkit.presentation.navigation.navigateToTopLevel
import com.davi.dev.scannermlkit.presentation.screens.viewModel.HomeViewModel

// Same colors as the app logo, top to bottom (coral, magenta, blue).
private val LogoGradient =
    Brush.verticalGradient(listOf(Color(0xFFF2626F), Color(0xFFAD3786), Color(0xFF1CA6DB)))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBar(
    backStack: NavBackStack<NavKey>,
    homeViewModel: HomeViewModel = viewModel(),
    avatarUrl: String? = null,
    isSignedIn: Boolean = false,
    isPremium: Boolean = false,
) {
    val searchQuery by homeViewModel.searchQuery.collectAsState()
    val isSearchActive by homeViewModel.isSearchActive.collectAsState()
    val pdfFiles by homeViewModel.filteredFiles.collectAsState()

    if (isSearchActive) {
        SearchBar(
            inputField = {
                SearchBarDefaults.InputField(
                    query = searchQuery,
                    onQueryChange = { homeViewModel.onSearchQueryChange(it) },
                    onSearch = { homeViewModel.onSearchActiveChange(false) },
                    expanded = isSearchActive,
                    onExpandedChange = { homeViewModel.onSearchActiveChange(it) },
                    placeholder = { Text(stringResource(R.string.search_files)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (searchQuery.isNotEmpty()) {
                                homeViewModel.onSearchQueryChange("")
                            } else {
                                homeViewModel.onSearchActiveChange(false)
                            }
                        }) {
                            Icon(painterResource(R.drawable.icon_close), contentDescription = null)
                        }
                    },
                )
            },
            expanded = isSearchActive,
            onExpandedChange = { homeViewModel.onSearchActiveChange(it) },
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 0.dp),
        ) {
            if (pdfFiles.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    textAlign = TextAlign.Center,
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(pdfFiles, key = { it.path }) { file ->
                        SearchResultItem(file) {
                            homeViewModel.clearFilters()
                            backStack.add(Routes.ViewDocument(file.path))
                        }
                    }
                }
            }
        }
    } else {
        TopAppBar(
            colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.primary,
            ),
            title = {
                if (searchQuery.isEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.scanner),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge.copy(brush = LogoGradient),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Card(
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
                        shape = RoundedCornerShape(30.dp),
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_search),
                                contentDescription = stringResource(R.string.search_doc),
                            )
                            Text(
                                text = searchQuery,
                                style =
                                MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(onClick = {
                                homeViewModel.clearFilters()
                            }) {
                                Icon(
                                    painterResource(R.drawable.icon_close),
                                    contentDescription = stringResource(R.string.close_icon),
                                )
                            }
                        }
                    }
                }
            },
            actions = {
                if (searchQuery.isEmpty() && backStack.last() == Routes.Home) {
                    IconButton(onClick = {
                        homeViewModel.onSearchActiveChange(true)
                    }) {
                        Icon(
                            painterResource(R.drawable.ic_search),
                            contentDescription = stringResource(R.string.search_doc),
                        )
                    }
                }
                if (searchQuery.isEmpty() && backStack.last() != Routes.Account) {
                    IconButton(onClick = dropUnlessResumed { backStack.navigateToTopLevel(Routes.Account) }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings),
                        )
                    }
                    IconButton(
                        onClick = dropUnlessResumed {
                            when {
                                isSignedIn -> backStack.navigateToTopLevel(Routes.Account)
                                backStack.last() != Routes.SignIn -> backStack.add(Routes.SignIn)
                            }
                        },
                    ) {
                        ProfileAvatar(avatarUrl, isPremium)
                    }
                }
            },
        )
    }
}

@Composable
private fun ProfileAvatar(
    avatarUrl: String?,
    isPremium: Boolean,
) {
    val description = stringResource(if (isPremium) R.string.profile_premium else R.string.profile)
    Box {
        if (avatarUrl != null) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = description,
                modifier = Modifier.size(28.dp).clip(CircleShape),
            )
        } else {
            Icon(
                Icons.Default.AccountCircle,
                contentDescription = description,
                modifier = Modifier.size(28.dp),
            )
        }
        if (isPremium) {
            // sits on the top corner of the picture, tilted like a worn crown
            Image(
                painter = painterResource(R.drawable.ic_crown),
                contentDescription = null,
                modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-8).dp)
                    .rotate(25f)
                    .size(18.dp),
            )
        }
    }
}
