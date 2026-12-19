# SlimeWars — Gel garden UI system

## Art direction
Organic fantasy: quiet dark petrol surfaces and mint accents beside the original illustrated gel-colony world. Coral, lilac and amber retain existing gameplay semantics. Avoid gratuitous glints, artificial glass strips, bloom and ornamental noise. Art is unchanged and remains the focal layer.

## Tokens
The source of truth is `game/.../UiTheme.java`. Geometry is expressed in 1100×700 design coordinates, not physical dp.
- Color roles: deep background, board, surface, elevated surface/outline, muted/main text, mint active/primary, coral danger, lilac neutral, gold achievement. Primary gradient gently changes luminance within its silhouette; secondary surface is quieter. Foreground text uses dark ink on bright primary and light on dark surfaces.
- Density: 4/8/16/24 design-unit spacing baseline for new components. Existing layout coordinates remain where they preserve input and content.
- Radius: 16 standard controls and surfaces; 24 modal; progress radius = half of height; circle radius = half of diameter. Inset outline 2 units; raised surfaces 3-unit shadow only when justified. Inner radius tracks outer minus inset. Very small rectangles clamp radii.
- Text: existing licensed DejaVu Sans Cyrillic/Latin regular atlas plus a new DejaVu Sans Bold atlas generated from the same font family, same bundled license and glyph repertoire; headings/key CTA use bold. Main title 48–64, section headers 30–52, action 27–34, body 22–27, labels 18–22 design units. Fit only to available width where needed; break complex content into meaningful rows. Maintain existing digit/garrison scales.
- Icons: line silhouettes with 3-unit strokes, nominal 26–32 units; use labels alongside navigation, lock and check cues for explicit states. Existing faction and base-role badges remain functionally distinct.
- States: primary filled, mint accent for active share control, secondary low contrast behind high-contrast label, selected bright with check, disabled subdued with explicit lock, hover lightens, press darkens, keyboard focus higher-contrast 3-unit outline in the same geometry. Danger action keeps coral accents reserved for defeat/negative outcome.
- Motion: immediate input recognition; press color easing over 100ms, 180ms page fade, short modal scrim/preview transition, share-menu cubic ease; active share bubbles use the same hover/press cues. Reduced Motion suppresses motion interpolation, not status feedback.

## Rendering
`UiSurface` draws a rounded shape in continuous horizontal triangle bands with vertex-interpolated color. The contour is identical across fill, gradient and outline. No rectangular overlay or floating top shine; no overlapping translucent primitives within one fill. An outer 1.15-unit transparent fringe smooths raster edges without MSAA; outline and gradient use the exact same contour. One ShapeRenderer filled pass, reused scratch colors, precomputed corner factors; no new shaders or engine dependencies. Typography adds a small bold atlas and switches textures only for explicit emphasized text. Shared across menu and battle UI. The base art and battle rendering remain independent.

`MenuLayout` and `HudLayout` remain the hit-target source of truth; keyboard focus is limited to actionable menu controls. The clicked region does not shift when the surface state changes. Vertical maps keep original gameplay coordinates; safe insets remain honored by both viewports.

## Review
Check both endpoints of gradients for text contrast, all four corners at 2×, hover/pressed/focus/selected/disabled state, and Russian/English copy at compact widths. Test 16:9, 18:9, 19.5:9, 20:9, 21:9, 4:3 and compact desktop. Physical dp/safe cuts and Android FPS must be validated on devices; design units alone do not prove accessibility.

## Continuous battlefield (0.14.2-dev)
The world biome covers the full window without distortion; the original camera and safe hit coordinates remain unchanged. Background-only projection covers safe-area and letterbox margins. Soft vertical scrims (0.85 at the outer edge, fading to zero in the field) protect header/footer text and replace the three separate framed panels. Pause and share controls remain discrete interactive surfaces. The modal scrim covers the full image; its actual dialog stays inside the safe viewport. No board frame or horizontal gutters.
