import AlAdhkar
import CoreGraphics
import SwiftUI

extension Color {
    init(rgb: UInt32) {
        self.init(red: Double((rgb >> 16) & 255) / 255,
                  green: Double((rgb >> 8) & 255) / 255,
                  blue: Double(rgb & 255) / 255)
    }
}

struct ReadingPalette: Identifiable {
    let id: Int32
    let label: AlAdhkar.Label
    let background: UInt32?
    let ink: UInt32?
    let accent: UInt32?

    static let options: [Self] = [
        .init(id: 0, label: .followapp, background: nil, ink: nil, accent: nil),
        .init(id: 5, label: .softlight, background: 0xF0F0F0, ink: 0x3B3B3B, accent: 0x7F3449),
        .init(id: 1, label: .purelight, background: 0xFFFFFF, ink: 0x282828, accent: 0x843652),
        .init(id: 3, label: .sepia, background: 0xFEF5E4, ink: 0x19120A, accent: 0x96483E),
        .init(id: 8, label: .sagegreen, background: 0xDDE8D5, ink: 0x29352B, accent: 0x873C3E),
        .init(id: 2, label: .dark, background: 0x161C23, ink: 0xC1C8CF, accent: 0xA792A5),
        .init(id: 9, label: .galaxy, background: 0x242636, ink: 0xEDEFFB, accent: 0xC77FA9),
        .init(id: 10, label: .sunset, background: 0x11141C, ink: 0xBBBEC0, accent: 0xCB808B),
        .init(id: 11, label: .ambernight, background: 0x242935, ink: 0xC7CCCD, accent: 0xE1B793),
        .init(id: 12, label: .reversesepia, background: 0x261D16, ink: 0xEBDDCA, accent: 0xC98E63),
        .init(id: 13, label: .amoledblack, background: 0x000000, ink: 0xC9C5BB, accent: 0xD99AA1)
    ]

    func backgroundColor(in app: AppPalette) -> Color { background.map(Color.init(rgb:)) ?? app.background }
    func inkColor(in app: AppPalette) -> Color { ink.map(Color.init(rgb:)) ?? app.ink }
    func accentColor(in app: AppPalette) -> Color { accent.map(Color.init(rgb:)) ?? app.accent }
}

private enum ReadingFonts {
    static let names: [String: String] = [
        "ar": "kfgqpc_uthman_taha_naskh",
        "bn": "noto_serif_bengali_regular",
        "ur": "noto_nastaliq_urdu_regular",
        "other": "lora_regular"
    ].compactMapValues(fontName)

    static func font(language: String, size: CGFloat) -> Font {
        if let name = names[language] ?? names["other"] { return .custom(name, size: size, relativeTo: .body) }
        return .system(size: size, design: .serif)
    }
}

private func fontName(_ file: String) -> String? {
    guard let url = Foundation.Bundle.main.url(forResource: file, withExtension: "ttf", subdirectory: "font"),
          let provider = CGDataProvider(url: url as CFURL), let font = CGFont(provider) else { return nil }
    return font.postScriptName as String?
}

enum AdhkarTypography {
    case title, section, row, body, label, caption

    private static let bengali = fontName("noto_serif_bengali_regular")
    private static let bengaliBold = fontName("noto_serif_bengali_bold")

    func font(language: String) -> Font {
        let size: CGFloat
        let relativeTo: Font.TextStyle
        let weight: Font.Weight
        switch self {
        case .title: (size, relativeTo, weight) = (20, .title3, .bold)
        case .section: (size, relativeTo, weight) = (17, .headline, .bold)
        case .row: (size, relativeTo, weight) = (15, .subheadline, .bold)
        case .body: (size, relativeTo, weight) = (14, .body, .regular)
        case .label: (size, relativeTo, weight) = (14, .subheadline, .medium)
        case .caption: (size, relativeTo, weight) = (12, .caption, .regular)
        }
        if language == "bn", let name = weight == .bold ? Self.bengaliBold : Self.bengali {
            return .custom(name, size: size, relativeTo: relativeTo)
        }
        let textStyle: UIFont.TextStyle = switch self {
        case .title: .title3
        case .section: .headline
        case .row, .label: .subheadline
        case .body: .body
        case .caption: .caption1
        }
        return .system(size: UIFontMetrics(forTextStyle: textStyle).scaledValue(for: size), weight: weight)
    }
}

private enum ReadingAccentKey: EnvironmentKey {
    static let defaultValue: Color? = nil
}

extension EnvironmentValues {
    var readingAccent: Color? {
        get { self[ReadingAccentKey.self] }
        set { self[ReadingAccentKey.self] = newValue }
    }
}

struct ReadingText: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.readingAccent) private var readingAccent
    let text: AttributedString
    let language: String
    let size: CGFloat
    private let centered: Bool
    private let direction: String?
    private let baseFont: Font?

    private static let arabic = try? NSRegularExpression(
        pattern: "[\\u0600-\\u06FF\\u0750-\\u077F\\u0870-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFC]+"
    )
    private static let quranQuotation = try? NSRegularExpression(
        pattern: #"(?:\{|\[)?﴿[^﴾]*﴾(?:\}|\])?(?:\h*\(?\[[^\[\]\r\n]*[0-9٠-٩۰-۹][^\[\]\r\n]*\]\)?)?"#
    )
    private static let translationScripts: Set<String> = ["fa", "ur", "ps", "sd", "ug", "ckb", "ks", "bal", "pa"]

    init(_ text: String, language: String, size: CGFloat, centered: Bool = false, baseFont: Font? = nil) {
        self.text = AttributedString(text)
        self.language = language
        self.size = size
        self.centered = centered
        self.baseFont = baseFont
        direction = nil
    }

    init(_ text: AttributedString, language: String, size: CGFloat, direction: String) {
        self.text = text
        self.language = language
        self.size = size
        self.direction = direction
        centered = false
        baseFont = nil
    }

    private var languageCode: String { language.split(whereSeparator: { $0 == "-" || $0 == "_" }).first.map(String.init) ?? "" }

    private var styled: AttributedString {
        var value = text
        let accent = readingAccent ?? model.accent
        let uthmani = ReadingFonts.font(language: "ar", size: size)
        if languageCode == "ar" && baseFont == nil {
            value.font = uthmani
            value.foregroundColor = accent
            return value
        }
        let plain = String(text.characters)
        let range = NSRange(plain.startIndex..<plain.endIndex, in: plain)
        let quotations = Self.quranQuotation?.matches(in: plain, range: range) ?? []
        let words = Self.translationScripts.contains(languageCode) ? [] :
            (Self.arabic?.matches(in: plain, range: range) ?? []).filter { match in
                Range(match.range, in: plain).map { plain[$0].contains(where: \.isLetter) } ?? false
            }
        for match in quotations + words {
            guard let source = Range(match.range, in: plain),
                  let start = AttributedString.Index(source.lowerBound, within: value),
                  let end = AttributedString.Index(source.upperBound, within: value) else { continue }
            value[start..<end].font = uthmani
            value[start..<end].foregroundColor = accent
        }
        return value
    }

    private var rtl: Bool { direction == "rtl" || languageCode == "ar" || Self.translationScripts.contains(languageCode) }

    var body: some View {
        Text(styled)
            .font(baseFont ?? ReadingFonts.font(language: languageCode, size: size))
            .lineSpacing(language == "ur" ? 10 : 5)
            .multilineTextAlignment(centered ? .center : .leading)
            .environment(\.layoutDirection, rtl ? .rightToLeft : .leftToRight)
    }
}

struct NativeGlassButtonStyle: ViewModifier {
    func body(content: Content) -> some View {
        if #available(iOS 26, *) { content.buttonStyle(.glass) }
        else { content.buttonStyle(.bordered) }
    }
}

struct GlassControl: ViewModifier {
    var radius: CGFloat = 14
    var tint: Color? = nil

    func body(content: Content) -> some View {
        if #available(iOS 26, *) {
            content.glassEffect(.regular.tint(tint).interactive(), in: .rect(cornerRadius: radius))
        } else {
            content.background(.regularMaterial, in: RoundedRectangle(cornerRadius: radius))
        }
    }
}

struct AdhkarPage<Content: View>: View {
    @EnvironmentObject private var model: AdhkarModel
    var spacing: CGFloat = 12
    var inset: CGFloat = 16
    @ViewBuilder var content: Content

    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: spacing) { content }
                .padding(.horizontal, inset)
                .padding(.vertical, 16)
        }
        .background(model.appColors.background.ignoresSafeArea())
    }
}

struct AdhkarSection<Content: View>: View {
    @EnvironmentObject private var model: AdhkarModel
    let title: String
    @ViewBuilder var content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title)
                .font(AdhkarTypography.label.font(language: model.language))
                .foregroundStyle(model.accent)
                .accessibilityAddTraits(.isHeader)
                .padding(.leading, 4)
                .padding(.bottom, 2)
            content
        }
    }
}

struct AdhkarSearchField: View {
    @EnvironmentObject private var model: AdhkarModel
    @Binding var query: String
    let title: String

    var body: some View {
        HStack(spacing: 10) {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(model.appColors.muted)
                .accessibilityHidden(true)
            TextField(title, text: $query, prompt: Text(title).foregroundColor(model.appColors.muted))
                .textFieldStyle(.plain)
                .font(AdhkarTypography.body.font(language: model.language))
            if !query.isEmpty {
                Button { query = "" } label: {
                    Image(systemName: "xmark.circle.fill").frame(minWidth: 28, minHeight: 44)
                }
                .buttonStyle(.plain)
                .foregroundStyle(model.appColors.muted)
                .accessibilityLabel(model.t(.clear))
            }
        }
        .padding(.horizontal, 12)
        .frame(minHeight: 48)
        .adhkarCard(fill: model.appColors.surface)
    }
}

struct AdhkarRowLabel: View {
    @EnvironmentObject private var model: AdhkarModel
    let title: String
    var subtitle: String? = nil
    var icon: String? = nil
    var trailing: String? = "chevron.forward"

    var body: some View {
        HStack(spacing: 16) {
            if let icon {
                Image(systemName: icon)
                    .font(.system(size: 20))
                    .frame(width: 24, height: 24)
                    .accessibilityHidden(true)
            }
            VStack(alignment: .leading, spacing: 3) {
                Text(title).font(AdhkarTypography.row.font(language: model.language))
                if let subtitle {
                    Text(subtitle)
                        .font(AdhkarTypography.body.font(language: model.language))
                        .foregroundStyle(model.appColors.muted)
                }
            }.frame(maxWidth: .infinity, alignment: .leading)
            if let trailing {
                Image(systemName: trailing)
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(model.appColors.muted)
                    .accessibilityHidden(true)
            }
        }
        .padding(15)
        .frame(minHeight: 54)
        .contentShape(Rectangle())
    }
}

extension View {
    func adhkarCard(fill: Color? = nil, radius: CGFloat = 12, bordered: Bool = true) -> some View {
        modifier(AdhkarCardSurface(fill: fill, radius: radius, bordered: bordered))
    }

    func adhkarListRow(horizontal: CGFloat = 16) -> some View {
        listRowInsets(EdgeInsets(top: 4, leading: horizontal, bottom: 4, trailing: horizontal))
            .listRowSeparator(.hidden)
            .listRowBackground(Color.clear)
    }

    func adhkarList() -> some View { modifier(AdhkarListSurface()) }

    func adhkarSheet() -> some View { modifier(AdhkarSheetSurface()) }

    func adhkarNavigationBackground(_ fill: Color) -> some View {
        toolbarBackground(fill, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
    }
}

private struct AdhkarSheetSurface: ViewModifier {
    @EnvironmentObject private var model: AdhkarModel

    func body(content: Content) -> some View {
        let surface = content
            .foregroundStyle(model.appColors.ink)
            .tint(model.accent)
            .background(model.appColors.background.ignoresSafeArea())
        if #available(iOS 16.4, *) {
            surface.presentationBackground(model.appColors.background)
        } else {
            surface
        }
    }
}

private struct AdhkarCardSurface: ViewModifier {
    @EnvironmentObject private var model: AdhkarModel
    let fill: Color?
    let radius: CGFloat
    let bordered: Bool

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius)
        content
            .foregroundStyle(model.appColors.ink)
            .background(fill ?? model.appColors.card, in: shape)
            .clipShape(shape)
            .overlay {
                if bordered { shape.strokeBorder(model.appColors.outline.opacity(0.45)) }
            }
    }
}

private struct AdhkarListSurface: ViewModifier {
    @EnvironmentObject private var model: AdhkarModel

    func body(content: Content) -> some View {
        content
            .listStyle(.plain)
            .scrollContentBackground(.hidden)
            .background(model.appColors.background.ignoresSafeArea())
            .foregroundStyle(model.appColors.ink)
    }
}

struct NativeActionStyle: ViewModifier {
    func body(content: Content) -> some View {
        if #available(iOS 26, *) { content.buttonStyle(.glassProminent) }
        else { content.buttonStyle(.borderedProminent) }
    }
}
