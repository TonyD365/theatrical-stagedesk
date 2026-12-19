package dev.tonyd365.stagedesk.desk;

/**
 * Colour maths and layout for the Color Picker display: CIE 1931 xy chart, brightness, gamut
 * outlines and gel libraries (library names are the desk's own).
 */
public final class ColorPicker {

    private ColorPicker() {
    }

    /** Spectral locus (CIE 1931 xy, 380-700 nm), closed by the line of purples. */
    public static final double[][] LOCUS = {
        {0.1741, 0.0050}, {0.1738, 0.0049}, {0.1733, 0.0048}, {0.1726, 0.0048}, {0.1714, 0.0051}, {0.1689, 0.0069},
        {0.1644, 0.0109}, {0.1566, 0.0177}, {0.1440, 0.0297}, {0.1241, 0.0578}, {0.0913, 0.1327}, {0.0454, 0.2950},
        {0.0082, 0.5384}, {0.0139, 0.7502}, {0.0743, 0.8338}, {0.1547, 0.8059}, {0.2296, 0.7543}, {0.3016, 0.6923},
        {0.3731, 0.6245}, {0.4441, 0.5547}, {0.5125, 0.4866}, {0.5752, 0.4242}, {0.6270, 0.3725}, {0.6658, 0.3340},
        {0.6915, 0.3083}, {0.7079, 0.2920}, {0.7190, 0.2809}, {0.7260, 0.2740}, {0.7347, 0.2653}};

    /** Gamut triangles: Rec.2020, Rec.709, ProPhoto. */
    public static final String[] GAMUTS = {"2020", "709", "Pro Photo"};
    public static final double[][][] GAMUT_XY = {
        {{0.708, 0.292}, {0.170, 0.797}, {0.131, 0.046}},
        {{0.640, 0.330}, {0.300, 0.600}, {0.150, 0.060}},
        {{0.7347, 0.2653}, {0.1596, 0.8404}, {0.0366, 0.0001}}};

    /** Chart range (x 0..XMAX, y 0..YMAX). */
    public static final double XMAX = 0.80, YMAX = 0.90;

    public static boolean inLocus(double x, double y) {
        boolean in = false;
        for (int i = 0, j = LOCUS.length - 1; i < LOCUS.length; j = i++) {
            double xi = LOCUS[i][0], yi = LOCUS[i][1], xj = LOCUS[j][0], yj = LOCUS[j][1];
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
                in = !in;
            }
        }
        return in;
    }

    /** The point of triangle {@code g} nearest to (x, y): the point itself when it is inside, else the closest point of an edge. */
    public static double[] clampToGamut(double[][] g, double x, double y) {
        boolean neg = false, pos = false;
        for (int k = 0; k < 3; k++) {
            double[] a = g[k], b = g[(k + 1) % 3];
            double cr = (b[0] - a[0]) * (y - a[1]) - (b[1] - a[1]) * (x - a[0]);
            neg |= cr < 0;
            pos |= cr > 0;
        }
        if (!(neg && pos)) {
            return new double[] {x, y};
        }
        double[] best = {x, y};
        double bd = Double.MAX_VALUE;
        for (int k = 0; k < 3; k++) {
            double[] a = g[k], b = g[(k + 1) % 3];
            double dx = b[0] - a[0], dy = b[1] - a[1];
            double t = Math.max(0, Math.min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy)));
            double px = a[0] + t * dx, py = a[1] + t * dy, d = (px - x) * (px - x) + (py - y) * (py - y);
            if (d < bd) {
                bd = d;
                best = new double[] {px, py};
            }
        }
        return best;
    }

    /** Linear-light RGB (0-1, brightest component 1) for a chromaticity; negatives clipped. */
    public static double[] rgb(double x, double y) {
        if (y <= 1e-4) {
            y = 1e-4;
        }
        double X = x / y, Y = 1, Z = (1 - x - y) / y;
        double r = 3.2406 * X - 1.5372 * Y - 0.4986 * Z;
        double g = -0.9689 * X + 1.8758 * Y + 0.0415 * Z;
        double b = 0.0557 * X - 0.2040 * Y + 1.0570 * Z;
        r = Math.max(0, r);
        g = Math.max(0, g);
        b = Math.max(0, b);
        double m = Math.max(r, Math.max(g, b));
        return m <= 0 ? new double[] {1, 1, 1} : new double[] {r / m, g / m, b / m};
    }

    /** Chromaticity of linear RGB (0-1 each). */
    public static double[] xy(double r, double g, double b) {
        double X = 0.4124 * r + 0.3576 * g + 0.1805 * b;
        double Y = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        double Z = 0.0193 * r + 0.1192 * g + 0.9505 * b;
        double s = X + Y + Z;
        return s <= 1e-6 ? new double[] {0.3127, 0.3290} : new double[] {X / s, Y / s};
    }

    /** Display colour for a chart point: full colour inside the locus, dimmed outside. */
    public static int chartColor(double x, double y) {
        double[] c = rgb(x, y);
        double k = inLocus(x, y) ? 1 : 0.22;
        int r = (int) (255 * Math.pow(c[0], 1 / 2.2) * k), g = (int) (255 * Math.pow(c[1], 1 / 2.2) * k), b = (int) (255 * Math.pow(c[2], 1 / 2.2) * k);
        return (r << 16) | (g << 8) | b;
    }

    // ---- gel libraries ----

    /** Library buttons: the gel catalogues of Rosco, Lee, GAM and Apollo (data in assets/stagedesk/gels.txt) and the desk's own
     * standard colours (the last one). */
    public static final String[] LIBRARIES = {"Rosco\nRoscolux", "Rosco\nE-Colour+", "Rosco\nRoscolene", "Rosco\nCinegel", "Lee", "GAM\nGamColor", "Apollo",
        "Standard\nColors"};
    /** Full names of the libraries for the gel picker window. */
    public static final String[] LIB_NAMES = {"Rosco Roscolux", "Rosco E-Colour+", "Rosco Roscolene", "Rosco Cinegel", "Lee Filters", "GAM GamColor", "Apollo", "Standard Colors"};
    private static final String[] LIB_CODES = {"RX", "EC", "RL", "CG", "LE", "GM", "AP"};
    public static final int SWATCHES = 24;

    /** A gel: its number (as printed on the swatch), RGB 0-100 and its name. */
    public record Gel(String name, int r, int g, int b, String title) {
        public Gel(String name, int r, int g, int b) {
            this(name, r, g, b, "");
        }
    }

    private static final String[][] STANDARD = {{"Red", "100", "0", "0"}, {"Orange", "100", "50", "0"}, {"Amber", "100", "75", "0"}, {"Yellow", "100", "100", "0"},
        {"Lime", "50", "100", "0"}, {"Green", "0", "100", "0"}, {"Cyan", "0", "100", "100"}, {"Sky", "0", "50", "100"}, {"Blue", "0", "0", "100"},
        {"Indigo", "29", "0", "51"}, {"Violet", "56", "0", "100"}, {"Magenta", "100", "0", "100"}, {"Pink", "100", "75", "80"}, {"White", "100", "100", "100"}};

    private static java.util.List<java.util.List<Gel>> catalogue;

    /** The gels of every library, read once from assets/stagedesk/gels.txt (brand|number|name|r|g|b with 0-255 colours). */
    private static synchronized java.util.List<java.util.List<Gel>> catalogue() {
        if (catalogue != null) {
            return catalogue;
        }
        java.util.List<java.util.List<Gel>> c = new java.util.ArrayList<>();
        for (int i = 0; i < LIB_CODES.length; i++) {
            c.add(new java.util.ArrayList<>());
        }
        try (var in = ColorPicker.class.getResourceAsStream("/assets/stagedesk/gels.txt")) {
            if (in != null) {
                for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n")) {
                    String[] p = line.split("\\|");
                    int lib = p.length == 6 ? java.util.Arrays.asList(LIB_CODES).indexOf(p[0]) : -1;
                    if (lib >= 0) {
                        c.get(lib).add(new Gel(p[1], Math.round(Integer.parseInt(p[3]) * 100 / 255F), Math.round(Integer.parseInt(p[4]) * 100 / 255F),
                                Math.round(Integer.parseInt(p[5]) * 100 / 255F), p[2]));
                    }
                }
            }
        } catch (java.io.IOException | RuntimeException x) {
            // a missing catalogue leaves the libraries empty
        }
        catalogue = c;
        return c;
    }

    /** Every gel of a library. */
    public static java.util.List<Gel> gels(int lib) {
        if (lib == LIBRARIES.length - 1) {
            java.util.List<Gel> l = new java.util.ArrayList<>();
            for (String[] s : STANDARD) {
                l.add(new Gel(s[0], Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(s[3])));
            }
            return l;
        }
        return lib >= 0 && lib < LIB_CODES.length ? catalogue().get(lib) : java.util.List.of();
    }

    /** Approximate display colour (0xRRGGBB) of a wavelength in nm, for the Spectrum tool's backdrop. */
    public static int wavelengthRgb(double nm) {
        double r = 0, g = 0, b = 0;
        if (nm < 440) {
            r = -(nm - 440) / 60;
            b = 1;
        } else if (nm < 490) {
            g = (nm - 440) / 50;
            b = 1;
        } else if (nm < 510) {
            g = 1;
            b = -(nm - 510) / 20;
        } else if (nm < 580) {
            r = (nm - 510) / 70;
            g = 1;
        } else if (nm < 645) {
            r = 1;
            g = -(nm - 645) / 65;
        } else {
            r = 1;
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    public static int[] hsv(double h, double s, double v) {
        double c = v * s, x = c * (1 - Math.abs((h / 60) % 2 - 1)), m = v - c;
        double r, g, b;
        if (h < 60) { r = c; g = x; b = 0; } else if (h < 120) { r = x; g = c; b = 0; } else if (h < 180) { r = 0; g = c; b = x; }
        else if (h < 240) { r = 0; g = x; b = c; } else if (h < 300) { r = x; g = 0; b = c; } else { r = c; g = 0; b = x; }
        return new int[] {(int) Math.round((r + m) * 100), (int) Math.round((g + m) * 100), (int) Math.round((b + m) * 100)};
    }

    // ---- layout on the monitor (x across 0-46, s up) ----
    public static final double CH_X0 = 0.12, CH_X1 = 11.13, CH_S0 = 14.64, CH_S1 = 25.68; // Eos: a 458 L square under the top bar (MEASURE-colorpicker.md)
    public static final double BR_X0 = 20.6, BR_X1 = 21.6, BR_S0 = 8.6, BR_S1 = 24.2;
    public static final double GAM_S0 = 6.8, GAM_ROW = 0.6;
    public static final double BTN_X0 = 21.8, BTN_X1 = 24.0, BTN_TOP = 25.56, BTN_ROW = 1.01;
    public static final String[] TOOLS = {"Brightest", "Sort Hue", "Similar", "Cone", "Show", "Sort No.", "Match", "Gels"};
    /** The colour spaces of the chart area (Eos Color Tools): CIE xy, CIE u'v', HS wheel, and three sliders each for HSB, RGB, CMY. */
    public static final String[] SPACES = {"xy", "u'v'", "HS", "HSB", "RGB", "CMY", "Tint", "Spectrum"};
    /** Gel match modes: Brightest (the gel's colour at full brightness), Spectral (as dim as the gel is), Hybrid (between). */
    public static final String[] MATCH = {"Brightest", "Spectral", "Hybrid"};
    public static final double UV_MAX = 0.65;

    /** CIE 1976 u'v' of a chromaticity, and back. */
    public static double[] uv(double x, double y) {
        double d = -2 * x + 12 * y + 3;
        return new double[] {4 * x / d, 9 * y / d};
    }

    public static double[] xyOfUv(double u, double v) {
        double d = 6 * u - 16 * v + 12;
        return new double[] {9 * u / d, 4 * v / d};
    }

    /** Hue (0-360), saturation (0-1) and brightness (0-1) of an RGB 0-100. */
    public static double[] hsb(double r, double g, double b) {
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min, h = 0;
        if (d > 1e-9) {
            h = max == r ? ((g - b) / d) % 6 : max == g ? (b - r) / d + 2 : (r - g) / d + 4;
            h = (h * 60 + 360) % 360;
        }
        return new double[] {h, max <= 0 ? 0 : d / max, max / 100};
    }
    public static final double FIELDS_S0 = 3.95, FIELD_ROW = 0.92;
    public static final double SW_X0 = 24.6, SW_X1 = 45.6, SW_TOP = 24.9;
    public static final int SW_COLS = 4;
    public static final double SW_ROW = 2.2;
}
