package com.example.myapplication.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.example.myapplication.R
import com.example.myapplication.di.AppContainer
import com.example.myapplication.ui.theme.AppColors
import kotlinx.coroutines.delay
import com.example.myapplication.legal.Legal
import com.example.myapplication.ui.screens.legal.ConsentScreen
import com.example.myapplication.ui.screens.auth.AuthScreen
import com.example.myapplication.ui.screens.main.MainScaffold
import com.example.myapplication.ui.screens.onboarding.OnboardingScreen

private enum class Gate { SPLASH, CONSENT, BROWSE, AUTH, ONBOARDING, MAIN }

@Composable
fun AppRoot(container: AppContainer) {
    CompositionLocalProvider(LocalContainer provides container) {
        val ready by container.session.ready.collectAsState()
        val state by container.users.state.collectAsState()
        val cloudUser by container.cloud.user.collectAsState()
        val localGuest by container.settings.localGuest.collectAsState(initial = null)
        val termsVersion by container.settings.acceptedTermsVersion.collectAsState(initial = null)
        val browseOnly by container.settings.browseOnly.collectAsState(initial = false)

        var splashShown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { delay(1400); splashShown = true }

        val gate = when {
            !splashShown || !ready || state == null || localGuest == null || termsVersion == null -> Gate.SPLASH
            termsVersion!! < Legal.TERMS_VERSION -> Gate.CONSENT
            state?.isOnboarded != true && browseOnly -> Gate.BROWSE
            container.cloud.available && cloudUser == null && localGuest != true -> Gate.AUTH
            state?.isOnboarded != true -> Gate.ONBOARDING
            else -> Gate.MAIN
        }

        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AnimatedContent(targetState = gate, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "gate") { g ->
                when (g) {
                    Gate.SPLASH -> Splash()
                    Gate.CONSENT -> ConsentScreen()
                    Gate.BROWSE -> CompositionLocalProvider(LocalBrowseOnly provides true) { MainScaffold() }
                    Gate.AUTH -> AuthScreen()
                    Gate.ONBOARDING -> OnboardingScreen()
                    Gate.MAIN -> MainScaffold()
                }
            }
        }
    }
}

private val splashTips = listOf(
    "Dywersyfikacja to jedyny darmowy lunch w inwestowaniu.",
    "Procent składany — 8% rocznie podwaja kapitał w ok. 9 lat.",
    "Prowizje i przewalutowanie też zmniejszają Twój wynik.",
    "Wysoka zmienność to wyższe ryzyko, a nie gwarancja zysku.",
    "Najpierw analiza, potem decyzja. 🧠",
)

@Composable
private fun Splash() {
    val pulse = rememberInfiniteTransition(label = "splash")
    val scale by pulse.animateFloat(
        initialValue = 0.94f, targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale",
    )
    var tip by remember { mutableIntStateOf(splashTips.indices.random()) }
    LaunchedEffect(Unit) {
        while (true) { delay(2500); tip = (tip + 1) % splashTips.size }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.background, AppColors.market.gain.copy(alpha = 0.10f), MaterialTheme.colorScheme.background)
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Image(
                painterResource(R.drawable.ic_splash), contentDescription = null,
                modifier = Modifier.size(150.dp).scale(scale),
            )
            Spacer(Modifier.height(8.dp))
            Text(Legal.APP_NAME, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Text(
                "Ucz się inwestować bez ryzyka",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(28.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(160.dp).clip(RoundedCornerShape(50)),
                color = AppColors.market.gain,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            Spacer(Modifier.height(24.dp))
            AnimatedContent(tip, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tip") { i ->
                Text(
                    "💡 ${splashTips[i]}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
