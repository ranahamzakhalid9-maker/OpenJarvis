"""Pure Harvest Organics: a launch film in the studio look, with the client's photos, an Urdu voice and English type.

One board, read top to bottom; every line has one photo and one typed tag (tags sit on the TOP edge of
their photo so the burned-in captions at the bottom of the frame never cover them):
  row A  FLOUR -> WHERE FROM? -> PURE HARVEST ORGANICS (over the wheat photo)
  row B  the range: DESI WHEAT FLOUR, STONE GROUND, MULTIGRAIN, DESI GHEE (250g, 500g, 1kg)
  row C  WHATSAPP -> YOUR DOOR, and the two cities
  row D  a wide field for "only the beginning", then the dream: SEED -> KITCHEN (tagged THE DREAM)
  end    a cream end card with the brand, landing last over the dimmed board
Times come from the voice (doc.L / doc.E / doc.W on the Roman Urdu 'spoken' text), so a new read re-times it.
"""
import pathlib

from engine import BigText, Card, Film, PenMark, Print

INK = (34, 32, 30)
GREEN = (46, 104, 60)          # the one brand accent
CREAM = (250, 246, 236)

PW = 3600                      # standard photo width (16:9 -> 2025 tall)
PH = PW * 756 / 1344
YA, YB, YC, YD = 0, 4500, 9300, 14300
END = (10700, 7100)            # centre of the end card


def tag(text, x, y, size, t, rgb=INK, bar=CREAM, **kw):
    """A typed label on a solid block: readable on any photo."""
    return BigText(text, x, y, size, t, rgb=rgb, bar=bar, bar_h=0.92, shadow=False, grunge=False, **kw)


def top(y, size):
    """Baseline for a tag that straddles the top edge of a photo centred at y."""
    return y - PH / 2 + size * 0.35


def photo(key, x, y, t, w=PW, rot=0.0, **kw):
    return Print(key, x, y, w, rot=rot, t_in=t, pin=False, border=0.025, **kw)


def build_film(doc):
    L, E, W = doc.L, doc.E, doc.W
    film = Film(doc.duration, fps=30, look="studio")
    film.fade_out = 1.2
    add = film.add
    has_door = (doc.dir / "assets" / "prep" / "photos" / "P08B.jpg").exists()

    # 1  FLOUR
    add(photo("P01", 0, YA, L(1) - 0.3, rot=-1.0))
    add(tag("FLOUR", 0, top(YA, 900), 900, W(1, "Aata") - 0.05, hit=0.7))
    add(PenMark("underline", 0, top(YA, 900) + 200, 2300, 50, t_in=W(1, "baar") - 0.1, dur=0.6, width=46, rgb=GREEN, z=80))

    # 2  WHERE FROM?
    x2 = 4700
    add(photo("P02", x2, YA, L(2) + 0.05, rot=1.0))
    add(tag("WHERE FROM?", x2, top(YA, 620), 620, W(2, "gandum") - 0.05))

    # 3  the brand over the wheat
    x3 = 11400
    add(photo("P03", x3, YA, W(3, "Miliye") - 0.1, w=6000))
    add(tag("PURE HARVEST ORGANICS", x3, YA + 250, 640, W(3, "Pure") - 0.05, rgb=CREAM, bar=GREEN, hit=1.0, track=0.05))

    # 4-7  the range
    XB = [6200, 10200, 14200, 18400]
    rng = [(4, "P04", "DESI WHEAT FLOUR", "gandum", 500),
           (5, "P05", "STONE GROUND", "Pathar", 560),
           (6, "P06", "MULTIGRAIN", "Multigrain", 600)]
    for (line, key, text, wd, size), x in zip(rng, XB):
        add(photo(key, x, YB, L(line) - 0.15, rot=0.8 if line % 2 else -0.8))
        add(tag(text, x, top(YB, size), size, W(line, wd) - 0.05))
    xg = XB[3]
    add(photo("P07", xg, YB, L(7) - 0.15, rot=-0.6))
    add(tag("DESI GHEE", xg, top(YB, 600), 600, W(7, "ghee") - 0.1))
    for (label, wd), dx in zip((("250g", "do sau"), ("500g", "paanch"), ("1kg", "ek kilo")), (-1150, 0, 1150)):
        t = W(7, wd) - 0.05
        add(Card(xg + dx, YB - 260, 980, 560, t - 0.05, rgb=GREEN, radius=60, z=72, sfx=False))
        add(BigText(label, xg + dx, YB - 140, 330, t, rgb=CREAM, shadow=False, grunge=False, font="label", track=0.0, z=74, hit=0.35))

    # 8  WHATSAPP -> YOUR DOOR
    x8a, x8b = 6200, 10800
    add(photo("P08", x8a, YC, L(8) - 0.15, rot=-0.8))
    add(tag("WHATSAPP", x8a, top(YC, 560), 560, W(8, "WhatsApp") - 0.05))
    add(PenMark("arrow", (x8a + x8b) / 2, YC - 200, 900, 220, t_in=W(8, "delivery") - 0.3, dur=0.45, width=44, rgb=GREEN, z=60))
    if has_door:
        add(photo("P08B", x8b, YC, W(8, "delivery") - 0.1, rot=0.8))
    else:
        add(Card(x8b, YC, PW, PH, W(8, "delivery") - 0.1, accent=GREEN))
    add(tag("YOUR DOOR", x8b, top(YC, 560), 560, W(8, "darwaze") - 0.05))

    # 9  the two cities: one tag each, on the spoken name
    x9 = 16600
    add(photo("P09", x9, YC, L(9) - 0.15, w=4600, rot=0.5))
    add(tag("ISLAMABAD", x9, YC - 250, 560, W(9, "Islamabad") - 0.05, rgb=CREAM, bar=GREEN))
    add(tag("RAWALPINDI", x9, YC + 550, 560, W(9, "Rawalpindi") - 0.05, rgb=CREAM, bar=GREEN))

    # 10  only the beginning: a wide field, seen on a pull-back (a general field, not the brand's farm)
    x10 = 20600
    add(photo("P10", x10, YD, L(10) - 0.2, w=5000, rot=-0.5))

    # 11  the dream
    x11a, x11b = 9600, 14600
    add(tag("THE DREAM", (x11a + x11b) / 2, YD - 1650, 420, W(11, "khwab") - 0.05, rgb=GREEN, bar=None, track=0.2, rules=True))
    add(photo("P11", x11a, YD, W(11, "farm") - 0.2, rot=-0.8))
    add(tag("SEED", x11a, top(YD, 620), 620, W(11, "beej") - 0.05))
    add(PenMark("arrow", (x11a + x11b) / 2, YD - 200, 900, 220, t_in=W(11, "beej") + 0.15, dur=0.5, width=44, rgb=GREEN, z=60))
    add(photo("P12", x11b, YD, W(11, "aap") - 0.25, rot=0.8))
    add(tag("KITCHEN", x11b, top(YD, 620), 620, W(11, "kitchen") - 0.05))

    # 12  the brand lands last on a cream end card, over the whole (dimmed) board
    add(photo("P13", *END, W(12, "Pure") - 0.15, w=12000, z=85, sfx=False))
    add(tag("PURE HARVEST ORGANICS", END[0], END[1] + 300, 1350, W(12, "Pure") + 0.1, rgb=CREAM, bar=GREEN,
            hit=1.0, track=0.05, z=90))

    # ---------------- camera: one shot per line, landing just after its hero appears
    shot = film.shot
    cy = -170                                   # frame centre sits a little above the photo centre (tag on top)
    shot(0.0, 0, YA + cy, 0.5)
    shot(W(1, "ghar"), 80, YA + cy, 0.72, rot=-0.5)
    shot(E(1) + 0.1, 220, YA + cy, 0.74, rot=-0.4)
    shot(W(2, "log") + 0.1, x2, YA + cy, 0.72, rot=0.4)
    shot(E(2) + 0.2, x2 + 180, YA + cy, 0.75, rot=0.3)
    shot(W(3, "Pure") + 0.3, x3, YA, 0.55, rot=-0.3)
    shot(E(3) + 0.2, x3 + 250, YA + 50, 0.57, rot=-0.2)
    for line, x in zip((4, 5, 6, 7), XB):
        shot(L(line) + 0.3, x, YB + cy, 0.72, rot=0.4 if line % 2 else -0.4)
        shot(E(line) + 0.05, x + 180, YB + cy, 0.75)
    shot(L(8) + 0.35, (x8a + x8b) / 2, YC + cy, 0.46, rot=0.3)
    shot(E(8) + 0.1, (x8a + x8b) / 2 + 200, YC + cy, 0.48, rot=0.2)
    shot(L(9) + 0.3, x9, YC, 0.62, rot=-0.4)
    shot(E(9) + 0.05, x9 + 120, YC, 0.64, rot=-0.3)
    shot(L(10) + 0.45, x10, YD - 100, 0.5, rot=0.2)                                  # land on the field, then ease back
    shot(E(10) + 0.1, x10 - 150, YD - 150, 0.44, rot=0.1)
    shot(W(11, "farm") + 0.1, (x11a + x11b) / 2, YD - 250, 0.45, rot=-0.3)
    shot(E(11) + 0.1, (x11a + x11b) / 2 + 200, YD - 200, 0.47, rot=-0.2)
    shot(W(12, "Pure") + 0.6, END[0], END[1], 0.128, radius=9000, strength=0.45)
    shot(film.duration, END[0], END[1] + 50, 0.12, radius=9500, strength=0.5)
    return film
