# Chart — Wave 0, stdlib/chart.bas

## Identity, interface and layout

Pure chart library (26–1612), deterministic, no files, globals, time or
imports; returns a single SVG fragment string, or HTML in page. A spec
(314–350) contains kind, column-list record df, x name (initially unknown),
y names (initially empty), opts (initially empty). Setters copy the spec;
y accepts a name or list of names. Option values overlay in key order,
never mutate the original. References below refer to `stdlib/chart.bas`.

| Rule | Lines | Branch, calculation and result |
|---|---|---|
| CH1 | 34–155 | Escape & before < > double/single quotes. Numeric labels multiply optional display factor, use explicit fixed decimal count if supplied, then surround with prefixes/suffixes. Format with half-away `round(abs(v)*10^d,0)`, thousands grouping on label values only, pad fraction to d and trim trailing zeros unless requested; suppress negative zero. Coordinates use 2 nonfixed decimals. Plottable accepts finite number and money converted from display, otherwise gap. Marks with mark_keys get escaped data-series and/or key, never the legend. |
| CH2 | 157–263 | Constant pi 3.141592653589793; sine subtracts nearest whole turns then sums nine Taylor correction terms; cosine offsets pi/2. Heat colors interpolate RGB in two equal halves, each channel rounded to integer. Loose limits expand an equal range by 1 on each side; choose ceiling mantissa 1,2,2.5,5,10, scaled by 10^floor(log10(raw step)); whole requires min step 1; extend to multiples, thin to max+1 with ceil, derive 0/1/2 places. |
| CH3 | 265–428 | Defaults 640×360, default eight-color palette, grid true, text size 12, char ratio .6, max x/y ticks 8/6; legends automatic, axes/margins/format overrides unknown, no marks, stacking or markers; heat shows cell values, default colors #2166ac/#f7f7f7/#b2182b. Refuse unsupported kind and unknown option (underscore-free spelling hint, if any). At render: validate options again; heat bypasses x requirement; otherwise missing x fails before kind-specific render. Y validation checks presence, array size and palette before general rendering. |
| CH4 | 429–625 | Line/scatter/area need y and existing x. X finite number/money, date offsets in days relative to earliest date, or ordinal labels in first-seen order. Refuse mixed date or numeric/category axes. Repeated ordinal labels share band center; ordinal bounds refused. Validate each y against x count, number or money apart from unknown. Finite pairs define both ranges, otherwise [0,1]. Area includes zero on y before explicit override. |
| CH5 | 626–720, 826–832 | Apply nonnumeric x affixes without scaling; refuse numeric formatting options on date/ordinal. Dates label anchor plus rounded day count. Margins: left widest y text estimate+10 (+font+8 if labeled), right 14, top 12 (+rounded font×1.5+6 for title, +font+8 legend), bottom font+12 (+font+8 if labeled). Explicit margin takes precedence. X grows from left, y inverted from bottom, linearly normalized over tick domain. Draw SVG, optional horizontal grid, axes, y then x tick labels. |
| CH6 | 722–824 | Render series in order: area fill per finite run of at least two, anchored at zero; line/area path resets pen at gaps; scatter or markers emits circle per finite pair (original x display as key). No data text at plot center when no finite pair. Legend above plot only with data and either multi-series or enabled. Title, x and rotated y labels placed last, render closes svg. |
| CH7 | 845–1065 | Bar requires unique known categories in row order; refuses negative finite values in stacked mode. Y ranges start at zero, then take min/max grouped or maximum row sum stacked, apply explicit overrides, raise equal hi by 1. Category band contains 80% bars with 10% left pad; grouped split width by series count, negative height normalized around zero; stacked increments cumulative positives. Zero/gaps omit mark. X labels are thinned band centers; optional legend, title and axes. |
| CH8 | 1072–1218 | Histogram rejects nonnumeric values, ignores gaps and uses [0,1] when none. Equal extrema expand ±.5. Default bins ceil sqrt(n), minimum one; width (hi−lo)/bins, clamp floor((v−lo)/width) to valid bucket incl final edge. Count max starts 1, whole y ticks; emit nonempty bins only using rounded edge coordinates to size rectangles. Mark key uses formatted unextended bin edges. No data text for no finite values. |
| CH9 | 1227–1335 | Pie takes exactly one series. Validate x, y size, palette by row count, unique known names, each finite nonnegative share, total >0. Layout centered under legend/title with radius min(.85×half available height, half available width). Positive fractional shares draw clockwise arcs from twelve o'clock, large-arc flag iff fraction >.5; whole draws a circle; zero draws no slice. All categories get percent legend entries. |
| CH10 | 1344–1477 | Heatmap requires rows, cols, matrix; outer and each row count match label lengths. Infer any unspecified endpoint from finite data, validating cell types during domain scan; default [0,1] if no finite data; equal endpoints expand ±.5. Panel reserves longest row label +10 on left and font+10 at top (+title); equal-sized cells, top column and left row labels. Clamp color parameter [0,1]; gaps gray, all cells white border; optionally display finite values with white text below .22/above .78, dark otherwise. Key row label and series column label; title last. |
| CH11 | 1484–1540 | Sparkline uses one x-selected value column, maps nonplottable to gaps, finite min/max or [0,1], equal domain expands ±.5. Two-pixel inner pad, x evenly spaced including gaps. Only draw path if at least one finite value and more than one row; no axes or chrome. |
| CH12 | 1542–1612 | Convenience entries build specs with the named or synthetic columns; square heatmap uses the same labels on both axes; sparkline defaults to 120×24. Page wraps SVG in fixed HTML, title from opts or chart and escaped. |

## Errors and source witnesses

The explicit validation above raises; no traps or recovery. Numeric
operations and indexing may also raise through their builtins. Native
`tests/run_chart.sh` covers chart test fixture programs and structural
branch oracles (this library path itself has no direct stdout golden).

| Rules | Input | Expected |
|---|---|---|
| CH1–CH6 | Line xy [0,1,2] / [1,unknown,3], markers and mark_keys true, title `<&` | Two M segments, no bridge, two circles with original x keys, escaped title. |
| CH3–CH5 | Unknown ylabel; numeric/category mixture; categorical x_min | Named option hint and the two distinct mixed-axis/bounds refusals. |
| CH7 | Two unique names, negative grouped value, then stacked | Grouped visible negative rectangle; stacked refuses. Duplicated category refuses separately. |
| CH8 | Two bins over [0,1,2] with marks | Counts 1 and 2, inclusive maximum; keys 0..1 and 1..2. |
| CH9 | [1,1,1,1] with labels A–D; [1,unknown]; [0,0] | Four quarter-arcs / 25% legends; refuses missing share and zero total. |
| CH10 | One row with minimum, unknown and maximum | Low, gray, high fills in column order; no missing-cell text. |
| CH11–CH12 | Sparkline [1,unknown,2]; page titled `<x>` | Tiny SVG path breaks, escaped HTML title. |
