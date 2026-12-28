import AlAdhkar
import SwiftUI

struct AdhkarRoot: View {
    @EnvironmentObject private var model: AdhkarModel
    @State private var tab = 0

    var body: some View {
        Group {
            if let catalog = model.reading {
                if model.needsSetup {
                    SetupView()
                } else {
                    NavigationStack(path: $model.navigation) {
                        TabView(selection: $tab) {
                            CatalogHome(catalog: catalog)
                                .tabItem { SwiftUI.Label(model.t(.duatab), systemImage: "book") }
                                .tag(0)
                            LibraryView(catalog: catalog)
                                .tabItem { SwiftUI.Label(model.t(.library), systemImage: "books.vertical") }
                                .tag(1)
                            SettingsHome()
                                .tabItem { SwiftUI.Label(model.t(.settings), systemImage: "gearshape") }
                                .tag(2)
                        }
                        .navigationTitle(tab == 0 ? "" : model.t(tab == 1 ? .library : .settings))
                        .navigationBarTitleDisplayMode(.inline)
                        .toolbar(tab == 0 ? .hidden : .visible, for: .navigationBar)
                        .toolbarBackground(model.appColors.chrome, for: .navigationBar)
                        .navigationDestination(for: Destination.self) { destination in
                            Group {
                                switch destination {
                                case let .reader(route, key):
                                    if let chapter = catalog.index.chapter(route: route) {
                                        ReaderView(catalog: catalog, chapter: chapter, start: key).id(route)
                                    }
                                case let .article(id):
                                    if let article = catalog.articles.first(where: { $0.name == id }) {
                                        ArticleView(article: article, catalog: catalog)
                                    }
                                case let .preferences(page):
                                    PreferenceView(page: page)
                                case let .collection(index):
                                    CollectionView(catalog: catalog, index: index)
                                case .history:
                                    SavedEntriesView(catalog: catalog, bookmarks: false)
                                case .bookmarks:
                                    SavedEntriesView(catalog: catalog, bookmarks: true)
                                case .collections:
                                    CollectionsView()
                                case .search:
                                    CatalogSearch(catalog: catalog)
                                }
                            }
                            .toolbar(destination.isReader ? .hidden : .visible, for: .navigationBar)
                        }
                    }
                }
            } else if model.startupFailed {
                VStack(spacing: 16) {
                    Text(model.t(.loaderror))
                    Button(model.t(.retry)) { Task { await model.start() } }
                        .modifier(NativeActionStyle())
                }
            } else {
                Image("adhkar_calligraphy")
                    .resizable()
                    .scaledToFit()
                    .frame(width: 161, height: 161)
                    .foregroundStyle(model.accent)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(model.appColors.background)
                    .ignoresSafeArea()
                    .accessibilityLabel("Al-Adhkar")
            }
        }
        .task { await model.start() }
        .alert(model.notice ?? "", isPresented: Binding(
            get: { model.notice != nil }, set: { if !$0 { model.notice = nil } }
        )) { Button(model.t(.close), role: .cancel) {} }
    }
}

struct CatalogHome: View {
    @EnvironmentObject private var model: AdhkarModel
    @ScaledMetric(relativeTo: .body) private var openingHeight = 110.0
    let catalog: ReadingCatalog
    @State private var category = 0
    @State private var showingSource = false
    @State private var pendingRemoval: IndexedDuaChapter?

    private let categories: [AlAdhkar.Label] = [.introduction, .dailyadhkar, .topics, .favorites]

    var body: some View {
        GeometryReader { viewport in
            ScrollView {
                LazyVStack(spacing: 0, pinnedViews: [.sectionHeaders]) {
                    header
                    Section {
                        if category == 0 { openingCards }
                        else if category == 3 && visibleChapters.isEmpty { emptyFavorites }
                        else { chapterCards }
                    } header: {
                        categoriesBar
                    }
                }
            }
            .frame(width: viewport.size.width, height: viewport.size.height)
            .clipped()
        }
        .background { model.appColors.background.ignoresSafeArea(.container, edges: .bottom) }
        .background { model.appColors.chrome.ignoresSafeArea(.container, edges: .top) }
        .overlay(alignment: .bottomTrailing) {
            NavigationLink(value: Destination.search) {
                Image(systemName: "magnifyingglass")
                    .font(.system(size: 20, weight: .medium))
                    .frame(width: 48, height: 48)
                    .padding(-4)
            }
            .modifier(NativeGlassButtonStyle())
            .accessibilityLabel(model.t(.globalsearch))
            .padding(16)
        }
        .sheet(isPresented: $showingSource) { SourceView(catalog: catalog) }
        .alert(model.t(.removefromfavorites), isPresented: Binding(
            get: { pendingRemoval != nil }, set: { if !$0 { pendingRemoval = nil } }
        ), presenting: pendingRemoval) { chapter in
            Button(model.t(.remove), role: .destructive) { toggle(chapter) }
            Button(model.t(.cancel), role: .cancel) {}
        } message: { chapter in
            Text(catalog.title(chapter: chapter))
        }
    }

    private var header: some View {
        VStack(spacing: 10) {
            Image("adhkar_calligraphy")
                .resizable().scaledToFit()
                .frame(width: 92, height: 92)
                .foregroundStyle(model.accent)
                .accessibilityLabel("Al-Adhkar")
            Text(model.t(.homesubtitle))
                .font(AdhkarTypography.section.font(language: model.language))
                .multilineTextAlignment(.center)
                .frame(maxWidth: 420)
            Button { showingSource = true } label: {
                SwiftUI.Label(model.t(.source), systemImage: "info.circle")
                    .font(AdhkarTypography.label.font(language: model.language))
            }
            .modifier(NativeGlassButtonStyle())
        }
        .padding(.top, 20)
        .padding(.horizontal, 24)
        .padding(.bottom, 8)
        .frame(maxWidth: .infinity)
        .background(model.appColors.chrome)
    }

    private var categoriesBar: some View {
        HStack(spacing: 4) {
            ForEach(categories.indices, id: \.self) { index in
                Button {
                    withAnimation(.easeInOut(duration: 0.18)) { category = index }
                } label: {
                    Text(model.t(categories[index]))
                        .font(AdhkarTypography.label.font(language: model.language))
                        .multilineTextAlignment(.center)
                        .lineLimit(2)
                        .minimumScaleFactor(0.82)
                        .foregroundStyle(category == index ? model.appColors.onAccentFill : model.appColors.muted)
                        .padding(.horizontal, 4)
                        .padding(.vertical, 6)
                        .frame(maxWidth: .infinity, minHeight: 40)
                        .background(category == index ? model.appColors.accentFill : Color.clear, in: Capsule())
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(category == index ? .isSelected : [])
            }
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 4)
        .background(model.appColors.chrome)
        .overlay(alignment: .bottom) { model.appColors.outline.opacity(0.45).frame(height: 1) }
    }

    private var openingCards: some View {
        OpeningCardGrid {
            ForEach(catalog.articles, id: \.name) { article in
                NavigationLink(value: Destination.article(article.name)) {
                    VStack(spacing: 6) {
                        articleArtwork(article)
                        ReadingText(model.t(article.title), language: model.language, size: 15, centered: true,
                                    baseFont: AdhkarTypography.row.font(language: model.language))
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .padding(.horizontal, 8)
                    .padding(.vertical, 12)
                    .frame(maxWidth: .infinity, minHeight: openingHeight, maxHeight: .infinity)
                    .adhkarCard()
                }.buttonStyle(.plain)
            }
        }
        .padding(16)
        .padding(.bottom, 64)
    }

    @ViewBuilder
    private func articleArtwork(_ article: OpeningArticle) -> some View {
        if article == .prophetstasbih {
            Image("muhammad_pbuh").resizable().scaledToFit()
                .frame(width: 32, height: 32)
                .foregroundStyle(model.accent)
                .accessibilityHidden(true)
        } else {
            let symbol: String = switch article {
            case .preface: "book"
            case .repentance: "repeat"
            case .goodmanners: "heart"
            default: "star"
            }
            Image(systemName: symbol).font(.system(size: 26, weight: .medium))
                .foregroundStyle(model.accent)
                .frame(width: 32, height: 32)
                .accessibilityHidden(true)
        }
    }

    private var visibleChapters: [IndexedDuaChapter] {
        switch category {
        case 1: catalog.index.chapters.filter { $0.category == .daily }
        case 2: catalog.index.chapters.filter { $0.category == .general }
        default: model.preferences.favoriteChapterIds.compactMap { catalog.index.chapter(route: $0) }
            .filter { $0.category == .general }
        }
    }

    private var chapterCards: some View {
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 288), spacing: 12)], spacing: 12) {
            ForEach(visibleChapters, id: \.route) { chapter in
                ChapterRow(catalog: catalog, chapter: chapter, onFavorite: chapter.category == .general ? {
                    if category == 3 { pendingRemoval = chapter }
                    else { toggle(chapter) }
                } : nil)
            }
        }
        .padding(16)
        .padding(.bottom, 64)
    }

    private var emptyFavorites: some View {
        VStack(spacing: 16) {
            Image(systemName: "star").font(.system(size: 48, weight: .light)).accessibilityHidden(true)
            Text(model.t(.nofavoritechapters))
                .font(AdhkarTypography.body.font(language: model.language))
                .multilineTextAlignment(.center)
        }
        .foregroundStyle(model.appColors.muted)
        .padding(32)
        .frame(maxWidth: .infinity, minHeight: 220)
    }

    private func toggle(_ chapter: IndexedDuaChapter) {
        let active = model.preferences.favoriteChapterIds.contains(chapter.route)
        model.update(model.service.favorite(settings: model.preferences, route: chapter.route, active: !active))
    }
}

private struct OpeningCardGrid: Layout {
    private let spacing: CGFloat = 12

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        guard !subviews.isEmpty else { return .zero }
        let width = proposal.width.flatMap { $0.isFinite ? $0 : nil }
            ?? (subviews.map { $0.sizeThatFits(.unspecified).width }.max() ?? 0) * 2 + spacing
        let cell = sizeForCard(width: width, subviews: subviews)
        let rows = CGFloat((subviews.count + 1) / 2)
        return CGSize(width: width, height: rows * cell.height + (rows - 1) * spacing)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let cell = sizeForCard(width: bounds.width, subviews: subviews)
        for (index, view) in subviews.enumerated() {
            view.place(at: CGPoint(
                x: bounds.minX + CGFloat(index % 2) * (cell.width + spacing) + cell.width / 2,
                y: bounds.minY + CGFloat(index / 2) * (cell.height + spacing) + cell.height / 2
            ), anchor: .center, proposal: ProposedViewSize(cell))
        }
    }

    private func sizeForCard(width: CGFloat, subviews: Subviews) -> CGSize {
        let width = max(0, (width - spacing) / 2)
        let proposal = ProposedViewSize(width: width, height: nil)
        return CGSize(width: width, height: subviews.map { $0.sizeThatFits(proposal).height }.max() ?? 0)
    }
}

struct ChapterRow: View {
    @EnvironmentObject private var model: AdhkarModel
    let catalog: ReadingCatalog
    let chapter: IndexedDuaChapter
    var onFavorite: (() -> Void)? = nil

    private var daily: Bool { chapter.category == .daily }
    private var active: Bool { model.preferences.favoriteChapterIds.contains(chapter.route) }

    var body: some View {
        HStack(spacing: 0) {
            NavigationLink(value: Destination.reader(route: chapter.route, key: nil)) {
                HStack(spacing: 12) {
                    ZStack {
                        Image("chapter_medallion").resizable().scaledToFit().foregroundStyle(model.accent)
                        Text(chapter.number)
                            .font(AdhkarTypography.label.font(language: model.language).monospacedDigit())
                            .foregroundStyle(model.appColors.onAccent)
                    }
                    .frame(width: 36, height: 36)
                    VStack(spacing: 2) {
                        if daily {
                            Image(systemName: chapter.number == "1" ? "sunrise" : "moon.stars")
                                .symbolRenderingMode(.monochrome)
                                .font(.system(size: 26, weight: .medium))
                                .foregroundStyle(model.accent)
                                .frame(width: 32, height: 32)
                                .padding(.bottom, 4)
                                .accessibilityHidden(true)
                        }
                        ReadingText(chapter.arabicTitle, language: "ar", size: 20, centered: true)
                        if daily && model.language != "ar" {
                            Text(catalog.title(chapter: chapter))
                                .font(AdhkarTypography.row.font(language: model.language))
                                .multilineTextAlignment(.center)
                        } else if catalog.selected.language != "ar" {
                            ReadingText(catalog.title(chapter: chapter), language: catalog.selected.language, size: 15,
                                        centered: true, baseFont: .subheadline.weight(.semibold))
                        }
                    }
                    .frame(maxWidth: .infinity)
                    if onFavorite == nil { Color.clear.frame(width: 36, height: 1).accessibilityHidden(true) }
                }
                .padding(.leading, 8)
                .padding(.trailing, onFavorite == nil ? 8 : 0)
                .padding(.vertical, 12)
                .frame(minHeight: daily ? 144 : 64)
                .contentShape(Rectangle())
            }.buttonStyle(.plain)
            if let onFavorite {
                Button(action: onFavorite) {
                    Image(systemName: active ? "star.fill" : "star")
                        .foregroundStyle(active ? model.accent : model.appColors.muted)
                        .frame(width: 48, height: 48)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(model.t(active ? .removefromfavorites : .addtofavorites))
            }
        }
        .adhkarCard()
    }
}

private extension Destination {
    var isReader: Bool {
        if case .reader = self { return true }
        return false
    }
}

struct CatalogSearch: View {
    @EnvironmentObject private var model: AdhkarModel
    let catalog: ReadingCatalog
    @State private var query = ""

    var body: some View {
        AdhkarPage {
            let matches = catalog.find(query: query, chapter: nil)
            if !query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && matches.isEmpty {
                Text(model.t(.noresults)).foregroundStyle(model.appColors.muted)
                    .frame(maxWidth: .infinity).padding(16)
            }
            ForEach(matches, id: \.chapter.route) { match in
                ChapterRow(catalog: catalog, chapter: match.chapter)
                ForEach(match.duas, id: \.readingKey) { dua in
                    Button { model.open(dua) } label: {
                        EntryCaption(catalog: catalog, dua: dua)
                            .padding(16)
                            .adhkarCard()
                    }.buttonStyle(.plain)
                }
            }
        }
        .navigationTitle(model.t(.globalsearch))
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: Text(model.t(.search)))
    }
}

struct EntryCaption: View {
    @EnvironmentObject private var model: AdhkarModel
    let catalog: ReadingCatalog
    let dua: IndexedDua

    var body: some View {
        let document = catalog.dua(dua: dua)
        VStack(alignment: .leading, spacing: 10) {
            Text(dua.reference)
                .font(AdhkarTypography.label.font(language: model.language).monospacedDigit())
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(model.appColors.chrome, in: RoundedRectangle(cornerRadius: 8))
            if let snippet = document.translation.first(where: { $0.role == "translation" })?.text {
                ReadingText(snippet, language: catalog.selected.language, size: 14).lineLimit(4)
            } else if let snippet = document.arabic.first?.text {
                ReadingText(snippet, language: "ar", size: 18).lineLimit(4)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .contentShape(Rectangle())
    }
}

struct SourceView: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.dismiss) private var dismiss
    let catalog: ReadingCatalog

    var body: some View {
        NavigationStack {
            AdhkarPage(spacing: 16) {
                if let edition = catalog.selected.edition {
                    VStack(alignment: .leading, spacing: 10) {
                        ReadingText(edition.title, language: catalog.selected.language, size: 17,
                                    baseFont: AdhkarTypography.section.font(language: model.language))
                        if !edition.editionStatement.isEmpty {
                            ReadingText(edition.editionStatement, language: catalog.selected.language, size: 14,
                                        baseFont: AdhkarTypography.body.font(language: model.language))
                                .foregroundStyle(model.appColors.muted)
                        }
                        ForEach(Array(edition.credits.enumerated()), id: \.offset) { _, credit in
                            ReadingText(credit.name, language: catalog.selected.language, size: 14,
                                        baseFont: AdhkarTypography.body.font(language: model.language))
                        }
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .adhkarCard(fill: model.appColors.surface)
                    if let source = URL(string: edition.sourceUrl) {
                        Link(destination: source) {
                            SwiftUI.Label(model.t(.sourceprovider), systemImage: "arrow.up.right")
                                .font(AdhkarTypography.label.font(language: model.language))
                                .padding(.horizontal, 16)
                                .frame(minHeight: 44)
                                .modifier(GlassControl(tint: model.appColors.accentFill.opacity(0.28)))
                        }.buttonStyle(.plain)
                            .foregroundStyle(model.accent)
                    }
                }
            }
            .navigationTitle(model.t(.source)).navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(model.t(.close)) { dismiss() } } }
        }
    }
}
