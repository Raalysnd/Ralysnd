import 'dart:ui' show Color;

/// The Ralysnd palette set: dark-first, deep navy / near-black bases with one electric
/// accent each. [seed] is the primary; [accent] is the gradient partner used by the connect
/// hero and the brand mark (seed → accent). The first value is the default.
enum ThemeColor {
  aurora(
    'Ralysnd Aurora',
    Color(0xFF6C5CE7),
    accent: Color(0xFF00D1FF),
    darkBg: Color(0xFF070912),
    darkSurface: Color(0xFF0C1020),
    darkCard: Color(0xFF111628),
  ),
  glacier(
    'Glacier',
    Color(0xFF19B6F0),
    accent: Color(0xFF7CE7FF),
    darkBg: Color(0xFF060B12),
    darkSurface: Color(0xFF0A1420),
    darkCard: Color(0xFF0F1B2B),
  ),
  nebula(
    'Nebula',
    Color(0xFFB45CFF),
    accent: Color(0xFFFF5FB8),
    darkBg: Color(0xFF0B0712),
    darkSurface: Color(0xFF130D1F),
    darkCard: Color(0xFF1A122A),
  ),
  verdant(
    'Verdant',
    Color(0xFF14C98F),
    accent: Color(0xFF7CF2D0),
    darkBg: Color(0xFF060D0B),
    darkSurface: Color(0xFF0B1714),
    darkCard: Color(0xFF10201B),
  ),
  solar(
    'Solar Flare',
    Color(0xFFFF7A45),
    accent: Color(0xFFFFC46B),
    darkBg: Color(0xFF0D0908),
    darkSurface: Color(0xFF16100D),
    darkCard: Color(0xFF1E1612),
  ),
  crimson(
    'Crimson',
    Color(0xFFFF4D6D),
    accent: Color(0xFFFF9A8B),
    darkBg: Color(0xFF0E0709),
    darkSurface: Color(0xFF180D11),
    darkCard: Color(0xFF211217),
  ),
  gold(
    'Midnight Gold',
    Color(0xFFE3B341),
    accent: Color(0xFFF7DC8E),
    darkBg: Color(0xFF08080D),
    darkSurface: Color(0xFF101016),
    darkCard: Color(0xFF17161E),
  ),
  graphite(
    'Graphite',
    Color(0xFF8C97AD),
    accent: Color(0xFFD3D9E6),
    darkBg: Color(0xFF090A0D),
    darkSurface: Color(0xFF101217),
    darkCard: Color(0xFF16191F),
  );

  final String label;
  final Color seed;
  final Color accent;
  final Color darkBg;
  final Color darkSurface;
  final Color darkCard;

  const ThemeColor(
    this.label,
    this.seed, {
    required this.accent,
    required this.darkBg,
    required this.darkSurface,
    required this.darkCard,
  });

  /// Maps saved names (including MiliConfig's older palette names, for imported settings
  /// files) to a Ralysnd palette.
  static ThemeColor fromName(String? name) {
    if (name == null) return ThemeColor.aurora;
    for (final c in ThemeColor.values) {
      if (c.name == name) return c;
    }
    return switch (name) {
      'ocean' || 'sky' || 'cyan' || 'blue' => ThemeColor.glacier,
      'violet' || 'plum' || 'purple' => ThemeColor.nebula,
      'neon' || 'emerald' || 'lime' || 'green' || 'teal' || 'daylight' =>
        ThemeColor.verdant,
      'amber' || 'orange' || 'sand' => ThemeColor.solar,
      'rose' || 'pink' => ThemeColor.crimson,
      'slate' => ThemeColor.graphite,
      _ => ThemeColor.aurora,
    };
  }
}
