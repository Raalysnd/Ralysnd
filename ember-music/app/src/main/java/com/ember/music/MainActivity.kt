package com.ember.music

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

val Bg = Color(0xFF050202)
val Surface1 = Color(0xFF170C08)
val Surface2 = Color(0xFF221109)
val Ember = Color(0xFFFF6A00)
val Ember2 = Color(0xFFFF9A3D)
val EmberDeep = Color(0xFFCC4400)
val Muted = Color(0xFFC4AEA4)
val Line = Color(0xFF3A1D10)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Ember, background = Bg, surface = Surface1,
                onBackground = Color.White, onSurface = Color.White)) {
                EmberApp()
            }
        }
    }
}

enum class Tab { Home, Explore, Library, Profile }

@Composable
fun EmberApp() {
    val ctx = LocalContext.current
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var granted by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(Tab.Home) }
    var chip by remember { mutableStateOf("For You") }
    var query by remember { mutableStateOf("") }
    var showNow by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showEq by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Pair<String, List<Song>>?>(null) }
    var favorites by remember { mutableStateOf(Prefs.favorites(ctx)) }
    var playlists by remember { mutableStateOf(Prefs.playlists(ctx)) }

    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()) { res ->
        granted = res[perm] == true
        if (granted) songs = loadSongs(ctx)
    }
    LaunchedEffect(Unit) {
        granted = ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED
        if (granted) songs = loadSongs(ctx)
        else launcher.launch(arrayOf(perm, Manifest.permission.POST_NOTIFICATIONS))
    }
    LaunchedEffect(AppPlayer.isPlaying) {
        while (true) { AppPlayer.refreshPosition(); delay(500) }
    }

    fun play(list: List<Song>, song: Song) {
        ContextCompat.startForegroundService(ctx, Intent(ctx, PlaybackService::class.java))
        AppPlayer.playQueue(ctx, list, list.indexOf(song).coerceAtLeast(0))
    }
    fun toggleFav(s: Song) {
        val f = favorites.toMutableSet()
        if (!f.remove(s.id)) f.add(s.id)
        favorites = f; Prefs.saveFavorites(ctx, f)
    }

    Box(Modifier.fillMaxSize().background(Bg)) {
        EmberBackground()
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                AnimatedContent(tab, transitionSpec = {
                    (fadeIn(tween(350)) + slideInHorizontally(tween(350)) { it / 6 })
                        .togetherWith(fadeOut(tween(250)))
                }, label = "tab") { t ->
                    when (t) {
                        Tab.Home -> HomeScreen(songs, granted, chip, { chip = it }, query, { query = it },
                            favorites, ::toggleFav, ::play,
                            onAlbum = { name, list -> detail = name to list },
                            onEq = { showEq = true },
                            onRequestPerm = { launcher.launch(arrayOf(perm, Manifest.permission.POST_NOTIFICATIONS)) },
                            onSeeAll = { tab = Tab.Library })
                        Tab.Explore -> ExploreScreen(songs, ::play) { n, l -> detail = n to l }
                        Tab.Library -> LibraryScreen(songs, favorites, playlists, ::toggleFav, ::play,
                            onDetail = { n, l -> detail = n to l },
                            onPlaylistsChange = { playlists = it; Prefs.savePlaylists(ctx, it) })
                        Tab.Profile -> ProfileScreen(songs, favorites, playlists) { showEq = true }
                    }
                }
            }
            AnimatedVisibility(AppPlayer.current != null,
                enter = slideInVertically(tween(450, easing = FastOutSlowInEasing)) { it } + fadeIn(),
                exit = slideOutVertically(tween(300)) { it } + fadeOut()) {
                MiniPlayer(favorites, ::toggleFav,
                    onOpen = { showNow = true }, onQueue = { showQueue = true })
            }
            BottomNav(tab) { tab = it }
        }

        AnimatedVisibility(detail != null,
            enter = slideInHorizontally(tween(400, easing = FastOutSlowInEasing)) { it } + fadeIn(),
            exit = slideOutHorizontally(tween(300)) { it } + fadeOut()) {
            detail?.let { (name, list) ->
                DetailScreen(name, list, favorites, ::toggleFav, ::play) { detail = null }
            }
        }
        AnimatedVisibility(showNow,
            enter = slideInVertically(tween(500, easing = FastOutSlowInEasing)) { it } + fadeIn(),
            exit = slideOutVertically(tween(350)) { it } + fadeOut()) {
            NowPlaying(favorites, ::toggleFav, onClose = { showNow = false },
                onQueue = { showQueue = true }, onEq = { showEq = true })
        }
        if (showQueue) QueueSheet { showQueue = false }
        if (showEq) EqSheet { showEq = false }
    }
}

@Composable
fun EmberBackground() {
    val t by rememberInfiniteTransition(label = "embers")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing),
            RepeatMode.Restart), label = "t")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF140604), Bg, Color(0xFF0D0302))))
        drawCircle(Brush.radialGradient(listOf(Ember.copy(alpha = .38f), Color.Transparent)),
            radius = size.width * .85f, center = Offset(size.width / 2, -size.height * .05f))
        drawCircle(Brush.radialGradient(listOf(EmberDeep.copy(alpha = .22f), Color.Transparent)),
            radius = size.width * .7f, center = Offset(size.width * .9f, size.height * .75f))
        val rnd = Random(42)
        repeat(70) {
            val x = rnd.nextFloat() * size.width
            val baseY = rnd.nextFloat() * size.height
            val y = (baseY - t * size.height * .25f).mod(size.height)
            val r = 1f + rnd.nextFloat() * 2.6f
            val a = .15f + .55f * (0.5f + 0.5f * sin((t * 6.28f + it).toDouble()).toFloat())
            drawCircle(Ember2.copy(alpha = a), r, Offset(x, y))
        }
    }
}

@Composable
fun Pressable(modifier: Modifier = Modifier, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .94f else 1f,
        spring(dampingRatio = .55f, stiffness = 500f), label = "press")
    Box(modifier.scale(scale).clickable(src, null, onClick = onClick), content = content)
}

@Composable
fun Art(song: Song?, modifier: Modifier = Modifier, corner: Int = 14) {
    Box(modifier.clip(RoundedCornerShape(corner.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF3D1404), Color(0xFF120503)))),
        contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.LocalFireDepartment, null, tint = Ember.copy(alpha = .8f),
            modifier = Modifier.size(28.dp))
        if (song != null) AsyncImage(song.artUri, null, Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop)
    }
}

@Composable
fun EqBars(active: Boolean) {
    val trans = rememberInfiniteTransition(label = "eq")
    Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom, modifier = Modifier.height(16.dp)) {
        listOf(700, 500, 850).forEachIndexed { i, dur ->
            val h by trans.animateFloat(.25f, 1f,
                infiniteRepeatable(tween(dur, easing = FastOutSlowInEasing),
                    RepeatMode.Reverse, StartOffset(i * 130)), label = "bar$i")
            Box(Modifier.width(3.5.dp).height((16 * if (active) h else .3f).dp)
                .clip(RoundedCornerShape(2.dp)).background(Ember))
        }
    }
}

@Composable
fun HomeScreen(
    songs: List<Song>, granted: Boolean, chip: String, onChip: (String) -> Unit,
    query: String, onQuery: (String) -> Unit, favorites: Set<Long>,
    onFav: (Song) -> Unit, onPlay: (List<Song>, Song) -> Unit,
    onAlbum: (String, List<Song>) -> Unit, onEq: () -> Unit,
    onRequestPerm: () -> Unit, onSeeAll: () -> Unit
) {
    val albums = remember(songs) {
        songs.groupBy { it.album }.entries.sortedByDescending { it.value.size }
    }
    val filtered = remember(songs, chip, query) {
        val base = when (chip) {
            "New Releases" -> songs.sortedByDescending { it.dateAdded }
            "Moods" -> songs.shuffled(Random(7))
            "Live" -> songs.sortedByDescending { it.duration }
            else -> songs
        }
        if (query.isBlank()) base else base.filter {
            it.title.contains(query, true) || it.artist.contains(query, true) ||
            it.album.contains(query, true)
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 18.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocalFireDepartment, null, tint = Ember,
                    modifier = Modifier.size(38.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ember", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Box(Modifier.padding(start = 3.dp, bottom = 18.dp).size(7.dp)
                    .clip(CircleShape).background(Ember))
                Spacer(Modifier.weight(1f))
                Box {
                    Icon(Icons.Outlined.Notifications, null, tint = Color.White,
                        modifier = Modifier.size(27.dp))
                    Box(Modifier.align(Alignment.TopEnd).size(9.dp).clip(CircleShape)
                        .background(Ember).border(1.5.dp, Bg, CircleShape))
                }
                Spacer(Modifier.width(16.dp))
                Box(Modifier.size(44.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Ember2, EmberDeep)))
                    .border(1.5.dp, Ember.copy(alpha = .7f), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Person, null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(query, onQuery, Modifier.weight(1f),
                    placeholder = { Text("Search songs, artists, albums...", color = Muted, fontSize = 15.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = Muted) },
                    singleLine = true, shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Ember.copy(alpha = .6f),
                        unfocusedBorderColor = Line,
                        focusedContainerColor = Surface1.copy(alpha = .85f),
                        unfocusedContainerColor = Surface1.copy(alpha = .85f),
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        cursorColor = Ember))
                Spacer(Modifier.width(12.dp))
                Pressable(Modifier.size(54.dp).shadow(14.dp, CircleShape, ambientColor = Ember, spotColor = Ember)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Ember2, EmberDeep))),
                    onClick = onEq) {
                    Icon(Icons.Filled.Tune, null, tint = Color.White,
                        modifier = Modifier.align(Alignment.Center).size(26.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(listOf("For You", "New Releases", "Playlists", "Moods", "Live")) { c ->
                    val sel = c == chip
                    val bg by animateColorAsState(if (sel) Ember else Surface1, tween(300), label = "chip")
                    Pressable(Modifier.clip(RoundedCornerShape(26.dp)).background(
                        if (sel) Brush.linearGradient(listOf(Ember2, EmberDeep))
                        else Brush.linearGradient(listOf(bg, bg)))
                        .border(1.dp, if (sel) Color.Transparent else Line, RoundedCornerShape(26.dp))
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                        onClick = { onChip(c) }) {
                        Text(c, color = Color.White, fontSize = 16.sp,
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Featured Albums", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.weight(1f))
                Pressable(onClick = onSeeAll) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("See All", color = Ember2, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Icon(Icons.Filled.ChevronRight, null, tint = Ember2, modifier = Modifier.size(19.dp))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        item {
            if (albums.isEmpty()) EmptyState(granted, onRequestPerm)
            else FeaturedCarousel(albums.take(6), onAlbum, onPlay)
        }
        item {
            Spacer(Modifier.height(24.dp))
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Top Tracks", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.weight(1f))
                Pressable(onClick = onSeeAll) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("View All", color = Muted, fontSize = 15.sp)
                        Icon(Icons.Filled.ChevronRight, null, tint = Muted, modifier = Modifier.size(19.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        items(filtered.take(30), key = { it.id }) { song ->
            SongRow(song, song.id in favorites, { onFav(song) }) { onPlay(filtered, song) }
        }
        if (filtered.isEmpty() && songs.isNotEmpty()) item {
            Text("No songs found", color = Muted,
                modifier = Modifier.padding(24.dp))
        }
    }
}

@Composable
fun FeaturedCarousel(
    albums: List<Map.Entry<String, List<Song>>>,
    onAlbum: (String, List<Song>) -> Unit,
    onPlay: (List<Song>, Song) -> Unit
) {
    val pager = rememberPagerState(pageCount = { albums.size })
    Column {
        HorizontalPager(pager, contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 14.dp, modifier = Modifier.fillMaxWidth()) { page ->
            val (name, list) = albums[page]
            val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
            val scale = 1f - kotlin.math.abs(offset).coerceAtMost(1f) * .04f
            Box(Modifier.fillMaxWidth().height(300.dp).scale(scale)
                .shadow(20.dp, RoundedCornerShape(24.dp), ambientColor = EmberDeep, spotColor = EmberDeep)
                .clip(RoundedCornerShape(24.dp)).background(Surface2)
                .border(1.dp, Line, RoundedCornerShape(24.dp))
                .clickable { onAlbum(name, list) }) {
                Art(list.firstOrNull(), Modifier.fillMaxSize(), 24)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = .25f),
                        Color.Black.copy(alpha = .88f)))))
                if (page == 0) Row(Modifier.padding(16.dp).clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = .55f))
                    .border(1.dp, Ember.copy(alpha = .6f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocalFireDepartment, null, tint = Ember2,
                        modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("TRENDING #1", color = Ember2, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp)
                    .padding(end = 76.dp)) {
                    Text(name, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(list.firstOrNull()?.artist ?: "", color = Color(0xFFE8D8CF), fontSize = 17.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${list.size} Songs • ${list.sumOf { it.duration } / 60000} Min",
                        color = Muted, fontSize = 14.sp)
                }
                Pressable(Modifier.align(Alignment.BottomEnd).padding(18.dp).size(62.dp)
                    .shadow(18.dp, CircleShape, ambientColor = Ember, spotColor = Ember)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Ember2, EmberDeep))),
                    onClick = { list.firstOrNull()?.let { onPlay(list, it) } }) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White,
                        modifier = Modifier.align(Alignment.Center).size(34.dp))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(albums.size) { i ->
                val sel = pager.currentPage == i
                val w by animateDpAsState(if (sel) 26.dp else 7.dp, tween(300), label = "dot")
                Box(Modifier.padding(horizontal = 3.dp).width(w).height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (sel) Ember else Color(0xFF5A4034)))
            }
        }
    }
}

@Composable
fun SongRow(song: Song, fav: Boolean, onFav: () -> Unit, onClick: () -> Unit) {
    val playing = AppPlayer.current?.id == song.id
    val bg by animateColorAsState(
        if (playing) Color(0xFF2A1206) else Color.Transparent, tween(350), label = "row")
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp)
        .clip(RoundedCornerShape(18.dp)).background(bg)
        .then(if (playing) Modifier.border(1.dp, Ember.copy(alpha = .65f), RoundedCornerShape(18.dp))
              else Modifier)
        .clickable { onClick() }.padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Art(song, Modifier.size(58.dp), 13)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(song.title, color = Color.White, fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                if (playing) { Spacer(Modifier.width(10.dp)); EqBars(AppPlayer.isPlaying) }
            }
            Text(song.artist, color = Muted, fontSize = 14.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        Text(fmt(song.duration), color = Muted, fontSize = 14.sp)
        Spacer(Modifier.width(12.dp))
        Pressable(onClick = onFav) {
            val s by animateFloatAsState(if (fav) 1.15f else 1f, spring(.45f, 600f), label = "heart")
            Icon(if (fav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, null,
                tint = if (fav) Ember else Muted, modifier = Modifier.size(24.dp).scale(s))
        }
        if (!playing) {
            Spacer(Modifier.width(6.dp))
            val ctx = LocalContext.current
            var menu by remember { mutableStateOf(false) }
            Box {
                Pressable(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, null, tint = Muted, modifier = Modifier.size(22.dp))
                }
                DropdownMenu(menu, { menu = false },
                    containerColor = Surface1) {
                    val pls = remember(menu) { Prefs.playlists(ctx) }
                    if (pls.isEmpty()) DropdownMenuItem(
                        text = { Text("Create a playlist in Library first", color = Muted) },
                        onClick = { menu = false })
                    pls.keys.forEach { name ->
                        DropdownMenuItem(
                            text = { Text("Add to $name", color = Color.White) },
                            onClick = {
                                val m = Prefs.playlists(ctx)
                                if (song.id !in (m[name] ?: mutableListOf()))
                                    m[name]?.add(song.id)
                                Prefs.savePlaylists(ctx, m); menu = false
                            })
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(granted: Boolean, onRequest: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        .clip(RoundedCornerShape(24.dp)).background(Surface1.copy(alpha = .8f))
        .border(1.dp, Line, RoundedCornerShape(24.dp)).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.LibraryMusic, null, tint = Ember, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(12.dp))
        Text(if (granted) "No music on this device yet" else "Allow access to your music",
            color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(if (granted) "Add songs to your phone and they will appear here."
            else "Ember plays the songs already on your phone.",
            color = Muted, fontSize = 14.sp)
        if (!granted) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRequest, colors = ButtonDefaults.buttonColors(containerColor = Ember),
                shape = RoundedCornerShape(24.dp)) { Text("Allow access", color = Color.White) }
        }
    }
}

@Composable
fun MiniPlayer(favorites: Set<Long>, onFav: (Song) -> Unit, onOpen: () -> Unit, onQueue: () -> Unit) {
    val song = AppPlayer.current ?: return
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp)
        .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = EmberDeep, spotColor = EmberDeep)
        .clip(RoundedCornerShape(22.dp)).background(Color(0xFF1C0D07).copy(alpha = .97f))
        .border(1.dp, Line, RoundedCornerShape(22.dp))
        .clickable { onOpen() }.padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Crossfade(song.id, tween(400), label = "miniart") { Art(song, Modifier.size(52.dp), 12) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(song.title, color = Color.White, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = Muted, fontSize = 13.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            Pressable(onClick = { onFav(song) }) {
                Icon(if (song.id in favorites) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    null, tint = if (song.id in favorites) Ember else Muted,
                    modifier = Modifier.size(23.dp))
            }
            Spacer(Modifier.width(10.dp))
            Pressable(onClick = { AppPlayer.prev() }) {
                Icon(Icons.Filled.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(8.dp))
            Pressable(Modifier.size(54.dp)
                .shadow(14.dp, CircleShape, ambientColor = Ember, spotColor = Ember)
                .clip(CircleShape).background(Brush.linearGradient(listOf(Ember2, EmberDeep))),
                onClick = { AppPlayer.toggle() }) {
                AnimatedContent(AppPlayer.isPlaying, label = "playpause") { playing ->
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, null,
                        tint = Color.White, modifier = Modifier.align(Alignment.Center).size(30.dp))
                }
            }
            Spacer(Modifier.width(8.dp))
            Pressable(onClick = { AppPlayer.next() }) {
                Icon(Icons.Filled.SkipNext, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(8.dp))
            Pressable(onClick = { AppPlayer.toggleShuffle() }) {
                Icon(Icons.Filled.Shuffle, null,
                    tint = if (AppPlayer.shuffle) Ember else Muted, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(8.dp))
            Pressable(onClick = onQueue) {
                Icon(Icons.AutoMirrored.Filled.QueueMusic, null, tint = Muted,
                    modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        val frac = if (AppPlayer.duration > 0)
            (AppPlayer.position.toFloat() / AppPlayer.duration).coerceIn(0f, 1f) else 0f
        val animFrac by animateFloatAsState(frac, tween(450, easing = LinearEasing), label = "prog")
        BoxWithConstraints(Modifier.fillMaxWidth().height(14.dp)
            .pointerInput(AppPlayer.duration) {
                detectTapGestures { off ->
                    if (AppPlayer.duration > 0)
                        AppPlayer.seekTo((off.x / size.width * AppPlayer.duration).toLong())
                }
            }) {
            Box(Modifier.fillMaxWidth().height(4.dp).align(Alignment.Center)
                .clip(RoundedCornerShape(2.dp)).background(Color(0xFF4A2A1A)))
            Box(Modifier.fillMaxWidth(animFrac).height(4.dp).align(Alignment.CenterStart)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.horizontalGradient(listOf(EmberDeep, Ember2))))
            Box(Modifier.offset(x = (maxWidth * animFrac) - 7.dp).align(Alignment.CenterStart)
                .size(14.dp).clip(CircleShape).background(Ember2)
                .border(2.dp, EmberDeep, CircleShape))
        }
        Row(Modifier.fillMaxWidth()) {
            Text(fmt(AppPlayer.position), color = Ember2, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(fmt(AppPlayer.duration), color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun BottomNav(tab: Tab, onTab: (Tab) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Color(0xFF0A0403).copy(alpha = .96f))
        .padding(top = 8.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically) {
        NavItem(Icons.Filled.Home, "Home", tab == Tab.Home) { onTab(Tab.Home) }
        NavItem(Icons.Filled.Explore, "Explore", tab == Tab.Explore) { onTab(Tab.Explore) }
        Pressable(Modifier.size(58.dp)
            .shadow(16.dp, CircleShape, ambientColor = Ember, spotColor = Ember)
            .clip(CircleShape).background(Color(0xFF1C0D07))
            .border(1.5.dp, Ember, CircleShape),
            onClick = { onTab(Tab.Home) }) {
            Icon(Icons.Filled.MusicNote, null, tint = Ember,
                modifier = Modifier.align(Alignment.Center).size(28.dp))
        }
        NavItem(Icons.Filled.LibraryMusic, "Library", tab == Tab.Library) { onTab(Tab.Library) }
        NavItem(Icons.Outlined.Person, "Profile", tab == Tab.Profile) { onTab(Tab.Profile) }
    }
}

@Composable
fun RowScope.NavItem(icon: ImageVector, label: String, sel: Boolean, onClick: () -> Unit) {
    val color by animateColorAsState(if (sel) Ember else Muted, tween(300), label = "nav")
    val scale by animateFloatAsState(if (sel) 1.12f else 1f, spring(.5f, 500f), label = "navs")
    Column(Modifier.weight(1f).clickable(
        remember { MutableInteractionSource() }, null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = color, modifier = Modifier.size(26.dp).scale(scale))
        Text(label, color = color, fontSize = 12.sp,
            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
        AnimatedVisibility(sel, enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()) {
            Box(Modifier.padding(top = 3.dp).width(22.dp).height(3.dp)
                .clip(RoundedCornerShape(2.dp)).background(Ember))
        }
    }
}

@Composable
fun ScreenTitle(title: String, sub: String) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocalFireDepartment, null, tint = Ember, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        Text(sub, color = Muted, fontSize = 14.sp, modifier = Modifier.padding(start = 36.dp))
    }
}

@Composable
fun ExploreScreen(songs: List<Song>, onPlay: (List<Song>, Song) -> Unit,
                  onDetail: (String, List<Song>) -> Unit) {
    val albums = remember(songs) { songs.groupBy { it.album }.entries.toList() }
    val artists = remember(songs) { songs.groupBy { it.artist }.entries.sortedByDescending { it.value.size } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 20.dp)) {
        item { ScreenTitle("Explore", "${songs.size} songs on your device") }
        item {
            Pressable(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(120.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(EmberDeep, Color(0xFF2A0E02))))
                .border(1.dp, Ember.copy(alpha = .5f), RoundedCornerShape(24.dp))
                .padding(20.dp),
                onClick = { songs.shuffled().firstOrNull()?.let { onPlay(songs.shuffled(), it) } }) {
                Column(Modifier.align(Alignment.CenterStart)) {
                    Text("Shuffle All", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Every song, random order", color = Color(0xFFFFD9BE), fontSize = 14.sp)
                }
                Icon(Icons.Filled.Shuffle, null, tint = Color.White,
                    modifier = Modifier.align(Alignment.CenterEnd).size(40.dp))
            }
            Spacer(Modifier.height(22.dp))
            Text("Albums", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(12.dp))
        }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(albums) { (name, list) ->
                    Column(Modifier.width(150.dp).clickable { onDetail(name, list) }) {
                        Art(list.firstOrNull(), Modifier.size(150.dp), 18)
                        Spacer(Modifier.height(8.dp))
                        Text(name, color = Color.White, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${list.size} songs", color = Muted, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Text("Artists", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(8.dp))
        }
        items(artists) { (name, list) ->
            Row(Modifier.fillMaxWidth().clickable { onDetail(name, list) }
                .padding(horizontal = 20.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(54.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Ember2, EmberDeep))),
                    contentAlignment = Alignment.Center) {
                    Text(name.take(1).uppercase(), color = Color.White,
                        fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${list.size} songs", color = Muted, fontSize = 13.sp)
                }
                Icon(Icons.Filled.ChevronRight, null, tint = Muted)
            }
        }
    }
}

@Composable
fun LibraryScreen(
    songs: List<Song>, favorites: Set<Long>,
    playlists: Map<String, MutableList<Long>>,
    onFav: (Song) -> Unit, onPlay: (List<Song>, Song) -> Unit,
    onDetail: (String, List<Song>) -> Unit,
    onPlaylistsChange: (MutableMap<String, MutableList<Long>>) -> Unit
) {
    var section by remember { mutableStateOf("Songs") }
    var newPlaylist by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    val recent = remember(songs) {
        val ids = Prefs.recent(ctx); ids.mapNotNull { id -> songs.find { it.id == id } }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Library", "${songs.size} songs • ${favorites.size} favorites")
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(listOf("Songs", "Favorites", "Playlists", "Albums", "Artists", "Recent")) { s ->
                val sel = s == section
                Pressable(Modifier.clip(RoundedCornerShape(24.dp))
                    .background(if (sel) Brush.linearGradient(listOf(Ember2, EmberDeep))
                        else Brush.linearGradient(listOf(Surface1, Surface1)))
                    .border(1.dp, if (sel) Color.Transparent else Line, RoundedCornerShape(24.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                    onClick = { section = s }) {
                    Text(s, color = Color.White, fontSize = 15.sp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        AnimatedContent(section, transitionSpec = {
            fadeIn(tween(300)) togetherWith fadeOut(tween(200))
        }, label = "lib") { sec ->
            when (sec) {
                "Playlists" -> LazyColumn(Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 20.dp)) {
                    item {
                        Pressable(Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(18.dp)).background(Surface1)
                            .border(1.dp, Ember.copy(alpha = .5f), RoundedCornerShape(18.dp))
                            .padding(16.dp), onClick = { newPlaylist = true }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Add, null, tint = Ember)
                                Spacer(Modifier.width(10.dp))
                                Text("New Playlist", color = Color.White, fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    items(playlists.entries.toList()) { (name, ids) ->
                        val list = ids.mapNotNull { id -> songs.find { it.id == id } }
                        Row(Modifier.fillMaxWidth().clickable { onDetail(name, list) }
                            .padding(horizontal = 20.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Art(list.firstOrNull(), Modifier.size(56.dp), 13)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(name, color = Color.White, fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold)
                                Text("${list.size} songs", color = Muted, fontSize = 13.sp)
                            }
                            Pressable(onClick = {
                                val m = playlists.toMutableMap(); m.remove(name)
                                onPlaylistsChange(m)
                            }) {
                                Icon(Icons.Outlined.Delete, null, tint = Muted)
                            }
                        }
                    }
                }
                "Albums", "Artists" -> {
                    val groups = if (sec == "Albums") songs.groupBy { it.album }
                        else songs.groupBy { it.artist }
                    LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        items(groups.entries.toList()) { (name, list) ->
                            Column(Modifier.clickable { onDetail(name, list) }) {
                                Art(list.firstOrNull(), Modifier.fillMaxWidth().aspectRatio(1f), 18)
                                Spacer(Modifier.height(8.dp))
                                Text(name, color = Color.White, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${list.size} songs", color = Muted, fontSize = 13.sp)
                            }
                        }
                    }
                }
                else -> {
                    val list = when (sec) {
                        "Favorites" -> songs.filter { it.id in favorites }
                        "Recent" -> recent
                        else -> songs
                    }
                    if (list.isEmpty()) Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Text("Nothing here yet", color = Muted)
                    } else LazyColumn(Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 20.dp)) {
                        items(list, key = { it.id }) { song ->
                            SongRow(song, song.id in favorites, { onFav(song) }) { onPlay(list, song) }
                        }
                    }
                }
            }
        }
    }
    if (newPlaylist) AlertDialog(
        onDismissRequest = { newPlaylist = false },
        containerColor = Surface1,
        title = { Text("New Playlist", color = Color.White) },
        text = {
            OutlinedTextField(playlistName, { playlistName = it },
                placeholder = { Text("Playlist name", color = Muted) }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Ember, unfocusedBorderColor = Line,
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White))
        },
        confirmButton = {
            TextButton(onClick = {
                if (playlistName.isNotBlank()) {
                    val m = playlists.toMutableMap()
                    m[playlistName.trim()] = mutableListOf()
                    onPlaylistsChange(m)
                }
                playlistName = ""; newPlaylist = false
            }) { Text("Create", color = Ember2) }
        },
        dismissButton = {
            TextButton(onClick = { newPlaylist = false }) { Text("Cancel", color = Muted) }
        })
}

@Composable
fun ProfileScreen(songs: List<Song>, favorites: Set<Long>,
                  playlists: Map<String, List<Long>>, onEq: () -> Unit) {
    val totalMin = songs.sumOf { it.duration } / 60000
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(top = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(104.dp)
                    .shadow(22.dp, CircleShape, ambientColor = Ember, spotColor = Ember)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Ember2, EmberDeep)))
                    .border(2.dp, Ember, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Person, null, tint = Color.White, modifier = Modifier.size(56.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text("Kimia", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Ember listener", color = Muted, fontSize = 14.sp)
                Spacer(Modifier.height(24.dp))
                Row(Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("${songs.size}", "Songs", Modifier.weight(1f))
                    StatCard("${favorites.size}", "Favorites", Modifier.weight(1f))
                    StatCard("${playlists.size}", "Playlists", Modifier.weight(1f))
                    StatCard("$totalMin", "Minutes", Modifier.weight(1f))
                }
                Spacer(Modifier.height(22.dp))
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp).clip(RoundedCornerShape(22.dp))
                .background(Surface1.copy(alpha = .85f)).border(1.dp, Line, RoundedCornerShape(22.dp))) {
                SettingRow(Icons.Filled.Equalizer, "Equalizer", "Shape your sound") { onEq() }
                HorizontalDivider(color = Line, modifier = Modifier.padding(horizontal = 18.dp))
                SettingRow(Icons.Filled.Shuffle, "Shuffle", if (AppPlayer.shuffle) "On" else "Off") {
                    AppPlayer.toggleShuffle()
                }
                HorizontalDivider(color = Line, modifier = Modifier.padding(horizontal = 18.dp))
                SettingRow(Icons.Filled.Repeat, "Repeat", when (AppPlayer.repeatMode) {
                    1 -> "All"; 2 -> "One"; else -> "Off"
                }) { AppPlayer.cycleRepeat() }
                HorizontalDivider(color = Line, modifier = Modifier.padding(horizontal = 18.dp))
                SettingRow(Icons.Filled.Info, "About Ember", "Version 1.0 • Your music, on fire") {}
            }
        }
    }
}

@Composable
fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Surface1.copy(alpha = .85f))
        .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Ember2, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun SettingRow(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(18.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF2A1206)),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Ember, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = Muted, fontSize = 13.sp)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = Muted)
    }
}

@Composable
fun DetailScreen(name: String, list: List<Song>, favorites: Set<Long>,
                 onFav: (Song) -> Unit, onPlay: (List<Song>, Song) -> Unit,
                 onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Bg)) {
        EmberBackground()
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Box(Modifier.fillMaxWidth().height(330.dp)) {
                    Art(list.firstOrNull(), Modifier.fillMaxSize(), 0)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = .35f), Color.Transparent, Bg))))
                    Pressable(Modifier.padding(18.dp).size(44.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = .55f)), onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White,
                            modifier = Modifier.align(Alignment.Center))
                    }
                    Column(Modifier.align(Alignment.BottomStart).padding(20.dp)
                        .padding(end = 80.dp)) {
                        Text(name, color = Color.White, fontSize = 30.sp,
                            fontWeight = FontWeight.Bold, maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                        Text("${list.size} songs • ${list.sumOf { it.duration } / 60000} min",
                            color = Muted, fontSize = 14.sp)
                    }
                    Pressable(Modifier.align(Alignment.BottomEnd).padding(18.dp).size(62.dp)
                        .shadow(18.dp, CircleShape, ambientColor = Ember, spotColor = Ember)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Ember2, EmberDeep))),
                        onClick = { list.firstOrNull()?.let { onPlay(list, it) } }) {
                        Icon(Icons.Filled.PlayArrow, null, tint = Color.White,
                            modifier = Modifier.align(Alignment.Center).size(34.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            items(list, key = { it.id }) { song ->
                SongRow(song, song.id in favorites, { onFav(song) }) { onPlay(list, song) }
            }
        }
    }
}

@Composable
fun NowPlaying(favorites: Set<Long>, onFav: (Song) -> Unit, onClose: () -> Unit,
               onQueue: () -> Unit, onEq: () -> Unit) {
    val song = AppPlayer.current ?: return
    Box(Modifier.fillMaxSize().background(Bg)) {
        EmberBackground()
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Pressable(Modifier.size(44.dp).clip(CircleShape).background(Surface1),
                    onClick = onClose) {
                    Icon(Icons.Filled.KeyboardArrowDown, null, tint = Color.White,
                        modifier = Modifier.align(Alignment.Center).size(28.dp))
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("NOW PLAYING", color = Ember2, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(song.album, color = Muted, fontSize = 13.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.weight(1f))
                Pressable(Modifier.size(44.dp).clip(CircleShape).background(Surface1),
                    onClick = onQueue) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, null, tint = Color.White,
                        modifier = Modifier.align(Alignment.Center))
                }
            }
            Spacer(Modifier.height(26.dp))
            val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
                1f, if (AppPlayer.isPlaying) 1.025f else 1f,
                infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing),
                    RepeatMode.Reverse), label = "p")
            Crossfade(song.id, tween(500), label = "np") {
                Art(song, Modifier.fillMaxWidth().aspectRatio(1f).scale(pulse)
                    .shadow(34.dp, RoundedCornerShape(28.dp),
                        ambientColor = Ember, spotColor = Ember), 28)
            }
            Spacer(Modifier.height(28.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(song.title, color = Color.White, fontSize = 25.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = Muted, fontSize = 16.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                EqBars(AppPlayer.isPlaying)
                Spacer(Modifier.width(14.dp))
                Pressable(onClick = { onFav(song) }) {
                    Icon(if (song.id in favorites) Icons.Filled.Favorite
                        else Icons.Outlined.FavoriteBorder, null,
                        tint = if (song.id in favorites) Ember else Muted,
                        modifier = Modifier.size(30.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
            var scrub by remember(song.id) { mutableStateOf<Float?>(null) }
            val frac = scrub ?: if (AppPlayer.duration > 0)
                (AppPlayer.position.toFloat() / AppPlayer.duration).coerceIn(0f, 1f) else 0f
            Slider(frac, { scrub = it },
                onValueChangeFinished = {
                    scrub?.let { AppPlayer.seekTo((it * AppPlayer.duration).toLong()) }
                    scrub = null
                },
                colors = SliderDefaults.colors(
                    thumbColor = Ember2, activeTrackColor = Ember,
                    inactiveTrackColor = Color(0xFF4A2A1A)))
            Row(Modifier.fillMaxWidth()) {
                Text(fmt((frac * AppPlayer.duration).toLong()), color = Ember2, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text(fmt(AppPlayer.duration), color = Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Pressable(onClick = { AppPlayer.toggleShuffle() }) {
                    Icon(Icons.Filled.Shuffle, null,
                        tint = if (AppPlayer.shuffle) Ember else Muted,
                        modifier = Modifier.size(26.dp))
                }
                Pressable(onClick = { AppPlayer.prev() }) {
                    Icon(Icons.Filled.SkipPrevious, null, tint = Color.White,
                        modifier = Modifier.size(42.dp))
                }
                Pressable(Modifier.size(78.dp)
                    .shadow(24.dp, CircleShape, ambientColor = Ember, spotColor = Ember)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Ember2, EmberDeep))),
                    onClick = { AppPlayer.toggle() }) {
                    AnimatedContent(AppPlayer.isPlaying, label = "npplay") { playing ->
                        Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, null,
                            tint = Color.White,
                            modifier = Modifier.align(Alignment.Center).size(42.dp))
                    }
                }
                Pressable(onClick = { AppPlayer.next() }) {
                    Icon(Icons.Filled.SkipNext, null, tint = Color.White,
                        modifier = Modifier.size(42.dp))
                }
                Pressable(onClick = { AppPlayer.cycleRepeat() }) {
                    Box {
                        Icon(if (AppPlayer.repeatMode == 2) Icons.Filled.RepeatOne
                            else Icons.Filled.Repeat, null,
                            tint = if (AppPlayer.repeatMode != 0) Ember else Muted,
                            modifier = Modifier.size(26.dp))
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton(Icons.AutoMirrored.Filled.QueueMusic, "Queue") { onQueue() }
                PillButton(Icons.Filled.Equalizer, "Equalizer") { onEq() }
                val shareCtx = LocalContext.current
                PillButton(Icons.Filled.Share, "Share") {
                    val i = Intent(Intent.ACTION_SEND).apply {
                        type = "audio/*"
                        putExtra(Intent.EXTRA_STREAM, song.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    shareCtx.startActivity(Intent.createChooser(i, "Share song"))
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
fun PillButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Pressable(Modifier.clip(RoundedCornerShape(24.dp)).background(Surface1)
        .border(1.dp, Line, RoundedCornerShape(24.dp))
        .padding(horizontal = 18.dp, vertical = 11.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Ember2, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(7.dp))
            Text(label, color = Color.White, fontSize = 14.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(onClose: () -> Unit) {
    ModalBottomSheet(onClose, containerColor = Color(0xFF140805)) {
        Text("Queue", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 22.dp))
        Text("${AppPlayer.queue.size} songs", color = Muted, fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp))
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp),
            contentPadding = PaddingValues(bottom = 24.dp, top = 8.dp)) {
            itemsIndexed(AppPlayer.queue) { i, song ->
                val cur = i == AppPlayer.queueIndex
                Row(Modifier.fillMaxWidth()
                    .background(if (cur) Color(0xFF2A1206) else Color.Transparent)
                    .clickable { AppPlayer.jumpTo(i) }
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Art(song, Modifier.size(48.dp), 10)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, color = if (cur) Ember2 else Color.White,
                            fontWeight = FontWeight.SemiBold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text(song.artist, color = Muted, fontSize = 13.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                    if (cur) EqBars(AppPlayer.isPlaying)
                    else Text(fmt(song.duration), color = Muted, fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqSheet(onClose: () -> Unit) {
    val eq = AppPlayer.equalizer
    ModalBottomSheet(onClose, containerColor = Color(0xFF140805)) {
        Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 34.dp)) {
            Text("Equalizer", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            if (eq == null) {
                Text("Play a song first, then shape the sound here.", color = Muted)
            } else {
                var enabled by remember { mutableStateOf(eq.enabled) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Enabled", color = Color.White, modifier = Modifier.weight(1f))
                    Switch(enabled, { enabled = it; eq.enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White, checkedTrackColor = Ember))
                }
                val bands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                for (b in 0 until bands) {
                    var level by remember(b) { mutableStateOf(eq.getBandLevel(b.toShort()).toFloat()) }
                    val freq = eq.getCenterFreq(b.toShort()) / 1000
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (freq >= 1000) "${freq / 1000}kHz" else "${freq}Hz",
                            color = Muted, fontSize = 12.sp, modifier = Modifier.width(52.dp))
                        Slider(level, { level = it; eq.setBandLevel(b.toShort(), it.toInt().toShort()) },
                            valueRange = range[0].toFloat()..range[1].toFloat(),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = Ember2, activeTrackColor = Ember,
                                inactiveTrackColor = Color(0xFF4A2A1A)))
                    }
                }
                TextButton(onClick = {
                    for (b in 0 until bands) eq.setBandLevel(b.toShort(), 0)
                    onClose()
                }) { Text("Reset bands", color = Ember2) }
            }
        }
    }
}
