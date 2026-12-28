import SwiftUI

@main
struct AlAdhkarApp: App {
    @StateObject private var model = AdhkarModel()

    var body: some Scene {
        WindowGroup {
            AdhkarRoot()
                .environmentObject(model)
                .environment(\.layoutDirection, model.isRightToLeft ? .rightToLeft : .leftToRight)
                .preferredColorScheme(model.systemAppearance)
                .tint(model.accent)
                .foregroundStyle(model.appColors.ink)
                .background(model.appColors.background.ignoresSafeArea())
        }
    }
}
