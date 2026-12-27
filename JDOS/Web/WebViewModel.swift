import Observation
import WebKit

@MainActor
@Observable
final class WebViewModel {
    var isLoading = false
    var progress = 0.0
    var canGoBack = false
    var errorMessage: String?
    var downloadError: String?

    @ObservationIgnored weak var webView: WKWebView?

    func goBack() {
        webView?.goBack()
    }

    /// Si la primera carga falló, no hay página que recargar: se vuelve a la URL base.
    func reload(fallback: URL) {
        errorMessage = nil
        guard let webView else { return }
        if webView.url == nil {
            webView.load(URLRequest(url: fallback))
        } else {
            webView.reload()
        }
    }
}
