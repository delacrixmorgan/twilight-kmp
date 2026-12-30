import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIColor
import platform.UIKit.UIStatusBarStyle
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.UIViewController
import platform.UIKit.addChildViewController
import platform.UIKit.colorNamed
import platform.UIKit.didMoveToParentViewController

fun MainViewController(): UIViewController = TwilightViewController()

/** Holds the app's screen, because Compose's own view controller can't choose the status bar's colour. */
private class TwilightViewController : UIViewController(nibName = null, bundle = null) {
    private var hasDarkBarIcons = false // The splash screen is dark in both themes.

    @OptIn(ExperimentalForeignApi::class)
    override fun viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor.colorNamed("SplashBackground")
        val app = ComposeUIViewController(
            // The screens make room for the keyboard themselves.
            configure = { onFocusBehavior = OnFocusBehavior.DoNothing },
        ) {
            App(onDarkBarIconsChange = {
                hasDarkBarIcons = it
                setNeedsStatusBarAppearanceUpdate()
            })
        }
        addChildViewController(app)
        app.view.setFrame(view.bounds)
        app.view.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
        view.addSubview(app.view)
        app.didMoveToParentViewController(this)
    }

    override fun preferredStatusBarStyle(): UIStatusBarStyle =
        if (hasDarkBarIcons) UIStatusBarStyleDarkContent else UIStatusBarStyleLightContent
}
