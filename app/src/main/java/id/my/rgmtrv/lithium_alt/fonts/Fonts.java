package id.my.rgmtrv.lithium_alt.fonts;

import android.content.Context;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Fonts {
    private static final String ASSET_FONT_PATH = "fonts";
    public static final int SCRIPT_CYRILLIC = 2;
    public static final int SCRIPT_GREEK = 4;
    public static final int SCRIPT_LATIN = 1;
    private static final List<Font> FONTS = Arrays.asList(fontWithWeights("Open Sans", "OpenSans", 7), fontWithWeights("PT Serif", "PT_Serif", 3), new Font("Domine", "Domine-Regular.ttf", "Domine-Bold.ttf", null, null, 1), fontWithWeights("Lato", "Lato", 1), new Font("Arbutus Slab", "ArbutusSlab-Regular.ttf", null, null, null, 1));
    private static Map<String, Typeface> typefaces = new HashMap();

    public static List<Font> getFonts() {
        return FONTS;
    }

    public static Typeface getTypeface(Context context, String str) {
        Typeface typeface = typefaces.get(str);
        if (typeface != null) {
            return typeface;
        }
        Typeface typefaceCreateFromAsset = Typeface.createFromAsset(context.getAssets(), "fonts/" + str);
        typefaces.put(str, typefaceCreateFromAsset);
        return typefaceCreateFromAsset;
    }

    
    
    public static List<Font> getCompatibleFonts(String str) {
        byte b = 0;
        String lowerCase = str.split("-")[0].toLowerCase();
        lowerCase.hashCode();
        int i = 4;
        switch (lowerCase.hashCode()) {
            case 3109:
                if (!lowerCase.equals("af")) {
                    b = -1;
                }
                break;
            case 3183:
                if (lowerCase.equals("cr")) {
                    b = 1;
                } else {
                    b = -1;
                }
                break;
            case 3184:
                if (lowerCase.equals("cs")) {
                    b = 2;
                } else {
                    b = -1;
                }
                break;
            case 3201:
                if (lowerCase.equals("de")) {
                    b = 3;
                } else {
                    b = -1;
                }
                break;
            case 3239:
                if (lowerCase.equals("el")) {
                    b = 4;
                } else {
                    b = -1;
                }
                break;
            case 3241:
                if (lowerCase.equals("en")) {
                    b = 5;
                } else {
                    b = -1;
                }
                break;
            case 3246:
                if (lowerCase.equals("es")) {
                    b = 6;
                } else {
                    b = -1;
                }
                break;
            case 3247:
                if (lowerCase.equals("et")) {
                    b = 7;
                } else {
                    b = -1;
                }
                break;
            case 3267:
                if (lowerCase.equals("fi")) {
                    b = 8;
                } else {
                    b = -1;
                }
                break;
            case 3276:
                if (lowerCase.equals("fr")) {
                    b = 9;
                } else {
                    b = -1;
                }
                break;
            case 3290:
                if (lowerCase.equals("ga")) {
                    b = 10;
                } else {
                    b = -1;
                }
                break;
            case 3293:
                if (lowerCase.equals("gd")) {
                    b = 11;
                } else {
                    b = -1;
                }
                break;
            case 3338:
                if (lowerCase.equals("hr")) {
                    b = 12;
                } else {
                    b = -1;
                }
                break;
            case 3340:
                if (lowerCase.equals("ht")) {
                    b = 13;
                } else {
                    b = -1;
                }
                break;
            case 3355:
                if (lowerCase.equals("id")) {
                    b = 14;
                } else {
                    b = -1;
                }
                break;
            case 3370:
                if (lowerCase.equals("is")) {
                    b = 15;
                } else {
                    b = -1;
                }
                break;
            case 3371:
                if (lowerCase.equals("it")) {
                    b = 16;
                } else {
                    b = -1;
                }
                break;
            case 3445:
                if (lowerCase.equals("la")) {
                    b = 17;
                } else {
                    b = -1;
                }
                break;
            case 3446:
                if (lowerCase.equals("lb")) {
                    b = 18;
                } else {
                    b = -1;
                }
                break;
            case 3466:
                if (lowerCase.equals("lv")) {
                    b = 19;
                } else {
                    b = -1;
                }
                break;
            case 3494:
                if (lowerCase.equals("ms")) {
                    b = 20;
                } else {
                    b = -1;
                }
                break;
            case 3518:
                if (lowerCase.equals("nl")) {
                    b = 21;
                } else {
                    b = -1;
                }
                break;
            case 3580:
                if (lowerCase.equals("pl")) {
                    b = 22;
                } else {
                    b = -1;
                }
                break;
            case 3588:
                if (lowerCase.equals("pt")) {
                    b = 23;
                } else {
                    b = -1;
                }
                break;
            case 3645:
                if (lowerCase.equals("ro")) {
                    b = 24;
                } else {
                    b = -1;
                }
                break;
            case 3651:
                if (lowerCase.equals("ru")) {
                    b = 25;
                } else {
                    b = -1;
                }
                break;
            case 3673:
                if (lowerCase.equals("sl")) {
                    b = 26;
                } else {
                    b = -1;
                }
                break;
            case 3678:
                if (lowerCase.equals("sq")) {
                    b = 27;
                } else {
                    b = -1;
                }
                break;
            case 3683:
                if (lowerCase.equals("sv")) {
                    b = 28;
                } else {
                    b = -1;
                }
                break;
            case 3684:
                if (lowerCase.equals("sw")) {
                    b = 29;
                } else {
                    b = -1;
                }
                break;
            case 3710:
                if (lowerCase.equals("tr")) {
                    b = 30;
                } else {
                    b = -1;
                }
                break;
            case 3763:
                if (lowerCase.equals("vi")) {
                    b = 31;
                } else {
                    b = -1;
                }
                break;
            case 3899:
                if (lowerCase.equals("zu")) {
                    b = 32;
                } else {
                    b = -1;
                }
                break;
            case 96493:
                if (lowerCase.equals("afr")) {
                    b = 33;
                } else {
                    b = -1;
                }
                break;
            case 96663:
                if (lowerCase.equals("alb")) {
                    b = 34;
                } else {
                    b = -1;
                }
                break;
            case 98385:
                if (lowerCase.equals("ces")) {
                    b = 35;
                } else {
                    b = -1;
                }
                break;
            case 98774:
                if (lowerCase.equals("cre")) {
                    b = 36;
                } else {
                    b = -1;
                }
                break;
            case 99022:
                if (lowerCase.equals("cze")) {
                    b = 37;
                } else {
                    b = -1;
                }
                break;
            case 99348:
                if (lowerCase.equals("deu")) {
                    b = 38;
                } else {
                    b = -1;
                }
                break;
            case 99843:
                if (lowerCase.equals("dut")) {
                    b = 39;
                } else {
                    b = -1;
                }
                break;
            case 100517:
                if (lowerCase.equals("ell")) {
                    b = 40;
                } else {
                    b = -1;
                }
                break;
            case 100574:
                if (lowerCase.equals("eng")) {
                    b = 41;
                } else {
                    b = -1;
                }
                break;
            case 100742:
                if (lowerCase.equals("est")) {
                    b = 42;
                } else {
                    b = -1;
                }
                break;
            case 101387:
                if (lowerCase.equals("fin")) {
                    b = 43;
                } else {
                    b = -1;
                }
                break;
            case 101653:
                if (lowerCase.equals("fra")) {
                    b = 44;
                } else {
                    b = -1;
                }
                break;
            case 101657:
                if (lowerCase.equals("fre")) {
                    b = 45;
                } else {
                    b = -1;
                }
                break;
            case 102228:
                if (lowerCase.equals("ger")) {
                    b = 46;
                } else {
                    b = -1;
                }
                break;
            case 102428:
                if (lowerCase.equals("gla")) {
                    b = 47;
                } else {
                    b = -1;
                }
                break;
            case 102432:
                if (lowerCase.equals("gle")) {
                    b = 48;
                } else {
                    b = -1;
                }
                break;
            case 102618:
                if (lowerCase.equals("gre")) {
                    b = 49;
                } else {
                    b = -1;
                }
                break;
            case 103067:
                if (lowerCase.equals("hat")) {
                    b = 50;
                } else {
                    b = -1;
                }
                break;
            case 103596:
                if (lowerCase.equals("hrv")) {
                    b = 51;
                } else {
                    b = -1;
                }
                break;
            case 104075:
                if (lowerCase.equals("ice")) {
                    b = 52;
                } else {
                    b = -1;
                }
                break;
            case 104415:
                if (lowerCase.equals("ind")) {
                    b = 53;
                } else {
                    b = -1;
                }
                break;
            case 104578:
                if (lowerCase.equals("isl")) {
                    b = 54;
                } else {
                    b = -1;
                }
                break;
            case 104598:
                if (lowerCase.equals("ita")) {
                    b = 55;
                } else {
                    b = -1;
                }
                break;
            case 106911:
                if (lowerCase.equals("lat")) {
                    b = 56;
                } else {
                    b = -1;
                }
                break;
            case 106913:
                if (lowerCase.equals("lav")) {
                    b = 57;
                } else {
                    b = -1;
                }
                break;
            case 107506:
                if (lowerCase.equals("ltz")) {
                    b = 58;
                } else {
                    b = -1;
                }
                break;
            case 107877:
                if (lowerCase.equals("may")) {
                    b = 59;
                } else {
                    b = -1;
                }
                break;
            case 108411:
                if (lowerCase.equals("msa")) {
                    b = 60;
                } else {
                    b = -1;
                }
                break;
            case 109158:
                if (lowerCase.equals("nld")) {
                    b = 61;
                } else {
                    b = -1;
                }
                break;
            case 111181:
                if (lowerCase.equals("pol")) {
                    b = 62;
                } else {
                    b = -1;
                }
                break;
            case 111187:
                if (lowerCase.equals("por")) {
                    b = 63;
                } else {
                    b = -1;
                }
                break;
            case 113105:
                if (lowerCase.equals("ron")) {
                    b = 64;
                } else {
                    b = -1;
                }
                break;
            case 113290:
                if (lowerCase.equals("rum")) {
                    b = 65;
                } else {
                    b = -1;
                }
                break;
            case 113296:
                if (lowerCase.equals("rus")) {
                    b = 66;
                } else {
                    b = -1;
                }
                break;
            case 113981:
                if (lowerCase.equals("slv")) {
                    b = 67;
                } else {
                    b = -1;
                }
                break;
            case 114084:
                if (lowerCase.equals("spa")) {
                    b = 68;
                } else {
                    b = -1;
                }
                break;
            case 114123:
                if (lowerCase.equals("sqi")) {
                    b = 69;
                } else {
                    b = -1;
                }
                break;
            case 114301:
                if (lowerCase.equals("swa")) {
                    b = 70;
                } else {
                    b = -1;
                }
                break;
            case 114305:
                if (lowerCase.equals("swe")) {
                    b = 71;
                } else {
                    b = -1;
                }
                break;
            case 115217:
                if (lowerCase.equals("tur")) {
                    b = 72;
                } else {
                    b = -1;
                }
                break;
            case 116754:
                if (lowerCase.equals("vie")) {
                    b = 73;
                } else {
                    b = -1;
                }
                break;
            case 120977:
                if (lowerCase.equals("zul")) {
                    b = 74;
                } else {
                    b = -1;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
            case 1:
            case 2:
            case 3:
            case 5:
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            case 11:
            case 12:
            case 13:
            case 14:
            case 15:
            case 16:
            case 17:
            case 18:
            case 19:
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            case 35:
            case 36:
            case 37:
            case 38:
            case 39:
            case 41:
            case 42:
            case 43:
            case 44:
            case 45:
            case 46:
            case 47:
            case 48:
            case 50:
            case 51:
            case 52:
            case 53:
            case 54:
            case 55:
            case 56:
            case 57:
            case 58:
            case 59:
            case 60:
            case 61:
            case 62:
            case 63:
            case 64:
            case 65:
            case 67:
            case 68:
            case 69:
            case 70:
            case 71:
            case 72:
            case 73:
            case 74:
                i = 1;
                break;
            case 4:
            case 40:
            case 49:
                break;
            case 25:
            case 66:
                i = 2;
                break;
            default:
                return new ArrayList();
        }
        List<Font> fonts = getFonts();
        ArrayList arrayList = new ArrayList();
        for (Font font : fonts) {
            if ((font.scripts & i) == i) {
                arrayList.add(font);
            }
        }
        return arrayList;
    }

    public static Font getFontByName(String str) {
        if (str == null) {
            return null;
        }
        for (Font font : getFonts()) {
            if (font.name.equals(str)) {
                return font;
            }
        }
        return null;
    }

    private static Font fontWithWeights(String str, String str2, int i) {
        return new Font(str, str2 + "-Regular.ttf", str2 + "-Bold.ttf", str2 + "-Italic.ttf", str2 + "-BoldItalic.ttf", i);
    }
}
