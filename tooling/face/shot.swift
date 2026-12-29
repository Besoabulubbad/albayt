// Draws one element of a page into a PNG with the Mac's own web view, on a clear ground.
//   shot page.html '#hero' [dark] out.png
// The page is 1280 wide, or as wide as SHOT_WIDTH says; the picture has two dots for each.
import AppKit
import WebKit

let a = CommandLine.arguments
guard a.count == 4 || a.count == 5 else { print("usage: shot page.html '#panel' [dark] out.png"); exit(2) }
let dark = a.count == 5
let width = Double(ProcessInfo.processInfo.environment["SHOT_WIDTH"] ?? "") ?? 1280.0
let page = URL(fileURLWithPath: a[1])
let app = NSApplication.shared
app.setActivationPolicy(.prohibited)

final class Shot: NSObject, WKNavigationDelegate {
    func webView(_ view: WKWebView, didFinish navigation: WKNavigation!) {
        // Only the asked panel, at the page's corner; then wait for the letters and the pictures.
        let only = """
        document.querySelectorAll('.panel').forEach(p => p.hidden = !p.matches('\(a[2])'));
        const panel = document.querySelector('\(a[2])'); panel.classList.toggle('dark', \(dark));
        document.body.style.margin = 0; await document.fonts.ready;
        await Promise.all([...document.images].filter(i => i.offsetParent).map(i => i.decode()));
        return panel.getBoundingClientRect().height;
        """
        view.callAsyncJavaScript(only, in: nil, in: .page) { result in
            guard case .success(let height as Double) = result else { print(result); exit(1) }
            let size = CGSize(width: width, height: height.rounded(.up))
            view.setFrameSize(size)
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) {
                let how = WKSnapshotConfiguration()
                how.rect = CGRect(origin: .zero, size: size)
                how.snapshotWidth = NSNumber(value: size.width * 2 / Double(NSScreen.main?.backingScaleFactor ?? 1))
                view.takeSnapshot(with: how) { image, error in
                    guard let image, let tiff = image.tiffRepresentation, let bits = NSBitmapImageRep(data: tiff),
                          let png = bits.representation(using: .png, properties: [:]) else { print(error as Any); exit(1) }
                    try! png.write(to: URL(fileURLWithPath: a.last!))
                    print("\(a.last!): \(bits.pixelsWide) x \(bits.pixelsHigh)"); exit(0)
                }
            }
        }
    }
}
let shot = Shot()
let view = WKWebView(frame: CGRect(x: 0, y: 0, width: width, height: 900))
view.setValue(false, forKey: "drawsBackground")
view.navigationDelegate = shot
view.loadFileURL(page, allowingReadAccessTo: URL(fileURLWithPath: "/"))
app.run()
