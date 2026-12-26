"""Every word in the game, in every language. Checked by check.py; turned into sentences by sentences.py.

To add a language: add its column here, its grammar and its sentences in sentences.py, its words for the menus in menus.py, and its voice in ../voice.py.
"""
LANGS = ["en", "es", "fr", "de", "da"]

# key: what it is painted in, then per language "singular/plural/gender".
# Danish also has the form with "the" at its end. German has the form after "einen" when it isn't the plain one.
R, G, Y, B, K, W = "red", "green", "yellow", "blue", "black", "white"
ALL = [R, G, Y, B, K, W]
SIZES = ["big", "small"]
NOUNS = {
    # The orchard
    "apple": ([R, G, Y], "apple/apples", "manzana/manzanas/f", "pomme/pommes/f", "Apfel/Äpfel/m", "æble/æbler/n/æblet"),
    "pear": ([G, Y, R], "pear/pears", "pera/peras/f", "poire/poires/f", "Birne/Birnen/f", "pære/pærer/c/pæren"),
    "banana": ([Y, G], "banana/bananas", "plátano/plátanos/m", "banane/bananes/f", "Banane/Bananen/f", "banan/bananer/c/bananen"),
    "lemon": ([], "lemon/lemons", "limón/limones/m", "citron/citrons/m", "Zitrone/Zitronen/f", "citron/citroner/c/citronen"),
    "orange": ([], "orange/oranges", "naranja/naranjas/f", "orange/oranges/f", "Orange/Orangen/f", "appelsin/appelsiner/c/appelsinen"),
    "strawberry": ([], "strawberry/strawberries", "fresa/fresas/f", "fraise/fraises/f", "Erdbeere/Erdbeeren/f", "jordbær/jordbær/n/jordbærret"),
    "cherry": ([], "cherry/cherries", "cereza/cerezas/f", "cerise/cerises/f", "Kirsche/Kirschen/f", "kirsebær/kirsebær/n/kirsebærret"),
    "plum": ([], "plum/plums", "ciruela/ciruelas/f", "prune/prunes/f", "Pflaume/Pflaumen/f", "blomme/blommer/c/blommen"),
    "pineapple": ([], "pineapple/pineapples", "piña/piñas/f", "ananas/ananas/m", "Ananas/Ananas/f", "ananas/ananas/c/ananassen"),
    "watermelon": ([], "watermelon/watermelons", "sandía/sandías/f", "pastèque/pastèques/f", "Wassermelone/Wassermelonen/f", "vandmelon/vandmeloner/c/vandmelonen"),
    # The bakers' town
    "egg": ([W], "egg/eggs", "huevo/huevos/m", "œuf/œufs/m", "Ei/Eier/n", "æg/æg/n/ægget"),
    "cake": ([], "cake/cakes", "pastel/pasteles/m", "gâteau/gâteaux/m", "Kuchen/Kuchen/m", "kage/kager/c/kagen"),
    "cookie": ([], "cookie/cookies", "galleta/galletas/f", "biscuit/biscuits/m", "Keks/Kekse/m", "småkage/småkager/c/småkagen"),
    "tomato": ([R, G, Y], "tomato/tomatoes", "tomate/tomates/m", "tomate/tomates/f", "Tomate/Tomaten/f", "tomat/tomater/c/tomaten"),
    "carrot": ([], "carrot/carrots", "zanahoria/zanahorias/f", "carotte/carottes/f", "Karotte/Karotten/f", "gulerod/gulerødder/c/guleroden"),
    "onion": ([], "onion/onions", "cebolla/cebollas/f", "oignon/oignons/m", "Zwiebel/Zwiebeln/f", "løg/løg/n/løget"),
    "pumpkin": ([], "pumpkin/pumpkins", "calabaza/calabazas/f", "citrouille/citrouilles/f", "Kürbis/Kürbisse/m", "græskar/græskar/n/græskarret"),
    "pizza": ([], "pizza/pizzas", "pizza/pizzas/f", "pizza/pizzas/f", "Pizza/Pizzas/f", "pizza/pizzaer/c/pizzaen"),
    "sausage": ([], "sausage/sausages", "salchicha/salchichas/f", "saucisse/saucisses/f", "Wurst/Würste/f", "pølse/pølser/c/pølsen"),
    # The harbour
    "key": ([R, G, Y, B], "key/keys", "llave/llaves/f", "clé/clés/f", "Schlüssel/Schlüssel/m", "nøgle/nøgler/c/nøglen"),
    "map": ([], "map/maps", "mapa/mapas/m", "carte/cartes/f", "Karte/Karten/f", "kort/kort/n/kortet"),
    "bag": (ALL, "bag/bags", "bolsa/bolsas/f", "sac/sacs/m", "Tasche/Taschen/f", "taske/tasker/c/tasken"),
    "umbrella": (ALL, "umbrella/umbrellas", "paraguas/paraguas/m", "parapluie/parapluies/m", "Regenschirm/Regenschirme/m", "paraply/paraplyer/c/paraplyen"),
    "flag": (ALL, "flag/flags", "bandera/banderas/f", "drapeau/drapeaux/m", "Flagge/Flaggen/f", "flag/flag/n/flaget"),
    "boat": (ALL, "boat/boats", "barco/barcos/m", "bateau/bateaux/m", "Boot/Boote/n", "båd/både/c/båden"),
    "bell": ([], "bell/bells", "campana/campanas/f", "cloche/cloches/f", "Glocke/Glocken/f", "klokke/klokker/c/klokken"),
    "ball": (ALL, "ball/balls", "pelota/pelotas/f", "ballon/ballons/m", "Ball/Bälle/m", "bold/bolde/c/bolden"),
    # The toy animals
    "cat": (ALL + SIZES, "cat/cats", "gato/gatos/m", "chat/chats/m", "Katze/Katzen/f", "kat/katte/c/katten"),
    "dog": (ALL + SIZES, "dog/dogs", "perro/perros/m", "chien/chiens/m", "Hund/Hunde/m", "hund/hunde/c/hunden"),
    "bird": (ALL + SIZES, "bird/birds", "pájaro/pájaros/m", "oiseau/oiseaux/m", "Vogel/Vögel/m", "fugl/fugle/c/fuglen"),
    "fish": (ALL + SIZES, "fish/fish", "pez/peces/m", "poisson/poissons/m", "Fisch/Fische/m", "fisk/fisk/c/fisken"),
    "horse": (ALL + SIZES, "horse/horses", "caballo/caballos/m", "cheval/chevaux/m", "Pferd/Pferde/n", "hest/heste/c/hesten"),
    "rabbit": (ALL + SIZES, "rabbit/rabbits", "conejo/conejos/m", "lapin/lapins/m", "Kaninchen/Kaninchen/n", "kanin/kaniner/c/kaninen"),
    "mouse": (ALL + SIZES, "mouse/mice", "ratón/ratones/m", "souris/souris/f", "Maus/Mäuse/f", "mus/mus/c/musen"),
    "cow": (ALL + SIZES, "cow/cows", "vaca/vacas/f", "vache/vaches/f", "Kuh/Kühe/f", "ko/køer/c/koen"),
    "duck": (ALL + SIZES, "duck/ducks", "pato/patos/m", "canard/canards/m", "Ente/Enten/f", "and/ænder/c/anden"),
    "bear": (ALL + SIZES, "bear/bears", "oso/osos/m", "ours/ours/m", "Bär/Bären/m/Bären", "bjørn/bjørne/c/bjørnen"),
    # The mountain
    "hat": (ALL + SIZES, "hat/hats", "sombrero/sombreros/m", "chapeau/chapeaux/m", "Hut/Hüte/m", "hat/hatte/c/hatten"),
    "scarf": (ALL, "scarf/scarves", "bufanda/bufandas/f", "écharpe/écharpes/f", "Schal/Schals/m", "halstørklæde/halstørklæder/n/halstørklædet"),
    "coat": (ALL + SIZES, "coat/coats", "abrigo/abrigos/m", "manteau/manteaux/m", "Mantel/Mäntel/m", "frakke/frakker/c/frakken"),
    "shoe": (ALL + SIZES, "shoe/shoes", "zapato/zapatos/m", "chaussure/chaussures/f", "Schuh/Schuhe/m", "sko/sko/c/skoen"),
    "boot": (ALL + SIZES, "boot/boots", "bota/botas/f", "botte/bottes/f", "Stiefel/Stiefel/m", "støvle/støvler/c/støvlen"),
    "glove": (ALL, "glove/gloves", "guante/guantes/m", "gant/gants/m", "Handschuh/Handschuhe/m", "handske/handsker/c/handsken"),
    "sock": (ALL + SIZES, "sock/socks", "calcetín/calcetines/m", "chaussette/chaussettes/f", "Socke/Socken/f", "sok/sokker/c/sokken"),
    "dress": (ALL, "dress/dresses", "vestido/vestidos/m", "robe/robes/f", "Kleid/Kleider/n", "kjole/kjoler/c/kjolen"),
    "shirt": (ALL + SIZES, "shirt/shirts", "camisa/camisas/f", "chemise/chemises/f", "Hemd/Hemden/n", "skjorte/skjorter/c/skjorten"),
    # The city of lanterns
    "lamp": (ALL + SIZES, "lamp/lamps", "lámpara/lámparas/f", "lampe/lampes/f", "Lampe/Lampen/f", "lampe/lamper/c/lampen"),
    "candle": (ALL + SIZES, "candle/candles", "vela/velas/f", "bougie/bougies/f", "Kerze/Kerzen/f", "stearinlys/stearinlys/n/stearinlyset"),
    "book": (ALL + SIZES, "book/books", "libro/libros/m", "livre/livres/m", "Buch/Bücher/n", "bog/bøger/c/bogen"),
    "box": (ALL + SIZES, "box/boxes", "caja/cajas/f", "boîte/boîtes/f", "Kiste/Kisten/f", "kasse/kasser/c/kassen"),
    "cup": (ALL + SIZES, "cup/cups", "taza/tazas/f", "tasse/tasses/f", "Tasse/Tassen/f", "kop/kopper/c/koppen"),
    "clock": (ALL + SIZES, "clock/clocks", "reloj/relojes/m", "horloge/horloges/f", "Uhr/Uhren/f", "ur/ure/n/uret"),
    "chair": (ALL + SIZES, "chair/chairs", "silla/sillas/f", "chaise/chaises/f", "Stuhl/Stühle/m", "stol/stole/c/stolen"),
    "table": (ALL + SIZES, "table/tables", "mesa/mesas/f", "table/tables/f", "Tisch/Tische/m", "bord/borde/n/bordet"),
    "guitar": (ALL + SIZES, "guitar/guitars", "guitarra/guitarras/f", "guitare/guitares/f", "Gitarre/Gitarren/f", "guitar/guitarer/c/guitaren"),
    "flower": (ALL + SIZES, "flower/flowers", "flor/flores/f", "fleur/fleurs/f", "Blume/Blumen/f", "blomst/blomster/c/blomsten"),
}

# Places are only ever "the ...".
PLACES = {
    "bakery": ("bakery", "panadería/f", "boulangerie/f", "Bäckerei/f", "bageri/n/bageriet"),
    "school": ("school", "escuela/f", "école/f", "Schule/f", "skole/c/skolen"),
    "station": ("station", "estación/f", "gare/f", "Bahnhof/m", "station/c/stationen"),
    "museum": ("museum", "museo/m", "musée/m", "Museum/n", "museum/n/museet"),
    "park": ("park", "parque/m", "parc/m", "Park/m", "park/c/parken"),
    "tower": ("tower", "torre/f", "tour/f", "Turm/m", "tårn/n/tårnet"),
    "library": ("library", "biblioteca/f", "bibliothèque/f", "Bibliothek/f", "bibliotek/n/biblioteket"),
    "castle": ("castle", "castillo/m", "château/m", "Schloss/n", "slot/n/slottet"),
}

# en; es m,f,mpl,fpl; fr m,f,mpl,fpl; de the stem; da common,neuter,plural,after "the".
ADJS = {
    "red": ("red", "rojo roja rojos rojas", "rouge rouge rouges rouges", "rot", "rød rødt røde røde"),
    "green": ("green", "verde verde verdes verdes", "vert verte verts vertes", "grün", "grøn grønt grønne grønne"),
    "yellow": ("yellow", "amarillo amarilla amarillos amarillas", "jaune jaune jaunes jaunes", "gelb", "gul gult gule gule"),
    "blue": ("blue", "azul azul azules azules", "bleu bleue bleus bleues", "blau", "blå blåt blå blå"),
    "black": ("black", "negro negra negros negras", "noir noire noirs noires", "schwarz", "sort sort sorte sorte"),
    "white": ("white", "blanco blanca blancos blancas", "blanc blanche blancs blanches", "weiß", "hvid hvidt hvide hvide"),
    "big": ("big", "grande grande grandes grandes", "grand grande grands grandes", "groß", "stor stort store store"),
    "small": ("small", "pequeño pequeña pequeños pequeñas", "petit petite petits petites", "klein", "lille lille små lille"),
}

NUMBERS = {  # from two to ten
    "en": "two three four five six seven eight nine ten".split(),
    "es": "dos tres cuatro cinco seis siete ocho nueve diez".split(),
    "fr": "deux trois quatre cinq six sept huit neuf dix".split(),
    "de": "zwei drei vier fünf sechs sieben acht neun zehn".split(),
    "da": "to tre fire fem seks syv otte ni ti".split(),
}
ONE = {"en": "one", "es": "uno", "fr": "un", "de": "eins", "da": "en"}

# Toys and lamps that can be put somewhere, and where. All of them can be said to stand.
STANDING = ["cat", "dog", "bag", "lamp", "candle", "cup", "clock", "flower"]
SPOTS = {  # per language: "goes ..." and "is ...", with | between tiles
    "on_table": ("goes|on|the table", "va|sobre|la mesa", "va|sur|la table", "kommt|auf|den Tisch", "skal|på|bordet",
                 "is|on|the table", "está|sobre|la mesa", "est|sur|la table", "ist|auf|dem Tisch", "er|på|bordet"),
    "under_table": ("goes|under|the table", "va|debajo de|la mesa", "va|sous|la table", "kommt|unter|den Tisch", "skal|under|bordet",
                    "is|under|the table", "está|debajo de|la mesa", "est|sous|la table", "ist|unter|dem Tisch", "er|under|bordet"),
    "by_table": ("goes|next to|the table", "va|al lado de|la mesa", "va|à côté de|la table", "kommt|neben|den Tisch", "skal stå|ved siden af|bordet",
                 "is|next to|the table", "está|al lado de|la mesa", "est|à côté de|la table", "ist|neben|dem Tisch", "er|ved siden af|bordet"),
    "in_box": ("goes|in|the box", "va|en|la caja", "va|dans|la boîte", "kommt|in|die Kiste", "skal|i|kassen",
               "is|in|the box", "está|en|la caja", "est|dans|la boîte", "ist|in|der Kiste", "er|i|kassen"),
    "on_chair": ("goes|on|the chair", "va|sobre|la silla", "va|sur|la chaise", "kommt|auf|den Stuhl", "skal|på|stolen",
                 "is|on|the chair", "está|sobre|la silla", "est|sur|la chaise", "ist|auf|dem Stuhl", "er|på|stolen"),
    "under_chair": ("goes|under|the chair", "va|debajo de|la silla", "va|sous|la chaise", "kommt|unter|den Stuhl", "skal|under|stolen",
                    "is|under|the chair", "está|debajo de|la silla", "est|sous|la chaise", "ist|unter|dem Stuhl", "er|under|stolen"),
}

# One way to say each, with | between tiles. English, Spanish, French, German, Danish.
FIXED = {
    # Directions
    "go.straight": ("Go|straight ahead.", "Sigue|recto.", "Va|tout droit.", "Geh|geradeaus.", "Gå|ligeud."),
    "go.left": ("Turn|left.", "Gira|a la izquierda.", "Tourne|à gauche.", "Bieg|links ab.", "Drej|til venstre."),
    "go.right": ("Turn|right.", "Gira|a la derecha.", "Tourne|à droite.", "Bieg|rechts ab.", "Drej|til højre."),
    "go.bridge": ("Cross|the bridge.", "Cruza|el puente.", "Traverse|le pont.", "Geh|über die Brücke.", "Gå|over broen."),
    "go.fountain": ("Go|to the fountain.", "Ve|hasta la fuente.", "Va|jusqu'à la fontaine.", "Geh|bis zum Brunnen.", "Gå|hen til springvandet."),
    "where.am.i": ("Where am I?", "¿Dónde estoy?", "Où suis-je ?", "Wo bin ich?", "Hvor er jeg?"),
    # Weather
    "q.weather": ("What is the weather like?", "¿Qué tiempo hace?", "Quel temps fait-il ?", "Wie ist das Wetter?", "Hvordan er vejret?"),
    "sky.rain": ("It is|raining.", "Está|lloviendo.", "Il|pleut.", "Es|regnet.", "Det|regner."),
    "sky.snow": ("It is|snowing.", "Está|nevando.", "Il|neige.", "Es|schneit.", "Det|sner."),
    "sky.sun": ("It is|sunny.", "Hace|sol.", "Il y a|du soleil.", "Es ist|sonnig.", "Solen|skinner."),
    "sky.wind": ("It is|windy.", "Hace|viento.", "Il y a|du vent.", "Es ist|windig.", "Det|blæser."),
    "sky.cold": ("It is|cold.", "Hace|frío.", "Il fait|froid.", "Es ist|kalt.", "Det er|koldt."),
    # Being friendly
    "q.how": ("Hello! How are you?", "¡Hola! ¿Cómo estás?", "Salut ! Comment ça va ?", "Hallo! Wie geht es dir?", "Hej! Hvordan går det?"),
    "a.how": ("I'm fine,|thank you.|And you?", "Estoy bien,|gracias.|¿Y tú?", "Ça va bien,|merci.|Et toi ?", "Mir geht es gut,|danke.|Und dir?", "Det går godt,|tak.|Hvad med dig?"),
    "q.name": ("What is your name?", "¿Cómo te llamas?", "Comment tu t'appelles ?", "Wie heißt du?", "Hvad hedder du?"),
    "a.name": ("My name is|Lumi.", "Me llamo|Lumi.", "Je m'appelle|Lumi.", "Ich heiße|Lumi.", "Jeg hedder|Lumi."),
    "q.bye": ("Goodbye! Good night!", "¡Adiós! ¡Buenas noches!", "Au revoir ! Bonne nuit !", "Tschüss! Gute Nacht!", "Farvel! Godnat!"),
    "a.bye": ("Good night!|See you tomorrow!", "¡Buenas noches!|¡Hasta mañana!", "Bonne nuit !|À demain !", "Gute Nacht!|Bis morgen!", "Godnat!|Vi ses i morgen!"),
    "q.thanks": ("Thank you very much!", "¡Muchas gracias!", "Merci beaucoup !", "Vielen Dank!", "Mange tak!"),
    "a.thanks": ("You're|welcome!", "De|nada.", "De|rien !", "Gern|geschehen!", "Selv|tak!"),
    # What customers say about what they got
    "ok.0": ("Thank you!", "¡Gracias!", "Merci !", "Danke!", "Tak!"),
    "ok.1": ("Perfect!", "¡Perfecto!", "Parfait !", "Perfekt!", "Perfekt!"),
    "ok.2": ("Great, thank you!", "¡Genial, gracias!", "Super, merci !", "Super, danke!", "Super, tak!"),
    "huh": ("Sorry?", "¿Cómo?", "Pardon ?", "Wie bitte?", "Hvad siger du?"),
    "q.want": ("Hello! What would you like?", "¡Hola! ¿Qué quieres?", "Bonjour ! Qu'est-ce que tu veux ?", "Hallo! Was möchtest du?", "Hej! Hvad vil du gerne have?"),
    "q.what": ("What is this?", "¿Qué es esto?", "Qu'est-ce que c'est ?", "Was ist das?", "Hvad er det?"),
}
