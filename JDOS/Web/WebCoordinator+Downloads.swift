import UIKit
import WebKit

extension WebCoordinator: WKDownloadDelegate {
    func download(
        _ download: WKDownload,
        decideDestinationUsing response: URLResponse,
        suggestedFilename: String
    ) async -> URL? {
        // Carpeta única para no sobrescribir descargas anteriores.
        let folder = FileManager.default.temporaryDirectory
            .appending(path: UUID().uuidString, directoryHint: .isDirectory)
        do {
            try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        } catch {
            model.downloadError = error.localizedDescription
            return nil
        }
        let name = (suggestedFilename as NSString).lastPathComponent
        let destination = folder.appending(path: name.isEmpty ? "descarga" : name)
        downloadDestinations[ObjectIdentifier(download)] = destination
        return destination
    }

    func downloadDidFinish(_ download: WKDownload) {
        guard let file = downloadDestinations.removeValue(forKey: ObjectIdentifier(download)),
              let presenter = model.webView?.topViewController
        else { return }
        // El usuario elige dónde guardar el archivo.
        let picker = UIDocumentPickerViewController(forExporting: [file], asCopy: true)
        presenter.present(picker, animated: true)
    }

    func download(_ download: WKDownload, didFailWithError error: Error, resumeData: Data?) {
        downloadDestinations.removeValue(forKey: ObjectIdentifier(download))
        model.downloadError = error.localizedDescription
    }
}
