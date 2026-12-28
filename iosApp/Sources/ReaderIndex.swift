import AlAdhkar
import SwiftUI

struct ReaderIndex: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.dismiss) private var dismiss
    let catalog: ReadingCatalog
    let chapter: IndexedDuaChapter
    let selectedKey: String?
    let select: (IndexedDua) -> Void

    @State private var level = 1
    @State private var category: DuaCategory?
    @State private var selectedChapter: IndexedDuaChapter?
    @State private var search = ""

    private let levels: [AlAdhkar.Label] = [.navigatorcategory, .chapter, .navigatornumber]
    private var activeChapter: IndexedDuaChapter { selectedChapter ?? chapter }
    private var activeCategory: DuaCategory { category ?? chapter.category }

    var body: some View {
        NavigationStack {
            AdhkarPage(spacing: 10) {
                AdhkarSearchField(query: $search, title: model.t(.search))
                if !search.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                    let results = catalog.find(query: search, chapter: level == 2 ? activeChapter : nil)
                    ForEach(results, id: \.chapter.route) { match in
                        AdhkarSection(title: match.title) {
                            ForEach(match.duas.isEmpty ? Array(match.chapter.duas.prefix(1)) : match.duas, id: \.readingKey) { entry in
                                entryButton(entry)
                            }
                        }
                    }
                    if results.isEmpty {
                        Text(model.t(.noresults))
                            .foregroundStyle(model.appColors.muted)
                            .frame(maxWidth: .infinity)
                            .padding(16)
                    }
                } else {
                    results
                }
            }
            .safeAreaInset(edge: .top, spacing: 0) { selectors }
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle(model.t(.navigatornumber)).navigationBarTitleDisplayMode(.inline)
            .adhkarNavigationBackground(model.appColors.chrome)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(model.t(.close)) { dismiss() } } }
        }
        .adhkarSheet()
    }

    private var selectors: some View {
        HStack(spacing: 8) {
            ForEach(levels.indices, id: \.self) { index in
                let active = index == level
                Button { level = index } label: {
                    Text(model.t(levels[index]))
                        .font(AdhkarTypography.label.font(language: model.language))
                        .foregroundStyle(active ? model.appColors.onAccentFill : model.appColors.ink)
                        .multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity, minHeight: 40)
                        .background(active ? model.appColors.accentFill : .clear, in: RoundedRectangle(cornerRadius: 12))
                        .modifier(GlassControl(radius: 12))
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(active ? .isSelected : [])
            }
        }
        .padding(.horizontal, 16)
        .padding(.bottom, 8)
        .background(model.appColors.chrome)
    }

    @ViewBuilder
    private var results: some View {
        switch level {
        case 0:
            ForEach(DuaCategory.entries, id: \.number) { item in
                Button {
                    category = item
                    selectedChapter = catalog.index.chapters.first { $0.category == item }
                    level = 1
                } label: {
                    indexRow(model.t(item.title), reference: "\(item.number)", active: item == activeCategory, next: true)
                }.buttonStyle(.plain)
            }
        case 1:
            ForEach(catalog.index.chapters.filter { $0.category == activeCategory }, id: \.route) { item in
                Button {
                    selectedChapter = item
                    level = 2
                } label: {
                    indexRow(catalog.title(chapter: item), reference: item.reference,
                             active: item.route == activeChapter.route, next: true)
                }.buttonStyle(.plain)
            }
        default:
            AdhkarSection(title: catalog.title(chapter: activeChapter)) {
                ForEach(activeChapter.duas, id: \.readingKey, content: entryButton)
            }
        }
    }

    private func entryButton(_ entry: IndexedDua) -> some View {
        Button { select(entry) } label: {
            indexRow(model.t(.duaordinal).replacingOccurrences(of: "%d", with: String(entry.number)),
                     reference: entry.reference, active: entry.readingKey == selectedKey, next: false)
        }.buttonStyle(.plain)
    }

    private func indexRow(_ title: String, reference: String, active: Bool, next: Bool) -> some View {
        HStack(spacing: 12) {
            Text(reference)
                .font(AdhkarTypography.label.font(language: model.language).monospacedDigit())
                .foregroundStyle(model.accent)
                .environment(\.layoutDirection, .leftToRight)
            ReadingText(title, language: model.language, size: 15, baseFont: .subheadline.weight(.semibold))
                .frame(maxWidth: .infinity, alignment: .leading)
            if active {
                Image(systemName: "checkmark").foregroundStyle(model.accent).accessibilityHidden(true)
            } else if next {
                Image(systemName: "chevron.forward").foregroundStyle(model.appColors.muted).accessibilityHidden(true)
            }
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
        .frame(minHeight: 48)
        .adhkarCard(fill: active ? model.appColors.chrome : model.appColors.surface)
        .accessibilityAddTraits(active ? .isSelected : [])
    }
}
