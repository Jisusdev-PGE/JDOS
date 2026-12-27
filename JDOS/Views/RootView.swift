import SwiftUI

struct RootView: View {
    var body: some View {
        if let url = AppConfig.webAppURL {
            BrowserView(url: url)
        } else {
            ContentUnavailableView(
                "Falta configurar JDOS",
                systemImage: "link.badge.plus",
                description: Text("Escribe la URL HTTPS de la app web en AppConfig.swift.")
            )
        }
    }
}

struct BrowserView: View {
    let url: URL
    // Cada ventana (iPad) tiene su propio estado.
    @State private var model = WebViewModel()

    var body: some View {
        NavigationStack {
            WebViewContainer(url: url, model: model)
                .ignoresSafeArea(.container, edges: .bottom)
                .overlay(alignment: .top) {
                    if model.isLoading {
                        ProgressView(value: model.progress)
                            .progressViewStyle(.linear)
                            .accessibilityLabel("Cargando")
                    }
                }
                .overlay {
                    if let message = model.errorMessage {
                        ContentUnavailableView {
                            Label("No se pudo cargar", systemImage: "wifi.exclamationmark")
                        } description: {
                            Text(message)
                        } actions: {
                            Button("Reintentar") { model.reload(fallback: url) }
                                .buttonStyle(.borderedProminent)
                        }
                        .background(.background)
                    }
                }
                .navigationTitle("JDOS")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .topBarLeading) {
                        Button("Atrás", systemImage: "chevron.backward") { model.goBack() }
                            .disabled(!model.canGoBack)
                    }
                    ToolbarItem(placement: .topBarTrailing) {
                        Button("Recargar", systemImage: "arrow.clockwise") {
                            model.reload(fallback: url)
                        }
                        .keyboardShortcut("r")
                    }
                }
                .alert(
                    "Descarga fallida",
                    isPresented: Binding(
                        get: { model.downloadError != nil },
                        set: { if !$0 { model.downloadError = nil } }
                    )
                ) {
                    Button("Aceptar", role: .cancel) {}
                } message: {
                    Text(model.downloadError ?? "")
                }
        }
    }
}
