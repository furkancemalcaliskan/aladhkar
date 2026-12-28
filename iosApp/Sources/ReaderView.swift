import AlAdhkar
import SwiftUI

private enum ReaderSheet: Identifiable {
    case index, references(IndexedDua), bookmark(IndexedDua), collection(IndexedDua), settings, translations

    var id: String {
        switch self {
        case .index: "index"
        case .references: "references"
        case .bookmark: "bookmark"
        case .collection: "collection"
        case .settings: "settings"
        case .translations: "translations"
        }
    }
}

private struct PositionKey: PreferenceKey {
    static let defaultValue: [Int: CGFloat] = [:]
    static func reduce(value: inout [Int: CGFloat], nextValue: () -> [Int: CGFloat]) {
        value.merge(nextValue(), uniquingKeysWith: { _, latest in latest })
    }
}

private struct ReaderScrollOffset: PreferenceKey {
    static let defaultValue: CGFloat? = nil

    static func reduce(value: inout CGFloat?, nextValue: () -> CGFloat?) {
        value = nextValue() ?? value
    }
}

@MainActor
private final class ReaderHeaderMotion: ObservableObject {
    static let height: CGFloat = 56
    @Published private(set) var hiddenHeight: CGFloat = 0
    private var scrollOffset: CGFloat = 0

    func follow(_ previous: CGFloat, _ current: CGFloat) {
        scrollOffset = current
        let height = current == 0 ? 0 : min(Self.height, max(0, hiddenHeight + current - previous))
        if height != hiddenHeight { hiddenHeight = height }
    }

    func settle() {
        animate(to: hiddenHeight >= Self.height / 2 && scrollOffset >= Self.height ? Self.height : 0)
    }

    func reveal() { animate(to: 0) }

    private func animate(to height: CGFloat) {
        guard height != hiddenHeight else { return }
        withAnimation(.easeOut(duration: 0.2)) { hiddenHeight = height }
    }
}

private struct ReaderHeader<Content: View>: View {
    @ObservedObject var motion: ReaderHeaderMotion
    @ViewBuilder var content: Content

    var body: some View {
        content
            .frame(height: ReaderHeaderMotion.height)
            .offset(y: -motion.hiddenHeight)
            .frame(height: ReaderHeaderMotion.height - motion.hiddenHeight, alignment: .top)
            .clipped()
            .contentShape(Rectangle())
            .accessibilityHidden(motion.hiddenHeight == ReaderHeaderMotion.height)
            .allowsHitTesting(motion.hiddenHeight < ReaderHeaderMotion.height)
    }
}

private struct ReaderScrollView<Content: View>: View {
    let active: Bool
    let motion: ReaderHeaderMotion
    let topInset: CGFloat
    @ViewBuilder var content: Content
    @State private var userScrolling = false
    @State private var previousOffset: CGFloat?
    @Namespace private var scrollSpace

    var body: some View {
        // A constant inset keeps both the viewport and scroll-to positioning stable under the moving header.
        scrollView.safeAreaInset(edge: .top, spacing: 0) { Color.clear.frame(height: topInset).allowsHitTesting(false) }
    }

    @ViewBuilder
    private var scrollView: some View {
        if #available(iOS 18, *) {
            ScrollView { content }
                .onScrollPhaseChange { _, phase in
                    userScrolling = phase == .interacting || phase == .decelerating
                    if active && phase == .idle { motion.settle() }
                }
                .onScrollGeometryChange(for: CGFloat.self) { geometry in
                    let insets = geometry.contentInsets
                    let limit = max(0, geometry.contentSize.height + insets.top + insets.bottom - geometry.containerSize.height)
                    return min(limit, max(0, geometry.contentOffset.y + insets.top))
                } action: { previous, current in
                    if active && userScrolling { motion.follow(previous, current) }
                }
        } else {
            ScrollView {
                content.background {
                    GeometryReader { proxy in
                        Color.clear.preference(key: ReaderScrollOffset.self, value: max(0, topInset - proxy.frame(in: .named(scrollSpace)).minY))
                    }
                }
            }
            .coordinateSpace(name: scrollSpace)
            .onPreferenceChange(ReaderScrollOffset.self) { offset in
                let previous = previousOffset
                previousOffset = offset
                if active && userScrolling, let previous, let offset { motion.follow(previous, offset) }
            }
            .simultaneousGesture(DragGesture(minimumDistance: 1)
                .onChanged { _ in userScrolling = true }
                .onEnded { _ in
                    userScrolling = false
                    if active { motion.settle() }
                })
        }
    }
}

struct ReaderView: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    let catalog: ReadingCatalog
    let chapter: IndexedDuaChapter
    @State private var index: Int
    @State private var scrollTarget = 0
    @State private var scrollRequest = 0
    @State private var counts: [String: Int] = [:]
    @State private var targets: [String: Int] = [:]
    @State private var sheet: ReaderSheet?
    @State private var note: NoteDetails?
    @State private var resetKey: String?
    @State private var headerMotion = ReaderHeaderMotion()
    @State private var selectorHeight: CGFloat = 48

    init(catalog: ReadingCatalog, chapter: IndexedDuaChapter, start: String?) {
        self.catalog = catalog
        self.chapter = chapter
        let initial = chapter.duas.firstIndex { $0.readingKey == start } ?? 0
        _index = State(initialValue: initial)
        _scrollTarget = State(initialValue: initial)
    }

    private var horizontal: Bool { model.preferences.readerHorizontal }
    private var current: IndexedDua? { chapter.duas.indices.contains(index) ? chapter.duas[index] : nil }
    private var siblingChapters: [IndexedDuaChapter] { catalog.index.chapters.filter { $0.category == chapter.category } }
    private var chapterIndex: Int { siblingChapters.firstIndex { $0.route == chapter.route } ?? 0 }

    var body: some View {
        VStack(spacing: 0) {
            readerContent
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .foregroundStyle(model.palette.inkColor(in: model.appColors))
                .background { model.palette.backgroundColor(in: model.appColors) }
                .clipped()
                .overlay(alignment: .top) { readerHeader }
            readerFooter
        }
        .navigationTitle(catalog.title)
        .navigationBarTitleDisplayMode(.inline)
        .environment(\.readingAccent, readerAccent)
        .sheet(item: $sheet) { selected in
            switch selected {
            case .index:
                ReaderIndex(catalog: catalog, chapter: chapter, selectedKey: current?.readingKey, select: jump)
            case let .references(dua):
                ReferencesView(catalog: catalog, dua: dua)
            case let .bookmark(dua):
                BookmarkEditor(dua: dua)
            case let .collection(dua):
                CollectionMembership(dua: dua)
            case .settings:
                NavigationStack {
                    SettingsHome()
                        .navigationTitle(model.t(.settings))
                        .navigationDestination(for: Destination.self) { destination in
                            if case let .preferences(page) = destination { PreferenceView(page: page) }
                        }
                        .toolbar { ToolbarItem(placement: .confirmationAction) { Button(model.t(.close)) { sheet = nil } } }
                }
            case .translations:
                NavigationStack {
                    TranslationSettings()
                        .navigationTitle(model.t(.translation)).navigationBarTitleDisplayMode(.inline)
                        .toolbar { ToolbarItem(placement: .cancellationAction) { Button(model.t(.close)) { sheet = nil } } }
                }
            }
        }
        .adhkarNotePopup($note)
        .alert(model.t(.confirmcounterreset), isPresented: Binding(
            get: { resetKey != nil }, set: { if !$0 { resetKey = nil } }
        ), presenting: resetKey) { key in
            Button(model.t(.reset), role: .destructive) { counts[key] = 0; resetKey = nil }
            Button(model.t(.cancel), role: .cancel) { resetKey = nil }
        } message: { key in
            Text(model.t(.currentrepetitioncount).replacingOccurrences(of: "%d", with: String(counts[key] ?? 0)))
        }
        .onAppear { recordPosition() }
        .onChange(of: index) { _ in
            if horizontal { headerMotion.reveal() }
            recordPosition()
        }
    }

    private var readerContent: some View {
        let topInset = ReaderHeaderMotion.height + selectorHeight
        return Group {
            if horizontal {
                TabView(selection: $index) {
                    ForEach(Array(chapter.duas.enumerated()), id: \.element.readingKey) { position, dua in
                        ReaderScrollView(active: index == position, motion: headerMotion, topInset: topInset) {
                            VStack {
                                if position == 0 { heading }
                                entryView(dua)
                            }
                            .padding(.horizontal, 16)
                        }
                        .tag(position)
                    }
                }.tabViewStyle(.page(indexDisplayMode: .never))
            } else {
                ScrollViewReader { scroll in
                    ReaderScrollView(active: true, motion: headerMotion, topInset: topInset) {
                        LazyVStack(spacing: 20) {
                            ForEach(Array(chapter.duas.enumerated()), id: \.element.readingKey) { position, dua in
                                VStack {
                                    if position == 0 { heading }
                                    entryView(dua)
                                }
                                .background {
                                    GeometryReader { proxy in
                                        Color.clear.preference(key: PositionKey.self, value: [position: proxy.frame(in: .named("reader")).minY])
                                    }
                                }
                                .id(position)
                            }
                        }.padding(.horizontal, 16)
                    }
                    .coordinateSpace(name: "reader")
                    .onPreferenceChange(PositionKey.self) { offsets in
                        let top = topInset - headerMotion.hiddenHeight + 12
                        guard let nearest = offsets.filter({ $0.value <= top }).max(by: { $0.value < $1.value })
                            ?? offsets.min(by: { $0.value < $1.value }) else { return }
                        index = nearest.key
                    }
                    .onAppear {
                        if scrollTarget > 0 { scroll.scrollTo(scrollTarget, anchor: .top) }
                    }
                    .onChange(of: scrollRequest) { _ in
                        withAnimation { scroll.scrollTo(scrollTarget, anchor: .top) }
                    }
                }
            }
        }
    }

    private var readerHeader: some View {
        VStack(spacing: 0) {
            ReaderHeader(motion: headerMotion) {
                HStack(spacing: 4) {
                    headerButton("chevron.backward", label: model.t(.back)) { dismiss() }
                    headerButton("character.book.closed", label: model.t(.contentlanguage)) { sheet = .translations }
                    ReadingText(catalog.title, language: "ar", size: 24, centered: true)
                        .lineLimit(1)
                        .frame(maxWidth: .infinity)
                        .accessibilityAddTraits(.isHeader)
                    headerButton(horizontal ? "rectangle.grid.1x2" : "rectangle.split.2x1",
                                 label: model.t(horizontal ? .vertical : .horizontal), action: toggleLayout)
                    headerButton("gearshape", label: model.t(.settings)) { sheet = .settings }
                }
                .padding(.horizontal, 8)
            }
            chapterSelector
                .onGeometryChange(for: CGFloat.self, of: { $0.size.height }) { selectorHeight = $0 }
        }
        .foregroundStyle(model.appColors.ink)
        .tint(model.appColors.ink)
        .environment(\.readingAccent, model.appColors.ink)
        .background { model.appColors.chrome.ignoresSafeArea(.container, edges: .top) }
    }

    private func headerButton(_ symbol: String, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: 18, weight: .medium))
                .frame(width: 44, height: 44)
                .contentShape(Circle())
                .modifier(GlassControl(radius: 22))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }

    private var readerFooter: some View {
        VStack(spacing: 6) {
            if horizontal, let current {
                let document = catalog.dua(dua: current)
                if !document.repetitions.isEmpty {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 12) { repetitions(current, document: document) }
                            .padding(.vertical, 8)
                    }.defaultScrollAnchorCompat()
                }
            }
            controls
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 8)
        .frame(maxWidth: .infinity)
        .background { model.appColors.chrome.ignoresSafeArea(.container, edges: .bottom) }
    }

    private var readerAccent: Color { model.palette.accentColor(in: model.appColors) }

    private var chapterSelector: some View {
        let language = chapter.period == nil ? catalog.selected.language : model.language
        let title = chapter.period == nil && language == "ar" ? chapter.arabicTitle : catalog.title(chapter: chapter)
        return Button { sheet = .index } label: {
            HStack(spacing: 6) {
                ReadingText(title, language: language, size: 14,
                            baseFont: AdhkarTypography.label.font(language: model.language))
                    .lineLimit(1)
                Spacer(minLength: 4)
                if let current {
                    Text(current.reference)
                        .font(AdhkarTypography.label.font(language: model.language).monospacedDigit())
                        .environment(\.layoutDirection, .leftToRight)
                }
                Image(systemName: "chevron.down")
                    .font(.system(size: 14, weight: .semibold))
                    .accessibilityHidden(true)
            }
            .foregroundStyle(model.appColors.ink)
            .padding(.horizontal, 12)
            .frame(minHeight: 40)
            .contentShape(Rectangle())
            .modifier(GlassControl(radius: 12, tint: model.appColors.chrome.opacity(0.38)))
        }
        .buttonStyle(.plain)
        .accessibilityHint(model.t(.chapters))
        .padding(.horizontal, 12)
        .padding(.vertical, 4)
        .overlay(alignment: .bottom) { model.appColors.outline.opacity(0.4).frame(height: 1) }
    }

    private var heading: some View {
        let introduction = catalog.introduction(chapter: chapter)
        return VStack(spacing: 8) {
            ReadingText(chapter.arabicTitle, language: "ar", size: 28, centered: true)
            if catalog.selected.language != "ar" {
                Text(catalog.title(chapter: chapter)).font(.headline).multilineTextAlignment(.center)
            }
            ForEach(Array(introduction.paragraphs.enumerated()), id: \.offset) { _, paragraph in
                let size = introduction.language == "ar" ? model.preferences.arabicSize : model.preferences.translationSize
                ReaderParagraph(paragraph: paragraph, notes: introduction.notes, language: introduction.language, size: CGFloat(size)) {
                    note = NoteDetails($0, language: introduction.language, catalog: catalog)
                }
            }
        }.padding(.vertical, 16)
    }

    @ViewBuilder private var controls: some View {
        if #available(iOS 26, *) {
            GlassEffectContainer(spacing: 12) { navigationButtons }
        } else {
            navigationButtons
        }
    }

    private var navigationButtons: some View {
        HStack(spacing: 10) {
            navigationStep(previous: true)
            if !horizontal {
                Button { go(to: 0) } label: {
                    Image(systemName: "arrow.up")
                        .font(.system(size: 17, weight: .medium))
                        .frame(width: 50, height: 50)
                        .modifier(GlassControl(tint: model.appColors.background.opacity(0.45)))
                }
                .buttonStyle(.plain)
                .accessibilityLabel(model.t(.top))
            }
            navigationStep(previous: false)
        }
        .foregroundStyle(model.appColors.ink)
    }

    private func navigationStep(previous: Bool) -> some View {
        let offset = previous ? -1 : 1
        let hasDua = horizontal && chapter.duas.indices.contains(index + offset)
        let hasChapter = siblingChapters.indices.contains(chapterIndex + offset)
        let enabled = hasDua || hasChapter
        let label = (hasDua || horizontal && !hasChapter)
            ? model.t(previous ? .previousdua : .nextdua)
            : model.t(previous ? .previoussection : .nextsection)
        return Button {
            if hasDua { go(to: index + offset) }
            else if hasChapter { moveChapter(offset) }
        } label: {
            HStack(spacing: 4) {
                if previous { Image(systemName: "chevron.backward").font(.system(size: 12, weight: .semibold)) }
                Text(label)
                    .font(AdhkarTypography.label.font(language: model.language).weight(.bold))
                    .lineLimit(2).multilineTextAlignment(.center)
                if !previous { Image(systemName: "chevron.forward").font(.system(size: 12, weight: .semibold)) }
            }
            .padding(.horizontal, 7)
            .frame(maxWidth: .infinity, minHeight: 50)
            .modifier(GlassControl(tint: model.appColors.background.opacity(0.45)))
        }
        .buttonStyle(.plain)
        .opacity(enabled ? 1 : 0.5)
        .disabled(!enabled)
    }

    private func entryView(_ dua: IndexedDua) -> some View {
        let document = catalog.dua(dua: dua)
        let bookmarked = model.preferences.bookmarks.contains(dua.readingKey)
        return VStack(alignment: .leading, spacing: 14) {
            HStack(spacing: 10) {
                Menu {
                    Button { UIPasteboard.general.string = document.copyText } label: {
                        SwiftUI.Label(model.t(.theCopy), systemImage: "doc.on.doc")
                    }
                    Button { sheet = .bookmark(dua) } label: {
                        SwiftUI.Label(model.t(bookmarked ? .viewbookmark : .bookmark), systemImage: "bookmark")
                    }
                    Button { sheet = .collection(dua) } label: {
                        SwiftUI.Label(model.t(.collections), systemImage: "folder")
                    }
                } label: {
                    Image(systemName: "ellipsis").rotationEffect(.degrees(90))
                        .font(.system(size: 17, weight: .semibold))
                        .frame(width: 34, height: 34)
                        .modifier(GlassControl(radius: 10))
                        .frame(minWidth: 44, minHeight: 44)
                        .contentShape(Rectangle())
                }
                .accessibilityLabel(model.t(.options))
                Spacer()
                Button { sheet = .references(dua) } label: {
                    HStack(spacing: 5) {
                        Text(dua.reference)
                            .font(AdhkarTypography.label.font(language: model.language).monospacedDigit())
                            .environment(\.layoutDirection, .leftToRight)
                        Image(systemName: "chevron.down").font(.system(size: 12, weight: .medium))
                    }
                    .padding(.horizontal, 10)
                    .frame(minHeight: 32)
                    .modifier(GlassControl(radius: 10))
                    .frame(minHeight: 44)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(dua.reference + " · " + model.t(.notes))
            }
            ForEach(Array(document.arabic.enumerated()), id: \.offset) { _, paragraph in
                ReaderParagraph(paragraph: paragraph, notes: [:], language: "ar", size: CGFloat(model.preferences.arabicSize),
                                canCollapse: !horizontal) { _ in }
            }
            ForEach(Array(document.translation.enumerated()), id: \.offset) { _, paragraph in
                ReaderParagraph(paragraph: paragraph, notes: document.notes, language: catalog.selected.language,
                                size: CGFloat(model.preferences.translationSize), canCollapse: !horizontal) { footnote in
                    let refs = document.references.filter { $0.noteId == footnote.id }
                    if refs.count == 1, let reference = refs.first, let url = quranURL(reference) {
                        openURL(url)
                    } else {
                        note = NoteDetails(footnote, language: catalog.selected.language, catalog: catalog)
                    }
                }
            }
            if document.eveningTranslationMissing {
                Text(model.t(.eveningtranslationunavailable)).font(.footnote)
            }
            if !horizontal {
                VStack(spacing: 12) { repetitions(dua, document: document) }
                    .frame(maxWidth: .infinity)
            }
            Divider()
        }.padding(.vertical, 12)
    }

    @ViewBuilder
    private func repetitions(_ dua: IndexedDua, document: ReadingDua) -> some View {
        ForEach(Array(document.repetitions.enumerated()), id: \.offset) { position, step in
            let key = "\(dua.readingKey)/repeat-\(position)"
            let target = targets[key] ?? step.target.map { Int(truncating: $0) }
            let count = min(counts[key] ?? 0, target ?? Int.max)
            VStack(spacing: 4) {
                if step.label.name != "Repeat" { Text(model.t(step.label)).font(.caption) }
                if let starting = step.target, let alternate = step.alternateTarget {
                    Picker(model.t(.repeat), selection: Binding(
                        get: { target ?? Int(truncating: starting) },
                        set: { targets[key] = $0 }
                    )) {
                        ForEach([Int(truncating: starting), Int(truncating: alternate)], id: \.self) { option in
                            Text(model.t(.repetitiontarget).replacingOccurrences(of: "%d", with: String(option))).tag(option)
                        }
                    }.pickerStyle(.segmented)
                }
                HStack {
                    Button { changeCount(key, to: count - 1) } label: { counterIcon("minus") }
                        .buttonStyle(.plain)
                        .disabled(count == 0).accessibilityLabel(model.t(.decreaserepetitions))
                    Button { changeCount(key, to: count + 1) } label: {
                        Text(target.map { "\(count) / \($0)" } ?? String(count))
                            .monospacedDigit().frame(minWidth: 90)
                    }.modifier(NativeActionStyle()).disabled(count == (target ?? Int.max))
                    Button { resetKey = key } label: { counterIcon("arrow.counterclockwise") }
                        .buttonStyle(.plain)
                        .disabled(count == 0).accessibilityLabel(model.t(.reset))
                }
                .tint(readerAccent)
            }
        }
    }

    private func counterIcon(_ symbol: String) -> some View {
        Image(systemName: symbol)
            .font(.system(size: 12, weight: .medium))
            .frame(width: 26, height: 26)
            .modifier(GlassControl(radius: 13))
            .frame(minWidth: 44, minHeight: 44)
            .contentShape(Rectangle())
    }

    private func changeCount(_ key: String, to value: Int) {
        counts[key] = value
        UISelectionFeedbackGenerator().selectionChanged()
    }

    private func recordPosition() {
        if let current { model.update(model.service.recordReading(settings: model.preferences, key: current.readingKey)) }
    }

    private func toggleLayout() {
        headerMotion.reveal()
        scrollTarget = index
        model.update(model.service.setHorizontal(settings: model.preferences, horizontal: !horizontal))
    }

    private func go(to position: Int) {
        if horizontal {
            withAnimation { index = position }
        } else {
            headerMotion.reveal()
            scrollTarget = position
            scrollRequest += 1
        }
    }

    private func jump(_ dua: IndexedDua) {
        sheet = nil
        if let position = chapter.duas.firstIndex(where: { $0.readingKey == dua.readingKey }) { go(to: position) }
        else { replaceChapter(dua.route, key: dua.readingKey) }
    }

    private func moveChapter(_ delta: Int) {
        let target = chapterIndex + delta
        guard siblingChapters.indices.contains(target) else { return }
        replaceChapter(siblingChapters[target].route, key: nil)
    }

    private func replaceChapter(_ route: String, key: String?) {
        if !model.navigation.isEmpty { model.navigation[model.navigation.count - 1] = .reader(route: route, key: key) }
    }
}

struct ReaderParagraph: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.readingAccent) private var readingAccent
    let paragraph: Paragraph
    let notes: [String: Footnote]
    let language: String
    let size: CGFloat
    var canCollapse = false
    let onNote: (Footnote) -> Void
    @State private var expanded = false

    private var attributed: AttributedString {
        let result = NSMutableAttributedString(string: paragraph.text)
        for marker in paragraph.noteMarkers {
            let start = Int(marker.startUtf16), end = Int(marker.endUtf16)
            guard notes[marker.noteId] != nil, start >= 0, start < end, end <= result.length,
                  let url = URL(string: "adhkar-note://note/" + marker.noteId) else { continue }
            result.addAttribute(.link, value: url, range: NSRange(location: start, length: end - start))
        }
        return (try? AttributedString(result, including: \.uiKit)) ?? AttributedString(paragraph.text)
    }

    var body: some View {
        let collapsible = canCollapse && paragraph.text.count > 440
        VStack(alignment: .leading, spacing: 4) {
            ReadingText(attributed, language: language, size: size, direction: paragraph.direction)
                .fontWeight(paragraph.role == "heading" ? .semibold : .regular)
                .lineLimit(collapsible && !expanded ? 5 : nil)
                .textSelection(.enabled)
                .tint(readingAccent ?? model.accent)
                .environment(\.openURL, OpenURLAction { url in
                    guard url.scheme == "adhkar-note", let note = notes[url.lastPathComponent] else { return .systemAction }
                    onNote(note)
                    return .handled
                })
            if collapsible { Button(model.t(expanded ? .collapse : .expand)) { expanded.toggle() }.font(.footnote) }
        }.frame(maxWidth: .infinity, alignment: ["ar", "ur"].contains(language) ? .trailing : .leading)
    }
}

private struct NoteDetails: Identifiable {
    let note: Footnote
    let language: String
    let references: [SourceReference]

    init(_ note: Footnote, language: String, catalog: ReadingCatalog) {
        self.note = note
        self.language = language
        references = catalog.noteReferences(note: note)
    }

    var id: String { note.id }
}

private struct NotePopup: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    let details: NoteDetails

    var body: some View {
        ZStack {
            Color.black.opacity(0.42)
                .ignoresSafeArea()
                .onTapGesture { dismiss() }
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 14) {
                Text(model.t(.notes))
                    .font(AdhkarTypography.title.font(language: model.language))
                    .accessibilityAddTraits(.isHeader)
                ViewThatFits(in: .vertical) {
                    noteContent.fixedSize(horizontal: false, vertical: true)
                    ScrollView { noteContent }
                }
                .frame(maxHeight: 360, alignment: .topLeading)
                HStack {
                    Spacer()
                    Button(model.t(.close)) { dismiss() }
                        .modifier(NativeGlassButtonStyle())
                }
            }
            .padding(20)
            .frame(maxWidth: 420)
            .adhkarCard(fill: model.appColors.surface, radius: 22)
            .padding(.horizontal, 28)
            .accessibilityAddTraits(.isModal)
        }
        .environment(\.readingAccent, model.accent)
    }

    private var noteContent: some View {
        VStack(alignment: .leading, spacing: 12) {
            ReadingText(AttributedString(details.note.text), language: details.language,
                        size: CGFloat(details.language == "ar" ? model.preferences.arabicSize : model.preferences.translationSize),
                        direction: details.note.direction)
                .textSelection(.enabled)
            ForEach(Array(details.references.enumerated()), id: \.offset) { _, reference in
                if let url = quranURL(reference) {
                    Button {
                        dismiss()
                        openURL(url)
                    } label: { SwiftUI.Label(quranLocation(reference), systemImage: "arrow.up.right") }
                        .modifier(NativeGlassButtonStyle())
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private extension View {
    func adhkarNotePopup(_ details: Binding<NoteDetails?>) -> some View {
        fullScreenCover(item: details) { details in
            if #available(iOS 16.4, *) {
                NotePopup(details: details).presentationBackground(.clear)
            } else {
                NotePopup(details: details)
            }
        }
    }
}

struct ArticleView: View {
    @EnvironmentObject private var model: AdhkarModel
    let article: OpeningArticle
    let catalog: ReadingCatalog
    @State private var note: NoteDetails?

    var body: some View {
        let document = catalog.article(article: article)
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 18) {
                ForEach(Array(document.paragraphs.enumerated()), id: \.offset) { _, paragraph in
                    ReaderParagraph(paragraph: paragraph, notes: document.notes, language: document.language,
                                    size: CGFloat(document.language == "ar" ? model.preferences.arabicSize : model.preferences.translationSize)) {
                        note = NoteDetails($0, language: document.language, catalog: catalog)
                    }
                }
            }.padding()
        }
        .foregroundStyle(model.appColors.ink)
        .background { model.appColors.background.ignoresSafeArea() }
        .environment(\.readingAccent, model.accent)
        .navigationTitle(model.t(article.title))
        .adhkarNavigationBackground(model.appColors.chrome)
        .adhkarNotePopup($note)
    }
}

private func quranURL(_ reference: SourceReference) -> URL? {
    let verses = reference.firstAyah == reference.lastAyah ? String(reference.firstAyah) : "\(reference.firstAyah)-\(reference.lastAyah)"
    return URL(string: "https://quran.com/\(reference.surah)/\(verses)")
}

private func quranLocation(_ reference: SourceReference) -> String {
    let verses = reference.firstAyah == reference.lastAyah ? String(reference.firstAyah) : "\(reference.firstAyah)–\(reference.lastAyah)"
    return "\(reference.surah):\(verses)"
}

struct ReferencesView: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.dismiss) private var dismiss
    let catalog: ReadingCatalog
    let dua: IndexedDua
    @State private var note: NoteDetails?

    var body: some View {
        let document = catalog.dua(dua: dua)
        let notes = document.translation.flatMap(\.noteMarkers)
            .compactMap { document.notes[$0.noteId] }
            .reduce(into: [Footnote]()) { values, next in if !values.contains(where: { $0.id == next.id }) { values.append(next) } }
        NavigationStack {
            AdhkarPage(spacing: 10) {
                ForEach(notes, id: \.id) { item in
                    Button { note = NoteDetails(item, language: catalog.selected.language, catalog: catalog) } label: {
                        HStack(spacing: 12) {
                            ReadingText(item.text, language: catalog.selected.language, size: 14,
                                        baseFont: AdhkarTypography.body.font(language: model.language))
                                .lineLimit(3)
                                .frame(maxWidth: .infinity, alignment: .leading)
                            Image(systemName: "chevron.forward")
                                .font(.footnote.weight(.semibold))
                                .foregroundStyle(model.appColors.muted)
                        }
                        .padding(14)
                        .adhkarCard(fill: model.appColors.surface)
                    }.buttonStyle(.plain)
                }
                ForEach(Array(document.references.enumerated()), id: \.offset) { _, reference in
                    if let url = quranURL(reference) {
                        Link(destination: url) {
                            AdhkarRowLabel(title: reference.originalText.isEmpty ? quranLocation(reference) : reference.originalText,
                                           subtitle: "quran.com", icon: "book", trailing: "arrow.up.right")
                                .adhkarCard(fill: model.appColors.surface)
                        }.buttonStyle(.plain)
                    }
                }
                if notes.isEmpty && document.references.isEmpty {
                    Text(model.t(.empty))
                        .foregroundStyle(model.appColors.muted)
                        .frame(maxWidth: .infinity, alignment: .center)
                        .padding(16)
                }
            }
            .navigationTitle("\(model.t(.notes)) · \(dua.reference)").navigationBarTitleDisplayMode(.inline)
            .adhkarNavigationBackground(model.appColors.chrome)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(model.t(.close)) { dismiss() } } }
        }
        .adhkarSheet()
        .adhkarNotePopup($note)
    }
}

private extension View {
    @ViewBuilder func defaultScrollAnchorCompat() -> some View {
        if #available(iOS 17, *) { defaultScrollAnchor(.center) }
        else { self }
    }
}
