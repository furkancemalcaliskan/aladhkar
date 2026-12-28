import AlAdhkar
import SwiftUI

struct SettingsHome: View {
    @EnvironmentObject private var model: AdhkarModel

    private var language: String {
        model.preferences.language.isEmpty ? model.t(.systemdefault) : model.languageName(model.preferences.language)
    }

    private var themeMode: String {
        switch model.preferences.appTheme {
        case 1, 3: model.t(.light)
        case 2: model.t(.dark)
        default: model.t(.systemdefault)
        }
    }

    private var sizeSummary: String {
        let arabic = model.preferences.arabicSize * 5
        let translation = Int((Double(model.preferences.translationSize) * 100 / 16).rounded())
        return "\(model.t(.arabic)) \(arabic)% · \(model.t(.translation)) \(translation)%"
    }

    var body: some View {
        AdhkarPage(spacing: 22, inset: 12) {
            AdhkarSection(title: model.t(.appsettings)) {
                row(.applanguage, subtitle: language, icon: "globe", page: .language)
                row(.theme, subtitle: themeMode, icon: "circle.lefthalf.filled", page: .appearance)
            }
            AdhkarSection(title: model.t(.readersettings)) {
                row(.textsizes, subtitle: sizeSummary, icon: "textformat.size", page: .text)
                row(.translation, subtitle: model.preferences.contentLanguage == "ar"
                    ? model.t(.notranslation) : model.languageName(model.preferences.contentLanguage),
                    icon: "character.book.closed", page: .translations)
            }
            AdhkarSection(title: "Al-Adhkar") {
                row(.about, icon: "info.circle", page: .about)
            }
        }
    }

    private func row(_ label: AlAdhkar.Label, subtitle: String? = nil, icon: String, page: PreferencePage) -> some View {
        NavigationLink(value: Destination.preferences(page)) {
            AdhkarRowLabel(title: model.t(label), subtitle: subtitle, icon: icon)
                .adhkarCard(fill: model.appColors.surface, radius: 8)
                .modifier(GlassControl(radius: 12, tint: model.appColors.chrome.opacity(0.20)))
        }.buttonStyle(.plain)
    }
}

struct PreferenceView: View {
    @EnvironmentObject private var model: AdhkarModel
    let page: PreferencePage

    private var title: AlAdhkar.Label {
        switch page {
        case .language: .applanguage
        case .appearance: .theme
        case .text: .textsizes
        case .translations: .translation
        case .about: .about
        }
    }

    var body: some View {
        Group {
            switch page {
            case .language: LanguageSettings()
            case .appearance: AppearanceSettings()
            case .text: TextSettings()
            case .translations: TranslationSettings()
            case .about: AboutSettings()
            }
        }.navigationTitle(model.t(title)).navigationBarTitleDisplayMode(.inline)
    }
}

struct SetupView: View {
    private enum Step: Int, CaseIterable {
        case language, translation, theme

        var title: AlAdhkar.Label {
            switch self {
            case .language: .applanguage
            case .translation: .translation
            case .theme: .theme
            }
        }

        var subtitle: AlAdhkar.Label {
            switch self {
            case .language: .setuplanguage
            case .translation: .setuptranslation
            case .theme: .setuptheme
            }
        }

        var symbol: String {
            switch self {
            case .language: "globe"
            case .translation: "character.book.closed"
            case .theme: "circle.lefthalf.filled"
            }
        }
    }

    @EnvironmentObject private var model: AdhkarModel
    @State private var step = Step.language

    var body: some View {
        NavigationStack {
            VStack(spacing: 12) {
                VStack(spacing: 12) {
                    heroIcon
                    Text(model.t(step.title)).font(AdhkarTypography.title.font(language: model.language))
                    Text(model.t(step.subtitle))
                        .font(AdhkarTypography.body.font(language: model.language))
                        .multilineTextAlignment(.center)
                        .foregroundStyle(model.appColors.muted)
                        .frame(maxWidth: 420)
                }
                .padding(.horizontal, 24)
                .padding(.top, 12)
                Group {
                    switch step {
                    case .language: LanguageSettings()
                    case .translation: TranslationSettings(setup: true)
                    case .theme: AppearanceSettings()
                    }
                }
            }
            .background(model.appColors.background.ignoresSafeArea())
            .safeAreaInset(edge: .bottom) {
                HStack {
                    HStack(spacing: 5) {
                        ForEach(Step.allCases, id: \.self) { position in
                            Capsule()
                                .fill(position == step ? model.accent : model.appColors.outline)
                                .frame(width: position == step ? 18 : 6, height: 6)
                        }
                    }.accessibilityHidden(true)
                    Spacer()
                    if #available(iOS 26, *) {
                        GlassEffectContainer(spacing: 8) { actions }
                    } else {
                        actions
                    }
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 12)
                .background(model.appColors.chrome)
            }
            .toolbar {
                if let previous = Step(rawValue: step.rawValue - 1) {
                    ToolbarItem(placement: .cancellationAction) {
                        Button { withAnimation { step = previous } } label: {
                            SwiftUI.Label(model.t(.back), systemImage: "chevron.backward")
                        }.disabled(model.download != nil)
                    }
                }
            }
        }
    }

    private var heroIcon: some View {
        let icon = Image(systemName: step.symbol)
            .font(.system(size: 30, weight: .medium))
            .foregroundStyle(model.appColors.ink)
            .frame(width: 76, height: 76)
            .accessibilityHidden(true)
        return Group {
            if #available(iOS 26, *) {
                icon.glassEffect(.regular.tint(model.accent.opacity(0.24)), in: .rect(cornerRadius: 22))
            } else {
                icon.background(model.appColors.accentFill.opacity(0.24), in: RoundedRectangle(cornerRadius: 22))
            }
        }
    }

    private var actions: some View {
        HStack(spacing: 8) {
            if step == .translation {
                Button(model.t(.setupskip), action: advance)
                    .modifier(NativeGlassButtonStyle())
                    .disabled(model.download != nil)
            }
            Button(model.t(step == .theme ? .setupstart : .setupnext), action: advance)
                .modifier(NativeActionStyle())
                .disabled(model.download != nil || (step == .translation && model.loadingTranslations))
        }
    }

    private func advance() {
        if let next = Step(rawValue: step.rawValue + 1) {
            withAnimation { step = next }
        } else {
            model.update(model.service.finishSetup(settings: model.preferences))
        }
    }
}

struct LanguageSettings: View {
    @EnvironmentObject private var model: AdhkarModel
    @State private var search = ""

    var body: some View {
        List {
            ForEach(LanguageOption.all.filter {
                search.isEmpty || model.t($0.label).localizedCaseInsensitiveContains(search)
                    || $0.native.localizedCaseInsensitiveContains(search) || $0.id.localizedCaseInsensitiveContains(search)
            }) { language in
                let active = model.preferences.language == language.id
                let title = model.t(language.label)
                Button {
                    model.update(model.service.setLanguage(settings: model.preferences, language: language.id))
                } label: {
                    AdhkarRowLabel(title: title, subtitle: language.native.isEmpty || language.native == title ? nil : language.native,
                                   icon: active ? "largecircle.fill.circle" : "circle", trailing: nil)
                        .adhkarCard(fill: active ? model.appColors.chrome : model.appColors.surface, radius: 8)
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(active ? .isSelected : [])
                .adhkarListRow()
            }
        }
        .adhkarList()
        .searchable(text: $search, prompt: Text(model.t(.languagesearch)))
    }
}

struct AppearanceSettings: View {
    @EnvironmentObject private var model: AdhkarModel
    private let modes: [AlAdhkar.Label] = [.systemdefault, .light, .dark]

    var body: some View {
        AdhkarPage(spacing: 18, inset: 12) {
            let mode = model.preferences.appTheme == 3 ? 1 : Int(model.preferences.appTheme)
            Menu {
                ForEach(modes.indices, id: \.self) { option in
                    Button {
                        model.update(model.service.setTheme(settings: model.preferences, mode: Int32(option)))
                    } label: {
                        SwiftUI.Label(model.t(modes[option]), systemImage: option == mode ? "checkmark" : "")
                    }
                }
            } label: {
                AdhkarRowLabel(title: model.t(.thememode), subtitle: model.t(modes.indices.contains(mode) ? modes[mode] : .systemdefault))
                    .adhkarCard(fill: model.appColors.surface, radius: 8)
            }
            AdhkarSection(title: model.t(.themecolors)) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 10) {
                        ForEach(AppPalette.schemes.indices, id: \.self) { index in
                            let palette = AppPalette.schemes[index]
                            PaletteTile(title: model.t(palette.label), background: palette.surface, accent: palette.accent,
                                        ink: palette.ink, selected: index == model.accentIndex) {
                                model.update(model.service.setAccent(settings: model.preferences, accent: Int32(index)))
                            }
                        }
                    }.padding(.vertical, 2)
                }
            }
            AdhkarSection(title: model.t(.readertheme)) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 10) {
                        ForEach(ReadingPalette.options) { palette in
                            PaletteTile(title: model.t(palette.label), background: palette.backgroundColor(in: model.appColors),
                                        accent: palette.accentColor(in: model.appColors), ink: palette.inkColor(in: model.appColors),
                                        selected: palette.id == model.palette.id) {
                                model.update(model.service.setReaderTheme(settings: model.preferences, theme: palette.id))
                            }
                        }
                    }.padding(.vertical, 2)
                }
            }
            ReadingPreview()
        }
    }
}

private struct PaletteTile: View {
    @EnvironmentObject private var model: AdhkarModel
    @ScaledMetric(relativeTo: .body) private var height = 100.0
    let title: String
    let background: Color
    let accent: Color
    let ink: Color
    let selected: Bool
    let action: () -> Void

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 12)
        Button(action: action) {
            Text(title)
                .font(AdhkarTypography.label.font(language: model.language).weight(.bold))
                .multilineTextAlignment(.center)
                .foregroundStyle(selected ? ink : accent)
                .padding(12)
                .frame(width: 132, height: height)
                .background(background, in: shape)
                .overlay {
                    shape.fill(accent.opacity(selected ? 0.12 : 0)).allowsHitTesting(false)
                    shape.strokeBorder(accent.opacity(selected ? 1 : 0.26), lineWidth: 2).allowsHitTesting(false)
                }
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

struct TextSettings: View {
    @EnvironmentObject private var model: AdhkarModel

    var body: some View {
        AdhkarPage(spacing: 18, inset: 12) {
            AdhkarSection(title: model.t(.arabic)) {
                sizeControl(model.t(.arabic), arabic: true, baseline: 20, range: 10...40)
                ReadingPreview(showTranslation: false)
            }
            AdhkarSection(title: model.t(.translation)) {
                sizeControl(model.t(.translation), arabic: false, baseline: 16, range: 8...32)
                ReadingPreview(showArabic: false)
            }
        }
    }

    private func sizeControl(_ title: String, arabic: Bool, baseline: Double, range: ClosedRange<Double>) -> some View {
        let size = Binding<Double>(
            get: {
                let current = Double(arabic ? model.preferences.arabicSize : model.preferences.translationSize)
                return min(range.upperBound, max(range.lowerBound, current))
            },
            set: { model.update(model.service.setTextSize(settings: model.preferences, arabic: arabic, size: Int32($0))) }
        )
        return HStack(spacing: 12) {
            Slider(value: size, in: range, step: 1).accessibilityLabel(title)
            Text("\(Int((size.wrappedValue / baseline * 100).rounded()))%")
                .font(AdhkarTypography.label.font(language: model.language).monospacedDigit())
                .frame(minWidth: 49, alignment: .trailing)
        }.padding(.horizontal, 10)
    }
}

private struct ReadingPreview: View {
    @EnvironmentObject private var model: AdhkarModel
    var showArabic = true
    var showTranslation = true

    var body: some View {
        if let catalog = model.reading {
            let sample = catalog.selected.entries.first { $0.paragraphs.contains { $0.role == "translation" } }
            let original = catalog.arabic.entries.first { $0.id == sample?.id } ?? catalog.arabic.entries.first
            VStack(alignment: .leading, spacing: 12) {
                if showArabic, let arabic = original?.paragraphs.first {
                    ReadingText(arabic.text, language: "ar", size: CGFloat(model.preferences.arabicSize)).lineLimit(4)
                }
                if showTranslation {
                    if let translation = sample?.paragraphs.first(where: { $0.role == "translation" }) {
                        ReadingText(translation.text, language: catalog.selected.language, size: CGFloat(model.preferences.translationSize))
                            .lineLimit(4)
                    } else {
                        Text(model.t(.selecttranslation)).font(AdhkarTypography.body.font(language: model.language))
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity, alignment: .leading)
            .foregroundStyle(model.palette.inkColor(in: model.appColors))
            .background(model.palette.backgroundColor(in: model.appColors), in: RoundedRectangle(cornerRadius: 12))
            .overlay { RoundedRectangle(cornerRadius: 12).strokeBorder(model.appColors.outline.opacity(0.45)) }
            .environment(\.readingAccent, model.palette.accentColor(in: model.appColors))
        }
    }
}

struct TranslationSettings: View {
    @EnvironmentObject private var model: AdhkarModel
    var setup = false
    @State private var deleteLanguage: String?

    private var available: [PackageDescriptor] {
        model.translations?.available.packages.filter { $0.language != "ar" } ?? []
    }

    var body: some View {
        List {
            let arabicOnly = model.preferences.contentLanguage == "ar"
            Button { Task { await model.selectLanguage("ar") } } label: {
                AdhkarRowLabel(title: model.t(.notranslation), icon: arabicOnly ? "largecircle.fill.circle" : "circle", trailing: nil)
                    .adhkarCard(fill: arabicOnly ? model.appColors.chrome : model.appColors.surface, radius: 8)
            }
            .buttonStyle(.plain)
            .accessibilityAddTraits(arabicOnly ? .isSelected : [])
            .adhkarListRow(horizontal: 12)
            if model.loadingTranslations { ProgressView(model.t(.updating)).adhkarListRow(horizontal: 12) }
            ForEach(available, id: \.language) { pack in
                let installed = model.translations?.installed.packages.first { $0.language == pack.language }
                let active = model.preferences.contentLanguage == pack.language
                let isDownloading = model.download == pack.language
                let hasUpdate = (installed?.contentVersion ?? pack.contentVersion) < pack.contentVersion
                VStack(alignment: .leading, spacing: 8) {
                    HStack(spacing: 6) {
                        Button {
                            if installed != nil { Task { await model.selectLanguage(pack.language) } }
                        } label: {
                            AdhkarRowLabel(
                                title: model.languageName(pack.language),
                                subtitle: isDownloading ? model.t(.downloading) : hasUpdate ? model.t(.updateavailable)
                                    : installed != nil ? model.t(.downloaded) : nil,
                                icon: active ? "largecircle.fill.circle" : "circle",
                                trailing: nil
                            )
                        }
                        .buttonStyle(.plain)
                        .disabled(installed == nil)
                        .accessibilityAddTraits(active ? .isSelected : [])
                        if isDownloading {
                            Button(model.t(.cancel)) { model.cancelDownload() }.buttonStyle(.borderless)
                        } else {
                            if (installed?.contentVersion ?? 0) < pack.contentVersion {
                                Button {
                                    Task { await model.install(pack, select: setup) }
                                } label: {
                                    Image(systemName: "arrow.down.circle")
                                        .frame(width: 44, height: 44)
                                        .accessibilityLabel(model.t(installed == nil ? .download : .update))
                                }.buttonStyle(.borderless).disabled(model.download != nil || model.loadingTranslations)
                            }
                            if installed != nil {
                                Button(role: .destructive) { deleteLanguage = pack.language } label: {
                                    Image(systemName: "trash").frame(width: 44, height: 44).accessibilityLabel(model.t(.delete_))
                                }.buttonStyle(.borderless).disabled(model.download != nil || model.loadingTranslations)
                            }
                        }
                    }
                    .padding(.trailing, 8)
                    if isDownloading {
                        Group {
                            if let progress = model.progress { ProgressView(value: Double(progress), total: 100) }
                            else { ProgressView() }
                        }
                        .padding(.horizontal, 16)
                        .padding(.bottom, 12)
                    }
                }
                .adhkarCard(fill: active ? model.appColors.chrome : model.appColors.surface, radius: 8)
                .adhkarListRow(horizontal: 12)
            }
            if available.isEmpty && !model.loadingTranslations {
                Text(model.t(.empty)).foregroundStyle(model.appColors.muted).adhkarListRow(horizontal: 12)
            }
        }
        .adhkarList()
        .task { await model.refreshTranslations() }
        .refreshable { await model.refreshTranslations() }
        .toolbar {
            if !setup {
                ToolbarItem(placement: .primaryAction) {
                    Button { Task { await model.refreshTranslations() } } label: {
                        SwiftUI.Label(model.t(.update), systemImage: "arrow.clockwise")
                    }.disabled(model.loadingTranslations || model.download != nil)
                }
            }
        }
        .confirmationDialog(model.t(.deletetranslation), isPresented: Binding(
            get: { deleteLanguage != nil }, set: { if !$0 { deleteLanguage = nil } }
        ), titleVisibility: .visible, presenting: deleteLanguage) { code in
            Button(model.t(.delete_), role: .destructive) {
                Task { await model.remove(code) }
                deleteLanguage = nil
            }
            Button(model.t(.cancel), role: .cancel) { deleteLanguage = nil }
        }
    }
}

private struct AboutSettings: View {
    @EnvironmentObject private var model: AdhkarModel

    var body: some View {
        AdhkarPage(spacing: 8, inset: 12) {
            Image("adhkar_calligraphy").resizable().scaledToFit().frame(height: 80)
                .foregroundStyle(model.accent).frame(maxWidth: .infinity).padding(16)
            Button {
                UIPasteboard.general.string = model.service.appVersion
                model.notice = model.t(.versioncopied)
            } label: {
                AdhkarRowLabel(title: model.t(.appversion), subtitle: model.service.appVersion, icon: "info.circle", trailing: "doc.on.doc")
                    .adhkarCard(fill: model.appColors.surface, radius: 8)
            }.buttonStyle(.plain)
            Link(destination: URL(string: "https://github.com/furkancemalcaliskan/aladhkar")!) {
                AdhkarRowLabel(title: model.t(.sourcecode), icon: "chevron.left.forwardslash.chevron.right")
                    .adhkarCard(fill: model.appColors.surface, radius: 8)
            }.buttonStyle(.plain)
            Link(destination: URL(string: "https://github.com/furkancemalcaliskan/aladhkar/blob/main/PRIVACY.md")!) {
                AdhkarRowLabel(title: model.t(.privacypolicy), icon: "hand.raised")
                    .adhkarCard(fill: model.appColors.surface, radius: 8)
            }.buttonStyle(.plain)
        }
    }
}
