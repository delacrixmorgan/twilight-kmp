import UIKit
import SwiftUI
import ComposeApp

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        let controller = MainViewControllerKt.MainViewController()
        let foldReader = FoldReader(frame: controller.view.bounds)
        foldReader.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        controller.view.insertSubview(foldReader, at: 0)
        return controller
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/// Tells the app where the screen folds. It's in Swift because Kotlin's own UIKit doesn't have this yet.
private final class FoldReader: UIView {
    override init(frame: CGRect) {
        super.init(frame: frame)
        isUserInteractionEnabled = false
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) { fatalError("Not used from a storyboard") }

    /// UIKit calls this again by itself when the regions it asks for change.
    override func layoutSubviews() {
        super.layoutSubviews()
        guard #available(iOS 27.1, *) else { return }
        // While the phone is open flat the fold is there too, but inactive.
        guard let fold = reservedRegions(kind: .division, options: .includeInactive).first else {
            return ScreenFold.shared.clear()
        }
        ScreenFold.shared.update(
            x: fold.frame.minX,
            y: fold.frame.minY,
            width: fold.frame.width,
            height: fold.frame.height,
            isBent: fold.isActive
        )
    }
}

/// On a phone on its side the ruler starts at the top of the screen, where dragging it down would open Control
/// Center. The first drag is then for the app, and a second one still opens Control Center.
@available(iOS 16.0, *)
private struct FirstDragFromTheTop: ViewModifier {
    @State private var isOnItsSide = false

    func body(content: Content) -> some View {
        content
            .onGeometryChange(for: Bool.self, of: { $0.size.width > $0.size.height }) { isOnItsSide = $0 }
            .defersSystemGestures(on: isOnItsSide ? .top : [])
    }
}

struct ContentView: View {
    var body: some View {
        if #available(iOS 16.0, *) {
            ComposeView().ignoresSafeArea().modifier(FirstDragFromTheTop())
        } else {
            ComposeView().ignoresSafeArea()
        }
    }
}
