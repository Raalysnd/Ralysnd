import 'dart:ui' show lerpDouble;

import 'package:flutter/cupertino.dart' show CupertinoPageTransitionsBuilder;
import 'package:flutter/material.dart';

import '../models/theme_color.dart';
import '../models/ui_studio_prefs.dart';
import 'm3e_shapes.dart';

// Ralysnd Design System — dark-first deep-navy surfaces, one electric accent per palette
// (seed → accent gradient for the connect state), Manrope type scale, a single radius
// scale and hairline borders instead of shadows. Propagated app-wide via ThemeExtension.

/// Radius scale: hero 32 · card 20 · small card 14 · dialog 26 · menu 16 · input 14.
const kHeroRadius = 32.0;
const kCardRadius = 20.0;
const kSmallCardRadius = 14.0;
const kDialogRadius = 26.0;
const kMenuRadius = 16.0;
const kInputRadius = 14.0;

/// Spacing scale (4-pt grid).
const kSpace1 = 4.0;
const kSpace2 = 8.0;
const kSpace3 = 12.0;
const kSpace4 = 16.0;
const kSpace5 = 20.0;
const kSpace6 = 24.0;
const kSpace8 = 32.0;

/// The brand gradient (primary → secondary), used by the connect hero, the logo and
/// selected states. Diagonal by default.
LinearGradient brandGradient(
  ColorScheme scheme, {
  AlignmentGeometry begin = Alignment.topLeft,
  AlignmentGeometry end = Alignment.bottomRight,
  double opacity = 1,
}) => LinearGradient(
  begin: begin,
  end: end,
  colors: [
    scheme.primary.withValues(alpha: opacity),
    scheme.secondary.withValues(alpha: opacity),
  ],
);

RoundedSuperellipseBorder roundedShape(
  double radius, {
  BorderSide side = BorderSide.none,
}) => RoundedSuperellipseBorder(
  borderRadius: BorderRadius.circular(radius),
  side: side,
);

const kFieldGap = 16.0;
const kRangeDashGap = 12.0;

/// Full-app design tokens attached to root [ThemeData] so every screen,
/// subpage, card, icon badge, node grid, and floating dock adapts cohesively.
class MiliDesignTheme extends ThemeExtension<MiliDesignTheme> {
  final MiliUiStyle style;
  final M3eIconShape iconShape;
  final MiliDockStyle dockStyle;
  final MiliDockIndicator dockIndicator;
  final double cardRadius;
  final bool pureBlack;
  final bool highContrastCards;
  final int nodeColumns;
  final bool showSpeedUnderConnect;
  final bool showTimerUnderConnect;
  final bool pingColoredWave;
  final bool dockBlur;
  final double dockBlurStrength;
  final bool dockLabels;
  final bool haptics;
  final double uiScale;
  final double animationSpeed;
  final Color pageBg;
  final Color cardBg;
  final Color insetBg;
  final Color cardBorder;

  // Curated matte tonal accents for Expressive Bento tiles (zero neon).
  final Color toneIndigo;
  final Color toneTeal;
  final Color tonePlum;
  final Color toneSage;
  final Color toneTerracotta;
  final Color toneSlate;

  const MiliDesignTheme({
    required this.style,
    required this.iconShape,
    required this.dockStyle,
    required this.dockIndicator,
    required this.cardRadius,
    required this.pureBlack,
    required this.highContrastCards,
    required this.nodeColumns,
    required this.showSpeedUnderConnect,
    required this.showTimerUnderConnect,
    required this.pingColoredWave,
    required this.dockBlur,
    required this.dockBlurStrength,
    required this.dockLabels,
    required this.haptics,
    required this.uiScale,
    required this.animationSpeed,
    required this.pageBg,
    required this.cardBg,
    required this.insetBg,
    required this.cardBorder,
    required this.toneIndigo,
    required this.toneTeal,
    required this.tonePlum,
    required this.toneSage,
    required this.toneTerracotta,
    required this.toneSlate,
  });

  bool get isStudio => style == MiliUiStyle.studio;
  bool get isExpressive => style == MiliUiStyle.expressive;
  bool get isAir => style == MiliUiStyle.air;

  /// Scales animation durations cleanly by the user's animationSpeed setting.
  Duration scaledDuration(int ms) {
    final factor = 1.0 / animationSpeed.clamp(0.5, 1.6);
    return Duration(milliseconds: (ms * factor).round().clamp(60, 900));
  }

  /// Soft matte tonal card fill for Expressive Bento cards.
  Color tonalSurface(Color tone, Brightness brightness) {
    final isDark = brightness == Brightness.dark;
    final boost = highContrastCards ? 0.04 : 0.0;
    return Color.alphaBlend(
      tone.withValues(alpha: (isDark ? (pureBlack ? 0.15 : 0.19) : 0.13) + boost),
      cardBg,
    );
  }

  /// Crisp border for a tonal Expressive Bento card.
  Color tonalBorder(Color tone, Brightness brightness) {
    final isDark = brightness == Brightness.dark;
    final alpha = highContrastCards
        ? (isDark ? 0.38 : 0.34)
        : (isDark ? 0.24 : 0.22);
    return tone.withValues(alpha: alpha);
  }

  static MiliDesignTheme of(BuildContext context) {
    final ext = Theme.of(context).extension<MiliDesignTheme>();
    if (ext != null) return ext;
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    return MiliDesignTheme.from(
      brightness: theme.brightness,
      scheme: scheme,
      studio: UiStudioPrefs.defaults,
    );
  }

  factory MiliDesignTheme.from({
    required Brightness brightness,
    required ColorScheme scheme,
    required UiStudioPrefs studio,
  }) {
    final isDark = brightness == Brightness.dark;
    final pure = isDark && studio.pureBlack;
    final pageBg = pure ? Colors.black : scheme.surface;
    final hc = studio.highContrastCards;
    final cardBg = pure
        ? (hc ? const Color(0xFF10131D) : const Color(0xFF0B0D15))
        : (isDark
              ? (studio.style == MiliUiStyle.air
                    ? scheme.surfaceContainerLow
                    : (hc ? scheme.surfaceContainerHigh : scheme.surfaceContainer))
              : (studio.style == MiliUiStyle.air
                    ? const Color(0xFFFBFBFE)
                    : Colors.white));
    final insetBg = pure
        ? (hc ? const Color(0xFF181C2A) : const Color(0xFF12151F))
        : (isDark ? scheme.surfaceContainerHigh : scheme.surfaceContainerLow);
    final cardBorder = pure
        ? (hc ? const Color(0xFF2B3150) : const Color(0xFF1C2136))
        : scheme.outlineVariant.withValues(
            alpha: hc
                ? (isDark ? 0.90 : 0.95)
                : (studio.style == MiliUiStyle.air
                      ? (isDark ? 0.48 : 0.65)
                      : (isDark ? 0.72 : 0.85)),
          );

    return MiliDesignTheme(
      style: studio.style,
      iconShape: studio.iconShape,
      dockStyle: studio.dockStyle,
      dockIndicator: studio.dockIndicator,
      cardRadius: studio.cornerRadius,
      pureBlack: pure,
      highContrastCards: hc,
      nodeColumns: studio.effectiveNodeColumns,
      showSpeedUnderConnect: studio.showSpeedUnderConnect,
      showTimerUnderConnect: studio.showTimerUnderConnect,
      pingColoredWave: studio.pingColoredWave,
      dockBlur: studio.dockBlur,
      dockBlurStrength: studio.dockBlurStrength,
      dockLabels: studio.dockLabels,
      haptics: studio.haptics,
      uiScale: studio.uiScale,
      animationSpeed: studio.animationSpeed,
      pageBg: pageBg,
      cardBg: cardBg,
      insetBg: insetBg,
      cardBorder: cardBorder,
      toneIndigo: isDark ? const Color(0xFF8C7DFF) : const Color(0xFF5B4BD6),
      toneTeal: isDark ? const Color(0xFF2FD3E6) : const Color(0xFF0A8FA6),
      tonePlum: isDark ? const Color(0xFFD27CFF) : const Color(0xFF9333C9),
      toneSage: isDark ? const Color(0xFF3FE0A0) : const Color(0xFF0E9466),
      toneTerracotta: isDark ? const Color(0xFFFF8A5C) : const Color(0xFFD25523),
      toneSlate: isDark ? const Color(0xFF97A3C2) : const Color(0xFF4C5778),
    );
  }

  @override
  MiliDesignTheme copyWith({
    MiliUiStyle? style,
    M3eIconShape? iconShape,
    MiliDockStyle? dockStyle,
    MiliDockIndicator? dockIndicator,
    double? cardRadius,
    bool? pureBlack,
    bool? highContrastCards,
    int? nodeColumns,
    bool? showSpeedUnderConnect,
    bool? showTimerUnderConnect,
    bool? pingColoredWave,
    bool? dockBlur,
    double? dockBlurStrength,
    bool? dockLabels,
    bool? haptics,
    double? uiScale,
    double? animationSpeed,
    Color? pageBg,
    Color? cardBg,
    Color? insetBg,
    Color? cardBorder,
    Color? toneIndigo,
    Color? toneTeal,
    Color? tonePlum,
    Color? toneSage,
    Color? toneTerracotta,
    Color? toneSlate,
  }) => MiliDesignTheme(
    style: style ?? this.style,
    iconShape: iconShape ?? this.iconShape,
    dockStyle: dockStyle ?? this.dockStyle,
    dockIndicator: dockIndicator ?? this.dockIndicator,
    cardRadius: cardRadius ?? this.cardRadius,
    pureBlack: pureBlack ?? this.pureBlack,
    highContrastCards: highContrastCards ?? this.highContrastCards,
    nodeColumns: nodeColumns ?? this.nodeColumns,
    showSpeedUnderConnect: showSpeedUnderConnect ?? this.showSpeedUnderConnect,
    showTimerUnderConnect: showTimerUnderConnect ?? this.showTimerUnderConnect,
    pingColoredWave: pingColoredWave ?? this.pingColoredWave,
    dockBlur: dockBlur ?? this.dockBlur,
    dockBlurStrength: dockBlurStrength ?? this.dockBlurStrength,
    dockLabels: dockLabels ?? this.dockLabels,
    haptics: haptics ?? this.haptics,
    uiScale: uiScale ?? this.uiScale,
    animationSpeed: animationSpeed ?? this.animationSpeed,
    pageBg: pageBg ?? this.pageBg,
    cardBg: cardBg ?? this.cardBg,
    insetBg: insetBg ?? this.insetBg,
    cardBorder: cardBorder ?? this.cardBorder,
    toneIndigo: toneIndigo ?? this.toneIndigo,
    toneTeal: toneTeal ?? this.toneTeal,
    tonePlum: tonePlum ?? this.tonePlum,
    toneSage: toneSage ?? this.toneSage,
    toneTerracotta: toneTerracotta ?? this.toneTerracotta,
    toneSlate: toneSlate ?? this.toneSlate,
  );

  @override
  MiliDesignTheme lerp(covariant ThemeExtension<MiliDesignTheme>? other, double t) {
    if (other is! MiliDesignTheme) return this;
    return MiliDesignTheme(
      style: t < 0.5 ? style : other.style,
      iconShape: t < 0.5 ? iconShape : other.iconShape,
      dockStyle: t < 0.5 ? dockStyle : other.dockStyle,
      dockIndicator: t < 0.5 ? dockIndicator : other.dockIndicator,
      cardRadius: lerpDouble(cardRadius, other.cardRadius, t) ?? cardRadius,
      pureBlack: t < 0.5 ? pureBlack : other.pureBlack,
      highContrastCards:
          t < 0.5 ? highContrastCards : other.highContrastCards,
      nodeColumns: t < 0.5 ? nodeColumns : other.nodeColumns,
      showSpeedUnderConnect:
          t < 0.5 ? showSpeedUnderConnect : other.showSpeedUnderConnect,
      showTimerUnderConnect:
          t < 0.5 ? showTimerUnderConnect : other.showTimerUnderConnect,
      pingColoredWave: t < 0.5 ? pingColoredWave : other.pingColoredWave,
      dockBlur: t < 0.5 ? dockBlur : other.dockBlur,
      dockBlurStrength:
          lerpDouble(dockBlurStrength, other.dockBlurStrength, t) ??
          dockBlurStrength,
      dockLabels: t < 0.5 ? dockLabels : other.dockLabels,
      haptics: t < 0.5 ? haptics : other.haptics,
      uiScale: lerpDouble(uiScale, other.uiScale, t) ?? uiScale,
      animationSpeed:
          lerpDouble(animationSpeed, other.animationSpeed, t) ?? animationSpeed,
      pageBg: Color.lerp(pageBg, other.pageBg, t) ?? pageBg,
      cardBg: Color.lerp(cardBg, other.cardBg, t) ?? cardBg,
      insetBg: Color.lerp(insetBg, other.insetBg, t) ?? insetBg,
      cardBorder: Color.lerp(cardBorder, other.cardBorder, t) ?? cardBorder,
      toneIndigo: Color.lerp(toneIndigo, other.toneIndigo, t) ?? toneIndigo,
      toneTeal: Color.lerp(toneTeal, other.toneTeal, t) ?? toneTeal,
      tonePlum: Color.lerp(tonePlum, other.tonePlum, t) ?? tonePlum,
      toneSage: Color.lerp(toneSage, other.toneSage, t) ?? toneSage,
      toneTerracotta:
          Color.lerp(toneTerracotta, other.toneTerracotta, t) ?? toneTerracotta,
      toneSlate: Color.lerp(toneSlate, other.toneSlate, t) ?? toneSlate,
    );
  }
}

/// Used when the app-wide motion switch is off.
class _NoPageTransitionsBuilder extends PageTransitionsBuilder {
  const _NoPageTransitionsBuilder();

  @override
  Widget buildTransitions<T>(
    PageRoute<T> route,
    BuildContext context,
    Animation<double> animation,
    Animation<double> secondaryAnimation,
    Widget child,
  ) => child;
}

/// Smooth RTL-aware horizontal parallax slide + fade page transition.
class _ExpressiveSlidePageTransitionsBuilder extends PageTransitionsBuilder {
  const _ExpressiveSlidePageTransitionsBuilder();

  @override
  Widget buildTransitions<T>(
    PageRoute<T> route,
    BuildContext context,
    Animation<double> animation,
    Animation<double> secondaryAnimation,
    Widget child,
  ) {
    final isRtl = Directionality.of(context) == TextDirection.rtl;
    final enterBegin = Offset(isRtl ? -0.14 : 0.14, 0);
    final exitEnd = Offset(isRtl ? 0.08 : -0.08, 0);

    final primaryCurve = CurvedAnimation(
      parent: animation,
      curve: Curves.easeOutCubic,
      reverseCurve: Curves.easeInCubic,
    );
    final secondaryCurve = CurvedAnimation(
      parent: secondaryAnimation,
      curve: Curves.easeOutCubic,
      reverseCurve: Curves.easeInCubic,
    );

    return SlideTransition(
      position: Tween<Offset>(begin: Offset.zero, end: exitEnd)
          .animate(secondaryCurve),
      child: FadeTransition(
        opacity: Tween<double>(begin: 0.0, end: 1.0).animate(
          CurvedAnimation(
            parent: animation,
            curve: const Interval(0.0, 0.72, curve: Curves.easeOut),
          ),
        ),
        child: SlideTransition(
          position: Tween<Offset>(begin: enterBegin, end: Offset.zero)
              .animate(primaryCurve),
          child: child,
        ),
      ),
    );
  }
}

PageTransitionsTheme _pageTransitionsFor(String style, bool motionEnabled) {
  final builder = !motionEnabled
      ? const _NoPageTransitionsBuilder()
      : switch (style) {
          'zoom' => const ZoomPageTransitionsBuilder(),
          'slide' => const CupertinoPageTransitionsBuilder(),
          _ => const _ExpressiveSlidePageTransitionsBuilder(),
        };
  return PageTransitionsTheme(
    builders: {for (final platform in TargetPlatform.values) platform: builder},
  );
}

/// Ralysnd type scale (Manrope with a Vazirmatn fallback for Persian). Sizes, weights and
/// tracking only; colours come from the scheme.
TextTheme _ralysndTextTheme() => const TextTheme(
  displayLarge: TextStyle(fontSize: 48, fontWeight: FontWeight.w800, letterSpacing: -1.4, height: 1.08),
  displayMedium: TextStyle(fontSize: 40, fontWeight: FontWeight.w800, letterSpacing: -1.1, height: 1.1),
  displaySmall: TextStyle(fontSize: 32, fontWeight: FontWeight.w800, letterSpacing: -0.8, height: 1.12),
  headlineLarge: TextStyle(fontSize: 28, fontWeight: FontWeight.w800, letterSpacing: -0.6, height: 1.15),
  headlineMedium: TextStyle(fontSize: 24, fontWeight: FontWeight.w700, letterSpacing: -0.45, height: 1.2),
  headlineSmall: TextStyle(fontSize: 21, fontWeight: FontWeight.w700, letterSpacing: -0.3, height: 1.22),
  titleLarge: TextStyle(fontSize: 18, fontWeight: FontWeight.w700, letterSpacing: -0.2, height: 1.25),
  titleMedium: TextStyle(fontSize: 15.5, fontWeight: FontWeight.w700, letterSpacing: -0.1, height: 1.3),
  titleSmall: TextStyle(fontSize: 13.5, fontWeight: FontWeight.w600, letterSpacing: 0, height: 1.3),
  bodyLarge: TextStyle(fontSize: 15, fontWeight: FontWeight.w500, letterSpacing: 0, height: 1.45),
  bodyMedium: TextStyle(fontSize: 13.5, fontWeight: FontWeight.w500, letterSpacing: 0, height: 1.45),
  bodySmall: TextStyle(fontSize: 12, fontWeight: FontWeight.w500, letterSpacing: 0.1, height: 1.4),
  labelLarge: TextStyle(fontSize: 13.5, fontWeight: FontWeight.w700, letterSpacing: 0.1),
  labelMedium: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, letterSpacing: 0.2),
  labelSmall: TextStyle(fontSize: 10.5, fontWeight: FontWeight.w700, letterSpacing: 0.5),
);

ThemeData buildTheme(
  Brightness brightness,
  ThemeColor color, {
  String fontFamily = 'Manrope',
  String pageTransition = 'fade',
  bool motionEnabled = true,
  UiStudioPrefs studio = UiStudioPrefs.defaults,
}) {
  final isDark = brightness == Brightness.dark;
  final pureBlack = isDark && studio.pureBlack;
  final family = fontFamily == 'system' ? null : fontFamily;
  final baseScheme = ColorScheme.fromSeed(
    seedColor: color.seed,
    brightness: brightness,
  );

  // Dark surfaces: the palette's own deep navy base, lifted in small white steps so cards
  // read as layers without shadows.
  Color lift(Color base, double amount) =>
      Color.alphaBlend(Colors.white.withValues(alpha: amount), base);
  final darkBg = pureBlack ? Colors.black : color.darkBg;
  final darkLow = pureBlack ? const Color(0xFF07080D) : color.darkSurface;
  final darkCard = pureBlack
      ? const Color(0xFF0B0D15)
      : (studio.style == MiliUiStyle.air ? color.darkSurface : color.darkCard);

  // On white, a very light accent (cyan, gold) loses contrast: deepen it for light mode.
  final lightSecondary = Color.lerp(color.accent, const Color(0xFF0B1020), 0.32)!;

  final scheme = isDark
      ? baseScheme.copyWith(
          primary: color.seed,
          onPrimary: Colors.white,
          primaryContainer: Color.alphaBlend(
            color.seed.withValues(alpha: 0.22),
            darkCard,
          ),
          onPrimaryContainer: const Color(0xFFF1F0FF),
          secondary: color.accent,
          onSecondary: const Color(0xFF050814),
          secondaryContainer: Color.alphaBlend(
            color.accent.withValues(alpha: 0.16),
            darkCard,
          ),
          onSecondaryContainer: const Color(0xFFE6F8FF),
          tertiary: Color.lerp(color.seed, color.accent, 0.5),
          surface: darkBg,
          surfaceContainerLowest: pureBlack ? Colors.black : lift(darkBg, 0.0),
          surfaceContainerLow: darkLow,
          surfaceContainer: darkCard,
          surfaceContainerHigh: lift(darkCard, 0.035),
          surfaceContainerHighest: lift(darkCard, 0.07),
          onSurface: const Color(0xFFEEF1FA),
          onSurfaceVariant: const Color(0xFF98A1BA),
          outline: pureBlack ? const Color(0xFF2E3448) : const Color(0xFF353C58),
          outlineVariant:
              pureBlack ? const Color(0xFF191D2B) : lift(darkCard, 0.075),
          shadow: Colors.black,
          scrim: Colors.black,
        )
      : baseScheme.copyWith(
          primary: color.seed,
          onPrimary: Colors.white,
          primaryContainer: Color.alphaBlend(
            color.seed.withValues(alpha: 0.12),
            Colors.white,
          ),
          secondary: lightSecondary,
          onSecondary: Colors.white,
          tertiary: Color.lerp(color.seed, lightSecondary, 0.5),
          surface: studio.style == MiliUiStyle.air
              ? const Color(0xFFF8F8FC)
              : const Color(0xFFF4F5FA),
          surfaceContainerLowest: Colors.white,
          surfaceContainerLow: const Color(0xFFEEF0F7),
          surfaceContainer: Colors.white,
          surfaceContainerHigh: Color.alphaBlend(
            color.seed.withValues(alpha: 0.035),
            const Color(0xFFE9EBF4),
          ),
          surfaceContainerHighest: Color.alphaBlend(
            color.seed.withValues(alpha: 0.05),
            const Color(0xFFE0E3EF),
          ),
          onSurface: const Color(0xFF0E1222),
          onSurfaceVariant: const Color(0xFF5A6179),
          outline: const Color(0xFFC9CEE0),
          outlineVariant: const Color(0xFFE3E6F1),
        );

  final design = MiliDesignTheme.from(
    brightness: brightness,
    scheme: scheme,
    studio: studio,
  );
  final radius = studio.cornerRadius;

  final inputDecoration = InputDecorationTheme(
    filled: true,
    fillColor: isDark
        ? (pureBlack ? const Color(0xFF10131C) : lift(darkCard, 0.04))
        : const Color(0xFFF0F2F8),
    contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
    border: OutlineInputBorder(
      borderRadius: BorderRadius.circular(kInputRadius),
      borderSide: BorderSide(color: scheme.outlineVariant),
    ),
    enabledBorder: OutlineInputBorder(
      borderRadius: BorderRadius.circular(kInputRadius),
      borderSide: BorderSide(color: scheme.outlineVariant),
    ),
    focusedBorder: OutlineInputBorder(
      borderRadius: BorderRadius.circular(kInputRadius),
      borderSide: BorderSide(color: scheme.primary, width: 1.6),
    ),
    labelStyle: TextStyle(color: scheme.onSurfaceVariant, fontWeight: FontWeight.w600),
    hintStyle: TextStyle(color: scheme.onSurfaceVariant.withValues(alpha: 0.7)),
  );

  const pill = StadiumBorder();

  return ThemeData(
    colorScheme: scheme,
    useMaterial3: true,
    brightness: brightness,
    fontFamily: family,
    fontFamilyFallback: const ['Vazirmatn'],
    textTheme: _ralysndTextTheme(),
    visualDensity: VisualDensity.standard,
    scaffoldBackgroundColor: design.pageBg,
    canvasColor: design.pageBg,
    splashFactory: InkSparkle.splashFactory,
    pageTransitionsTheme: _pageTransitionsFor(pageTransition, motionEnabled),
    extensions: [design],
    appBarTheme: AppBarTheme(
      backgroundColor: design.pageBg,
      surfaceTintColor: Colors.transparent,
      elevation: 0,
      scrolledUnderElevation: 0,
      toolbarHeight: 64,
      centerTitle: false,
      foregroundColor: scheme.onSurface,
      titleTextStyle: TextStyle(
        color: scheme.onSurface,
        fontSize: 20,
        fontWeight: FontWeight.w800,
        letterSpacing: -0.4,
        fontFamily: family,
        fontFamilyFallback: const ['Vazirmatn'],
      ),
    ),
    navigationBarTheme: NavigationBarThemeData(
      height: 68,
      elevation: 0,
      backgroundColor: isDark ? lift(darkBg, 0.03) : Colors.white,
      surfaceTintColor: Colors.transparent,
      indicatorColor: scheme.primary.withValues(alpha: isDark ? 0.22 : 0.14),
      indicatorShape: pill,
      labelBehavior: NavigationDestinationLabelBehavior.alwaysShow,
      iconTheme: WidgetStateProperty.resolveWith(
        (states) => IconThemeData(
          size: 23,
          color: states.contains(WidgetState.selected)
              ? scheme.primary
              : scheme.onSurfaceVariant,
        ),
      ),
      labelTextStyle: WidgetStateProperty.resolveWith(
        (states) => TextStyle(
          fontSize: 11.5,
          fontWeight: states.contains(WidgetState.selected)
              ? FontWeight.w800
              : FontWeight.w600,
          color: states.contains(WidgetState.selected)
              ? scheme.onSurface
              : scheme.onSurfaceVariant,
        ),
      ),
    ),
    navigationRailTheme: NavigationRailThemeData(
      backgroundColor: design.pageBg,
      indicatorColor: scheme.primary.withValues(alpha: isDark ? 0.22 : 0.14),
      indicatorShape: pill,
      selectedIconTheme: IconThemeData(color: scheme.primary),
      unselectedIconTheme: IconThemeData(color: scheme.onSurfaceVariant),
      selectedLabelTextStyle: TextStyle(
        color: scheme.onSurface,
        fontWeight: FontWeight.w800,
        fontSize: 12,
      ),
      unselectedLabelTextStyle: TextStyle(
        color: scheme.onSurfaceVariant,
        fontWeight: FontWeight.w600,
        fontSize: 12,
      ),
    ),
    tabBarTheme: TabBarThemeData(
      dividerColor: Colors.transparent,
      indicatorSize: TabBarIndicatorSize.tab,
      indicator: ShapeDecoration(
        shape: pill,
        color: scheme.primary.withValues(alpha: isDark ? 0.22 : 0.12),
      ),
      labelColor: scheme.onSurface,
      unselectedLabelColor: scheme.onSurfaceVariant,
      labelStyle: TextStyle(fontFamily: family, fontFamilyFallback: const ['Vazirmatn'], fontWeight: FontWeight.w800, fontSize: 13),
      unselectedLabelStyle:
          TextStyle(fontFamily: family, fontFamilyFallback: const ['Vazirmatn'], fontWeight: FontWeight.w600, fontSize: 13),
    ),
    switchTheme: SwitchThemeData(
      thumbColor: WidgetStateProperty.resolveWith(
        (states) => states.contains(WidgetState.selected)
            ? Colors.white
            : scheme.onSurfaceVariant,
      ),
      trackColor: WidgetStateProperty.resolveWith(
        (states) => states.contains(WidgetState.selected)
            ? scheme.primary
            : scheme.surfaceContainerHighest,
      ),
      trackOutlineColor: WidgetStateProperty.resolveWith(
        (states) => states.contains(WidgetState.selected)
            ? scheme.primary
            : scheme.outlineVariant,
      ),
    ),
    checkboxTheme: CheckboxThemeData(
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(6)),
      side: BorderSide(color: scheme.outline, width: 1.4),
    ),
    radioTheme: RadioThemeData(
      fillColor: WidgetStateProperty.resolveWith(
        (states) => states.contains(WidgetState.selected)
            ? scheme.primary
            : scheme.outline,
      ),
    ),
    sliderTheme: SliderThemeData(
      trackHeight: 4,
      activeTrackColor: scheme.primary,
      inactiveTrackColor: scheme.surfaceContainerHighest,
      thumbColor: scheme.primary,
      overlayColor: scheme.primary.withValues(alpha: 0.12),
    ),
    progressIndicatorTheme: ProgressIndicatorThemeData(
      color: scheme.primary,
      linearTrackColor: scheme.surfaceContainerHighest,
      circularTrackColor: Colors.transparent,
    ),
    segmentedButtonTheme: SegmentedButtonThemeData(
      style: ButtonStyle(
        shape: const WidgetStatePropertyAll(pill),
        side: WidgetStatePropertyAll(
          BorderSide(color: scheme.outlineVariant),
        ),
        backgroundColor: WidgetStateProperty.resolveWith(
          (states) => states.contains(WidgetState.selected)
              ? scheme.primary.withValues(alpha: isDark ? 0.24 : 0.12)
              : Colors.transparent,
        ),
        textStyle: WidgetStatePropertyAll(
          TextStyle(fontFamily: family, fontFamilyFallback: const ['Vazirmatn'], fontWeight: FontWeight.w700, fontSize: 12),
        ),
      ),
    ),
    floatingActionButtonTheme: FloatingActionButtonThemeData(
      backgroundColor: scheme.primary,
      foregroundColor: scheme.onPrimary,
      elevation: 0,
      focusElevation: 0,
      hoverElevation: 0,
      highlightElevation: 0,
      shape: roundedShape(18),
    ),
    listTileTheme: ListTileThemeData(
      contentPadding: const EdgeInsets.symmetric(horizontal: 20),
      iconColor: scheme.onSurfaceVariant,
      titleTextStyle: TextStyle(
        fontSize: 14.5,
        fontWeight: FontWeight.w600,
        color: scheme.onSurface,
        fontFamily: family,
        fontFamilyFallback: const ['Vazirmatn'],
      ),
      subtitleTextStyle: TextStyle(
        fontSize: 12.5,
        fontWeight: FontWeight.w500,
        color: scheme.onSurfaceVariant,
        fontFamily: family,
        fontFamilyFallback: const ['Vazirmatn'],
      ),
    ),
    cardTheme: CardThemeData(
      shape: roundedShape(
        radius,
        side: BorderSide(color: design.cardBorder, width: 1),
      ),
      color: design.cardBg,
      surfaceTintColor: Colors.transparent,
      elevation: 0,
      margin: const EdgeInsets.symmetric(vertical: kSpace1),
    ),
    dialogTheme: DialogThemeData(
      backgroundColor: design.cardBg,
      surfaceTintColor: Colors.transparent,
      shape: roundedShape(
        kDialogRadius,
        side: BorderSide(color: design.cardBorder, width: 1),
      ),
      titleTextStyle: TextStyle(
        fontSize: 19,
        fontWeight: FontWeight.w800,
        letterSpacing: -0.3,
        color: scheme.onSurface,
        fontFamily: family,
        fontFamilyFallback: const ['Vazirmatn'],
      ),
    ),
    bottomSheetTheme: BottomSheetThemeData(
      backgroundColor: design.cardBg,
      modalBackgroundColor: design.cardBg,
      surfaceTintColor: Colors.transparent,
      modalBarrierColor: Colors.black.withValues(alpha: 0.6),
      showDragHandle: true,
      dragHandleColor: scheme.outline,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(kDialogRadius)),
      ),
    ),
    popupMenuTheme: PopupMenuThemeData(
      color: design.insetBg,
      surfaceTintColor: Colors.transparent,
      shape: roundedShape(
        kMenuRadius,
        side: BorderSide(color: design.cardBorder, width: 1),
      ),
    ),
    menuTheme: MenuThemeData(
      style: MenuStyle(
        backgroundColor: WidgetStatePropertyAll(design.insetBg),
        surfaceTintColor: const WidgetStatePropertyAll(Colors.transparent),
        shape: WidgetStatePropertyAll(
          roundedShape(kMenuRadius, side: BorderSide(color: design.cardBorder)),
        ),
      ),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        shape: pill,
        textStyle: TextStyle(fontFamily: family, fontFamilyFallback: const ['Vazirmatn'], fontWeight: FontWeight.w800, fontSize: 13.5),
        minimumSize: const Size(48, 46),
        padding: const EdgeInsets.symmetric(horizontal: 22, vertical: 12),
        elevation: 0,
      ),
    ),
    elevatedButtonTheme: ElevatedButtonThemeData(
      style: ElevatedButton.styleFrom(
        shape: pill,
        elevation: 0,
        backgroundColor: scheme.surfaceContainerHigh,
        foregroundColor: scheme.onSurface,
        textStyle: TextStyle(fontFamily: family, fontFamilyFallback: const ['Vazirmatn'], fontWeight: FontWeight.w700, fontSize: 13.5),
        minimumSize: const Size(48, 46),
      ),
    ),
    textButtonTheme: TextButtonThemeData(
      style: TextButton.styleFrom(
        shape: pill,
        foregroundColor: isDark ? scheme.secondary : scheme.primary,
        textStyle: TextStyle(fontFamily: family, fontFamilyFallback: const ['Vazirmatn'], fontWeight: FontWeight.w700, fontSize: 13),
      ),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        shape: pill,
        side: BorderSide(color: scheme.outline),
        foregroundColor: scheme.onSurface,
        textStyle: TextStyle(fontFamily: family, fontFamilyFallback: const ['Vazirmatn'], fontWeight: FontWeight.w700, fontSize: 13),
        minimumSize: const Size(48, 46),
      ),
    ),
    iconButtonTheme: IconButtonThemeData(
      style: IconButton.styleFrom(shape: roundedShape(12)),
    ),
    chipTheme: ChipThemeData(
      backgroundColor: design.insetBg,
      selectedColor: scheme.primary.withValues(alpha: isDark ? 0.24 : 0.14),
      shape: pill,
      side: BorderSide(color: design.cardBorder),
      labelStyle: TextStyle(
        fontWeight: FontWeight.w600,
        fontSize: 12.5,
        color: scheme.onSurface,
        fontFamily: family,
        fontFamilyFallback: const ['Vazirmatn'],
      ),
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
    ),
    inputDecorationTheme: inputDecoration,
    dropdownMenuTheme: DropdownMenuThemeData(
      inputDecorationTheme: inputDecoration,
    ),
    dividerTheme: DividerThemeData(
      color: design.cardBorder,
      thickness: 1,
      space: 1,
    ),
    tooltipTheme: TooltipThemeData(
      decoration: BoxDecoration(
        color: isDark ? lift(darkCard, 0.1) : const Color(0xFF151A2E),
        borderRadius: BorderRadius.circular(10),
      ),
      textStyle: TextStyle(fontFamily: family, fontFamilyFallback: const ['Vazirmatn'], color: Color(0xFFF2F4FB), fontSize: 12, fontWeight: FontWeight.w600),
    ),
    snackBarTheme: SnackBarThemeData(
      behavior: SnackBarBehavior.floating,
      backgroundColor: isDark ? lift(darkCard, 0.08) : const Color(0xFF151A2E),
      contentTextStyle: TextStyle(fontFamily: family, fontFamilyFallback: const ['Vazirmatn'], color: Color(0xFFF2F4FB), fontWeight: FontWeight.w600),
      actionTextColor: color.accent,
      shape: roundedShape(16),
      elevation: 0,
    ),
  );
}
