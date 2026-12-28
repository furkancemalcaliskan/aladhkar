import AlAdhkar
import SwiftUI

enum PreferencePage: Hashable {
    case language, appearance, text, translations, about
}

enum Destination: Hashable {
    case reader(route: String, key: String?)
    case article(String)
    case preferences(PreferencePage)
    case collection(Int)
    case history, bookmarks, collections, search
}

@MainActor
final class AdhkarModel: ObservableObject {
    let service: IosCatalog
    @Published private(set) var preferences: UserSettings
    @Published private(set) var reading: ReadingCatalog?
    @Published private(set) var translations: TranslationCatalog?
    @Published private(set) var loading = false
    @Published private(set) var loadingTranslations = false
    @Published private(set) var download: String?
    @Published private(set) var progress: Int?
    @Published private(set) var startupFailed = false
    @Published var notice: String?
    @Published var navigation: [Destination] = []

    private var snapshot: CatalogStartup?
    private var pendingSave: Task<Void, Never>?
    private var cancelledDownload = false

    init() {
        let endpoint = Foundation.Bundle.main.object(forInfoDictionaryKey: "AlAdhkarContentBaseURL") as? String
        let service = IosCatalog(contentBaseUrl: endpoint)
        self.service = service
        preferences = service.initialPreferences()
    }

    var language: String { service.language(preferences: preferences) }
    var isRightToLeft: Bool { ["ar", "ur", "fa", "he"].contains(language) }
    var needsSetup: Bool { preferences.setupComplete?.boolValue == false }
    var systemAppearance: ColorScheme? {
        switch preferences.appTheme {
        case 1, 3: .light
        case 2: .dark
        default: nil
        }
    }

    var accentIndex: Int {
        let stored = Int(preferences.appAccent)
        return AppPalette.schemes.indices.contains(stored) ? stored : (preferences.appTheme == 3 ? 1 : 0)
    }
    var appColors: AppPalette { AppPalette.schemes[accentIndex] }
    var accent: Color { appColors.accent }
    var palette: ReadingPalette { ReadingPalette.options.first { $0.id == preferences.readerTheme } ?? ReadingPalette.options[0] }

    func t(_ label: AlAdhkar.Label) -> String { service.label(label: label, language: language) }
    func languageName(_ code: String) -> String {
        if let option = LanguageOption.all.first(where: { $0.id == code }), !option.native.isEmpty {
            return option.native
        }
        return service.languageName(code: code)
    }

    func start() async {
        guard !loading, snapshot == nil else { return }
        loading = true
        startupFailed = false
        defer { loading = false }
        do {
            let state = try await service.startup()
            apply(state)
        } catch {
            startupFailed = true
        }
    }

    private func apply(_ state: CatalogStartup, preservePreferences: Bool = false) {
        snapshot = state
        preferences = preservePreferences
            ? service.setContentLanguage(settings: preferences, language: state.selected.language)
            : state.preferences
        translations = state.catalog
        reading = service.reading(startup: state, preferences: preferences)
    }

    func update(_ next: UserSettings) {
        guard next != preferences else { return }
        let previousLanguage = language
        preferences = next
        if previousLanguage != language, let snapshot {
            reading = service.reading(startup: snapshot, preferences: next)
        }
        persist(next)
    }

    private func persist(_ next: UserSettings) {
        let previous = pendingSave
        pendingSave = Task { [weak self, service] in
            await previous?.value
            do { try await service.save(preferences: next) }
            catch { self?.notice = self?.t(.loaderror) }
        }
    }

    func refreshTranslations() async {
        guard service.canDownload, !loadingTranslations, !loading, download == nil else { return }
        loadingTranslations = true
        defer { loadingTranslations = false }
        do {
            translations = try await service.translations(known: translations?.available, refresh: true)
        } catch {
            notice = t(.loaderror)
        }
    }

    func selectLanguage(_ code: String) async {
        guard let translations, !loadingTranslations, download == nil, !loading else { return }
        loadingTranslations = true
        defer { loadingTranslations = false }
        do {
            let selected = try await service.select(catalog: translations, language: code, preferences: preferences)
            apply(selected, preservePreferences: true)
            persist(preferences)
        } catch { notice = t(.loaderror) }
    }

    func install(_ pack: PackageDescriptor, select: Bool) async {
        guard download == nil, !loadingTranslations, !loading else { return }
        download = pack.language
        cancelledDownload = false
        progress = nil
        let monitor = Task {
            while !Task.isCancelled {
                let next = Int(service.downloadProgress)
                progress = next < 0 ? nil : next
                try? await Task.sleep(nanoseconds: 120_000_000)
            }
        }
        defer {
            monitor.cancel()
            download = nil
            progress = nil
        }
        do {
            try await service.install(pack: pack)
            let updated = try await service.translations(known: translations?.available, refresh: false)
            translations = updated
            if select || preferences.contentLanguage == pack.language {
                let state = try await service.select(catalog: updated, language: pack.language, preferences: preferences)
                apply(state, preservePreferences: true)
                persist(preferences)
            }
        } catch {
            if !cancelledDownload { notice = t(.downloadfailed) }
        }
    }

    func cancelDownload() {
        cancelledDownload = true
        service.cancelDownload()
    }

    func remove(_ code: String) async {
        guard !loadingTranslations, download == nil else { return }
        loadingTranslations = true
        defer { loadingTranslations = false }
        do {
            try await service.remove(language: code)
            let updated = try await service.translations(known: translations?.available, refresh: false)
            translations = updated
            if preferences.contentLanguage == code {
                let state = try await service.select(catalog: updated, language: "ar", preferences: preferences)
                apply(state, preservePreferences: true)
                persist(preferences)
            }
        } catch { notice = t(.loaderror) }
    }

    func open(_ entry: IndexedDua) { navigation.append(.reader(route: entry.route, key: entry.readingKey)) }

    func bookmark(_ key: String, active: Bool) {
        update(service.bookmark(settings: preferences, key: key, active: active))
    }
}

struct LanguageOption: Identifiable {
    let id: String
    let label: AlAdhkar.Label
    let native: String

    static let all = [
        Self(id: "", label: .systemdefault, native: ""),
        Self(id: "en", label: .englishlanguage, native: "English"),
        Self(id: "ar", label: .arabiclanguage, native: "العربية"),
        Self(id: "tr", label: .turkishlanguage, native: "Türkçe"),
        Self(id: "bn", label: .bengalilanguage, native: "বাংলা"),
        Self(id: "fr", label: .frenchlanguage, native: "Français"),
        Self(id: "ur", label: .urdulanguage, native: "اردو")
    ]
}
