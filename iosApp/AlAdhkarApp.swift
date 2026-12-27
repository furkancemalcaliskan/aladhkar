import AlAdhkar
import SwiftUI
import UIKit

@main
struct AlAdhkarApp: App {
    var body: some Scene {
        WindowGroup {
            SharedReader()
                .ignoresSafeArea()
        }
    }
}

private struct SharedReader: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        let endpoint = Bundle.main.object(forInfoDictionaryKey: "AlAdhkarContentBaseURL") as? String
        return MainViewControllerKt.MainViewController(contentBaseUrl: endpoint)
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
