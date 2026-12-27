import UIKit
import UniformTypeIdentifiers

/// Envuelve UIDocumentPickerViewController en una llamada async.
/// Solo se accede a los archivos que el usuario elige, sin pedir permisos.
@MainActor
final class FilePicker: NSObject, UIDocumentPickerDelegate {
    private var continuation: CheckedContinuation<[URL]?, Never>?

    func pick(allowsMultiple: Bool, from presenter: UIViewController) async -> [URL]? {
        finish(nil) // Nunca dejar una selección anterior sin respuesta.

        return await withCheckedContinuation { continuation in
            self.continuation = continuation
            // asCopy: la web recibe una copia; el original no se toca.
            let picker = UIDocumentPickerViewController(
                forOpeningContentTypes: [.item],
                asCopy: true
            )
            picker.allowsMultipleSelection = allowsMultiple
            picker.delegate = self
            presenter.present(picker, animated: true)
        }
    }

    func documentPicker(
        _ controller: UIDocumentPickerViewController,
        didPickDocumentsAt urls: [URL]
    ) {
        finish(urls)
    }

    func documentPickerWasCancelled(_ controller: UIDocumentPickerViewController) {
        finish(nil)
    }

    private func finish(_ urls: [URL]?) {
        continuation?.resume(returning: urls)
        continuation = nil
    }
}
