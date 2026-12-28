import AlAdhkar
import SwiftUI

struct AppPalette {
    let label: AlAdhkar.Label
    let background: Color
    let surface: Color
    let card: Color
    let chrome: Color
    let ink: Color
    let muted: Color
    let outline: Color
    let accent: Color
    let onAccent: Color
    let accentFill: Color
    let onAccentFill: Color

    // The colors follow the Android surface and ink roles in both appearances.
    static let schemes: [Self] = [
        .init(label: .followapp,
              background: Color(light: 0xFAF2E8, dark: 0x22170F),
              surface: Color(light: 0xFFF8F0, dark: 0x291D14),
              card: Color(light: 0xFFF6EA, dark: 0x2B1F16),
              chrome: Color(light: 0xF4E6D7, dark: 0x35271C),
              ink: Color(light: 0x302116, dark: 0xF2E4D7),
              muted: Color(light: 0x624B38, dark: 0xD8C1AE),
              outline: Color(light: 0xD7C0AA, dark: 0x5E4838),
              accent: Color(light: 0x874D1C, dark: 0xE7AC64),
              onAccent: Color(light: 0xFFFFFF, dark: 0x221300),
              accentFill: Color(light: 0xE7AC64, dark: 0x653D1A),
              onAccentFill: Color(light: 0x221300, dark: 0xFFDDB7)),
        .init(label: .emerald,
              background: Color(light: 0xF2F2F2, dark: 0x101010),
              surface: Color(light: 0xFFFFFF, dark: 0x1A1A1A),
              card: Color(light: 0xFFFFFF, dark: 0x161616),
              chrome: Color(light: 0xFFFFFF, dark: 0x242424),
              ink: Color(light: 0x1B1B1F, dark: 0xE5E5E5),
              muted: Color(light: 0x44464F, dark: 0xC6C6CC),
              outline: Color(light: 0xCAC4D0, dark: 0x49454F),
              accent: Color(light: 0x008B5B, dark: 0x008B5B),
              onAccent: Color(light: 0xFFFFFF, dark: 0xFFFFFF),
              accentFill: Color(light: 0xB8F2D7, dark: 0x005C3D),
              onAccentFill: Color(light: 0x002116, dark: 0xB8F2D7)),
        .init(label: .red,
              background: Color(light: 0xFFF4F2, dark: 0x140F0E),
              surface: Color(light: 0xFFFFFF, dark: 0x211917),
              card: Color(light: 0xFFFFFF, dark: 0x1A1312),
              chrome: Color(light: 0xFFFFFF, dark: 0x2A201E),
              ink: Color(light: 0x221919, dark: 0xF0E0DD),
              muted: Color(light: 0x5A4745, dark: 0xDBC2BE),
              outline: Color(light: 0xCAC4D0, dark: 0x49454F),
              accent: Color(light: 0xB3261E, dark: 0xFFB4A8),
              onAccent: Color(light: 0xFFFFFF, dark: 0x690003),
              accentFill: Color(light: 0xFFDAD4, dark: 0x8C1D18),
              onAccentFill: Color(light: 0x410001, dark: 0xFFDAD4)),
        .init(label: .purple,
              background: Color(light: 0xFFF5FA, dark: 0x140D12),
              surface: Color(light: 0xFFFFFF, dark: 0x21171D),
              card: Color(light: 0xFFFFFF, dark: 0x1A1117),
              chrome: Color(light: 0xFFFFFF, dark: 0x2A1D25),
              ink: Color(light: 0x251821, dark: 0xF2E0EA),
              muted: Color(light: 0x5A4A54, dark: 0xD8C2CF),
              outline: Color(light: 0xCAC4D0, dark: 0x49454F),
              accent: Color(light: 0xD14BA5, dark: 0xFFA7DF),
              onAccent: Color(light: 0xFFFFFF, dark: 0x5A003F),
              accentFill: Color(light: 0xFFD9F2, dark: 0x7A1E63),
              onAccentFill: Color(light: 0x3B002B, dark: 0xFFD9F2)),
        .init(label: .violet,
              background: Color(light: 0xF7F2FF, dark: 0x140F1A),
              surface: Color(light: 0xFFFFFF, dark: 0x201728),
              card: Color(light: 0xFFFFFF, dark: 0x1A1321),
              chrome: Color(light: 0xFFFFFF, dark: 0x2B2034),
              ink: Color(light: 0x24182F, dark: 0xF0DFFF),
              muted: Color(light: 0x52485B, dark: 0xD1C3DB),
              outline: Color(light: 0xCAC4D0, dark: 0x49454F),
              accent: Color(light: 0x7C4DFF, dark: 0xD7BAFF),
              onAccent: Color(light: 0xFFFFFF, dark: 0x4A187F),
              accentFill: Color(light: 0xEBDDFF, dark: 0x62359A),
              onAccentFill: Color(light: 0x2E0052, dark: 0xEBDDFF)),
        .init(label: .yellow,
              background: Color(light: 0xF6EBDD, dark: 0x1E1712),
              surface: Color(light: 0xFFF8EF, dark: 0x2A211A),
              card: Color(light: 0xFFFBF5, dark: 0x241C16),
              chrome: Color(light: 0xF9F0E5, dark: 0x342920),
              ink: Color(light: 0x2F241B, dark: 0xF0E2D3),
              muted: Color(light: 0x5B4A3D, dark: 0xE0CEBC),
              outline: Color(light: 0xCAC4D0, dark: 0x49454F),
              accent: Color(light: 0x7B5A3A, dark: 0xD8B58E),
              onAccent: Color(light: 0xFFFFFF, dark: 0x422D19),
              accentFill: Color(light: 0xF0DEC9, dark: 0x5A412C),
              onAccentFill: Color(light: 0x2E1D10, dark: 0xF0DEC9)),
        .init(label: .mono,
              background: Color(light: 0xF2F2F2, dark: 0x000000),
              surface: Color(light: 0xFFFFFF, dark: 0x000000),
              card: Color(light: 0xFFFFFF, dark: 0x0A0A0A),
              chrome: Color(light: 0xFFFFFF, dark: 0x141414),
              ink: Color(light: 0x272727, dark: 0xE0E0E0),
              muted: Color(light: 0x3D3D3D, dark: 0xC5C5C5),
              outline: Color(light: 0xCAC4D0, dark: 0x49454F),
              accent: Color(light: 0x616161, dark: 0xBDBDBD),
              onAccent: Color(light: 0xFFFFFF, dark: 0x000000),
              accentFill: Color(light: 0xDCDCDC, dark: 0x2A2A2A),
              onAccentFill: Color(light: 0x272727, dark: 0xE5E5E5)),
        .init(label: .green,
              background: Color(light: 0xF2F2F2, dark: 0x101010),
              surface: Color(light: 0xFFFFFF, dark: 0x1A1A1A),
              card: Color(light: 0xFFFFFF, dark: 0x161616),
              chrome: Color(light: 0xFFFFFF, dark: 0x242424),
              ink: Color(light: 0x1B1B1F, dark: 0xE5E5E5),
              muted: Color(light: 0x44464F, dark: 0xC6C6CC),
              outline: Color(light: 0xCAC4D0, dark: 0x49454F),
              accent: Color(light: 0x223862, dark: 0xADC6FF),
              onAccent: Color(light: 0xFFFFFF, dark: 0x132C55),
              accentFill: Color(light: 0xD9E3FA, dark: 0x334C77),
              onAccentFill: Color(light: 0x112445, dark: 0xD9E3FA)),
    ]
}

extension Color {
    fileprivate init(light: UInt32, dark: UInt32) {
        self.init(uiColor: UIColor { traits in
            let rgb = traits.userInterfaceStyle == .dark ? dark : light
            return UIColor(
                red: CGFloat((rgb >> 16) & 255) / 255,
                green: CGFloat((rgb >> 8) & 255) / 255,
                blue: CGFloat(rgb & 255) / 255,
                alpha: 1
            )
        })
    }
}
