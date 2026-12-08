"""Rassa-Kashi Ki Jung: a 9:16 comedy reel for Pure Harvest Organics, as a mock war documentary.

One tall cork board, read top to bottom like a case file; the camera travels down it, one photo per beat.
Render at 1080x1920: the frame then shows 3840 x 6827 world px at zoom 1, so photos are laid out in a
column and the camera sits a little BELOW each photo's centre, keeping heroes in the upper two thirds
(the bottom quarter belongs to the burned-in captions and the app's own buttons).
Times come from the Urdu voices (doc.L / doc.E / doc.W on the Roman Urdu 'spoken' text).
"""
from engine import HILITE, INK, RED, WHITE, BigText, Card, Counter, Film, Print, Stamp, StringLine

GREEN = (46, 104, 60)
CREAM = (250, 246, 236)
PW = 3300                                   # photo width; 16:9 -> 1856 tall
PH = PW * 756 / 1344

# photo centres, top to bottom (a gentle zig-zag so it reads as a pinned board, not a slideshow)
_ORDER = [("P01", 0), ("P03a", 2900), ("P03b", 2700), ("P04", 2700), ("P05a", 2800), ("P05b", 2500), ("P06a", 3100),
          ("P06b", 2700), ("P07", 3400), ("P08", 3100), ("BRAND", 2500), ("P09a", 2600), ("P09b", 2500), ("P09c", 2500),
          ("P10a", 2700), ("P10b", 2700), ("P11", 2900), ("END", 5200)]
Y, _y = {}, 0
for _k, _gap in _ORDER:
    _y += _gap
    Y[_k] = _y
X = dict(P01=0, P03a=-450, P03b=450, P04=0, P05a=-450, P05b=450, P06a=-300, P06b=300, P07=0, P08=0,
         BRAND=0, END=0, P09a=-400, P09b=400, P09c=-400, P10a=300, P10b=-300, P11=200)
ROT = dict(P01=-1.0, P03a=-1.5, P03b=1.5, P04=0.5, P05a=-1.2, P05b=1.2, P06a=-0.8, P06b=1.0, P07=0.0, P08=-1.0,
           P09a=-1.2, P09b=1.0, P09c=-0.8, P10a=1.2, P10b=-1.5, P11=1.0)


def label(text, key, t, size=480, rgb=WHITE, bar=RED, **kw):
    """A name bar straddling the top edge of a photo."""
    return BigText(text, X[key], Y[key] - PH / 2 + size * 0.3, size, t, rgb=rgb, bar=bar, bar_h=0.92, shadow=False, **kw)


def build_film(doc):
    L, E, W = doc.L, doc.E, doc.W
    film = Film(doc.duration, fps=30, look="wall")
    add = film.add

    def photo(key, t, w=PW):
        return add(Print(key, X[key], Y[key], w, rot=ROT[key], t_in=t))

    def cam(t, key, zoom=1.05, dy=420, dx=0.0, rot=0.0, radius=None, strength=0.5):
        film.shot(t, X.get(key, 0) + dx, Y[key] + dy, zoom, rot=rot, radius=radius or 2300 / zoom, strength=strength)

    # 1  cold open: the file, the title, the year
    photo("P01", L(1) - 0.4)
    add(Stamp("CLASSIFIED", X["P01"] + 600, Y["P01"] + 450, size=300, rot=-9, t_in=W(1, "Saal") + 0.1))
    add(BigText("THE GREAT", 0, -1900, 300, W(1, "mohalle") - 0.1, rgb=WHITE))
    add(BigText("RASSA-KASHI WAR", 0, -1350, 560, W(1, "rassi") - 0.05, rgb=INK, bar=HILITE, bar_h=0.92, shadow=False, hit=1.0))
    add(Stamp("2026", X["P01"] - 900, Y["P01"] - 300, size=420, rot=6, t_in=W(1, "chhabbees") - 0.05))

    # 2-3  the two armies
    photo("P03a", L(2) - 0.2)
    add(label("SHERGARH", "P03a", W(2, "Shergarh") - 0.05, size=560))
    add(BigText("VS", 0, (Y["P03a"] + Y["P03b"]) / 2 + 230, 700, W(3, "Doosri") - 0.05, rgb=HILITE, hit=0.8, z=75))
    photo("P03b", L(3) - 0.1)
    add(label("CHEETAH COLONY", "P03b", W(3, "Cheetah") - 0.05, size=500))
    add(StringLine((X["P03a"] + 1400, Y["P03a"] + 700), (X["P03b"] - 1400, Y["P03b"] - 700), W(3, "taraf") - 0.1, dur=0.6))

    # 4  the prize
    photo("P04", L(4) - 0.1)
    add(label("PRIZE: 1 BIRYANI", "P04", W(4, "biryani") - 0.05, size=480, rgb=INK, bar=HILITE, hit=0.9))
    film.shake(W(4, "biryani"), 22, 0.4)

    # 5  the war begins: one side, the other, then ROUND 1
    photo("P05a", L(5) - 0.15)
    photo("P05b", W(5, "Pasina") - 0.3)
    add(BigText("ROUND 1", 0, (Y["P05a"] + Y["P05b"]) / 2 + 250, 640, W(5, "jung") - 0.05, rgb=INK, bar=HILITE, bar_h=0.92,
                shadow=False, hit=1.0, z=75))

    # 6  the crisis: energy falls
    photo("P06a", L(6) - 0.15)
    add(Counter(X["P06a"], Y["P06a"] - PH / 2 - 150, 620, 3, W(6, "saans") - 0.1, dur=1.4, start=100, suffix="%",
                caption="SHERGARH ENERGY", rgb=HILITE))

    # 7-8  Chacha sits down for tea (and asks for it)
    chai = photo("P06b", L(7) - 0.15)
    add(Stamp("THAK GAYE", X["P06b"] - 250, Y["P06b"] + 650, size=380, rot=-7, t_in=W(7, "baith") - 0.05))

    # 9  peak suspense: the flag, a heartbeat, a question
    photo("P07", L(9) - 0.2)
    add(BigText("KYA SHERGARH", X["P07"], Y["P07"] - PH / 2 - 700, 520, W(9, "Shergarh") - 0.05, rgb=WHITE))
    add(BigText("HAAR JAYEGA?", X["P07"], Y["P07"] - PH / 2 - 120, 620, W(9, "haar") - 0.05, rgb=INK, bar=HILITE, bar_h=0.92,
                shadow=False, hit=0.6))
    t = L(9)
    while t < E(9) + 0.9:
        film.cue("heartbeat", t, 0.8)
        t += 1.0

    # 10-11  the twist: Naani's voice note
    photo("P08", L(10) - 0.2)
    note_y = Y["P08"] - PH / 2 - 720
    add(Card(X["P08"], note_y, 2300, 520, W(10, "WhatsApp") - 0.1, rgb=(37, 160, 90), radius=280, z=70))
    add(BigText("VOICE NOTE · NAANI", X["P08"], note_y + 100, 230, W(10, "WhatsApp"), rgb=WHITE, shadow=False,
                grunge=False, font="label", track=0.0, z=72))
    add(label("NAANI", "P08", L(11) - 0.05, size=420, rgb=INK, bar=HILITE))

    # 12  the brand
    by = Y["BRAND"]
    add(BigText("PURE HARVEST", 0, by - 80, 760, W(12, "Pure") - 0.05, rgb=CREAM, bar=GREEN, bar_h=0.92, shadow=False, hit=1.0))
    add(BigText("ORGANICS", 0, by + 620, 560, W(12, "Organics") - 0.05, rgb=CREAM, bar=GREEN, bar_h=0.92, shadow=False))
    film.cue("boom", W(12, "Pure"), 0.8)

    # 13  atta, ghee, parathe: one photo each, on its word
    for key, text, wd in (("P09a", "STONE GROUND ATTA", "Chakki"), ("P09b", "DESI GHEE", "ghee"), ("P09c", "PARATHE", "parathe")):
        photo(key, W(13, wd) - 0.35, w=3000)
        add(BigText(text, X[key], Y[key] - 3000 * 756 / 1344 / 2 + 140, 440, W(13, wd) - 0.05, rgb=INK, bar=HILITE,
                    bar_h=0.92, shadow=False))

    # 14-15  the comeback and the mud
    photo("P10a", L(14) - 0.15)
    film.cue("riser", L(14) - 0.3, 0.7, dur=round(E(14) - L(14) + 0.3, 2))
    photo("P10b", W(15, "keechar") - 0.5)
    add(Stamp("SHERGARH WINS", X["P10b"], Y["P10b"] + 1050, size=400, rot=-8, t_in=W(15, "keechar") + 0.05))

    # 16-17  the next day: Cheetah orders too
    photo("P11", L(16) - 0.1)
    add(BigText("AGLE DIN...", X["P11"], Y["P11"] - PH / 2 - 120, 420, L(16) + 0.1, rgb=WHITE, type_on=0.5))
    add(Stamp("ORDERED!", X["P11"] + 500, Y["P11"] + 450, size=420, rot=-6, rgb=GREEN, t_in=W(17, "order") - 0.05))

    # 18  end card: its own panel below the board; the brand lands on "Pure"
    ey = Y["END"]
    add(Card(0, ey, 3500, 5600, W(18, "Pure") - 0.5, rgb=(24, 20, 16), z=85, radius=80, sfx=False))
    add(BigText("PURE HARVEST", 0, ey - 900, 640, W(18, "Pure") - 0.05, rgb=CREAM, bar=GREEN, bar_h=0.92, shadow=False,
                hit=1.0, z=90))
    add(BigText("ORGANICS", 0, ey - 150, 480, W(18, "Pure") + 0.25, rgb=CREAM, bar=GREEN, bar_h=0.92, shadow=False, z=90))
    add(BigText("WHATSAPP PAR ORDER", 0, ey + 750, 330, W(18, "WhatsApp") - 0.05, rgb=INK, bar=HILITE, bar_h=0.92,
                shadow=False, z=90))
    add(BigText("ISLAMABAD · RAWALPINDI", 0, ey + 1350, 300, W(18, "Islamabad") - 0.05, rgb=WHITE, z=90, shadow=False))
    add(BigText("DRAMATIZATION", 0, ey + 2300, 150, W(18, "Islamabad"), rgb=(170, 160, 150), z=90, shadow=False, track=0.2))

    # ---------------- camera
    cam(0.0, "P01", 0.8, dy=-300)
    cam(W(1, "rassi") + 0.2, "P01", 0.95, dy=-500, rot=-0.6)
    cam(E(1) + 0.1, "P01", 1.0, dy=-400, rot=-0.4)
    cam(W(2, "Shergarh") + 0.2, "P03a", 1.05, rot=0.5)
    cam(E(2) + 0.1, "P03a", 1.08, dy=700)
    cam(W(3, "Cheetah") + 0.2, "P03b", 1.05, rot=-0.5)
    cam(E(3) + 0.1, "P03b", 1.08, dy=700)
    cam(W(4, "izzat"), "P04", 1.0, rot=0.4)
    cam(W(4, "biryani") + 0.25, "P04", 1.35, dy=300)                      # snap in on the prize
    cam(E(4) + 0.1, "P04", 1.38, dy=300)
    cam(L(5) + 0.35, "P05a", 1.1, rot=-0.8)
    cam(W(5, "Pasina"), "P05b", 1.1, rot=0.8)                              # whip to the other side
    cam(W(5, "jung") + 0.25, "P05a", 0.62, dy=1750)                        # both sides and ROUND 1
    cam(E(5) + 0.1, "P05a", 0.64, dy=1700)
    cam(W(6, "saans") + 0.3, "P06a", 0.95, dy=300, rot=0.4)
    cam(E(6) + 0.1, "P06a", 0.98, dy=320)
    cam(L(7) + 0.3, "P06b", 1.05, rot=-0.4)
    cam(E(7) + 0.1, "P06b", 1.08)
    fx, fy = doc.on(chai, 0.36, 0.30)                                       # Chacha's face and tea
    film.shot(L(8) + 0.6, fx, fy + 350, 1.9, radius=1100, strength=0.5)  # slow push onto Chacha
    film.shot(E(8), fx + 20, fy + 330, 2.1, radius=1000, strength=0.5)
    cam(L(9) + 0.4, "P07", 0.95, dy=200, radius=1400, strength=0.8)        # dark, only the flag
    cam(E(9) + 0.8, "P07", 1.15, dy=150, radius=1300, strength=0.85)
    cam(L(10) + 0.4, "P08", 1.0, dy=300)
    cam(E(10) + 0.1, "P08", 1.05, dy=300)
    cam(E(11), "P08", 1.15, dy=150)                                        # push in on Naani as she speaks
    cam(W(12, "Pure") + 0.3, "BRAND", 0.95, dy=600)
    cam(E(12) + 0.1, "BRAND", 0.98, dy=600)
    cam(W(13, "Chakki") + 0.2, "P09a", 1.1)
    cam(W(13, "ghee") + 0.2, "P09b", 1.1)
    cam(W(13, "parathe") + 0.2, "P09c", 1.1)
    cam(E(13) + 0.1, "P09c", 1.13)
    cam(L(14) + 0.3, "P10a", 1.0, rot=0.6)
    cam(E(14), "P10a", 1.25, dy=400)                                       # slow-mo push into the pull
    cam(W(15, "keechar") + 0.25, "P10b", 1.05, rot=-0.8)
    cam(E(15) + 0.1, "P10b", 1.08)
    cam(L(16) + 0.4, "P11", 1.05)
    cam(E(17) + 0.1, "P11", 1.12)
    cam(E(17) + 0.6, "P11", 0.32, dy=2600)                                  # quick pull back over the last beats
    cam(W(18, "Pure") + 0.3, "END", 1.0, dy=300, radius=3000, strength=0.6)
    cam(film.duration, "END", 1.06, dy=300, radius=3000, strength=0.6)
    return film
