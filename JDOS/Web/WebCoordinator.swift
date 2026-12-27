import UIKit
import WebKit

@MainActor
final class WebCoordinator: NSObject {
    let model: WebViewModel
    private let homeURL: URL
    private var observations: [NSKeyValueObservation] = []

    let filePicker = FilePicker()
    var downloadDestinations: [ObjectIdentifier: URL] = [:]

    init(model: WebViewModel, homeURL: URL) {
        self.model = model
        self.homeURL = homeURL
    }

    func observe(_ webView: WKWebView) {
        let update: @Sendable () -> Void = { [weak self] in
            Task { @MainActor in self?.syncState() }
        }
        observations = [
            webView.observe(\.estimatedProgress) { _, _ in update() },
            webView.observe(\.isLoading) { _, _ in update() },
            webView.observe(\.canGoBack) { _, _ in update() }
        ]
    }

    private func syncState() {
        guard let webView = model.webView else { return }
        model.progress = webView.estimatedProgress
        model.isLoading = webView.isLoading
        model.canGoBack = webView.canGoBack
    }

    private func isInternal(_ url: URL) -> Bool {
        guard let host = url.host() else { return false }
        return host == homeURL.host() || AppConfig.extraAllowedHosts.contains(host)
    }

    private func openExternally(_ url: URL) {
        guard ["https", "http", "mailto", "tel"].contains(url.scheme ?? "") else { return }
        UIApplication.shared.open(url)
    }

    private func show(_ error: Error) {
        let error = error as NSError
        // Cancelaciones y navegaciones convertidas en descarga no son fallos.
        if error.domain == NSURLErrorDomain && error.code == NSURLErrorCancelled { return }
        if error.domain == "WebKitErrorDomain" && error.code == 102 { return }
        model.errorMessage = error.localizedDescription
    }
}

// MARK: - Navegación

extension WebCoordinator: WKNavigationDelegate {
    func webView(
        _ webView: WKWebView,
        decidePolicyFor navigationAction: WKNavigationAction
    ) async -> WKNavigationActionPolicy {
        if navigationAction.shouldPerformDownload { return .download }

        if navigationAction.navigationType == .linkActivated,
           navigationAction.targetFrame?.isMainFrame == true,
           let url = navigationAction.request.url,
           !isInternal(url) {
            openExternally(url)
            return .cancel
        }
        return .allow
    }

    func webView(
        _ webView: WKWebView,
        decidePolicyFor navigationResponse: WKNavigationResponse
    ) async -> WKNavigationResponsePolicy {
        let response = navigationResponse.response as? HTTPURLResponse
        let disposition = response?.value(forHTTPHeaderField: "Content-Disposition") ?? ""

        if !navigationResponse.canShowMIMEType || disposition.lowercased().hasPrefix("attachment") {
            return .download
        }
        if navigationResponse.isForMainFrame, let status = response?.statusCode, status >= 400 {
            model.errorMessage = "El servidor respondió con el error \(status)."
            return .cancel
        }
        return .allow
    }

    func webView(_ webView: WKWebView, didStartProvisionalNavigation navigation: WKNavigation!) {
        model.errorMessage = nil
    }

    func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError error: Error) {
        show(error)
    }

    func webView(
        _ webView: WKWebView,
        didFailProvisionalNavigation navigation: WKNavigation!,
        withError error: Error
    ) {
        show(error)
    }

    func webViewWebContentProcessDidTerminate(_ webView: WKWebView) {
        webView.reload()
    }

    func webView(
        _ webView: WKWebView,
        navigationAction: WKNavigationAction,
        didBecome download: WKDownload
    ) {
        download.delegate = self
    }

    func webView(
        _ webView: WKWebView,
        navigationResponse: WKNavigationResponse,
        didBecome download: WKDownload
    ) {
        download.delegate = self
    }
}
