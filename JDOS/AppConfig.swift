import Foundation

enum AppConfig {
    /// URL pública de la app Streamlit. Ejemplo: "https://mi-app.streamlit.app"
    /// Mientras esté vacía, la app muestra un aviso y no carga nada.
    static let webAppURLString = ""

    /// Otros dominios que se abren dentro de la app (por ejemplo, el inicio de sesión).
    static let extraAllowedHosts: Set<String> = ["share.streamlit.io"]

    /// Solo se aceptan direcciones HTTPS válidas.
    static var webAppURL: URL? {
        guard let url = URL(string: webAppURLString),
              url.scheme == "https",
              url.host() != nil
        else { return nil }
        return url
    }
}
