"""Pure Harvest Organics: a 40 second launch film in the studio look, made only of cards and type.

One board, five rows read top to bottom:
  row 1  FLOUR  ->  WHERE FROM?  ->  PURE HARVEST ORGANICS (the brand reveal)
  row 2  the range: DESI WHEAT FLOUR, STONE GROUND, MULTIGRAIN, DESI GHEE (250g, 500g, 1kg)
  row 3  how it reaches you: WHATSAPP -> YOUR DOOR, and the two cities
  row 4  the dream (kept marked as a dream): SEED -> KITCHEN
  and the closing brand lockup, which lands last on the full pull-back, as a band between rows 2 and 3
Everything is timed to the voice with doc.L / doc.E / doc.W, so a new voice re-times the film.
"""
from engine import BigText, Card, Film, MapPin, PenMark, Route

INK = (34, 32, 30)
GREEN = (46, 104, 60)          # the one brand accent
CREAM = (250, 246, 236)
SOFT = (236, 240, 230)         # pale green-grey for the "dream" cards (not real yet)
GREY = (120, 116, 110)

# ---- layout (world px; zoom 1 = 4K pixels)
R1, R2, R3, R4 = -1000, 2600, 6900, 10700
BAND_Y = 5220                                    # baseline of the closing lockup: its block fills the gap between rows 2 and 3
FLOUR_X, WHERE_X, BRAND_X = 1000, 5600, 14000
PROD = [8400, 11800, 15200, 19000]                 # product cards; ghee is the wider last one
CW, CH = 2900, 2200
GHEE_W = 3800
WA_X, DOOR_X, CITY_X = 8400, 13000, 19000
SEED_X, KITCH_X = 10600, 16600


def word(text, x, y, size, t, rgb=INK, **kw):
    """Clean type for the light board: no grunge, no drop shadow."""
    return BigText(text, x, y, size, t, rgb=rgb, shadow=False, grunge=False, **kw)


def build_film(doc):
    L, E, W = doc.L, doc.E, doc.W
    film = Film(doc.duration, fps=30, look="studio")
    film.fade_out = 1.2                            # hold the lockup longer before the fade
    add = film.add

    # 1  FLOUR, big, then the marker under it on "again"
    add(word("FLOUR", FLOUR_X, R1 + 480, 1300, W(1, "Flour") - 0.05, hit=0.7))
    add(PenMark("underline", FLOUR_X, R1 + 640, 2700, 50, t_in=W(1, "again") - 0.1, dur=0.6, width=46, rgb=GREEN))

    # 2  WHERE FROM?  (card rises as the line starts, the words land on "where")
    add(Card(WHERE_X, R1, 3600, 2000, L(2) + 0.05, accent=GREEN))
    add(word("WHERE", WHERE_X + 120, R1 - 60, 620, W(2, "where") - 0.05, z=20))
    add(word("FROM?", WHERE_X + 120, R1 + 600, 620, W(2, "comes") - 0.05, rgb=GREEN, z=20))
    add(PenMark("arrow", 3080, R1 - 250, 1150, 300, t_in=L(2) - 0.1, dur=0.5, width=30, rgb=INK))

    # 3  the brand: cream type on a full green block, on "Pure"
    add(word("PURE HARVEST ORGANICS", BRAND_X, R1 + 330, 820, W(3, "Pure") - 0.05, rgb=CREAM,
             bar=GREEN, bar_h=0.92, hit=1.0, track=0.05))

    # 4-7  the range, one card per line
    names = [(4, ["DESI WHEAT", "FLOUR"], "Desi", "wheat"),
             (5, ["STONE", "GROUND"], "Stone", "ground"),
             (6, ["MULTIGRAIN"], "Multigrain", None)]
    for (line, rows, w1, w2), x in zip(names, PROD):
        add(Card(x, R2, CW, CH, L(line) - 0.05, accent=GREEN))
        if len(rows) == 2:
            add(word(rows[0], x + 80, R2 - 60, 470, W(line, w1) - 0.05, z=20))
            add(word(rows[1], x + 80, R2 + 470, 470, W(line, w2) + 0.05, rgb=GREEN, z=20))
        else:
            add(word(rows[0], x + 80, R2 + 200, 520, W(line, w1) - 0.05, z=20))

    gx = PROD[3]
    add(Card(gx, R2, GHEE_W, CH, L(7) - 0.05, accent=GREEN))
    add(word("DESI GHEE", gx + 80, R2 - 220, 560, W(7, "ghee") - 0.12, z=20))
    for (label, wd), dx in zip((("250g", "two"), ("500g", "five"), ("1kg", "one")), (-1080, 100, 1180)):
        t = W(7, wd) - 0.05
        add(Card(gx + dx, R2 + 470, 960, 600, t - 0.05, rgb=GREEN, radius=60, z=18, sfx=False))
        add(word(label, gx + dx, R2 + 600, 330, t, rgb=CREAM, z=24, hit=0.35, font="label", track=0.0))

    # 8  WHATSAPP -> YOUR DOOR
    add(Card(WA_X, R3, 3000, 1900, L(8) - 0.05, accent=GREEN))
    add(word("WHATSAPP", WA_X + 80, R3 + 200, 520, W(8, "WhatsApp") - 0.05, z=20))
    add(PenMark("arrow", (WA_X + DOOR_X) / 2, R3 - 80, 1250, 260, t_in=W(8, "Delivered") - 0.25, dur=0.5, width=44, rgb=GREEN))
    add(Card(DOOR_X, R3, 3000, 1900, W(8, "Delivered") + 0.1, accent=GREEN))
    add(word("YOUR DOOR", DOOR_X + 80, R3 + 200, 520, W(8, "door") - 0.05, z=20))

    # 9  the two cities: a simple card "map" with two pins (Islamabad sits north-east of Rawalpindi)
    add(Card(CITY_X, R3, 4400, 2700, L(9) - 0.15, rgb=(244, 246, 240), accent=GREEN))
    isl = (CITY_X - 300, R3 - 650)
    rwp = (CITY_X - 1150, R3 + 600)
    add(Route(rwp, isl, W(9, "Islamabad") - 0.2, dur=1.4, bend=0.25, width=16, rgb=GREEN, sfx=False))
    add(MapPin(*isl, t_in=W(9, "Islamabad") - 0.05, size=2.2, z=40))
    add(word("ISLAMABAD", isl[0] + 1050, isl[1] + 150, 400, W(9, "Islamabad") - 0.05, z=42))
    add(MapPin(*rwp, t_in=W(9, "Rawalpindi") - 0.05, size=2.2, z=40))
    add(word("RAWALPINDI", rwp[0] + 1200, rwp[1] + 150, 400, W(9, "Rawalpindi") - 0.05, z=42))

    # 11  the dream: pale cards, a small "THE DREAM" tag, SEED -> KITCHEN
    add(word("THE DREAM", (SEED_X + KITCH_X) / 2, R4 - 1500, 360, W(11, "dream") - 0.05, rgb=GREEN, track=0.2, rules=True))
    add(Card(SEED_X, R4, 3200, 1900, W(11, "farm") - 0.3, rgb=SOFT, accent=GREEN))
    add(word("SEED", SEED_X + 80, R4 + 220, 620, W(11, "seed") - 0.05, z=20))
    add(PenMark("arrow", (SEED_X + KITCH_X) / 2, R4 - 60, 1800, 300, t_in=W(11, "seed") + 0.15, dur=0.6, width=44, rgb=GREEN))
    add(Card(KITCH_X, R4, 3200, 1900, W(11, "your") - 0.2, rgb=SOFT, accent=GREEN))
    add(word("KITCHEN", KITCH_X + 80, R4 + 220, 620, W(11, "kitchen") - 0.05, z=20))

    # 12  the brand lands last, as the camera pulls back over the whole board
    add(word("PURE HARVEST ORGANICS", 13700, BAND_Y, 1450, W(12, "Pure") + 0.15, rgb=CREAM,
             bar=GREEN, bar_h=0.92, hit=1.0, track=0.05, z=90))

    # ---------------- camera: one shot per line, landing just after its hero appears
    shot = film.shot
    shot(0.0, FLOUR_X, R1 - 150, 0.42)
    shot(W(1, "home"), FLOUR_X + 120, R1 - 50, 0.68, rot=-0.5)
    shot(E(1) + 0.15, FLOUR_X + 300, R1 - 50, 0.70, rot=-0.4)
    shot(W(2, "where") + 0.25, WHERE_X, R1 - 50, 0.66, rot=0.4)
    shot(E(2) + 0.25, WHERE_X + 150, R1 - 50, 0.70, rot=0.3)
    shot(W(3, "Pure") + 0.35, BRAND_X, R1 - 150, 0.44, rot=-0.3)
    shot(E(3) + 0.25, BRAND_X + 300, R1 - 50, 0.46, rot=-0.2)
    for line, x in zip((4, 5, 6), PROD):
        shot(L(line) + 0.35, x, R2 + 60, 0.74, rot=0.4 if line % 2 else -0.4)
        shot(E(line) + 0.05, x + 180, R2 + 100, 0.78)
    shot(L(7) + 0.35, gx, R2 + 80, 0.66, rot=-0.3)
    shot(E(7) + 0.3, gx + 150, R2 + 120, 0.70, rot=-0.1)
    shot(L(8) + 0.4, (WA_X + DOOR_X) / 2, R3 + 50, 0.44, rot=0.3)
    shot(E(8) + 0.1, (WA_X + DOOR_X) / 2 + 200, R3 + 80, 0.46, rot=0.2)
    shot(L(9) + 0.35, CITY_X - 200, R3 + 50, 0.62, rot=-0.4)
    shot(E(9) + 0.1, CITY_X - 100, R3 + 50, 0.64, rot=-0.3)
    shot(L(10) + 0.9, 13600, 3200, 0.2, rot=0.2, radius=16000, strength=0.15)       # only the beginning
    shot(E(10) + 0.1, 13400, 3400, 0.19, rot=0.1, radius=16000, strength=0.15)
    shot(W(11, "seed") - 0.2, (SEED_X + KITCH_X) / 2, R4 - 300, 0.45, rot=-0.3)
    shot(E(11) + 0.1, (SEED_X + KITCH_X) / 2 + 200, R4 - 200, 0.47, rot=-0.2)
    shot(W(12, "Pure") + 0.6, 10500, 4950, 0.15, radius=9000, strength=0.3)
    shot(film.duration, 10450, 4900, 0.142, radius=9500, strength=0.32)
    return film
