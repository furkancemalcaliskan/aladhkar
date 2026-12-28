import AlAdhkar
import SwiftUI

struct LibraryView: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.horizontalSizeClass) private var horizontalSize
    let catalog: ReadingCatalog
    @State private var bookmark: IndexedDua?
    @State private var creatingCollection = false

    var body: some View {
        AdhkarPage(spacing: 30) {
            let history = model.preferences.history.compactMap { catalog.index.savedDua(key: $0) }
            let bookmarks = model.preferences.bookmarks.compactMap { catalog.index.savedDua(key: $0) }
            let collections = model.preferences.collections

            librarySection(model.t(.continuereading), icon: "clock.arrow.circlepath", destination: history.isEmpty ? nil : .history) {
                if history.isEmpty { empty(model.t(.noreadinghistory)) }
                else {
                    previews(Array(history.prefix(previewLimit)), id: \.readingKey) { dua in
                        Button { model.open(dua) } label: {
                            previewEntry(dua, history: true, active: dua.readingKey == history.first?.readingKey)
                        }.buttonStyle(.plain)
                    }
                }
            }
            librarySection(model.t(.bookmarks), icon: "bookmark", destination: bookmarks.isEmpty ? nil : .bookmarks) {
                if bookmarks.isEmpty { empty(model.t(.nobookmarks)) }
                else {
                    previews(Array(bookmarks.prefix(previewLimit)), id: \.readingKey) { dua in
                        Button { bookmark = dua } label: { previewEntry(dua, history: false) }
                            .buttonStyle(.plain)
                    }
                }
            }
            librarySection(model.t(.mycollections), icon: "books.vertical", destination: collections.isEmpty ? nil : .collections) {
                if collections.isEmpty {
                    VStack(spacing: 12) {
                        Text(model.t(.nocollections))
                            .font(AdhkarTypography.body.font(language: model.language))
                            .foregroundStyle(model.appColors.muted)
                        Button { creatingCollection = true } label: {
                            SwiftUI.Label(model.t(.newcollection), systemImage: "plus")
                        }.modifier(NativeActionStyle())
                    }
                    .padding(20)
                    .frame(maxWidth: .infinity)
                    .adhkarCard()
                } else {
                    previews(Array(collections.enumerated().prefix(previewLimit)), id: \.offset) { index, collection in
                        NavigationLink(value: Destination.collection(index)) {
                            HStack {
                                CollectionRow(collection: collection)
                                Spacer(minLength: 0)
                                chevron
                            }
                            .padding(.horizontal, 14)
                            .padding(.vertical, 12)
                            .contentShape(Rectangle())
                        }.buttonStyle(.plain)
                    }
                }
            }
        }
        .sheet(isPresented: $creatingCollection) { CollectionEditor(index: nil) }
        .sheet(isPresented: Binding(get: { bookmark != nil }, set: { if !$0 { bookmark = nil } })) {
            if let bookmark { BookmarkEditor(dua: bookmark, openInReader: true) }
        }
    }

    private var previewLimit: Int { horizontalSize == .regular ? 4 : 3 }

    private var chevron: some View {
        Image(systemName: "chevron.forward")
            .font(.system(size: 14, weight: .semibold))
            .foregroundStyle(model.appColors.muted)
            .accessibilityHidden(true)
    }

    private func librarySection<Content: View>(
        _ title: String, icon: String, destination: Destination?, @ViewBuilder content: () -> Content
    ) -> some View {
        VStack(spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: icon)
                    .font(.system(size: 20))
                    .frame(width: 24, height: 24)
                    .foregroundStyle(model.accent)
                    .accessibilityHidden(true)
                Text(title)
                    .font(AdhkarTypography.row.font(language: model.language))
                    .accessibilityAddTraits(.isHeader)
                Spacer(minLength: 0)
                if let destination {
                    NavigationLink(value: destination) {
                        HStack(spacing: 4) {
                            Text(model.t(.viewall)).font(AdhkarTypography.label.font(language: model.language))
                            chevron
                        }
                    }.modifier(NativeGlassButtonStyle())
                }
            }
            content()
        }
    }

    @ViewBuilder
    private func previews<Item, ID: Hashable, ItemView: View>(
        _ items: [Item], id: KeyPath<Item, ID>, @ViewBuilder row: @escaping (Item) -> ItemView
    ) -> some View {
        if horizontalSize == .regular {
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 10), count: 2), spacing: 10) {
                ForEach(items, id: id) { item in row(item).adhkarCard(fill: model.appColors.chrome.opacity(0.5)) }
            }
        } else {
            VStack(spacing: 0) {
                ForEach(Array(items.enumerated()), id: \.offset) { index, item in
                    if index > 0 { model.appColors.outline.opacity(0.3).frame(height: 1) }
                    row(item)
                }
            }.adhkarCard(fill: model.appColors.chrome.opacity(0.5))
        }
    }

    private func empty(_ text: String) -> some View {
        Text(text)
            .font(AdhkarTypography.body.font(language: model.language))
            .foregroundStyle(model.appColors.muted)
            .multilineTextAlignment(.center)
            .padding(20)
            .frame(maxWidth: .infinity)
            .adhkarCard()
    }

    private func previewEntry(_ dua: IndexedDua, history: Bool, active: Bool = false) -> some View {
        let title = catalog.index.chapter(route: dua.route).map { catalog.title(chapter: $0) } ?? model.t(.dua)
        return VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 16) {
                Image(systemName: history ? "book" : "bookmark")
                    .font(.system(size: active ? 20 : 18))
                    .foregroundStyle(active ? model.appColors.onAccentFill : model.appColors.ink)
                    .frame(width: 42, height: 42)
                    .background(active ? model.appColors.accentFill : model.appColors.outline.opacity(0.28),
                                in: RoundedRectangle(cornerRadius: 12))
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 3) {
                    Text(history ? dua.reference : title)
                        .font(AdhkarTypography.row.font(language: model.language))
                        .lineLimit(1)
                    Text(history ? title : dua.reference)
                        .font(AdhkarTypography.body.font(language: model.language))
                        .foregroundStyle(model.appColors.muted)
                        .lineLimit(1)
                }
                Spacer(minLength: 0)
                if !active { chevron }
            }
            if !history, let note = model.preferences.bookmarkNotes[dua.readingKey], !note.isEmpty {
                Text(note)
                    .font(AdhkarTypography.caption.font(language: model.language))
                    .foregroundStyle(model.appColors.muted)
                    .lineLimit(2)
                    .padding(.leading, 58)
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(active ? model.appColors.chrome : .clear)
        .contentShape(Rectangle())
    }
}

struct SavedEntriesView: View {
    @EnvironmentObject private var model: AdhkarModel
    let catalog: ReadingCatalog
    let bookmarks: Bool
    @State private var edit: EditMode = .inactive
    @State private var selected: Set<String> = []
    @State private var confirm = false
    @State private var noteDua: IndexedDua?

    private var keys: [String] { bookmarks ? model.preferences.bookmarks : model.preferences.history }
    private var title: AlAdhkar.Label { bookmarks ? .bookmarks : .history }

    var body: some View {
        List(selection: $selected) {
            if keys.isEmpty {
                Text(model.t(bookmarks ? .nobookmarks : .noreadinghistory)).foregroundStyle(.secondary)
            }
            ForEach(keys, id: \.self) { key in
                if let dua = catalog.index.savedDua(key: key) {
                    VStack(alignment: .leading, spacing: 5) {
                        Button { model.open(dua) } label: { EntryCaption(catalog: catalog, dua: dua) }
                            .buttonStyle(.plain).disabled(edit.isEditing)
                        if bookmarks, let note = model.preferences.bookmarkNotes[key], !note.isEmpty {
                            Text(note).font(.footnote).foregroundStyle(.secondary).lineLimit(2)
                        }
                    }
                    .padding(16)
                    .adhkarCard()
                    .adhkarListRow()
                    .tag(key)
                    .swipeActions {
                        Button(role: .destructive) { remove(key) } label: {
                            SwiftUI.Label(model.t(.delete_), systemImage: "trash")
                        }
                        if bookmarks {
                            Button { noteDua = dua } label: { SwiftUI.Label(model.t(.bookmarknote), systemImage: "note.text") }
                        }
                    }
                }
            }
        }
        .adhkarList()
        .environment(\.editMode, $edit)
        .navigationTitle(model.t(title))
        .toolbar {
            if !keys.isEmpty {
                ToolbarItemGroup(placement: .primaryAction) {
                    if bookmarks {
                        Button(model.t(edit.isEditing ? .done : .edit)) {
                            edit = edit.isEditing ? .inactive : .active
                            if !edit.isEditing { selected.removeAll() }
                        }
                    }
                    Button(role: .destructive) { confirm = true } label: {
                        SwiftUI.Label(model.t(.delete_), systemImage: "trash")
                    }
                }
            }
        }
        .confirmationDialog(model.t(bookmarks ? (selected.isEmpty ? .clearbookmarks : .deleteselectedbookmarks) : .clearhistory),
                            isPresented: $confirm, titleVisibility: .visible) {
            Button(model.t(.delete_), role: .destructive) {
                if !bookmarks { model.update(model.service.clearHistory(settings: model.preferences)) }
                else if selected.isEmpty { model.update(model.service.clearBookmarks(settings: model.preferences)) }
                else {
                    let next = selected.reduce(model.preferences) {
                        model.service.bookmark(settings: $0, key: $1, active: false)
                    }
                    model.update(next)
                }
                selected.removeAll()
                edit = .inactive
            }
            Button(model.t(.cancel), role: .cancel) {}
        }
        .sheet(isPresented: Binding(get: { noteDua != nil }, set: { if !$0 { noteDua = nil } })) {
            if let noteDua { BookmarkEditor(dua: noteDua) }
        }
    }

    private func remove(_ key: String) {
        if bookmarks { model.bookmark(key, active: false) }
        else { model.update(model.service.removeHistory(settings: model.preferences, key: key)) }
    }
}

struct BookmarkEditor: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.dismiss) private var dismiss
    let dua: IndexedDua
    var openInReader = false
    @State private var note = ""

    private var key: String { dua.readingKey }
    private var saved: Bool { model.preferences.bookmarks.contains(key) }

    var body: some View {
        NavigationStack {
            AdhkarPage(spacing: 16) {
                AdhkarSection(title: model.t(.bookmarknote)) {
                    TextField(model.t(.notehint), text: $note,
                              prompt: Text(model.t(.notehint)).foregroundColor(model.appColors.muted),
                              axis: .vertical)
                        .lineLimit(4...8)
                        .textFieldStyle(.plain)
                        .font(AdhkarTypography.body.font(language: model.language))
                        .padding(15)
                        .adhkarCard(fill: model.appColors.surface)
                }
                if openInReader {
                    Button(model.t(.openinreader)) {
                        dismiss()
                        model.open(dua)
                    }.modifier(NativeGlassButtonStyle())
                }
                if saved {
                    Button(model.t(.removebookmark), role: .destructive) {
                        model.bookmark(key, active: false)
                        dismiss()
                    }.modifier(NativeGlassButtonStyle())
                }
            }
            .scrollDismissesKeyboard(.interactively)
            .adhkarNavigationBackground(model.appColors.chrome)
            .navigationTitle(dua.reference).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(model.t(.cancel)) { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(model.t(saved ? .save : .bookmark)) {
                        let marked = model.service.bookmark(settings: model.preferences, key: key, active: true)
                        model.update(model.service.bookmarkNote(settings: marked, key: key, note: note))
                        dismiss()
                    }
                }
            }
            .onAppear { note = model.preferences.bookmarkNotes[key] ?? "" }
        }
        .adhkarSheet()
    }
}

private enum CollectionStyle {
    static let colors = ["#000000", "#2D2F3A", "#2F3B3B", "#003F2F", "#3B1C32", "#3D1E6D",
                         "#0f4d8f", "#7a422c", "#5e2e5e", "#75692e", "#6e2b2b"]
    static let icons: [(String, String)] = [
        ("reading", "book"), ("growth", "leaf"), ("day", "sun.max"), ("devotion", "heart"),
        ("saved", "bookmark"), ("reflection", "brain.head.profile"), ("night", "moon.stars"),
        ("protection", "shield"), ("favorite", "star"), ("learning", "graduationcap"), ("recitation", "mic")
    ]

    static func color(_ hex: String?) -> Color {
        guard let hex, let rgb = UInt32(hex.dropFirst(), radix: 16) else { return Color(rgb: 0x505447) }
        return Color(rgb: rgb)
    }

    static func symbol(_ key: String?) -> String { icons.first { $0.0 == key }?.1 ?? "folder" }
}

private struct CollectionRow: View {
    let collection: EntryCollection
    @EnvironmentObject private var model: AdhkarModel

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: CollectionStyle.symbol(collection.icon))
                .foregroundStyle(.white).frame(width: 42, height: 42)
                .background(CollectionStyle.color(collection.color), in: RoundedRectangle(cornerRadius: 10))
            VStack(alignment: .leading, spacing: 4) {
                Text(collection.name)
                    .font(AdhkarTypography.row.font(language: model.language))
                if !collection.description_.isEmpty {
                    Text(collection.description_).font(.caption).foregroundStyle(.secondary).lineLimit(2)
                }
                Text(model.t(.duacount).replacingOccurrences(of: "%d", with: String(collection.entries.count)))
                    .font(.caption).foregroundStyle(.secondary)
            }
        }
    }
}

struct CollectionsView: View {
    @EnvironmentObject private var model: AdhkarModel
    @State private var create = false
    @State private var search = ""

    var body: some View {
        List {
            if model.preferences.collections.isEmpty { Text(model.t(.nocollections)).foregroundStyle(.secondary) }
            ForEach(Array(model.preferences.collections.enumerated()), id: \.offset) { index, item in
                if search.isEmpty || item.name.localizedCaseInsensitiveContains(search) ||
                    item.description_.localizedCaseInsensitiveContains(search) {
                    NavigationLink(value: Destination.collection(index)) {
                        CollectionRow(collection: item).padding(14).frame(maxWidth: .infinity, alignment: .leading).adhkarCard()
                    }.buttonStyle(.plain)
                        .adhkarListRow()
                }
            }
        }
        .adhkarList()
        .navigationTitle(model.t(.mycollections))
        .searchable(text: $search, prompt: Text(model.t(.globalsearch)))
        .toolbar { ToolbarItem(placement: .primaryAction) {
            Button { create = true } label: { SwiftUI.Label(model.t(.newcollection), systemImage: "plus") }
        } }
        .sheet(isPresented: $create) { CollectionEditor(index: nil) }
    }
}

struct CollectionView: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.dismiss) private var dismiss
    let catalog: ReadingCatalog
    let index: Int
    @State private var edit = false
    @State private var delete = false

    private var item: EntryCollection? {
        model.preferences.collections.indices.contains(index) ? model.preferences.collections[index] : nil
    }

    var body: some View {
        List {
            if let item {
                Section {
                    VStack(alignment: .leading, spacing: 10) {
                        CollectionRow(collection: item)
                        if item.updatedAt > 0 {
                            Text(model.service.shortDateTime(epochMillis: item.updatedAt)).font(.caption)
                                .foregroundStyle(model.appColors.muted)
                        }
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .adhkarCard()
                    .adhkarListRow()
                }
                if item.entries.isEmpty { Text(model.t(.nocollectionitems)).foregroundStyle(.secondary) }
                ForEach(item.entries, id: \.self) { key in
                    if let dua = catalog.index.savedDua(key: key) {
                        Button { model.open(dua) } label: {
                            EntryCaption(catalog: catalog, dua: dua).padding(16).adhkarCard()
                        }
                            .buttonStyle(.plain)
                            .adhkarListRow()
                            .swipeActions {
                                Button(role: .destructive) {
                                    model.update(model.service.collectionMembership(settings: model.preferences, index: Int32(index), key: key, active: false))
                                } label: { SwiftUI.Label(model.t(.removefromcollection), systemImage: "trash") }
                            }
                    }
                }
            }
        }
        .adhkarList()
        .navigationTitle(item?.name ?? model.t(.collections))
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Menu {
                    Button { edit = true } label: { SwiftUI.Label(model.t(.editcollection), systemImage: "pencil") }
                    Button(role: .destructive) { delete = true } label: {
                        SwiftUI.Label(model.t(.delete_), systemImage: "trash")
                    }
                } label: { Image(systemName: "ellipsis.circle").accessibilityLabel(model.t(.options)) }
            }
        }
        .sheet(isPresented: $edit) { if let item { CollectionEditor(index: index, item: item) } }
        .confirmationDialog(model.t(.deletecollection), isPresented: $delete, titleVisibility: .visible) {
            Button(model.t(.delete_), role: .destructive) {
                dismiss()
                model.update(model.service.removeCollection(settings: model.preferences, index: Int32(index)))
            }
        } message: { Text(model.t(.deletecollectionmessage)) }
    }
}

struct CollectionMembership: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.dismiss) private var dismiss
    let dua: IndexedDua
    @State private var draft: Set<Int>?
    @State private var search = ""
    @State private var create = false

    private var initial: Set<Int> {
        Set(model.preferences.collections.indices.filter {
            model.preferences.collections[$0].entries.contains(dua.readingKey)
        })
    }

    private var chosen: Set<Int> { draft ?? initial }

    var body: some View {
        NavigationStack {
            AdhkarPage(spacing: 12) {
                AdhkarSection(title: model.t(.selectcollections)) {
                    if model.preferences.collections.isEmpty {
                        Text(model.t(.nocollections))
                            .foregroundStyle(model.appColors.muted)
                            .frame(maxWidth: .infinity)
                            .padding(20)
                            .adhkarCard(fill: model.appColors.surface)
                    } else {
                        AdhkarSearchField(query: $search, title: model.t(.globalsearch))
                        let matching = model.preferences.collections.enumerated().filter {
                            search.isEmpty || $0.element.name.localizedCaseInsensitiveContains(search)
                        }
                        if matching.isEmpty {
                            Text(model.t(.noresults)).foregroundStyle(model.appColors.muted)
                                .frame(maxWidth: .infinity)
                                .padding(12)
                        }
                        ForEach(matching, id: \.offset) { index, collection in
                            membershipRow(index: index, collection: collection)
                        }
                    }
                    Button { create = true } label: {
                        SwiftUI.Label(model.t(.newcollection), systemImage: "folder.badge.plus")
                            .frame(maxWidth: .infinity, minHeight: 34)
                    }
                    .modifier(NativeGlassButtonStyle())
                }
            }
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle(model.t(.addtocollection)).navigationBarTitleDisplayMode(.inline)
            .adhkarNavigationBackground(model.appColors.chrome)
            .safeAreaInset(edge: .bottom) {
                CollectionSheetActions(confirm: model.t(!initial.isEmpty && chosen.isEmpty ? .remove : .save),
                                       canConfirm: chosen != initial, cancel: { dismiss() }, submit: save)
            }
            .sheet(isPresented: $create) {
                CollectionEditor(index: nil) { index in draft = chosen.union([index]) }
            }
        }
        .adhkarSheet()
    }

    private func membershipRow(index: Int, collection: EntryCollection) -> some View {
        let selected = chosen.contains(index)
        return Button {
            draft = selected ? chosen.subtracting([index]) : chosen.union([index])
        } label: {
            HStack(spacing: 12) {
                Image(systemName: selected ? "checkmark.square.fill" : "square")
                    .font(.system(size: 19))
                    .foregroundStyle(selected ? model.accent : model.appColors.muted)
                    .accessibilityHidden(true)
                CollectionRow(collection: collection)
                Spacer(minLength: 0)
            }
            .padding(12)
            .adhkarCard(fill: selected ? model.appColors.chrome : model.appColors.surface)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private func save() {
        let selection = chosen
        let next = model.preferences.collections.indices.reduce(model.preferences) { preferences, index in
            model.service.collectionMembership(settings: preferences, index: Int32(index),
                                               key: dua.readingKey, active: selection.contains(index))
        }
        model.update(next)
        dismiss()
    }
}

private struct CollectionEditor: View {
    @EnvironmentObject private var model: AdhkarModel
    @Environment(\.dismiss) private var dismiss
    let index: Int?
    var created: ((Int) -> Void)?
    @State private var name: String
    @State private var details: String
    @State private var color: String
    @State private var icon: String

    init(index: Int?, item: EntryCollection? = nil, created: ((Int) -> Void)? = nil) {
        self.index = index
        self.created = created
        _name = State(initialValue: item?.name ?? "")
        _details = State(initialValue: item?.description_ ?? "")
        _color = State(initialValue: item?.color ?? "")
        _icon = State(initialValue: item?.icon ?? "")
    }

    var body: some View {
        NavigationStack {
            AdhkarPage(spacing: 16, inset: 16) {
                AdhkarSection(title: model.t(.collectionname)) {
                    TextField(model.t(.collectionname), text: $name,
                              prompt: Text(model.t(.collectionname)).foregroundColor(model.appColors.muted))
                        .textFieldStyle(.plain)
                        .font(AdhkarTypography.row.font(language: model.language))
                        .padding(15)
                        .adhkarCard(fill: model.appColors.surface)
                }
                AdhkarSection(title: model.t(.description_)) {
                    TextField(model.t(.description_), text: $details,
                              prompt: Text(model.t(.description_)).foregroundColor(model.appColors.muted),
                              axis: .vertical)
                        .lineLimit(5, reservesSpace: true)
                        .textFieldStyle(.plain)
                        .font(AdhkarTypography.body.font(language: model.language))
                        .padding(15)
                        .adhkarCard(fill: model.appColors.surface)
                }
                styleGrid(model.t(.selectcolor)) {
                    colorChoice("")
                    ForEach(CollectionStyle.colors, id: \.self, content: colorChoice)
                }
                styleGrid(model.t(.selecticon)) {
                    iconChoice("", symbol: CollectionStyle.symbol(nil))
                    ForEach(CollectionStyle.icons, id: \.0) { key, symbol in
                        iconChoice(key, symbol: symbol)
                    }
                }
            }
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle(model.t(index == nil ? .newcollection : .editcollection)).navigationBarTitleDisplayMode(.inline)
            .adhkarNavigationBackground(model.appColors.chrome)
            .safeAreaInset(edge: .bottom) {
                CollectionSheetActions(confirm: model.t(index == nil ? .create : .save),
                                       canConfirm: canSave, cancel: { dismiss() }, submit: save)
            }
        }
        .adhkarSheet()
    }

    private func styleGrid<Content: View>(_ title: String, @ViewBuilder content: () -> Content) -> some View {
        AdhkarSection(title: title) {
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(minimum: 0), spacing: 8), count: 6), spacing: 8) {
                content()
            }.padding(.vertical, 4)
        }
    }

    private func colorChoice(_ choice: String) -> some View {
        styleChoice(title: choice.isEmpty ? model.t(.defaultstyle) : choice,
                    fill: choice.isEmpty ? model.appColors.surface : CollectionStyle.color(choice),
                    selected: color == choice, action: { color = choice }) {
            if choice.isEmpty {
                Image(systemName: "minus.circle").foregroundStyle(model.appColors.ink)
            } else if color == choice {
                Image(systemName: "checkmark").foregroundStyle(.white)
            }
        }
    }

    private func iconChoice(_ choice: String, symbol: String) -> some View {
        styleChoice(title: choice.isEmpty ? model.t(.defaultstyle) : choice,
                    fill: model.appColors.surface, selected: icon == choice, action: { icon = choice }) {
            Image(systemName: symbol).foregroundStyle(icon == choice ? model.accent : model.appColors.ink)
        }
    }

    private func styleChoice<Content: View>(title: String, fill: Color, selected: Bool, action: @escaping () -> Void,
                                           @ViewBuilder content: () -> Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: 10)
        return Button(action: action) {
            Color.clear.aspectRatio(1, contentMode: .fit)
                .overlay { content().font(.system(size: 18, weight: .medium)) }
                .background(fill, in: shape)
                .contentShape(shape)
                .modifier(GlassControl(radius: 10))
                .overlay { shape.strokeBorder(selected ? model.accent : model.appColors.outline.opacity(0.45), lineWidth: selected ? 2 : 1) }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(title)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private func save() {
        let next = model.service.saveCollection(settings: model.preferences, index: Int32(index ?? -1), name: name,
                                                description: details, color: color.isEmpty ? nil : color,
                                                icon: icon.isEmpty ? nil : icon)
        model.update(next)
        if index == nil { created?(next.collections.count - 1) }
        dismiss()
    }

    private var canSave: Bool {
        let title = name.trimmingCharacters(in: .whitespacesAndNewlines)
        return !title.isEmpty && !model.preferences.collections.enumerated().contains {
            $0.offset != index && $0.element.name.compare(title, options: .caseInsensitive) == .orderedSame
        }
    }
}


private struct CollectionSheetActions: View {
    @EnvironmentObject private var model: AdhkarModel
    let confirm: String
    let canConfirm: Bool
    let cancel: () -> Void
    let submit: () -> Void

    var body: some View {
        HStack(spacing: 16) {
            Button(action: cancel) {
                Text(model.t(.cancel)).frame(maxWidth: .infinity, minHeight: 28)
            }
            .modifier(NativeGlassButtonStyle())
            Button(action: submit) {
                Text(confirm).frame(maxWidth: .infinity, minHeight: 28)
            }
            .modifier(NativeActionStyle())
            .disabled(!canConfirm)
        }
        .padding(16)
        .background(model.appColors.chrome)
    }
}
