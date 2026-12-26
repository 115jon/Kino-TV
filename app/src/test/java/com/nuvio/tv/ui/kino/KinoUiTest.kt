package com.nuvio.tv.ui.kino

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.github.takahirom.roborazzi.captureRoboImage
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlin.coroutines.EmptyCoroutineContext
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode

internal const val TV_SCREEN = "w960dp-h540dp-land-xhdpi"

/** A 1920x1080 TV driven by a remote. Pictures go to app/build/outputs/roborazzi. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
// The app pins the Android build of Conscrypt, which has no library for the JVM. These tests need none.
@ConscryptMode(ConscryptMode.Mode.OFF)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = TV_SCREEN, application = Application::class)
abstract class KinoUiTest {
    private class Scene(
        val id: Int,
        val theme: AppTheme,
        val fontScale: Float,
        val backdrop: Color,
        val grey: Boolean,
        val content: @Composable BoxScope.() -> Unit
    )

    private val television = object : ExternalResource() {
        override fun before() {
            // Writes the pictures without the Roborazzi Gradle plugin.
            System.setProperty("roborazzi.test.record", "true")
            // A TV is never in touch mode, and buttons only take focus outside it.
            InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
            // Icons load through Coil. Loading them in place means a picture never misses one.
            SingletonImageLoader.setUnsafe(
                ImageLoader.Builder(InstrumentationRegistry.getInstrumentation().targetContext)
                    .coroutineContext(EmptyCoroutineContext)
                    .build()
            )
        }

        override fun after() = SingletonImageLoader.reset()
    }

    protected val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(television).around(compose)

    private var scene by mutableStateOf<Scene?>(null)

    /** Shows [content] from scratch. One test can show many scenes, which is far quicker than many tests. */
    protected fun show(
        theme: AppTheme = AppTheme.WHITE,
        fontScale: Float = 1f,
        backdrop: Color = Color(0xFF0C0C0C),
        grey: Boolean = false,
        content: @Composable BoxScope.() -> Unit
    ) {
        val first = scene == null
        scene = Scene((scene?.id ?: 0) + 1, theme, fontScale, backdrop, grey, content)
        if (first) compose.setContent { scene?.let { key(it.id) { Stage(it) } } }
        compose.waitForIdle()
    }

    @Composable
    private fun Stage(scene: Scene) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, scene.fontScale)) {
            NuvioTheme(appTheme = scene.theme) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (scene.grey) Modifier.greyscale() else Modifier)
                        .background(scene.backdrop),
                    content = scene.content
                )
            }
        }
    }

    private fun Modifier.greyscale() = drawWithContent {
        val grey = Paint().apply {
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        }
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), grey)
            drawContent()
            canvas.restore()
        }
    }

    protected fun picture(name: String) {
        compose.waitForIdle()
        compose.onNode(isRoot()).captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    protected fun string(@StringRes id: Int, vararg args: Any): String = compose.activity.getString(id, *args)

    protected fun named(@StringRes id: Int): SemanticsNodeInteraction =
        compose.onNode(hasContentDescription(string(id)) and isFocusTarget)

    protected fun withText(text: String): SemanticsNodeInteraction =
        compose.onNode(hasText(text) and isFocusTarget)

    protected fun focus(node: SemanticsNodeInteraction) {
        node.requestFocus()
        compose.waitForIdle()
        node.assertIsFocused()
    }

    /** Goes to whatever has focus, as a remote does. */
    protected fun press(key: Key) {
        compose.onNode(isRoot()).performKeyInput { pressKey(key) }
        compose.waitForIdle()
    }

    protected fun hold(key: Key, millis: Long = 1_000L) {
        compose.onNode(isRoot()).performKeyInput {
            keyDown(key)
            advanceEventTime(millis)
            keyUp(key)
        }
        compose.waitForIdle()
    }

    /**
     * Text stays 5% from the edges (48 and 27 dp at the default size). A control's focus ring and
     * growth may reach into that margin, but not past 3.5%, where a TV may crop the picture.
     */
    protected fun assertInsideSafeArea() {
        val viewport = compose.onNode(isRoot()).fetchSemanticsNode().boundsInRoot
        val nodes = compose.onAllNodes(SemanticsMatcher("text or control") { it.isTextOrControl() }, useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertTrue("nothing on screen", nodes.isNotEmpty())
        val outside = nodes.filter { node ->
            val box = node.boundsInRoot
            val share = if (node.config.contains(SemanticsActions.OnClick)) 0.035f else 0.05f
            val side = viewport.width * share - 1f
            val edge = viewport.height * share - 1f
            !box.isEmpty && (
                box.left < side || box.right > viewport.width - side ||
                    box.top < edge || box.bottom > viewport.height - edge
                )
        }
        assertTrue(
            outside.joinToString(prefix = "outside the safe area: ") { "${it.describe()} ${it.boundsInRoot}" },
            outside.isEmpty()
        )
    }

    private fun SemanticsNode.isTextOrControl() =
        config.getOrNull(SemanticsProperties.Text)?.any { it.text.isNotBlank() } == true ||
            config.contains(SemanticsActions.OnClick)

    private fun SemanticsNode.describe() =
        config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
            ?: config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString().orEmpty()

    private companion object {
        val isFocusTarget = SemanticsMatcher.keyIsDefined(SemanticsActions.RequestFocus)
    }
}
