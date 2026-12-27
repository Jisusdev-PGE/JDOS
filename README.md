# JDOS para iOS

App de JisusDev para iPhone y iPad: SwiftUI + `WKWebView` sobre la versión web en Streamlit.

**Estado: sin compilar ni probar.** El código se escribió en Linux, sin Xcode.

## Requisitos

- Mac con Xcode 27
- iOS / iPadOS 27

## Puesta en marcha

1. En `JDOS/AppConfig.swift`, escribe la URL HTTPS en `webAppURLString`.
2. Abre `JDOS.xcodeproj`.
3. En el target JDOS, pestaña *Signing & Capabilities*, elige tu equipo.
4. Selecciona un simulador o dispositivo y pulsa Run.

## Estructura

| Archivo | Función |
|---|---|
| `JDOSApp.swift` | Punto de entrada |
| `AppConfig.swift` | URL y dominios permitidos |
| `Views/RootView.swift` | Interfaz, carga y errores |
| `Web/` | WebView, navegación, diálogos y descargas |
| `Files/FilePicker.swift` | Selector de documentos |
| `PrivacyInfo.xcprivacy` | Manifiesto de privacidad |

## Pruebas pendientes

- [ ] Compila sin errores
- [ ] Carga la app web en iPhone y iPad
- [ ] Subir uno y varios archivos; cancelar el selector
- [ ] Descargar un archivo y guardarlo
- [ ] Modo avión: aparece el error y "Reintentar" funciona
- [ ] Inicio de sesión, si la web lo usa

## Limitaciones

- Al elegir archivos solo se abre el selector de documentos (app Archivos), no la fototeca ni la cámara.
- El selector permite cualquier tipo; la web debe validar el formato.
- Cámara y micrófono están denegados.
- La barra de progreso mide la carga de la página, no el procesamiento de Streamlit.
- Falta el icono de la app y los colores de marca.
- Antes de publicar, revisa el manifiesto de privacidad según los datos que recoja la web.
- App Store puede rechazar apps que solo envuelven una web (norma 4.2).
